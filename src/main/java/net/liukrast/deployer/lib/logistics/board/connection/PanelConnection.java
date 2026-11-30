package net.liukrast.deployer.lib.logistics.board.connection;

import net.liukrast.deployer.lib.logistics.board.PanelUpdateQueue;
import net.liukrast.deployer.lib.Deployer;
import net.liukrast.deployer.lib.registry.DeployerRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.Collection;
import java.util.function.Supplier;
import java.util.function.Function;
import java.util.Optional;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * Represents a connection that can send {@link T} through panels
 */
public class PanelConnection<T> {
    //region Attributes
    private final Map<Block, ConnectionExtra<T>> extraConnections = new HashMap<>();
    private final ToIntFunction<T> colorProvider;
    private final List<Derivation<?, T>> derivations = new ArrayList<>();
    //endregion

    private record Derivation<S, T>(Supplier<? extends PanelConnection<S>> source, Function<S, T> converter) {
        Optional<T> read(ProvidesConnection provider) {
            PanelConnection<S> type = source.get();
            if(!provider.getOutputConnections().contains(type)) return Optional.empty();
            return provider.getConnectionValue(type).map(converter);
        }

        ConnectionExtra<T> listener(Block block) {
            ConnectionExtra<S> listener = source.get().getListener(block);
            if(listener == null) return null;
            return (level, state, pos, be) -> listener.invalidate(level, state, pos, be).map(converter);
        }
    }


    public PanelConnection(ToIntFunction<T> colorProvider) {
        this.colorProvider = colorProvider;
    }

    /**
     * Registers a block-specific listener that supplies custom connection logic.
     * The listener will only apply to the provided blocks.
     * Usually, these are registered on a {@link net.neoforged.neoforge.event.level.LevelEvent.Load}.
     * See {@link net.liukrast.deployer.lib.Deployer#loadLevel(LevelEvent.Load)} for reference
     *
     * @param supplier    the connection logic for matching blocks
     * @param validBlocks the blocks supported by this listener
     *
     * @implNote If no blocks are specified, an error is logged and the listener is ignored.
     */
    @SuppressWarnings("JavadocReference")
    public void addListener(ConnectionExtra<T> supplier, Block... validBlocks) {
        if(validBlocks.length == 0) Deployer.CONSTANTS.getLogger().error("Registered panel connection listener without any blocks. {}", this);
        for(var block : validBlocks) {
            extraConnections.put(block, supplier);
        }
    }

    public void addListener(ConnectionExtra<T> supplier, Collection<Block> validBlocks) {
        addListener(supplier, validBlocks.toArray(Block[]::new));
    }

    /**
     * Tells the panels that read the block at {@code pos} through an extra connection
     * (see {@link #addListener(ConnectionExtra, Block...)}) that its value changed.
     * <p>
     * Calling it is optional: Deployer already calls it when a block changes its state and updates its neighbours,
     * or emits a game event (like a sign being edited), and panels also re-read their extra sources periodically.
     * Call it after changes that do neither, like a block entity changing its contents, from the server side.
     *
     * @param level the level of the changed block
     * @param pos   the position of the changed block
     */
    public static void notifySource(Level level, BlockPos pos) {
        PanelUpdateQueue queue = PanelUpdateQueue.getOrNull(level);
        if(queue != null) queue.notifySource(pos);
    }

    /**
     * Determines the logical facing direction of a block, based on its placement properties.
     * This is used to infer panel connection context such as orientation, default I/O direction
     * or implied adjacency behavior.
     *
     * @param state the block state to analyze
     * @return the facing direction derived from the state, or {@code null} if none could be determined
     */
    public static Direction makeContext(BlockState state) {
        if(state.hasProperty(BlockStateProperties.ATTACH_FACE)) {
            var attachFace = state.getValue(BlockStateProperties.ATTACH_FACE);
            return switch (attachFace) {
                case CEILING -> Direction.DOWN;
                case FLOOR -> Direction.UP;
                case WALL -> state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            };
        } else if(state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        else if(state.hasProperty(BlockStateProperties.FACING)) return state.getValue(BlockStateProperties.FACING);
        return null;
    }

    /**
     * Retrieves a registered block-specific listener for the given block.
     *
     * @param block the block being queried
     * @return the associated listener, or {@code null} if the block has no extra logic
     */
    public ConnectionExtra<T> getListener(Block block) {
        return extraConnections.get(block);
    }

    /**
     * Retrieves the listener this connection uses to read {@code block}: its own listener if it has one, otherwise
     * the listener of a connection it reads from through {@link #readsFrom}, with the values converted.
     * For example, a reset connection reads levers and buttons through the redstone listener.
     *
     * @param block the block being queried
     * @return the listener to use, or {@code null} if this connection cannot read the block
     * @since 1.1.0
     */
    public ConnectionExtra<T> findListener(Block block) {
        var own = getListener(block);
        if(own != null) return own;
        for(var derivation : derivations) {
            var derived = derivation.listener(block);
            if(derived != null) return derived;
        }
        return null;
    }

    public static boolean hasAnyListener(Block block) {
        for (PanelConnection<?> connection : DeployerRegistries.PANEL_CONNECTION)
            if (connection.getListener(block) != null)
                return true;
        return false;
    }

    /**
     * Lets this connection read its values from panels and links that only output {@code source}.
     * For example, a reset connection can read from every redstone output.
     * <p>
     * When two panels are connected, the connections they share directly come first, so the default connection
     * of panels that could already be connected does not change. The derived connections come after them, and players
     * switch to them with a wrench like any other connection. Redstone links of Create count as redstone outputs.
     *
     * @param source    the connection to read from
     * @param converter turns a value of {@code source} into a value of this connection
     * @return this connection, for chaining
     * @since 1.1.0
     */
    public <S> PanelConnection<T> readsFrom(Supplier<? extends PanelConnection<S>> source, Function<S, T> converter) {
        derivations.add(new Derivation<>(source, converter));
        return this;
    }

    /**
     * @return whether this connection can read its values from {@code source} through {@link #readsFrom}
     * @since 1.1.0
     */
    public boolean canReadFrom(PanelConnection<?> source) {
        for(var derivation : derivations)
            if(derivation.source().get() == source) return true;
        return false;
    }

    /**
     * @return whether this connection can read its values from one of {@code outputs} through {@link #readsFrom}
     * @since 1.1.0
     */
    public boolean canReadFromAny(Collection<PanelConnection<?>> outputs) {
        for(var derivation : derivations)
            if(outputs.contains(derivation.source().get())) return true;
        return false;
    }

    /**
     * Reads the value of this connection from a provider that does not output it directly, through {@link #readsFrom}.
     *
     * @return the converted value of the first output of {@code provider} this connection reads from, or empty
     * @since 1.1.0
     */
    public Optional<T> readFrom(ProvidesConnection provider) {
        for(var derivation : derivations) {
            var value = derivation.read(provider);
            if(value.isPresent()) return value;
        }
        return Optional.empty();
    }

    /**
     * Converts a value of {@code source} into a value of this connection, through {@link #readsFrom}.
     *
     * @return the converted value, or empty if this connection does not read from {@code source}
     * @since 1.1.0
     */
    @SuppressWarnings("unchecked")
    public <S> Optional<T> convert(PanelConnection<S> source, S value) {
        for(var derivation : derivations)
            if(derivation.source().get() == source)
                return Optional.ofNullable(((Function<S, T>) derivation.converter()).apply(value));
        return Optional.empty();
    }

    public int getColor(T value) {
        return colorProvider.applyAsInt(value);
    }

    /**
     * @return the registry identifier of this connection, or {@code "unregistered"} if not registered
     */
    @Override
    public String toString() {
        var id = DeployerRegistries.PANEL_CONNECTION.getKey(this);
        return id == null ? "unregistered" : id.toString();
    }
}
