package net.liukrast.deployer.lib.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllItems;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelSupportBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.liukrast.deployer.lib.DeployerClient;
import net.liukrast.deployer.lib.compat.sable.SableCompat;
import net.liukrast.deployer.lib.logistics.board.connection.*;
import net.liukrast.deployer.lib.registry.DeployerPartialModels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;

/**
 * Draws the connections between two links like the ones of the panels
 */
@ApiStatus.Internal
public final class LinkConnectionRenderer {
    private static final int INACTIVE = ConnectionLine.pack(0x888898);
    private static final int DISPLAY = ConnectionLine.pack(0x3C9852, true, false);
    private static final float LINE_HEIGHT = .5f;

    private LinkConnectionRenderer() {}

    public static void render(BlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        if(!(be instanceof SmartBlockEntity smart)) return;
        FactoryPanelSupportBehaviour receiver = smart.getBehaviour(FactoryPanelSupportBehaviour.TYPE);
        if(receiver == null || LinkConnections.sourcesOf(receiver).isEmpty() || PanelConnection.makeContext(be.getBlockState()) == null) return;
        for(LinkConnection link : LinkConnections.sourcesOf(receiver).values()) renderLink(receiver, link, partialTicks, ms, buffer, light, overlay);
    }

    private static void renderLink(FactoryPanelSupportBehaviour receiver, LinkConnection link, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        BlockState state = LinkConnections.stateOf(receiver);
        List<Direction> path = LinkConnections.pathOf(receiver, link);
        int line = lineOf(receiver, link);
        boolean dots = ConnectionLine.unpackDots(line);
        if(DeployerClient.SELECTED_CONNECTION == null && isHovered(receiver, link, state, path, partialTicks)) {
            DeployerClient.SELECTED_CONNECTION = link.connection();
            DeployerClient.SELECTED_SOURCE = new FactoryPanelPosition(receiver.getPos(), link.slot());
        }
        boolean selected = DeployerClient.SELECTED_CONNECTION == link.connection();

        float x = link.slot().xOffset * .5f + .25f, z = link.slot().yOffset * .5f + .25f;
        for(int i = 0; i < path.size(); i++) {
            Direction step = path.get(i);
            x += step.getStepX() * .5f;
            z += step.getStepZ() * .5f;
            float y = (LINE_HEIGHT + (step.get2DDataValue() % 2) * .125f) / 512f;
            boolean arrow = i == 0 && !dots;
            Direction side = step.getOpposite();
            if(selected) place((arrow ? DeployerPartialModels.ARROW_HIGHLIGHTS : DeployerPartialModels.LINES_HIGHLIGHTS).get(side), state, x, y, z)
                    .light(light).overlay(overlay).renderInto(ms, buffer.getBuffer(RenderType.cutoutMipped()));
            SuperByteBuffer sprite = place((dots ? AllPartialModels.FACTORY_PANEL_DOTTED : arrow ? AllPartialModels.FACTORY_PANEL_ARROWS : AllPartialModels.FACTORY_PANEL_LINES).get(side), state, x, y, z);
            if(ConnectionLine.unpackFlowing(line)) sprite.shiftUV(AllSpriteShifts.FACTORY_PANEL_CONNECTIONS);
            sprite.color(ConnectionLine.unpackColor(line)).light(light).overlay(overlay).renderInto(ms, buffer.getBuffer(RenderType.cutoutMipped()));
        }
    }

    static SuperByteBuffer place(PartialModel model, BlockState state, float x, float y, float z) {
        return CachedBuffers.partial(model, state)
                .rotateCentered(FactoryPanelBlock.getYRot(state), Direction.UP)
                .rotateCentered(FactoryPanelBlock.getXRot(state) + Mth.PI / 2, Direction.EAST)
                .rotateCentered(Mth.PI, Direction.UP)
                .translate(x, y, z);
    }

    private static int lineOf(FactoryPanelSupportBehaviour receiver, LinkConnection link) {
        Level level = receiver.getWorld();
        BlockPos source = link.connection().from.pos();
        if(receiver.isOutput() || !LinkConnections.isSending(level, source)) return INACTIVE;
        if(LinkConnections.isDisplay(receiver)) return DISPLAY;
        PanelConnection<?> type = LinkConnections.typeOf(level, receiver, link.connection());
        return type == null ? INACTIVE : colorOf(level, source, type);
    }

    private static <T> int colorOf(Level level, BlockPos source, PanelConnection<T> type) {
        return LinkConnections.read(level, source, type).map(type::getColor).orElse(INACTIVE);
    }

    private static boolean isHovered(FactoryPanelSupportBehaviour receiver, LinkConnection link, BlockState state, List<Direction> path, float partialTicks) {
        Minecraft mc = Minecraft.getInstance();
        if(mc.player == null || !mc.player.getMainHandItem().is(AllItems.WRENCH.get())) return false;
        Vec3 eye = mc.player.getEyePosition(partialTicks);
        Vec3 end = eye.add(mc.player.getViewVector(partialTicks).scale(mc.player.blockInteractionRange()));
        var ray = SableCompat.toLocalRay(receiver.blockEntity, eye, end, partialTicks);
        double blockDistance = mc.hitResult == null || mc.hitResult.getType() == HitResult.Type.MISS ? Double.MAX_VALUE
                : SableCompat.toWorld(mc.hitResult.getLocation(), partialTicks).distanceToSqr(eye);

        Direction surface = FactoryPanelBlock.connectedDirection(state);
        Direction.Axis axis = surface.getAxis();
        double height = receiver.getPos().get(axis) + (surface.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 0 : 1);
        List<BlockPos> cells = ConnectionPath.toCells(path, ConnectionPath.cellOf(state, new FactoryPanelPosition(receiver.getPos(), link.slot())), state);
        for(int i = 1; i < cells.size() - 1; i++) {
            Vec3 center = ConnectionPath.centerOf(cells.get(i), axis, height);
            AABB box = AABB.ofSize(center, axis == Direction.Axis.X ? .1 : .5, axis == Direction.Axis.Y ? .1 : .5, axis == Direction.Axis.Z ? .1 : .5);
            var hit = box.clip(ray.getFirst(), ray.getSecond());
            if(hit.isPresent() && SableCompat.toWorld(hit.get(), partialTicks).distanceToSqr(eye) < blockDistance) return true;
        }
        return false;
    }
}
