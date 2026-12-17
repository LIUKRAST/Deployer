package net.liukrast.deployer.lib.compat.sable;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.createmod.catnip.data.Pair;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

final class SableSubLevels {
    private SableSubLevels() {}

    static Pair<Vec3, Vec3> toLocalRay(BlockEntity be, Vec3 from, Vec3 to, float partialTicks) {
        ClientSubLevel subLevel = Sable.HELPER.getContainingClient(be);
        if (subLevel == null) return Pair.of(from, to);
        var pose = subLevel.renderPose(partialTicks);
        return Pair.of(pose.transformPositionInverse(from), pose.transformPositionInverse(to));
    }

    static Vec3 toWorld(Vec3 pos, float partialTicks) {
        ClientSubLevel subLevel = Sable.HELPER.getContainingClient(pos);
        if (subLevel == null) return pos;
        return subLevel.renderPose(partialTicks).transformPosition(pos);
    }
}
