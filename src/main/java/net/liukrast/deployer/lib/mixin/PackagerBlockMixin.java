package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.packager.PackagerBlock;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.tterrag.registrate.util.entry.BlockEntry;
import net.liukrast.deployer.lib.logistics.board.PanelBlockItem;
import net.liukrast.deployer.lib.logistics.packager.AbstractPackagerBlock;
import net.liukrast.deployer.lib.logistics.packager.AbstractPackagerBlockEntity;
import net.liukrast.deployer.lib.logistics.packager.GenericPackageItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PackagerBlock.class, remap = false)
public class PackagerBlockMixin {
    @ModifyExpressionValue(method = "getStateForPlacement", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/common/util/LazyOptional;isPresent()Z"), remap = true)
    private boolean getStateForPlacement(boolean original, @Local(name = "be") BlockEntity be) {
        if(PackagerBlock.class.cast(this) instanceof AbstractPackagerBlock apb) return apb.isSideValid(be);
        return original;
    }

    @ModifyExpressionValue(method = "lambda$use$0", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/logistics/packager/PackagerBlockEntity;unwrapBox(Lnet/minecraft/world/item/ItemStack;Z)Z", ordinal = 0))
    private static boolean lambda$use$0(boolean original, @Local(argsOnly = true) PackagerBlockEntity blockEntity, @Local(argsOnly = true) ItemStack box) {
        if(blockEntity instanceof AbstractPackagerBlockEntity<?,?,?> aPBE) {
            if(!(box.getItem() instanceof GenericPackageItem generic)) return true;
            var type = aPBE.getStockType();
            if(generic.getType() != type) return true;
        } else {
            if(box.getItem() instanceof GenericPackageItem) return true;
        }
        return original;
    }

    @WrapOperation(
            method = "use",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/tterrag/registrate/util/entry/BlockEntry;isIn(Lnet/minecraft/world/item/ItemStack;)Z",
                    ordinal = 0
            ), remap = true)
    private boolean use(BlockEntry<?> instance, ItemStack itemStack, Operation<Boolean> original) {
        if(itemStack.getItem() instanceof PanelBlockItem) return true;
        return original.call(instance, itemStack);
    }
}
