package net.liukrast.deployer.lib.registry;

import net.liukrast.deployer.lib.logistics.OrderStockTypeData;
import net.liukrast.deployer.lib.logistics.packager.StockInventoryType;
import net.liukrast.deployer.lib.logistics.stockTicker.GenericOrderContained;
import net.minecraft.core.component.DataComponentType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.Map;

/**
 * @deprecated Renamed to {@link DeployerDataComponentTypes}, like the registry it fills. The fields here are the same holders.
 */
@Deprecated(since = "1.1.0", forRemoval = true)
public class DeployerDataComponents {
    private DeployerDataComponents() {}

    /** @deprecated Use {@link DeployerDataComponentTypes#ORDER_STOCK_TYPE_DATA} */
    @Deprecated(since = "1.1.0", forRemoval = true)
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<OrderStockTypeData>> ORDER_STOCK_TYPE_DATA = DeployerDataComponentTypes.ORDER_STOCK_TYPE_DATA;

    /** @deprecated Use {@link DeployerDataComponentTypes#EXTRA_REQUEST_DATA} */
    @Deprecated(since = "1.1.0", forRemoval = true)
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Map<StockInventoryType<?,?,?>, GenericOrderContained<?>>>> EXTRA_REQUEST_DATA = DeployerDataComponentTypes.EXTRA_REQUEST_DATA;

    /**
     * @deprecated Deployer registers its data component types itself. This does nothing, so the register is never added to a bus twice
     */
    @Deprecated(since = "1.1.0", forRemoval = true)
    public static void register(IEventBus eventBus) {
    }
}
