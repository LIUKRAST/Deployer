package net.liukrast.deployer.lib.logistics.requester;

import net.liukrast.deployer.lib.network.codec.StreamCodecs;
import com.simibubi.create.content.logistics.redstoneRequester.RedstoneRequesterBlockEntity;
import net.liukrast.deployer.lib.network.BlockEntityConfigurationPacket;
import net.liukrast.deployer.lib.logistics.packager.StockInventoryType;
import net.liukrast.deployer.lib.logistics.stockTicker.GenericOrderContained;
import net.liukrast.deployer.lib.mixinExtensions.RRBEExtension;
import net.liukrast.deployer.lib.registry.DeployerPackets;
import net.liukrast.deployer.lib.registry.DeployerRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.liukrast.deployer.lib.network.codec.ByteBufCodecs;
import net.liukrast.deployer.lib.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.lwjgl.system.NonnullDefault;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@NonnullDefault
public class RequesterExtraDataC2SPacket extends BlockEntityConfigurationPacket<RedstoneRequesterBlockEntity> {

    public static final StreamCodec<? super FriendlyByteBuf, RequesterExtraDataC2SPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public RequesterExtraDataC2SPacket decode(FriendlyByteBuf buf) {
            BlockPos pos = StreamCodecs.BLOCK_POS.decode(buf);
            List<ResourceLocation> otherTypes = StreamCodecs.RESOURCE_LOCATION.apply(ByteBufCodecs.list()).decode(buf);
            Map<StockInventoryType<?,?,?>, GenericOrderContained<?>> map = new HashMap<>();
            for(ResourceLocation otherType : otherTypes) {
                var type = DeployerRegistries.STOCK_INVENTORY.get(otherType);
                assert type != null;
                GenericOrderContained<?> order = type.valueHandler().orderContainedStreamCodec().decode(buf);
                map.put(type, order);
            }
            return new RequesterExtraDataC2SPacket(pos, map);
        }

        @SuppressWarnings("unchecked")
        @Override
        public void encode(FriendlyByteBuf buf, RequesterExtraDataC2SPacket p) {
            StreamCodecs.BLOCK_POS.encode(buf, p.pos);
            List<ResourceLocation> toEncodeKeys = new ArrayList<>();
            List<Runnable> toEncodeValues = new ArrayList<>();
            for(var entry : p.orders.entrySet()) {
                var type = entry.getKey();
                toEncodeKeys.add(DeployerRegistries.STOCK_INVENTORY.getKey(entry.getKey()));
                StreamCodec<FriendlyByteBuf, GenericOrderContained<Object>> codec = (StreamCodec<FriendlyByteBuf, GenericOrderContained<Object>>)(StreamCodec<?,?>)(type.valueHandler().orderContainedStreamCodec());
                toEncodeValues.add(() -> codec.encode(buf, (GenericOrderContained<Object>) entry.getValue()));
            }
            StreamCodecs.RESOURCE_LOCATION.apply(ByteBufCodecs.list()).encode(buf, toEncodeKeys);
            for(var elem : toEncodeValues) elem.run();
        }
    };

    private final Map<StockInventoryType<?,?,?>, GenericOrderContained<?>> orders;

    public RequesterExtraDataC2SPacket(BlockPos pos, Map<StockInventoryType<?,?,?>, GenericOrderContained<?>> orders) {
        super(pos);
        this.orders = orders;
    }

    @Override
    public PacketTypeProvider getTypeProvider() {
        return DeployerPackets.REQUESTER_EXTRA_DATA_C2S;
    }

    @Override
    protected void applySettings(ServerPlayer player, RedstoneRequesterBlockEntity be) {
        DeployerRegistries.STOCK_INVENTORY.forEach(type -> {
            var order = orders.get(type);
            if(order == null) order = GenericOrderContained.empty();
            applyEntry(be, type, order);
        });
    }

    @SuppressWarnings("unchecked")
    private <V> void applyEntry(RedstoneRequesterBlockEntity be, StockInventoryType<?, V, ?> type, GenericOrderContained<?> order) {
        ((RRBEExtension)be).deployer$setEncodedRequest(type, (GenericOrderContained<V>) order);
    }
}
