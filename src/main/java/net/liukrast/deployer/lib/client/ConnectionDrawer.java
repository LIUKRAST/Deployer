package net.liukrast.deployer.lib.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.Create;
import com.simibubi.create.content.logistics.factoryBoard.*;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;
import net.createmod.catnip.math.VecHelper;
import net.createmod.catnip.outliner.Outliner;
import net.createmod.catnip.platform.CatnipServices;
import net.createmod.catnip.render.DefaultSuperRenderTypeBuffer;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.createmod.catnip.theme.Color;
import net.liukrast.deployer.lib.DeployerClient;
import net.liukrast.deployer.lib.compat.sable.SableCompat;
import net.liukrast.deployer.lib.logistics.board.AbstractPanelBehaviour;
import net.liukrast.deployer.lib.logistics.board.connection.ConnectionPath;
import net.liukrast.deployer.lib.logistics.board.connection.DrawConnectionPacket;
import net.liukrast.deployer.lib.logistics.board.connection.LinkConnections;
import net.liukrast.deployer.lib.logistics.board.connection.PanelConnection;
import net.liukrast.deployer.lib.mixin.accessors.FactoryPanelConnectionHandlerAccessor;
import net.liukrast.deployer.lib.registry.DeployerItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Client side of the Connection Brush: the first click picks a gauge, link or block, the next ones add points to the path
 * and a click on another gauge, link or block connects them.
 */
@ApiStatus.Internal
public final class ConnectionDrawer {
    private static final int MAX_DISTANCE = 16;
    private static final double BLOCKED_BY = .75;
    private static final int CORNER = 0xeeeeee;
    private static final Color CABLE = new Color(0x888898).setAlpha(.75f);
    private static final double GAUGE_CENTER = 1.5 / 16;
    private static final float CABLE_HEIGHT = 3 / 512f;
    private static final DustParticleOptions PAINT = new DustParticleOptions(new Color(0xE8302C).asVectorF(), .6f);
    private static final int SWISH_INTERVAL = 3;

    private record End(BlockPos pos, @Nullable FactoryPanelPosition panel, Direction surface, BlockPos cell) {}

    private static ClientLevel level;
    private static End start;
    private static final List<BlockPos> points = new ArrayList<>();
    private static List<BlockPos> preview = List.of();
    private static boolean useHeld;
    private static boolean attackHeld;
    private static long nextSwish;

    private ConnectionDrawer() {}

    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if(event.getHand() != InteractionHand.MAIN_HAND || !isHoldingBrush(mc)) return;
        if(event.isAttack()) {
            if(start == null) return;
            cancel(event);
            if(attackHeld) return;
            attackHeld = true;
            if(points.isEmpty()) abort(mc.player);
            else points.removeLast();
        } else if(event.isUseItem()) {
            End end = findEnd(mc);
            if(start == null && end == null) return;
            cancel(event);
            if(useHeld) return;
            useHeld = true;
            click(mc, end);
        }
    }

    private static void cancel(InputEvent.InteractionKeyMappingTriggered event) {
        event.setCanceled(true);
        event.setSwingHand(false);
    }

    private static boolean isHoldingBrush(Minecraft mc) {
        return mc.player != null && mc.level != null && mc.player.getMainHandItem().is(DeployerItems.CONNECTION_BRUSH.get());
    }

    private static void click(Minecraft mc, @Nullable End end) {
        LocalPlayer player = mc.player;
        if(start == null) {
            start = end;
            level = mc.level;
            points.clear();
            splash(start.cell, .15f, 1.5f, 6);
            return;
        }
        if(player.isShiftKeyDown()) {
            abort(player);
            return;
        }
        if(end != null) {
            if(isSameEnd(end)) abort(player);
            else connect(player, end);
            return;
        }
        BlockPos cell = findCell(mc);
        if(cell == null) return;
        if(!cell.closerThan(start.cell, MAX_DISTANCE * 2)) {
            deny(player, CreateLang.translate("factory_panel.too_far_apart").component());
            return;
        }
        points.add(cell);
        splash(cell, .15f, 1.8f, 6);
    }

    private static boolean isSameEnd(End end) {
        return start.panel != null ? start.panel.equals(end.panel) : end.panel == null && start.pos.equals(end.pos);
    }

    private static void connect(LocalPlayer player, End end) {
        boolean intoEnd = end.panel != null || start.panel == null && !LinkConnections.isSending(level, end.pos);
        End holderEnd = intoEnd ? end : start;
        End otherEnd = intoEnd ? start : end;
        FactoryPanelBehaviour panel = holderEnd.panel == null ? null : FactoryPanelBehaviour.at(level, holderEnd.panel);
        BlockState state = ConnectionPath.panelState(holderEnd.surface);
        if(panel != null) {
            state = panel.blockEntity.getBlockState();
            if(!Create.LOGISTICS.mayInteract(panel.network, player)) {
                deny(player, CreateLang.translate("logistically_linked.protected").component());
                return;
            }
        }
        FactoryPanelPosition holder = positionOf(holderEnd, state);
        FactoryPanelPosition other = positionOf(otherEnd, state);

        boolean connected;
        Component issue = null;
        if(panel != null) {
            connected = ConnectionPath.find(panel, other) != null;
            String key = connected ? null : findIssue(panel, otherEnd, other);
            if(key != null) issue = CreateLang.translate(key).component();
        } else {
            issue = LinkConnections.findIssue(level, holder.pos(), other.pos());
            connected = issue == null && LinkConnections.sourcesOf(LinkConnections.linkAt(level, holder.pos())).containsKey(other.pos());
        }
        if(issue != null) {
            deny(player, issue);
            return;
        }

        List<BlockPos> cells = route(end.cell);
        if(intoEnd) cells = cells.reversed();
        List<Direction> path = ConnectionPath.toPath(cells, state);
        if(path.size() > ConnectionPath.MAX_LENGTH) {
            deny(player, Component.translatable("deployer.connection_brush.too_long"));
            return;
        }
        CatnipServices.NETWORK.sendToServer(new DrawConnectionPacket(holder, other, path));
        player.displayClientMessage(Component.translatable(connected ? "deployer.connection_brush.path_changed" : "deployer.panel.panels_connected").withStyle(ChatFormatting.GREEN), true);
        for(BlockPos cell : cells) paint(cell, 3, .04);
        splash(end.cell, .4f, 1.2f, 12);
        reset();
    }

    private static FactoryPanelPosition positionOf(End end, BlockState state) {
        if(end.panel != null) return end.panel;
        Vec3 center = ConnectionPath.centerOf(end.cell, end.surface.getAxis(), end.pos.get(end.surface.getAxis()) + .5);
        return new FactoryPanelPosition(end.pos, FactoryPanelBlock.getTargetedSlot(end.pos, state, center));
    }

    @Nullable
    private static String findIssue(FactoryPanelBehaviour holder, End otherEnd, FactoryPanelPosition other) {
        if(otherEnd.panel != null) return FactoryPanelConnectionHandlerAccessor.deployer$checkForIssues(holder, FactoryPanelBehaviour.at(level, other));
        FactoryPanelSupportBehaviour link = BlockEntityBehaviour.get(level, otherEnd.pos, FactoryPanelSupportBehaviour.TYPE);
        if(link != null) return FactoryPanelConnectionHandlerAccessor.deployer$checkForIssues(holder, link);
        Direction surface = FactoryPanelBlock.connectedDirection(holder.blockEntity.getBlockState());
        BlockPos diff = otherEnd.pos.subtract(holder.getPos());
        if(surface != otherEnd.surface) return "factory_panel.same_orientation";
        if(diff.get(surface.getAxis()) != 0) return "factory_panel.same_surface";
        if(!diff.closerThan(BlockPos.ZERO, MAX_DISTANCE)) return "factory_panel.too_far_apart";
        return holder instanceof AbstractPanelBehaviour panel ? panel.canConnectToBlock(otherEnd.pos) : null;
    }

    private static List<BlockPos> route(@Nullable BlockPos last) {
        List<BlockPos> cells = new ArrayList<>();
        cells.add(start.cell);
        for(BlockPos point : points) ConnectionPath.extend(cells, point);
        if(last != null) ConnectionPath.extend(cells, last);
        return cells;
    }

    private static void deny(LocalPlayer player, Component message) {
        player.displayClientMessage(message.copy().withStyle(ChatFormatting.RED), true);
        AllSoundEvents.DENY.playAt(player.level(), player.blockPosition(), 1, 1, false);
        reset();
    }

    private static void abort(LocalPlayer player) {
        player.displayClientMessage(CreateLang.translate("factory_panel.connection_aborted").component(), true);
        reset();
    }

    private static void reset() {
        start = null;
        level = null;
        preview = List.of();
        points.clear();
    }

    @Nullable
    private static End findEnd(Minecraft mc) {
        if(!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return null;
        BlockPos pos = hit.getBlockPos();
        BlockState state = mc.level.getBlockState(pos);
        if(mc.level.getBlockEntity(pos) instanceof FactoryPanelBlockEntity) {
            FactoryPanelPosition panel = new FactoryPanelPosition(pos, FactoryPanelBlock.getTargetedSlot(pos, state, hit.getLocation()));
            if(FactoryPanelBehaviour.at(mc.level, panel) == null) return null;
            return new End(pos, panel, FactoryPanelBlock.connectedDirection(state), ConnectionPath.cellOf(state, panel));
        }
        if(BlockEntityBehaviour.get(mc.level, pos, FactoryPanelSupportBehaviour.TYPE) == null && !PanelConnection.hasAnyListener(state.getBlock())) return null;
        Direction surface = PanelConnection.makeContext(state);
        if(surface == null) surface = start != null ? start.surface : hit.getDirection();
        Vec3 inside = Vec3.atCenterOf(pos).add(hit.getLocation().subtract(Vec3.atCenterOf(pos)).scale(.99));
        return new End(pos, null, surface, ConnectionPath.cellAt(inside, surface.getAxis()));
    }

    private static double surfaceHeight() {
        Direction.Axis axis = start.surface.getAxis();
        return start.pos.get(axis) + (start.surface.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 0 : 1);
    }

    @Nullable
    private static BlockPos findCell(Minecraft mc) {
        LocalPlayer player = mc.player;
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1).scale(player.blockInteractionRange()));
        BlockEntity be = level.getBlockEntity(start.pos);
        if(be != null) {
            var ray = SableCompat.toLocalRay(be, eye, end, 1);
            eye = ray.getFirst();
            end = ray.getSecond();
        }
        Direction.Axis axis = start.surface.getAxis();
        double from = eye.get(axis) - surfaceHeight();
        double to = end.get(axis) - surfaceHeight();
        if(from * start.surface.getAxisDirection().getStep() <= 0 || from * to > 0) return null;
        Vec3 point = eye.lerp(end, from / (from - to));
        if(mc.hitResult instanceof BlockHitResult hit && hit.getType() != HitResult.Type.MISS
                && hit.getLocation().distanceTo(eye) + BLOCKED_BY < point.distanceTo(eye)) return null;
        return ConnectionPath.cellAt(point, axis);
    }

    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if(!mc.options.keyUse.isDown()) useHeld = false;
        if(!mc.options.keyAttack.isDown()) attackHeld = false;
        if(mc.level != null && mc.level.getGameTime() % 5 == 0) DeployerClient.SELECTED_CONNECTION = null;
        if(start == null) return;
        if(mc.level != level) {
            reset();
            return;
        }
        boolean gone = start.panel != null ? FactoryPanelBehaviour.at(level, start.panel) == null : level.getBlockState(start.pos).isAir();
        if(!isHoldingBrush(mc) || gone || SableCompat.toWorld(Vec3.atCenterOf(start.pos), 1).distanceTo(mc.player.position()) > MAX_DISTANCE * 2) {
            abort(mc.player);
            return;
        }

        End end = findEnd(mc);
        boolean valid = end != null && !isSameEnd(end) && end.surface == start.surface;
        List<BlockPos> previous = preview;
        preview = route(valid ? end.cell : findCell(mc));
        if(!previous.isEmpty() && !previous.equals(preview)) swish(previous);
        for(int i = 0; i < preview.size(); i++) {
            if(!isCorner(i)) continue;
            Outliner.getInstance()
                    .showAABB("deployer_connection_" + i, boxAt(preview.get(i)))
                    .colored(CORNER)
                    .disableLineNormals()
                    .lineWidth(1 / 16f);
        }
        mc.player.displayClientMessage(Component.translatable("deployer.connection_brush.drawing",
                mc.options.keyUse.getTranslatedKeyMessage(), mc.options.keyAttack.getTranslatedKeyMessage()), true);
    }

    private static void swish(List<BlockPos> previous) {
        for(BlockPos cell : preview) if(!previous.contains(cell)) paint(cell, 2, .01);
        long time = level.getGameTime();
        if(time < nextSwish && nextSwish - time <= SWISH_INTERVAL) return;
        nextSwish = time + SWISH_INTERVAL;
        play(preview.getLast(), SoundEvents.GENERIC_SWIM, .12f, 1.5f);
    }

    private static void splash(BlockPos cell, float volume, float pitch, int drops) {
        paint(cell, drops, .08);
        play(cell, SoundEvents.GENERIC_SPLASH, volume, pitch);
    }

    private static void play(BlockPos cell, SoundEvent sound, float volume, float pitch) {
        Vec3 pos = worldCenter(cell);
        level.playLocalSound(pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch + level.random.nextFloat() * .2f, false);
    }

    private static void paint(BlockPos cell, int drops, double speed) {
        Vec3 pos = worldCenter(cell);
        for(int i = 0; i < drops; i++) {
            Vec3 at = VecHelper.offsetRandomly(pos, level.random, .15f);
            Vec3 motion = VecHelper.offsetRandomly(Vec3.ZERO, level.random, (float) speed);
            level.addParticle(PAINT, at.x, at.y, at.z, motion.x, motion.y, motion.z);
        }
    }

    private static Vec3 worldCenter(BlockPos cell) {
        return SableCompat.toWorld(ConnectionPath.centerOf(cell, start.surface.getAxis(), surfaceHeight() + start.surface.getAxisDirection().getStep() * GAUGE_CENTER), 1);
    }

    private static boolean isCorner(int index) {
        if(index == 0 || index == preview.size() - 1) return true;
        BlockPos cell = preview.get(index);
        return points.contains(cell) || !cell.subtract(preview.get(index - 1)).equals(preview.get(index + 1).subtract(cell));
    }

    private static AABB boxAt(BlockPos cell) {
        Direction.Axis axis = start.surface.getAxis();
        Vec3 center = ConnectionPath.centerOf(cell, axis, surfaceHeight() + start.surface.getAxisDirection().getStep() * GAUGE_CENTER);
        Vec3 plane = VecHelper.axisAlingedPlaneOf(start.surface).scale(3 / 16f);
        return new AABB(center, center).inflate(plane.x, plane.y, plane.z);
    }

    public static void render(RenderLevelStageEvent event) {
        if(event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || start == null || level != Minecraft.getInstance().level || preview.size() < 2) return;
        float partialTicks = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        BlockState state = ConnectionPath.panelState(start.surface);
        FactoryPanelBlock.PanelSlot slot = positionOf(new End(start.pos, null, start.surface, start.cell), state).slot();

        PoseStack ms = event.getPoseStack();
        ms.pushPose();
        moveTo(ms, start.pos, event.getCamera().getPosition(), partialTicks);
        SuperRenderTypeBuffer buffer = DefaultSuperRenderTypeBuffer.getInstance();
        int light = LevelRenderer.getLightColor(level, start.pos);
        float x = slot.xOffset * .5f + .25f, z = slot.yOffset * .5f + .25f;
        for(Direction step : ConnectionPath.toPath(preview, state)) {
            x += step.getStepX() * .5f;
            z += step.getStepZ() * .5f;
            LinkConnectionRenderer.place(AllPartialModels.FACTORY_PANEL_LINES.get(step.getOpposite()), state, x, CABLE_HEIGHT, z)
                    .color(CABLE.getRed(), CABLE.getGreen(), CABLE.getBlue(), CABLE.getAlpha())
                    .light(light)
                    .overlay(OverlayTexture.NO_OVERLAY)
                    .renderInto(ms, buffer.getBuffer(RenderType.translucent()));
        }
        buffer.draw();
        ms.popPose();
    }

    private static void moveTo(PoseStack ms, BlockPos pos, Vec3 camera, float partialTicks) {
        Vec3 corner = Vec3.atLowerCornerOf(pos);
        Vec3 origin = SableCompat.toWorld(corner, partialTicks);
        Vec3 x = SableCompat.toWorld(corner.add(1, 0, 0), partialTicks).subtract(origin);
        Vec3 y = SableCompat.toWorld(corner.add(0, 1, 0), partialTicks).subtract(origin);
        Vec3 z = SableCompat.toWorld(corner.add(0, 0, 1), partialTicks).subtract(origin);
        ms.translate(origin.x - camera.x, origin.y - camera.y, origin.z - camera.z);
        ms.mulPose(new Matrix4f(new Matrix3f(x.toVector3f(), y.toVector3f(), z.toVector3f())));
    }
}
