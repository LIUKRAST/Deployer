package net.liukrast.deployer.lib.logistics.board.connection;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock;
import com.simibubi.create.foundation.utility.CreateLang;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;

public final class LinkedPositions {
    private static final List<String> POSITION_LISTS = List.of("Targeting");
    private static final List<String> CONNECTION_LISTS = List.of("TargetedBy", "TargetedByLinks", "TargetedByExtra");
    private static final String LINKED_GAUGES = "LinkedGauges";
    @ApiStatus.Internal public static final String LINKED_SOURCES = "LinkedSources";
    @ApiStatus.Internal public static final String STRENGTH_MODES = "DeployerStrengthModes";
    private static final List<Remapper> REMAPPERS = new CopyOnWriteArrayList<>(List.of(LinkedPositions::remapPanelLinks));

    private LinkedPositions() {}

    @FunctionalInterface
    public interface Remapper {
        boolean remap(CompoundTag blockEntityTag, Function<BlockPos, @Nullable BlockPos> map);
    }

    public static void register(Remapper remapper) {
        REMAPPERS.add(remapper);
    }

    public static boolean remap(CompoundTag blockEntityTag, Function<BlockPos, @Nullable BlockPos> map) {
        boolean found = false;
        for (Remapper remapper : REMAPPERS) found |= remapper.remap(blockEntityTag, map);
        return found;
    }

    public static void forEachPanel(CompoundTag blockEntityTag, Consumer<CompoundTag> action) {
        for (FactoryPanelBlock.PanelSlot slot : FactoryPanelBlock.PanelSlot.values()) {
            String key = CreateLang.asId(slot.name());
            if (blockEntityTag.contains(key, Tag.TAG_COMPOUND)) action.accept(blockEntityTag.getCompound(key));
        }
    }

    public static boolean remapPos(CompoundTag tag, String key, Function<BlockPos, @Nullable BlockPos> map) {
        if (!tag.contains(key, Tag.TAG_COMPOUND)) return false;
        BlockPos mapped = map.apply(NbtUtils.readBlockPos(tag.getCompound(key)));
        if (mapped == null) tag.remove(key);
        else tag.put(key, NbtUtils.writeBlockPos(mapped));
        return true;
    }

    public static void remapPositionList(ListTag list, Function<BlockPos, @Nullable BlockPos> map) {
        for (int i = list.size() - 1; i >= 0; i--) {
            if (!(list.get(i) instanceof CompoundTag position) || !remapPanelPosition(position, map)) list.remove(i);
        }
    }

    public static void remapConnectionList(ListTag list, Function<BlockPos, @Nullable BlockPos> map) {
        for (int i = list.size() - 1; i >= 0; i--) {
            if (!(list.get(i) instanceof CompoundTag connection) || !remapPanelPosition(connection, map)) list.remove(i);
        }
    }

    @ApiStatus.Internal
    public static void copyLinks(CompoundTag from, CompoundTag to) {
        for (FactoryPanelBlock.PanelSlot slot : FactoryPanelBlock.PanelSlot.values()) {
            String key = CreateLang.asId(slot.name());
            if (!from.contains(key, Tag.TAG_COMPOUND) || !to.contains(key, Tag.TAG_COMPOUND)) continue;
            CompoundTag source = from.getCompound(key);
            CompoundTag target = to.getCompound(key);
            for (String list : POSITION_LISTS) if (source.contains(list)) target.put(list, source.get(list).copy());
            for (String list : CONNECTION_LISTS) if (source.contains(list)) target.put(list, source.get(list).copy());
        }
        if (from.contains(LINKED_GAUGES)) to.put(LINKED_GAUGES, from.get(LINKED_GAUGES).copy());
        if (from.contains(LINKED_SOURCES)) to.put(LINKED_SOURCES, from.get(LINKED_SOURCES).copy());
        if (from.contains(STRENGTH_MODES)) to.put(STRENGTH_MODES, from.get(STRENGTH_MODES).copy());
    }

    /** A panel position or connection: X, Y and Z at its top level, as {@code NbtUtils.writeBlockPos} writes them */
    private static boolean remapPanelPosition(CompoundTag position, Function<BlockPos, @Nullable BlockPos> map) {
        if (!position.contains("X", Tag.TAG_INT) || !position.contains("Y", Tag.TAG_INT) || !position.contains("Z", Tag.TAG_INT)) return false;
        BlockPos mapped = map.apply(NbtUtils.readBlockPos(position));
        if (mapped == null) return false;
        position.putInt("X", mapped.getX());
        position.putInt("Y", mapped.getY());
        position.putInt("Z", mapped.getZ());
        return true;
    }

    private static boolean remapPanelLinks(CompoundTag blockEntityTag, Function<BlockPos, @Nullable BlockPos> map) {
        boolean[] found = {false};
        forEachPanel(blockEntityTag, panel -> {
            for (String key : POSITION_LISTS) {
                if (panel.get(key) instanceof ListTag list) {
                    found[0] = true;
                    remapPositionList(list, map);
                }
            }
            for (String key : CONNECTION_LISTS) {
                if (panel.get(key) instanceof ListTag list) {
                    found[0] = true;
                    remapConnectionList(list, map);
                }
            }
        });
        if (blockEntityTag.get(LINKED_GAUGES) instanceof ListTag list) {
            found[0] = true;
            remapPositionList(list, map);
        }
        if (blockEntityTag.get(LINKED_SOURCES) instanceof ListTag list) {
            found[0] = true;
            for (int i = list.size() - 1; i >= 0; i--) {
                if (!(list.get(i) instanceof CompoundTag link) || !remapPanelPosition(link.getCompound("connection"), map)) list.remove(i);
            }
        }
        return found[0];
    }
}
