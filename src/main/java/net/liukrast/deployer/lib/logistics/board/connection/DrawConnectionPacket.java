package net.liukrast.deployer.lib.logistics.board.connection;

import com.simibubi.create.Create;
import com.simibubi.create.content.logistics.factoryBoard.*;
import com.simibubi.create.foundation.blockEntity.SyncedBlockEntity;
import net.liukrast.deployer.lib.network.BlockEntityConfigurationPacket;
import net.liukrast.deployer.lib.mixinExtensions.FPCExtension;
import net.liukrast.deployer.lib.registry.DeployerItems;
import net.liukrast.deployer.lib.registry.DeployerPackets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.liukrast.deployer.lib.network.codec.ByteBufCodecs;
import net.liukrast.deployer.lib.network.codec.StreamCodec;
import net.liukrast.deployer.lib.network.codec.StreamCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;

/**
 * Connects a panel to another panel, link or block, or a link to another link or block, along a drawn path, or changes the path if they are already connected.
 */
@ApiStatus.Internal
public class DrawConnectionPacket extends BlockEntityConfigurationPacket<SyncedBlockEntity> {
    public static final StreamCodec<FriendlyByteBuf, DrawConnectionPacket> STREAM_CODEC = StreamCodec.composite(
            StreamCodecs.FACTORY_PANEL_POSITION, packet -> packet.holder,
            StreamCodecs.FACTORY_PANEL_POSITION, packet -> packet.from,
            ByteBufCodecs.stringUtf8(ConnectionPath.MAX_LENGTH), packet -> ConnectionPath.encode(packet.path),
            (holder, from, path) -> new DrawConnectionPacket(holder, from, ConnectionPath.decode(path).result().orElse(List.of()))
    );

    private final FactoryPanelPosition holder;
    private final FactoryPanelPosition from;
    private final List<Direction> path;

    public DrawConnectionPacket(FactoryPanelPosition holder, FactoryPanelPosition from, List<Direction> path) {
        super(holder.pos());
        this.holder = holder;
        this.from = from;
        this.path = path;
    }

    @Override
    public PacketTypeProvider getTypeProvider() {
        return DeployerPackets.DRAW_CONNECTION;
    }

    @Override
    protected int maxRange() {
        return super.maxRange() * 2;
    }

    @Override
    protected void applySettings(ServerPlayer player, SyncedBlockEntity be) {
        if(!player.getMainHandItem().is(DeployerItems.CONNECTION_BRUSH.get())) return;
        if(!(be instanceof FactoryPanelBlockEntity panels)) {
            LinkConnections.connect(player.level(), holder, from, path);
            return;
        }
        FactoryPanelBehaviour panel = panels.panels.get(holder.slot());
        if(panel == null || !panel.isActive() || !Create.LOGISTICS.mayInteract(panel.network, player)) return;
        apply(panel, from, path);
    }

    public static boolean apply(FactoryPanelBehaviour panel, FactoryPanelPosition from, List<Direction> path) {
        BlockState state = panel.blockEntity.getBlockState();
        BlockPos diff = from.pos().subtract(panel.getPos());
        if(!panel.getWorld().isLoaded(from.pos()) || !diff.closerThan(BlockPos.ZERO, 16)) return false;
        if(diff.get(FactoryPanelBlock.connectedDirection(state).getAxis()) != 0) return false;

        if(ConnectionPath.find(panel, from) == null) panel.addConnection(from);
        FactoryPanelConnection connection = ConnectionPath.find(panel, from);
        if(connection == null) return false;

        FactoryPanelConnection drawn = new FactoryPanelConnection(from, connection.amount);
        if(ConnectionPath.matches(path, drawn, state, panel.getPanelPosition())) {
            connection.from = from;
            connection.arrowBendMode = -1;
            ((FPCExtension) connection).deployer$setDrawnPath(List.copyOf(path));
        }
        panel.blockEntity.notifyUpdate();
        return true;
    }
}
