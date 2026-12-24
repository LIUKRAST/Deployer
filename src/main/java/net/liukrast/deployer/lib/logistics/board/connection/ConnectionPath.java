package net.liukrast.deployer.lib.logistics.board.connection;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelConnection;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;
import net.createmod.catnip.math.VecHelper;
import net.liukrast.deployer.lib.mixinExtensions.FPBExtension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Paths drawn by players for panel connections.
 * <p>
 * A path is the list of half-block steps from the panel that holds the connection to the other end, in the panel's own
 * orientation, exactly like {@link FactoryPanelConnection#getPath}. While it is drawn it is a list of cells: positions
 * on the half-block grid of the surface, with 0 on the axis of the surface.
 */
@ApiStatus.Internal
public final class ConnectionPath {
    public static final int MAX_LENGTH = 256;
    private static final String STEPS = "SWNE";

    public static final Codec<List<Direction>> CODEC = Codec.string(0, MAX_LENGTH).comapFlatMap(ConnectionPath::decode, ConnectionPath::encode);

    private ConnectionPath() {}

    public static String encode(List<Direction> path) {
        StringBuilder out = new StringBuilder(path.size());
        for(Direction step : path) out.append(STEPS.charAt(step.get2DDataValue()));
        return out.toString();
    }

    public static DataResult<List<Direction>> decode(String steps) {
        List<Direction> path = new ArrayList<>(steps.length());
        for(int i = 0; i < steps.length(); i++) {
            int step = STEPS.indexOf(steps.charAt(i));
            if(step < 0) return DataResult.error(() -> "Invalid connection path " + steps);
            path.add(Direction.from2DDataValue(step));
        }
        return DataResult.success(List.copyOf(path));
    }

    /**
     * @return whether {@code path} starts at {@code holder} and ends at the source of {@code connection}
     */
    public static boolean matches(List<Direction> path, FactoryPanelConnection connection, BlockState holderState, FactoryPanelPosition holder) {
        if(path.isEmpty() || path.size() > MAX_LENGTH) return false;
        Vec3 diff = connection.calculatePathDiff(holderState, holder).scale(2);
        int x = 0, z = 0;
        for(Direction step : path) {
            x += step.getStepX();
            z += step.getStepZ();
        }
        return x == -Math.round(diff.x) && z == -Math.round(diff.z);
    }

    public static BlockPos cellAt(Vec3 point, Direction.Axis surfaceAxis) {
        return BlockPos.containing(point.scale(2)).relative(surfaceAxis, -Mth.floor(point.get(surfaceAxis) * 2));
    }

    public static BlockPos cellOf(BlockState state, FactoryPanelPosition panel) {
        Vec3 center = new Vec3(.25 + panel.slot().xOffset * .5, 0, .25 + panel.slot().yOffset * .5);
        center = VecHelper.rotateCentered(center, 180, Direction.Axis.Y);
        center = VecHelper.rotateCentered(center, Mth.RAD_TO_DEG * FactoryPanelBlock.getXRot(state) + 90, Direction.Axis.X);
        center = VecHelper.rotateCentered(center, Mth.RAD_TO_DEG * FactoryPanelBlock.getYRot(state), Direction.Axis.Y);
        return cellAt(center.add(Vec3.atLowerCornerOf(panel.pos())), FactoryPanelBlock.connectedDirection(state).getAxis());
    }

    public static Vec3 centerOf(BlockPos cell, Direction.Axis surfaceAxis, double height) {
        return Vec3.atCenterOf(cell).scale(.5).with(surfaceAxis, height);
    }

    /**
     * Adds the cells from the end of {@code cells} to {@code target}, along the longer side first. Steps that go back
     * over the previous one remove it instead.
     */
    public static void extend(List<BlockPos> cells, BlockPos target) {
        while(!cells.getLast().equals(target)) {
            BlockPos last = cells.getLast();
            BlockPos left = target.subtract(last);
            Direction.Axis longest = Direction.Axis.X;
            for(Direction.Axis axis : Direction.Axis.values())
                if(Math.abs(left.get(axis)) > Math.abs(left.get(longest))) longest = axis;
            Direction step = Direction.fromAxisAndDirection(longest, left.get(longest) > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
            for(int i = Math.abs(left.get(longest)); i > 0; i--) {
                BlockPos next = cells.getLast().relative(step);
                if(cells.size() > 1 && cells.get(cells.size() - 2).equals(next)) cells.removeLast();
                else cells.add(next);
            }
        }
    }

    /**
     * @param cells adjacent cells, starting at the panel that holds the connection
     */
    public static List<Direction> toPath(List<BlockPos> cells, BlockState holderState) {
        float xRot = Mth.RAD_TO_DEG * FactoryPanelBlock.getXRot(holderState) + 90;
        float yRot = Mth.RAD_TO_DEG * FactoryPanelBlock.getYRot(holderState);
        List<Direction> path = new ArrayList<>(cells.size());
        for(int i = 1; i < cells.size(); i++) {
            Vec3 step = Vec3.atLowerCornerOf(cells.get(i).subtract(cells.get(i - 1)));
            step = VecHelper.rotate(step, -yRot, Direction.Axis.Y);
            step = VecHelper.rotate(step, -xRot, Direction.Axis.X);
            step = VecHelper.rotate(step, -180, Direction.Axis.Y);
            path.add(Direction.getNearest(step.x, step.y, step.z));
        }
        return path;
    }

    public static List<BlockPos> toCells(List<Direction> path, BlockPos start, BlockState holderState) {
        float xRot = Mth.RAD_TO_DEG * FactoryPanelBlock.getXRot(holderState) + 90;
        float yRot = Mth.RAD_TO_DEG * FactoryPanelBlock.getYRot(holderState);
        List<BlockPos> cells = new ArrayList<>(path.size() + 1);
        cells.add(start);
        for(Direction direction : path) {
            Vec3 step = VecHelper.rotate(Vec3.atLowerCornerOf(direction.getNormal()), 180, Direction.Axis.Y);
            step = VecHelper.rotate(step, xRot, Direction.Axis.X);
            step = VecHelper.rotate(step, yRot, Direction.Axis.Y);
            cells.add(cells.getLast().relative(Direction.getNearest(step.x, step.y, step.z)));
        }
        return cells;
    }

    /**
     * @return the state of a gauge placed on a surface that faces {@code surface}
     */
    public static BlockState panelState(Direction surface) {
        BlockState state = AllBlocks.FACTORY_GAUGE.getDefaultState();
        return switch(surface) {
            case UP -> state.setValue(FactoryPanelBlock.FACE, AttachFace.FLOOR);
            case DOWN -> state.setValue(FactoryPanelBlock.FACE, AttachFace.CEILING);
            default -> state.setValue(FactoryPanelBlock.FACE, AttachFace.WALL).setValue(FactoryPanelBlock.FACING, surface);
        };
    }

    @Nullable
    public static FactoryPanelConnection find(FactoryPanelBehaviour holder, FactoryPanelPosition from) {
        FactoryPanelConnection connection = holder.targetedBy.get(from);
        if(connection == null) connection = holder.targetedByLinks.get(from.pos());
        if(connection == null) connection = ((FPBExtension) holder).deployer$getExtra().get(from.pos());
        return connection;
    }
}
