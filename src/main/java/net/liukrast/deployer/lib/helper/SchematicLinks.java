package net.liukrast.deployer.lib.helper;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelSupportBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.liukrast.deployer.lib.logistics.board.connection.LinkedPositions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class SchematicLinks {
    private static final String SCHEMATIC_MARKER = "DeployerSchematicLinks";
    private static final String RELATIVE_MARKER = "DeployerRelativeLinks";
    private static final ThreadLocal<int[]> SAVING = ThreadLocal.withInitial(() -> new int[1]);
    private static final ThreadLocal<int[]> PLACING = ThreadLocal.withInitial(() -> new int[1]);

    private SchematicLinks() {}

    public static void saving(boolean start) {
        SAVING.get()[0] += start ? 1 : -1;
    }

    public static void placing(boolean start) {
        PLACING.get()[0] += start ? 1 : -1;
    }

    public static void onSave(CompoundTag tag, BlockPos pos, Vec3i size) {
        if (SAVING.get()[0] <= 0) return;
        BlockPos end = pos.offset(size).offset(-1, -1, -1);
        BlockPos min = new BlockPos(Math.min(pos.getX(), end.getX()), Math.min(pos.getY(), end.getY()), Math.min(pos.getZ(), end.getZ()));
        BlockPos max = new BlockPos(Math.max(pos.getX(), end.getX()), Math.max(pos.getY(), end.getY()), Math.max(pos.getZ(), end.getZ()));
        boolean found = LinkedPositions.remap(tag, p -> p.getX() >= min.getX() && p.getY() >= min.getY() && p.getZ() >= min.getZ()
                && p.getX() <= max.getX() && p.getY() <= max.getY() && p.getZ() <= max.getZ() ? p.subtract(min) : null);
        if (found) tag.putBoolean(SCHEMATIC_MARKER, true);
    }

    public static void onTemplatePlace(CompoundTag tag, BlockPos offset, StructurePlaceSettings settings) {
        if (tag.getBoolean(SCHEMATIC_MARKER)) {
            tag.remove(SCHEMATIC_MARKER);
            LinkedPositions.remap(tag, p -> StructureTemplate.calculateRelativePosition(settings, p).offset(offset));
        } else if (PLACING.get()[0] > 0) {
            LinkedPositions.remap(tag, p -> null);
        }
    }

    public static void writeRelative(CompoundTag data, BlockEntity blockEntity) {
        if (!(blockEntity.getLevel() instanceof SchematicLevel level) || !(blockEntity instanceof SmartBlockEntity smart)) return;
        if (!(smart instanceof FactoryPanelBlockEntity) && smart.getBehaviour(FactoryPanelSupportBehaviour.TYPE) == null) return;
        LinkedPositions.copyLinks(blockEntity.saveWithoutMetadata(level.registryAccess()), data);
        BlockPos origin = blockEntity.getBlockPos();
        if (LinkedPositions.remap(data, p -> p.subtract(origin))) data.putBoolean(RELATIVE_MARKER, true);
    }

    public static void readRelative(CompoundTag data, BlockPos pos) {
        if (!data.getBoolean(RELATIVE_MARKER)) return;
        data.remove(RELATIVE_MARKER);
        LinkedPositions.remap(data, p -> p.offset(pos));
    }
}
