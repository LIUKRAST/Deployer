package net.liukrast.deployer.lib.mixin.withoutfl;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.redstoneRequester.AutoRequestData;
import com.simibubi.create.content.logistics.tableCloth.TableClothBlock;
import com.simibubi.create.content.logistics.tableCloth.TableClothBlockEntity;
import net.liukrast.deployer.lib.logistics.tableCloth.GenericShops;
import net.liukrast.deployer.lib.mixinExtensions.TCBEExtension;
import net.liukrast.deployer.lib.registry.DeployerDataComponentTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TableClothBlock.class, remap = false)
public class TableClothBlockMixin {
    @Inject(method = "setPlacedBy", at = @At("TAIL"), remap = true)
    private void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack, CallbackInfo ci) {
        var requests = DeployerDataComponentTypes.EXTRA_REQUEST_DATA.get(stack);
        if(level.isClientSide || requests == null || stack.getTag() == null || !stack.getTag().contains("TargetOffset")) return;
        if(!(level.getBlockEntity(pos) instanceof TableClothBlockEntity be)) return;
        ((TCBEExtension) be).deployer$setAllEncodedRequests(requests);
        be.notifyUpdate();
    }

    @WrapOperation(method = "getDrops", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/logistics/redstoneRequester/AutoRequestData;writeToItem(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V", remap = false), remap = true)
    private void getDrops(AutoRequestData instance, BlockPos position, ItemStack stack, Operation<Void> original, @Local TableClothBlockEntity be) {
        original.call(instance, position, stack);
        var requests = GenericShops.requests(be);
        if(!requests.isEmpty()) DeployerDataComponentTypes.EXTRA_REQUEST_DATA.set(stack, requests);
    }
}
