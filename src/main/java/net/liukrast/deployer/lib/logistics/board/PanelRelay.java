package net.liukrast.deployer.lib.logistics.board;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelConnection;
import org.jetbrains.annotations.Nullable;

/**
 * A panel that only passes a connection on, such as a panel that carries a connection around a corner.
 * <p>
 * When a connection starts at a relay, {@link FactoryPanelBehaviour#at(net.minecraft.world.level.BlockAndTintGetter, FactoryPanelConnection)}
 * returns the panel that feeds the relay instead of the relay itself, following chains of relays. Gauges reading the
 * connection, Create's Factory Gauges included, then see the real source: its item, network, promises and values.
 * When the relay is fed by something other than a panel, such as a Redstone Link or a block, the relay itself is
 * returned and must provide the values through its own outputs.
 * <p>
 * A relay must forward updates itself: when it is notified by its input, it should notify the panels its output points to.
 *
 * @since 1.3.0
 */
public interface PanelRelay {
    /**
     * The longest chain of relays that is followed. Longer chains, and loops, resolve to no source.
     *
     * @since 1.3.0
     */
    int MAX_CHAIN = 16;

    /**
     * @return the panel connection that feeds this relay, which is followed to find the real source, or {@code null} if
     * no panel feeds it
     * @since 1.3.0
     */
    @Nullable
    FactoryPanelConnection getRelayedConnection();

    /**
     * Follows a chain of relays to the panel that feeds it.
     *
     * @param behaviour the panel a connection starts at
     * @return {@code behaviour} itself if it is not a relay; the first panel along the chain that is not a relay;
     * the last relay of the chain if that relay is fed by something other than a panel, such as a Redstone Link or a
     * block, so that relay provides the values itself; or {@code null} if the next panel is not loaded, or the chain
     * is too long or loops
     * @since 1.3.0
     */
    @Nullable
    static FactoryPanelBehaviour resolve(@Nullable FactoryPanelBehaviour behaviour) {
        for(int i = 0; i < MAX_CHAIN; i++) {
            if(!(behaviour instanceof PanelRelay relay)) return behaviour;
            FactoryPanelConnection next = relay.getRelayedConnection();
            if(next == null) return behaviour;
            behaviour = FactoryPanelBehaviour.at(behaviour.getWorld(), next.from);
        }
        return null;
    }
}
