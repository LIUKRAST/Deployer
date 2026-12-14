package net.liukrast.deployer.lib.logistics.tableCloth;

import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.simibubi.create.content.logistics.tableCloth.ShoppingListItem.ShoppingList;
import com.simibubi.create.content.logistics.tableCloth.TableClothBlockEntity;
import net.createmod.catnip.data.IntAttached;
import net.liukrast.deployer.lib.logistics.packager.AbstractInventorySummary;
import net.liukrast.deployer.lib.logistics.packager.StockInventoryType;
import net.liukrast.deployer.lib.logistics.stockTicker.GenericOrderContained;
import net.liukrast.deployer.lib.mixinExtensions.SCBEExtension;
import net.liukrast.deployer.lib.mixinExtensions.STBEExtension;
import net.liukrast.deployer.lib.mixinExtensions.TCBEExtension;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@ApiStatus.Internal
public final class GenericShops {
    private GenericShops() {}

    public static Map<StockInventoryType<?,?,?>, GenericOrderContained<?>> requests(TableClothBlockEntity be) {
        Map<StockInventoryType<?,?,?>, GenericOrderContained<?>> result = new LinkedHashMap<>();
        ((TCBEExtension) be).deployer$getAllEncodedRequests().forEach((type, order) -> {
            if(!order.isEmpty()) result.put(type, order);
        });
        return result;
    }

    public static boolean hasRequests(TableClothBlockEntity be) {
        return ((TCBEExtension) be).deployer$getAllEncodedRequests().values().stream().anyMatch(order -> !order.isEmpty());
    }

    public static Map<StockInventoryType<?,?,?>, AbstractInventorySummary<?,?>> bake(@Nullable ShoppingList list, LevelAccessor level, @Nullable BlockPos clothPosToIgnore) {
        Map<StockInventoryType<?,?,?>, AbstractInventorySummary<?,?>> result = new LinkedHashMap<>();
        if(list == null) return result;
        for(IntAttached<BlockPos> entry : list.purchases()) {
            if(clothPosToIgnore != null && clothPosToIgnore.equals(entry.getValue())) continue;
            if(!(level.getBlockEntity(entry.getValue()) instanceof TableClothBlockEntity be)) continue;
            requests(be).forEach((type, order) -> addTo(result, type, order, entry.getFirst()));
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private static <K,V,H> void addTo(Map<StockInventoryType<?,?,?>, AbstractInventorySummary<?,?>> result, StockInventoryType<K,V,H> type, GenericOrderContained<?> order, int times) {
        var valueHandler = type.valueHandler();
        var summary = (AbstractInventorySummary<K,V>) result.computeIfAbsent(type, t -> type.networkHandler().createSummary());
        for(V value : ((GenericOrderContained<V>) order).stacks())
            summary.add(valueHandler.copyWithCount(value, valueHandler.getCount(value) * times));
    }

    public static int stockLevel(TableClothBlockEntity be, StockTickerBlockEntity ticker, @Nullable ShoppingList otherPurchases, int original) {
        if(original <= 0) return original;
        var requests = requests(be);
        if(requests.isEmpty()) return original;
        var modifiers = bake(otherPurchases, be.getLevel(), be.getBlockPos());
        int smallest = original;
        for(var entry : requests.entrySet()) {
            smallest = Math.min(smallest, stockLevel(entry.getKey(), entry.getValue(), modifiers.get(entry.getKey()), ticker, be.getLevel() != null && be.getLevel().isClientSide()));
            if(smallest <= 0) return 0;
        }
        return smallest;
    }

    @SuppressWarnings("unchecked")
    private static <K,V,H> int stockLevel(StockInventoryType<K,V,H> type, GenericOrderContained<?> order, @Nullable AbstractInventorySummary<?,?> modifier, StockTickerBlockEntity ticker, boolean client) {
        STBEExtension extension = (STBEExtension) ticker;
        AbstractInventorySummary<K,V> summary = client
                ? extension.deployer$getLastClientsideStockSnapshotAsSummary(type)
                : extension.deployer$getRecentSummary(type);
        if(summary == null) return 0;
        var valueHandler = type.valueHandler();
        int smallest = Integer.MAX_VALUE;
        for(V value : ((GenericOrderContained<V>) order).stacks()) {
            int count = valueHandler.getCount(value);
            if(count <= 0) continue;
            int taken = modifier == null ? 0 : ((AbstractInventorySummary<K,V>) modifier).getCountOf(value);
            smallest = Math.min(smallest, (summary.getCountOf(value) - taken) / count);
        }
        return smallest;
    }

    public static boolean inStock(StockTickerBlockEntity ticker, Map<StockInventoryType<?,?,?>, AbstractInventorySummary<?,?>> baked) {
        for(var entry : baked.entrySet())
            if(!inStock(entry.getKey(), entry.getValue(), ticker))
                return false;
        return true;
    }

    @SuppressWarnings("unchecked")
    private static <K,V,H> boolean inStock(StockInventoryType<K,V,H> type, AbstractInventorySummary<?,?> wanted, StockTickerBlockEntity ticker) {
        AbstractInventorySummary<K,V> available = ((SCBEExtension) ticker).deployer$getAccurateSummary(type);
        for(V value : ((AbstractInventorySummary<K,V>) wanted).getStacks())
            if(available.getCountOf(value) < type.valueHandler().getCount(value))
                return false;
        return true;
    }

    public static Map<StockInventoryType<?,?,?>, GenericOrderContained<?>> toOrders(Map<StockInventoryType<?,?,?>, AbstractInventorySummary<?,?>> baked) {
        Map<StockInventoryType<?,?,?>, GenericOrderContained<?>> result = new LinkedHashMap<>();
        baked.forEach((type, summary) -> {
            var order = toOrder(type, summary);
            if(!order.isEmpty()) result.put(type, order);
        });
        return result;
    }

    @SuppressWarnings("unchecked")
    private static <K,V,H> GenericOrderContained<V> toOrder(StockInventoryType<K,V,H> type, AbstractInventorySummary<?,?> summary) {
        return type.valueHandler().createContained(((AbstractInventorySummary<K,V>) summary).getStacksByCount());
    }

    public static List<ItemStack> displayStacks(TableClothBlockEntity be) {
        List<ItemStack> result = new ArrayList<>();
        requests(be).forEach((type, order) -> addDisplayStacks(result, type, order.stacks()));
        return result;
    }

    public static List<ItemStack> displayStacks(Map<StockInventoryType<?,?,?>, AbstractInventorySummary<?,?>> baked) {
        List<ItemStack> result = new ArrayList<>();
        baked.forEach((type, summary) -> addDisplayStacks(result, type, summary.getStacksByCount()));
        return result;
    }

    @SuppressWarnings("unchecked")
    private static <K,V,H> void addDisplayStacks(List<ItemStack> result, StockInventoryType<K,V,H> type, List<?> values) {
        for(Object value : values)
            result.add(type.createDisplayStack((V) value));
    }

    public static List<Component> describe(Map<StockInventoryType<?,?,?>, GenericOrderContained<?>> requests) {
        List<Component> result = new ArrayList<>();
        requests.forEach((type, order) -> describe(result, type, order.stacks()));
        return result;
    }

    public static List<Component> describeBaked(Map<StockInventoryType<?,?,?>, AbstractInventorySummary<?,?>> baked) {
        List<Component> result = new ArrayList<>();
        baked.forEach((type, summary) -> describe(result, type, summary.getStacksByCount()));
        return result;
    }

    @SuppressWarnings("unchecked")
    private static <K,V,H> void describe(List<Component> result, StockInventoryType<K,V,H> type, List<?> values) {
        for(Object value : values)
            result.add(type.describe((V) value));
    }
}
