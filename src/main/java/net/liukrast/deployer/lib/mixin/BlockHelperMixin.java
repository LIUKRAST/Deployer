package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.foundation.utility.BlockHelper;
import net.liukrast.deployer.lib.helper.SchematicLinks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BlockHelper.class, remap = false)
public class BlockHelperMixin {
    @ModifyReturnValue(method = "prepareBlockEntityData", at = @At("RETURN"))
    private static CompoundTag deployer$writeRelativeLinks(CompoundTag data, @Local(argsOnly = true) BlockEntity blockEntity) {
        if (data != null && blockEntity != null) SchematicLinks.writeRelative(data, blockEntity);
        return data;
    }

    @WrapOperation(method = "placeSchematicBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/BlockEntity;load(Lnet/minecraft/nbt/CompoundTag;)V", remap = true))
    private static void deployer$readRelativeLinks(BlockEntity blockEntity, CompoundTag data, Operation<Void> original) {
        SchematicLinks.readRelative(data, blockEntity.getBlockPos());
        original.call(blockEntity, data);
    }
}
