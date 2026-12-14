package net.liukrast.deployer.lib.mixin.withoutfl;

import com.simibubi.create.content.equipment.blueprint.BlueprintOverlayRenderer;
import com.simibubi.create.content.logistics.tableCloth.ShoppingListItem.ShoppingList;
import com.simibubi.create.content.logistics.tableCloth.TableClothBlockEntity;
import net.liukrast.deployer.lib.logistics.tableCloth.GenericShops;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(value = BlueprintOverlayRenderer.class, remap = false)
public class BlueprintOverlayRendererMixin {
    @Shadow static List<ItemStack> results;

    @Inject(method = "displayClothShop", at = @At("TAIL"))
    private static void displayClothShop(TableClothBlockEntity dce, int alreadyPurchased, ShoppingList list, CallbackInfo ci) {
        results.addAll(GenericShops.displayStacks(dce));
    }
}
