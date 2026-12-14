package net.liukrast.deployer.lib.logistics.stockTicker;

import net.minecraft.network.FriendlyByteBuf;
import net.liukrast.deployer.lib.network.codec.StreamCodecs;
import com.simibubi.create.content.logistics.stockTicker.StockCheckingBlockEntity;
import net.liukrast.deployer.lib.network.BlockEntityConfigurationPacket;
import net.liukrast.deployer.lib.mixinExtensions.SCBEExtension;
import net.liukrast.deployer.lib.registry.DeployerPackets;
import net.liukrast.deployer.lib.registry.DeployerRegistries;
import net.minecraft.core.BlockPos;
import net.liukrast.deployer.lib.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;

public class LogisticalStockGenericRequestPacket extends BlockEntityConfigurationPacket<StockCheckingBlockEntity> {
    public static final StreamCodec<FriendlyByteBuf, LogisticalStockGenericRequestPacket> STREAM_CODEC = StreamCodecs.BLOCK_POS
            .map(LogisticalStockGenericRequestPacket::new, packet -> packet.pos);

    public LogisticalStockGenericRequestPacket(BlockPos pos) {
        super(pos);
    }

    @Override
    public PacketTypeProvider getTypeProvider() {
        return DeployerPackets.LOGISTICS_STOCK_GENERIC_REQUEST;
    }

    @Override
    protected void applySettings(ServerPlayer player, StockCheckingBlockEntity be) {
        for(var type : DeployerRegistries.STOCK_INVENTORY)
            ((SCBEExtension)be).deployer$getRecentSummary(type)
                    .divideAndSendTo(player, pos);
    }

    @Override
    protected int maxRange() {
        return 4096;
    }
}
