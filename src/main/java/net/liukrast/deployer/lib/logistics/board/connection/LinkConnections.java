package net.liukrast.deployer.lib.logistics.board.connection;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.logistics.factoryBoard.*;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;
import net.liukrast.deployer.lib.logistics.board.AbstractPanelBehaviour;
import net.liukrast.deployer.lib.logistics.board.PanelUpdateQueue;
import net.liukrast.deployer.lib.mixin.accessors.FactoryPanelSupportAccessor;
import net.liukrast.deployer.lib.mixinExtensions.FPCExtension;
import net.liukrast.deployer.lib.mixinExtensions.FPSBExtension;
import net.liukrast.deployer.lib.registry.DeployerDisplaySources;
import net.liukrast.deployer.lib.registry.DeployerPanelConnections;
import net.liukrast.deployer.lib.registry.DeployerRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Connections between two links, without a panel in between. The link that receives holds them.
 * <p>
 * Links are the blocks with a {@link FactoryPanelSupportBehaviour}, from Create or from any addon. The blocks with a
 * {@link PanelConnection#addListener listener} can only send.
 */
@ApiStatus.Internal
public final class LinkConnections {
    private static final int MAX_DISTANCE = 16;
    private static final float FULL_POWER = 15;

    private LinkConnections() {}

    @Nullable
    public static FactoryPanelSupportBehaviour linkAt(Level level, BlockPos pos) {
        return BlockEntityBehaviour.get(level, pos, FactoryPanelSupportBehaviour.TYPE);
    }

    public static Map<BlockPos, LinkConnection> sourcesOf(FactoryPanelSupportBehaviour link) {
        return ((FPSBExtension) link).deployer$getSources();
    }

    public static boolean canBeSource(Level level, BlockPos pos) {
        return linkAt(level, pos) != null || PanelConnection.hasAnyListener(level.getBlockState(pos).getBlock());
    }

    public static boolean isSending(Level level, BlockPos pos) {
        FactoryPanelSupportBehaviour link = linkAt(level, pos);
        return link == null ? canBeSource(level, pos) : link.isOutput();
    }

    private static Collection<PanelConnection<?>> outputs(Level level, BlockPos pos) {
        FactoryPanelSupportBehaviour link = linkAt(level, pos);
        if(link instanceof AbstractPanelSupportBehaviour support) return support.getOutputConnections();
        if(link != null) return List.of(DeployerPanelConnections.REDSTONE.get());
        BlockState state = level.getBlockState(pos);
        List<PanelConnection<?>> out = new ArrayList<>();
        for(PanelConnection<?> type : DeployerRegistries.PANEL_CONNECTION) if(type.getListener(state.getBlock()) != null) out.add(type);
        return out;
    }

    /**
     * @return what the link can read from {@code source}. The first one is the default
     */
    public static List<PanelConnection<?>> possibleTypes(Level level, BlockPos source, FactoryPanelSupportBehaviour receiver) {
        Collection<PanelConnection<?>> outputs = outputs(level, source);
        PanelConnection<?> redstone = DeployerPanelConnections.REDSTONE.get(), numbers = DeployerPanelConnections.NUMBERS.get();
        FactoryPanelSupportBehaviour link = linkAt(level, source);
        boolean hasStrength = outputs.contains(numbers) || link != null && link.blockEntity instanceof RedstoneLinkBlockEntity;
        if(isDisplay(receiver)) {
            Set<PanelConnection<?>> out = new LinkedHashSet<>(outputs);
            if(hasStrength) out.add(numbers);
            return List.copyOf(out);
        }
        if(hasStrength && receiver.blockEntity instanceof RedstoneLinkBlockEntity) return List.of(redstone, numbers);
        Collection<PanelConnection<?>> inputs = receiver instanceof AbstractPanelSupportBehaviour support ? support.getInputConnections() : List.of(DeployerPanelConnections.REDSTONE.get());
        Set<PanelConnection<?>> out = new LinkedHashSet<>();
        for(PanelConnection<?> input : inputs) if(outputs.contains(input)) out.add(input);
        for(PanelConnection<?> input : inputs) if(input.canReadFromAny(outputs)) out.add(input);
        if(inputs.contains(redstone) && outputs.contains(numbers)) out.add(redstone);
        if(inputs.contains(numbers) && outputs.contains(redstone)) out.add(numbers);
        return List.copyOf(out);
    }

    public static boolean isDisplay(FactoryPanelSupportBehaviour link) {
        return link.blockEntity instanceof DisplayLinkBlockEntity;
    }

    @Nullable
    public static PanelConnection<?> typeOf(Level level, FactoryPanelSupportBehaviour receiver, FactoryPanelConnection connection) {
        return ProvidesConnection.getCurrentConnection(connection, () -> {
            List<PanelConnection<?>> types = possibleTypes(level, connection.from.pos(), receiver);
            PanelConnection<?> numbers = DeployerPanelConnections.NUMBERS.get();
            if(receiver.blockEntity instanceof RedstoneLinkBlockEntity && types.contains(numbers)) return numbers;
            return types.isEmpty() ? null : types.get(0);
        });
    }

    /**
     * Reads a value from a link or block. Between links, redstone and numbers convert into each other like a signal
     * and its strength.
     */
    @SuppressWarnings("unchecked")
    public static <T> Optional<T> read(Level level, BlockPos pos, PanelConnection<T> type) {
        if(!isSending(level, pos)) return Optional.empty();
        PanelConnection<Boolean> redstone = DeployerPanelConnections.REDSTONE.get();
        PanelConnection<Float> numbers = DeployerPanelConnections.NUMBERS.get();
        Optional<T> value = readDirectly(level, pos, type);
        if(value.isPresent()) return value;
        if(type == redstone) return (Optional<T>) readDirectly(level, pos, numbers).map(number -> number > 0);
        if(type == numbers) return (Optional<T>) readDirectly(level, pos, redstone).map(powered -> powered ? FULL_POWER : 0);
        return value;
    }

    @SuppressWarnings("unchecked")
    private static <T> Optional<T> readDirectly(Level level, BlockPos pos, PanelConnection<T> type) {
        FactoryPanelSupportBehaviour link = linkAt(level, pos);
        BlockState state = level.getBlockState(pos);
        if(link instanceof AbstractPanelSupportBehaviour support) return support.getConnectionValue(type);
        if(link != null) {
            // Links do not sync their signal, but their state shows if they are powered
            boolean powered = level.isClientSide && state.hasProperty(BlockStateProperties.POWERED) ? state.getValue(BlockStateProperties.POWERED) : link.shouldPanelBePowered();
            if(type == DeployerPanelConnections.REDSTONE.get()) return Optional.of((T) (Boolean) powered);
            if(type == DeployerPanelConnections.NUMBERS.get() && link.blockEntity instanceof RedstoneLinkBlockEntity redstoneLink)
                return Optional.of((T) (Float) (float) redstoneLink.getReceivedSignal());
            return type.convert(DeployerPanelConnections.REDSTONE.get(), powered);
        }
        ConnectionExtra<T> listener = type.findListener(state.getBlock());
        return listener == null ? Optional.empty() : listener.invalidate(level, state, pos, level.getBlockEntity(pos));
    }

    /**
     * @return the values of the connections that carry {@code type}, or {@code null} if one of the sources is not loaded
     */
    @Nullable
    public static <T> List<AbstractPanelBehaviour.ConnectionValue<T>> values(FactoryPanelSupportBehaviour receiver, PanelConnection<T> type) {
        List<AbstractPanelBehaviour.ConnectionValue<T>> out = new ArrayList<>();
        Level level = receiver.getWorld();
        for(LinkConnection link : sourcesOf(receiver).values()) {
            FactoryPanelConnection connection = link.connection();
            if(!level.isLoaded(connection.from.pos())) return null;
            if(typeOf(level, receiver, connection) != type) continue;
            read(level, connection.from.pos(), type).ifPresent(value -> out.add(new AbstractPanelBehaviour.ConnectionValue<>(connection, value)));
        }
        return out;
    }

    public static List<PanelConnection<?>> panelModes(FactoryPanelSupportBehaviour link, ProvidesConnection panel) {
        PanelConnection<?> redstone = DeployerPanelConnections.REDSTONE.get(), numbers = DeployerPanelConnections.NUMBERS.get();
        boolean hasStrength = link.blockEntity instanceof RedstoneLinkBlockEntity;
        if(link.isOutput()) {
            List<PanelConnection<?>> modes = AbstractPanelBehaviour.redstoneLinkModes(panel);
            if(hasStrength && !modes.contains(numbers) && panel.getInputConnections().contains(numbers)) modes.add(numbers);
            return modes;
        }
        List<PanelConnection<?>> modes = new ArrayList<>();
        Set<PanelConnection<?>> outputs = panel.getOutputConnections();
        if(outputs.contains(redstone)) modes.add(redstone);
        if(hasStrength && outputs.contains(numbers)) modes.add(numbers);
        return modes;
    }

    @Nullable
    public static PanelConnection<?> panelMode(FactoryPanelSupportBehaviour link, ProvidesConnection panel, FactoryPanelConnection connection) {
        PanelConnection<?> current = ((FPCExtension) connection).deployer$getLinkMode();
        List<PanelConnection<?>> modes = panelModes(link, panel);
        if(modes.contains(current)) return current;
        return modes.isEmpty() ? null : modes.get(0);
    }

    public static boolean carriesStrength(FactoryPanelSupportBehaviour link, FactoryPanelBehaviour panel) {
        FactoryPanelConnection connection = panel.targetedByLinks.get(link.getPos());
        return connection != null && link.blockEntity instanceof RedstoneLinkBlockEntity
                && panelMode(link, (ProvidesConnection) panel, connection) == DeployerPanelConnections.NUMBERS.get();
    }

    private static int toSignal(float value) {
        return (int) Math.max(0, Math.min(value, FULL_POWER));
    }

    public static int panelStrength(FactoryPanelSupportBehaviour link, FactoryPanelBehaviour panel) {
        ProvidesConnection provider = (ProvidesConnection) panel;
        if(carriesStrength(link, panel)) return toSignal(provider.getConnectionValue(DeployerPanelConnections.NUMBERS).orElse(0f));
        boolean powered = panel instanceof AbstractPanelBehaviour
                ? provider.getConnectionValue(DeployerPanelConnections.REDSTONE).orElse(false)
                : panel.satisfied && panel.count != 0;
        return powered ? (int) FULL_POWER : 0;
    }

    public static int panelStrength(FactoryPanelSupportBehaviour receiver) {
        int strength = 0;
        for(FactoryPanelPosition pos : receiver.getLinkedPanels()) {
            FactoryPanelBehaviour panel = receiver.getWorld().isLoaded(pos.pos()) ? FactoryPanelBehaviour.at(receiver.getWorld(), pos) : null;
            if(panel != null && panel.isActive()) strength = Math.max(strength, panelStrength(receiver, panel));
        }
        return strength;
    }

    /**
     * @return the strongest signal the link receives from other links, from 0 to 15
     */
    public static int signalStrength(FactoryPanelSupportBehaviour receiver) {
        Level level = receiver.getWorld();
        PanelConnection<Boolean> redstone = DeployerPanelConnections.REDSTONE.get();
        PanelConnection<Float> numbers = DeployerPanelConnections.NUMBERS.get();
        float strength = 0;
        for(LinkConnection link : sourcesOf(receiver).values()) {
            BlockPos source = link.connection().from.pos();
            if(!level.isLoaded(source)) continue;
            float value = typeOf(level, receiver, link.connection()) == numbers
                    ? read(level, source, numbers).orElse(0f)
                    : read(level, source, redstone).orElse(false) ? FULL_POWER : 0;
            strength = Math.max(strength, value);
        }
        return toSignal(strength);
    }

    /**
     * @return why the two cannot be connected, or {@code null} if they can
     */
    @Nullable
    public static Component findIssue(Level level, BlockPos receiverPos, BlockPos source) {
        FactoryPanelSupportBehaviour receiver = linkAt(level, receiverPos);
        if(receiver == null || receiver.isOutput() || receiverPos.equals(source) || !canBeSource(level, source) || !isSending(level, source))
            return Component.translatable("deployer.connection_brush.no_receiver");
        Direction surface = PanelConnection.makeContext(level.getBlockState(receiverPos));
        BlockPos diff = source.subtract(receiverPos);
        if(surface == null || surface != PanelConnection.makeContext(level.getBlockState(source))) return CreateLang.translate("factory_panel.same_orientation").component();
        if(diff.get(surface.getAxis()) != 0) return CreateLang.translate("factory_panel.same_surface").component();
        if(!diff.closerThan(BlockPos.ZERO, MAX_DISTANCE)) return CreateLang.translate("factory_panel.too_far_apart").component();
        boolean incompatible = possibleTypes(level, source, receiver).isEmpty()
                || linkAt(level, source) instanceof AbstractPanelSupportBehaviour support && !support.canConnectToLinks()
                || receiver instanceof AbstractPanelSupportBehaviour other && !other.canConnectToLinks();
        return incompatible ? Component.translatable("deployer.factory_panel.no_connection_available") : null;
    }

    public static boolean connect(Level level, FactoryPanelPosition to, FactoryPanelPosition from, List<Direction> path) {
        if(!level.isLoaded(from.pos()) || findIssue(level, to.pos(), from.pos()) != null) return false;
        FactoryPanelSupportBehaviour receiver = linkAt(level, to.pos());
        Map<BlockPos, LinkConnection> sources = sourcesOf(receiver);
        LinkConnection previous = sources.get(from.pos());
        FactoryPanelConnection connection = new FactoryPanelConnection(from, 1);
        PanelConnection<?> type = previous != null ? typeOf(level, receiver, previous.connection()) : null;
        if(type == null) type = possibleTypes(level, from.pos(), receiver).get(0);
        ((FPCExtension) connection).deployer$setLinkMode(type);
        if(ConnectionPath.matches(path, connection, stateOf(receiver), to)) ((FPCExtension) connection).deployer$setDrawnPath(List.copyOf(path));
        sources.put(from.pos().immutable(), new LinkConnection(connection, to.slot()));
        PanelUpdateQueue queue = PanelUpdateQueue.getOrNull(level);
        if(queue != null) queue.registerLink(from.pos(), to.pos());
        if(previous == null && receiver.blockEntity instanceof DisplayLinkBlockEntity display) {
            List<DisplaySource> available = DisplaySource.getAll(level, display.getSourcePosition());
            if(display.activeSource == null || !available.contains(display.activeSource)) {
                display.activeSource = DeployerDisplaySources.LINK_VALUES.get();
                display.setSourceConfig(new CompoundTag());
            }
        }
        update(receiver);
        return true;
    }

    public static void disconnect(FactoryPanelSupportBehaviour receiver, BlockPos source) {
        if(sourcesOf(receiver).remove(source) != null) update(receiver);
    }

    public static void update(FactoryPanelSupportBehaviour receiver) {
        ((FactoryPanelSupportAccessor) receiver).deployer$setChanged(true);
        receiver.blockEntity.notifyUpdate();
    }

    /**
     * @return the state a gauge would have on the surface of the link
     */
    public static BlockState stateOf(FactoryPanelSupportBehaviour link) {
        return ConnectionPath.panelState(PanelConnection.makeContext(link.blockEntity.getBlockState()));
    }

    public static List<Direction> pathOf(FactoryPanelSupportBehaviour receiver, LinkConnection link) {
        BlockState state = stateOf(receiver);
        FactoryPanelPosition to = new FactoryPanelPosition(receiver.getPos(), link.slot());
        List<Direction> drawn = ((FPCExtension) link.connection()).deployer$getDrawnPath();
        if(ConnectionPath.matches(drawn, link.connection(), state, to)) return drawn;
        List<BlockPos> cells = new ArrayList<>(List.of(ConnectionPath.cellOf(state, to)));
        ConnectionPath.extend(cells, ConnectionPath.cellOf(state, link.connection().from));
        return ConnectionPath.toPath(cells, state);
    }

    /**
     * Adds the values of the connected links to the sources a Display Link can show
     */
    public static List<DisplaySource> withLinkValues(DisplayLinkBlockEntity display, List<DisplaySource> original) {
        if(sourcesOf(display.factoryPanelSupport).isEmpty() || !display.factoryPanelSupport.getLinkedPanels().isEmpty()) return original;
        List<DisplaySource> out = new ArrayList<>(original);
        out.add(DeployerDisplaySources.LINK_VALUES.get());
        return out;
    }
}
