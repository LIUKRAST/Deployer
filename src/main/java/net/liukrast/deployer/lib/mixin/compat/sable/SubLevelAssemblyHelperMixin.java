package net.liukrast.deployer.lib.mixin.compat.sable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import net.liukrast.deployer.lib.logistics.board.connection.LinkedPositions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.HashSet;
import java.util.Set;

@Mixin(SubLevelAssemblyHelper.class)
public class SubLevelAssemblyHelperMixin {
    @WrapOperation(method = "moveBlocks", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/BlockEntity;loadWithComponents(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)V"))
    private static void deployer$moveLinks(BlockEntity blockEntity, CompoundTag tag, HolderLookup.Provider registries, Operation<Void> original,
                                           @Local(argsOnly = true) SubLevelAssemblyHelper.AssemblyTransform transform,
                                           @Local(argsOnly = true) Iterable<BlockPos> blocks,
                                           @Share("moved") LocalRef<Set<BlockPos>> moved) {
        if (moved.get() == null) {
            Set<BlockPos> set = new HashSet<>();
            for (BlockPos pos : blocks) set.add(pos.immutable());
            moved.set(set);
        }
        Set<BlockPos> set = moved.get();
        LinkedPositions.remap(tag, p -> set.contains(p) ? transform.apply(p) : null);
        original.call(blockEntity, tag, registries);
    }
}
