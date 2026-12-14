package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import net.liukrast.deployer.lib.logistics.fluid.FluidAssociations;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FilterItemStack.class, remap = false)
public class FilterItemStackMixin {
    @Shadow @Final private ItemStack filterItemStack;
    @Shadow private FluidStack filterFluidStack;
    @Shadow private boolean fluidExtracted;

    @Inject(method = "resolveFluid", at = @At("HEAD"))
    private void deployer$firstResolve(Level world, CallbackInfo ci, @Share("first") LocalBooleanRef first) {
        first.set(!fluidExtracted);
    }

    @Inject(method = "resolveFluid", at = @At("TAIL"))
    private void deployer$fluidAssociation(Level world, CallbackInfo ci, @Share("first") LocalBooleanRef first) {
        if(first.get() && filterFluidStack.isEmpty())
            filterFluidStack = FluidAssociations.get(world, filterItemStack);
    }
}
