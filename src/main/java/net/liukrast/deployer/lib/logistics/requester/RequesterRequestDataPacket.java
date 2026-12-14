package net.liukrast.deployer.lib.logistics.requester;

import net.liukrast.deployer.lib.network.Network;
import net.liukrast.deployer.lib.network.codec.StreamCodecs;
import com.simibubi.create.content.logistics.redstoneRequester.RedstoneRequesterBlockEntity;
import net.liukrast.deployer.lib.network.BlockEntityConfigurationPacket;
import net.createmod.catnip.platform.CatnipServices;
import net.liukrast.deployer.lib.mixinExtensions.RRBEExtension;
import net.liukrast.deployer.lib.registry.DeployerPackets;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.liukrast.deployer.lib.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;

public class RequesterRequestDataPacket extends BlockEntityConfigurationPacket<RedstoneRequesterBlockEntity> {
    public static final StreamCodec<? super FriendlyByteBuf, RequesterRequestDataPacket> STREAM_CODEC = StreamCodecs.BLOCK_POS.map(
            RequesterRequestDataPacket::new,
            p -> p.pos
    );

    public RequesterRequestDataPacket(BlockPos pos) {
        super(pos);
    }

    @Override
    public PacketTypeProvider getTypeProvider() {
        return DeployerPackets.REQUESTER_REQUEST_DATA;
    }

    @Override
    protected void applySettings(ServerPlayer player, RedstoneRequesterBlockEntity redstoneRequesterBlockEntity) {
        var map = ((RRBEExtension)redstoneRequesterBlockEntity).deployer$getAllEncodedRequests();
        Network.sendToClient(player, new RequesterExtraDataS2CPacket(pos, map));
    }

}
