package net.liukrast.deployer.lib.logistics.board.connection;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelSupportBehaviour;
import com.simibubi.create.foundation.blockEntity.SyncedBlockEntity;
import net.liukrast.deployer.lib.network.BlockEntityConfigurationPacket;
import net.liukrast.deployer.lib.mixinExtensions.FPCExtension;
import net.liukrast.deployer.lib.registry.DeployerPackets;
import net.liukrast.deployer.lib.registry.DeployerRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.liukrast.deployer.lib.network.codec.ByteBufCodecs;
import net.liukrast.deployer.lib.network.codec.StreamCodec;
import net.liukrast.deployer.lib.network.codec.StreamCodecs;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;

/**
 * Removes a connection between two links or changes what it carries
 */
@ApiStatus.Internal
public class LinkSetupPacket extends BlockEntityConfigurationPacket<SyncedBlockEntity> {
    public static final StreamCodec<FriendlyByteBuf, LinkSetupPacket> STREAM_CODEC = StreamCodec.composite(
            StreamCodecs.BLOCK_POS, packet -> packet.pos,
            StreamCodecs.BLOCK_POS, packet -> packet.source,
            ByteBufCodecs.BOOL, packet -> packet.disconnect,
            LinkSetupPacket::new
    );

    private final BlockPos source;
    private final boolean disconnect;

    public LinkSetupPacket(BlockPos receiver, BlockPos source, boolean disconnect) {
        super(receiver);
        this.source = source;
        this.disconnect = disconnect;
    }

    @Override
    public PacketTypeProvider getTypeProvider() {
        return DeployerPackets.LINK_SETUP;
    }

    @Override
    protected void applySettings(ServerPlayer player, SyncedBlockEntity be) {
        FactoryPanelSupportBehaviour receiver = LinkConnections.linkAt(player.level(), pos);
        if(receiver == null) return;
        if(disconnect) {
            LinkConnections.disconnect(receiver, source);
            return;
        }
        LinkConnection link = LinkConnections.sourcesOf(receiver).get(source);
        if(link == null || !player.level().isLoaded(source)) return;
        List<PanelConnection<?>> types = LinkConnections.possibleTypes(player.level(), source, receiver);
        if(types.isEmpty()) {
            player.displayClientMessage(Component.translatable("deployer.factory_panel.no_connection_available").withStyle(ChatFormatting.RED), true);
            return;
        }
        PanelConnection<?> next = types.get((types.indexOf(LinkConnections.typeOf(player.level(), receiver, link.connection())) + 1) % types.size());
        ((FPCExtension) link.connection()).deployer$setLinkMode(next);
        LinkConnections.update(receiver);
        var id = DeployerRegistries.PANEL_CONNECTION.getKey(next);
        if(id != null) player.displayClientMessage(Component.translatable("deployer.factory_panel.transferring_switch",
                Component.translatable("panel_connection." + id.getNamespace() + "." + id.getPath())).withStyle(ChatFormatting.GREEN), true);
    }
}
