package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.packager.repackager.PackageRepackageHelper;
import net.liukrast.deployer.lib.logistics.OrderStockTypeData;
import net.liukrast.deployer.lib.logistics.packager.OrderProgress;
import net.liukrast.deployer.lib.registry.DeployerDataComponentTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mixin(value = PackageRepackageHelper.class, remap = false)
public class PackageRepackageHelperMixin {
    @Shadow protected Map<Integer, List<ItemStack>> collectedPackages;

    @Unique private final Map<Integer, OrderProgress> deployer$progress = new HashMap<>();

    @Inject(method = "clear", at = @At("TAIL"))
    private void clear(CallbackInfo ci) {
        deployer$progress.clear();
    }

    // Only answers while packages are missing: whether a full order is complete stays up to Create and other addons
    @WrapMethod(method = "isOrderComplete")
    private boolean isOrderComplete(int orderId, Operation<Boolean> original) {
        List<ItemStack> boxes = collectedPackages.get(orderId);
        if(boxes == null) return original.call(orderId);
        OrderProgress progress = deployer$progress.get(orderId);
        if(progress == null || !progress.follows(boxes)) {
            progress = new OrderProgress(boxes);
            deployer$progress.put(orderId, progress);
        }
        return !progress.isMissingPackages() && original.call(orderId);
    }

    @Inject(method = "repack", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/logistics/box/PackageItem;getAddress(Lnet/minecraft/world/item/ItemStack;)Ljava/lang/String;"))
    private void repack(
            int orderId,
            RandomSource r,
            CallbackInfoReturnable<List<BigItemStack>> cir,
            @Share("stock_data") LocalRef<OrderStockTypeData> extraData,
            @Local(name = "box") ItemStack box
    ) {
        var order = DeployerDataComponentTypes.ORDER_STOCK_TYPE_DATA.getOrDefault(box, OrderStockTypeData.EMPTY);
        extraData.set(order);
    }

    @Inject(method = "repack", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/logistics/box/PackageItem;addAddress(Lnet/minecraft/world/item/ItemStack;Ljava/lang/String;)V"))
    private void repack(
            int orderId,
            RandomSource r,
            CallbackInfoReturnable<List<BigItemStack>> cir,
            @Share("stock_data") LocalRef<OrderStockTypeData> extraData,
            @Local(name = "box") BigItemStack box
    ) {
        if(extraData.get() != null) DeployerDataComponentTypes.ORDER_STOCK_TYPE_DATA.set(box.stack, extraData.get());
    }
}
