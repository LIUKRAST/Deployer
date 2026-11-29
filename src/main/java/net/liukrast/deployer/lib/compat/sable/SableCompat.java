package net.liukrast.deployer.lib.compat.sable;

import net.createmod.catnip.data.Pair;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

public class SableCompat {
    public static boolean SABLE_INSTALLED = false;

    public static @Nullable Pair<Vec3, Vec3> setRayFromSubLevel(BlockEntity be, Vec3 eyePos, Vec3 rayEnd, Vec3 lookVec, double reach) {
        if (!SABLE_INSTALLED) return null;
        return SableSubLevels.setRayFromSubLevel(be, eyePos, rayEnd, lookVec, reach);
    }
}
