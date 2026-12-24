package net.liukrast.deployer.lib.registry;

import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.box.PackageStyles;
import net.liukrast.deployer.lib.Deployer;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class DeployerItems {
    private DeployerItems() {}

    private static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(Deployer.CONSTANTS.getModId());

    /**
     * @since 1.4.0
     */
    public static final DeferredItem<Item> CONNECTION_BRUSH = REGISTER.register("connection_brush",
            () -> Deployer.CONSTANTS.wrapWithShiftSummary(new Item(new Item.Properties().stacksTo(1))));

    static {
        for(PackageStyles.PackageStyle style : DeployerPackages.STYLES) {
            REGISTER.register(style.getItemId().getPath(), () -> new PackageItem(new Item.Properties().stacksTo(1), style));
        }
    }

    public static void register(IEventBus eventBus) {
        REGISTER.register(eventBus);
    }
}
