package net.liukrast.deployer.lib.logistics.stockTicker;

import net.liukrast.deployer.lib.network.codec.StreamCodecs;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import net.liukrast.deployer.lib.network.ClientboundPacketPayload;
import net.liukrast.deployer.lib.logistics.packager.StockInventoryType;
import net.liukrast.deployer.lib.mixinExtensions.STBEExtension;
import net.liukrast.deployer.lib.registry.DeployerPackets;
import net.liukrast.deployer.lib.registry.DeployerRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.liukrast.deployer.lib.network.codec.ByteBufCodecs;
import net.liukrast.deployer.lib.network.codec.StreamCodec;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class LogisticalStockGenericResponsePacket<V> implements ClientboundPacketPayload {
    @SuppressWarnings("unchecked")
    public static final StreamCodec<FriendlyByteBuf, LogisticalStockGenericResponsePacket<?>> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public @NotNull LogisticalStockGenericResponsePacket<?> decode(@NotNull FriendlyByteBuf buf) {
            boolean lastPacket = buf.readBoolean();
            BlockPos pos = StreamCodecs.BLOCK_POS.decode(buf);
            StockInventoryType<?,Object,?> type = (StockInventoryType<?, Object, ?>) DeployerRegistries.STOCK_INVENTORY.get(buf.readResourceLocation());
            assert type != null;
            List<Object> list = new ArrayList<>();
            int size = buf.readVarInt();
            var codec = type.valueHandler().streamCodec();
            for(int i = 0; i < size; i++) {
                list.add(codec.decode(buf));
            }
            return new LogisticalStockGenericResponsePacket<>(lastPacket, pos, type, list);
        }

        @Override
        public void encode(@NotNull FriendlyByteBuf buf, @NotNull LogisticalStockGenericResponsePacket<?> p) {
            buf.writeBoolean(p.lastPacket);
            buf.writeBlockPos(p.pos);
            buf.writeResourceLocation(DeployerRegistries.STOCK_INVENTORY.getKey(p.type));
            ((StreamCodec<FriendlyByteBuf, Object>)p.type.valueHandler().streamCodec()).apply(ByteBufCodecs.list()).encode(buf, (List<Object>)p.items);
        }
    };

    private final boolean lastPacket;
    private final BlockPos pos;
    private final StockInventoryType<?,V,?> type;
    private final List<V> items;

    public LogisticalStockGenericResponsePacket(boolean lastPacket, BlockPos pos, StockInventoryType<?,V,?> type, List<V> items) {
        this.lastPacket = lastPacket;
        this.pos = pos;
        this.type = type;
        this.items = items;
    }

    @Override
    public PacketTypeProvider getTypeProvider() {
        return DeployerPackets.LOGISTICS_STOCK_RESPONSE;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void handle(LocalPlayer player) {
        var level = Minecraft.getInstance().level;
        if(level == null || !(level.getBlockEntity(pos) instanceof StockTickerBlockEntity stockTicker)) return;
        ((STBEExtension)stockTicker).deployer$receiveStockPacket(type, items, lastPacket);
    }
}
