package net.liukrast.deployer.lib.registry;

import net.minecraftforge.registries.ForgeRegistries;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.box.PackageStyles;
import net.liukrast.deployer.lib.Deployer;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class DeployerItems {
    private DeployerItems() {}

    private static final DeferredRegister<Item> REGISTER = DeferredRegister.create(ForgeRegistries.ITEMS, Deployer.CONSTANTS.getModId());

    /**
     * @since 1.4.0
     */
    public static final RegistryObject<Item> CONNECTION_BRUSH = REGISTER.register("connection_brush",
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
