package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.liukrast.deployer.lib.helper.SchematicLinks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(StructureTemplate.class)
public class StructureTemplateMixin {
    @WrapOperation(method = "fillFromWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/BlockEntity;saveWithId(Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/nbt/CompoundTag;"))
    private CompoundTag deployer$saveLinksRelative(BlockEntity blockEntity, HolderLookup.Provider registries, Operation<CompoundTag> original, @Local(argsOnly = true) BlockPos pos, @Local(argsOnly = true) Vec3i size) {
        CompoundTag tag = original.call(blockEntity, registries);
        SchematicLinks.onSave(tag, pos, size);
        return tag;
    }

    @WrapOperation(method = "placeInWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/BlockEntity;loadWithComponents(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)V"))
    private void deployer$placeLinks(BlockEntity blockEntity, CompoundTag tag, HolderLookup.Provider registries, Operation<Void> original, @Local(argsOnly = true, ordinal = 0) BlockPos offset, @Local(argsOnly = true) StructurePlaceSettings settings) {
        SchematicLinks.onTemplatePlace(tag, offset, settings);
        original.call(blockEntity, tag, registries);
    }
}
