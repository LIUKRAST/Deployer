package net.liukrast.deployer.lib.mixin.withoutfl;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.tableCloth.ShoppingListItem.ShoppingList;
import com.simibubi.create.content.logistics.tableCloth.TableClothOverlayRenderer;
import net.createmod.catnip.data.Couple;
import net.liukrast.deployer.lib.logistics.tableCloth.GenericShops;
import net.liukrast.deployer.lib.mixin.accessors.BlueprintOverlayRendererAccessor;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = TableClothOverlayRenderer.class, remap = false)
public class TableClothOverlayRendererMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/equipment/blueprint/BlueprintOverlayRenderer;displayShoppingList(Lnet/createmod/catnip/data/Couple;)V"))
    private static void tick(Couple<InventorySummary> bakedList, Operation<Void> original, @Local ShoppingList list) {
        boolean wasActive = BlueprintOverlayRendererAccessor.isActive();
        original.call(bakedList);
        if(wasActive || Minecraft.getInstance().level == null) return;
        BlueprintOverlayRendererAccessor.getResults().addAll(GenericShops.displayStacks(GenericShops.bake(list, Minecraft.getInstance().level, null)));
    }
}
