package net.liukrast.deployer.lib.registry;

import net.minecraftforge.registries.ForgeRegistries;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.box.PackageStyles;
import net.liukrast.deployer.lib.Deployer;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

public class DeployerItems {
    private DeployerItems() {}

    private static final DeferredRegister<Item> REGISTER = DeferredRegister.create(ForgeRegistries.ITEMS, Deployer.CONSTANTS.getModId());

    static {
        for(PackageStyles.PackageStyle style : DeployerPackages.STYLES) {
            REGISTER.register(style.getItemId().getPath(), () -> new PackageItem(new Item.Properties().stacksTo(1), style));
        }
    }

    public static void register(IEventBus eventBus) {
        REGISTER.register(eventBus);
    }
}
