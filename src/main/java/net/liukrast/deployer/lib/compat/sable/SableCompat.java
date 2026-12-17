package net.liukrast.deployer.lib.compat.sable;

import net.createmod.catnip.data.Pair;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class SableCompat {
    public static boolean SABLE_INSTALLED = false;

    @Deprecated
    public static @Nullable Pair<Vec3, Vec3> setRayFromSubLevel(BlockEntity be, Vec3 eyePos, Vec3 rayEnd, Vec3 lookVec, double reach) {
        if (!SABLE_INSTALLED) return null;
        return SableSubLevels.toLocalRay(be, eyePos, rayEnd, 1f);
    }

    public static Pair<Vec3, Vec3> toLocalRay(BlockEntity be, Vec3 from, Vec3 to, float partialTicks) {
        if (!SABLE_INSTALLED) return Pair.of(from, to);
        return SableSubLevels.toLocalRay(be, from, to, partialTicks);
    }

    public static Vec3 toWorld(Vec3 pos, float partialTicks) {
        if (!SABLE_INSTALLED) return pos;
        return SableSubLevels.toWorld(pos, partialTicks);
    }
}
