package net.liukrast.deployer.lib.mixin.withoutfl;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.redstoneRequester.AutoRequestData;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.simibubi.create.content.logistics.tableCloth.ShoppingListItem.ShoppingList;
import com.simibubi.create.content.logistics.tableCloth.TableClothBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.createmod.catnip.codecs.CatnipCodecUtils;
import net.liukrast.deployer.lib.logistics.packager.StockInventoryType;
import net.liukrast.deployer.lib.logistics.stockTicker.GenericOrderContained;
import net.liukrast.deployer.lib.logistics.tableCloth.GenericShops;
import net.liukrast.deployer.lib.mixinExtensions.TCBEExtension;
import net.liukrast.deployer.lib.registry.DeployerRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mixin(TableClothBlockEntity.class)
public abstract class TableClothBlockEntityMixin extends SmartBlockEntity implements TCBEExtension {
    @Shadow public AutoRequestData requestData;

    @Shadow public abstract void invalidateItemsForRender();

    @Unique private final Map<StockInventoryType<?,?,?>, GenericOrderContained<?>> deployer$encodedRequests = new HashMap<>();

    public TableClothBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @SuppressWarnings("unchecked")
    @Override
    public <K, V, H> GenericOrderContained<V> deployer$getEncodedRequest(StockInventoryType<K, V, H> type) {
        return (GenericOrderContained<V>) deployer$encodedRequests.getOrDefault(type, GenericOrderContained.empty());
    }

    @Override
    public Map<StockInventoryType<?, ?, ?>, GenericOrderContained<?>> deployer$getAllEncodedRequests() {
        return deployer$encodedRequests;
    }

    @Override
    public void deployer$setAllEncodedRequests(Map<StockInventoryType<?, ?, ?>, GenericOrderContained<?>> requests) {
        deployer$encodedRequests.clear();
        requests.forEach((type, order) -> {
            if(!order.isEmpty()) deployer$encodedRequests.put(type, order);
        });
        invalidateItemsForRender();
    }

    @ModifyReturnValue(method = "isShop", at = @At("RETURN"))
    private boolean isShop(boolean original) {
        return original || GenericShops.hasRequests((TableClothBlockEntity) (Object) this);
    }

    @ModifyExpressionValue(method = "getItemsForRender", at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;toList()Ljava/util/List;"))
    private List<ItemStack> getItemsForRender(List<ItemStack> original) {
        if(!GenericShops.hasRequests((TableClothBlockEntity) (Object) this)) return original;
        List<ItemStack> result = new ArrayList<>(original);
        result.addAll(GenericShops.displayStacks((TableClothBlockEntity) (Object) this));
        return List.copyOf(result.subList(0, Math.min(4, result.size())));
    }

    @ModifyReturnValue(method = "getStockLevelForTrade", at = @At("RETURN"))
    private int getStockLevelForTrade(int original, @Local(argsOnly = true) @Nullable ShoppingList otherPurchases) {
        if(level == null || !(level.getBlockEntity(requestData.targetOffset().offset(worldPosition)) instanceof StockTickerBlockEntity ticker))
            return original;
        return GenericShops.stockLevel((TableClothBlockEntity) (Object) this, ticker, otherPurchases, original);
    }

    @Inject(method = "write", at = @At("TAIL"))
    private void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        CompoundTag specialData = new CompoundTag();
        deployer$encodedRequests.forEach((type, order) -> deployer$encode(type, order, specialData, registries));
        if(!specialData.isEmpty()) tag.put("deployer$encodedRequest", specialData);
    }

    @Inject(method = "read", at = @At("TAIL"))
    private void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        deployer$encodedRequests.clear();
        CompoundTag specialData = tag.getCompound("deployer$encodedRequest");
        for(String key : specialData.getAllKeys()) {
            StockInventoryType<?,?,?> type = DeployerRegistries.STOCK_INVENTORY.get(ResourceLocation.parse(key));
            if(type == null) continue;
            var order = CatnipCodecUtils.decode(type.valueHandler().orderContainedCodec(), registries, specialData.getCompound(key)).orElse(GenericOrderContained.empty());
            if(!order.isEmpty()) deployer$encodedRequests.put(type, order);
        }
        if(clientPacket) invalidateItemsForRender();
    }

    @SuppressWarnings("unchecked")
    @Unique
    private static <K,V,H> void deployer$encode(StockInventoryType<K,V,H> type, GenericOrderContained<?> order, CompoundTag tag, HolderLookup.Provider registries) {
        var id = DeployerRegistries.STOCK_INVENTORY.getKey(type);
        if(id == null || order.isEmpty()) return;
        tag.put(id.toString(), CatnipCodecUtils.encode(type.valueHandler().orderContainedCodec(), registries, (GenericOrderContained<V>) order).orElseThrow());
    }
}
