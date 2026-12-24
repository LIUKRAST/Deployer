package net.liukrast.deployer.lib.client;

import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.Create;
import com.simibubi.create.content.logistics.factoryBoard.*;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;
import net.createmod.catnip.outliner.Outliner;
import net.createmod.catnip.platform.CatnipServices;
import net.liukrast.deployer.lib.compat.sable.SableCompat;
import net.liukrast.deployer.lib.logistics.board.AbstractPanelBehaviour;
import net.liukrast.deployer.lib.logistics.board.connection.ConnectionPath;
import net.liukrast.deployer.lib.logistics.board.connection.DrawConnectionPacket;
import net.liukrast.deployer.lib.logistics.board.connection.PanelConnection;
import net.liukrast.deployer.lib.mixin.accessors.FactoryPanelConnectionHandlerAccessor;
import net.liukrast.deployer.lib.registry.DeployerItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Client side of the Gauge Connector: the first click picks a gauge, link or block, the next ones add points to the path
 * and a click on another gauge, link or block connects them.
 */
@ApiStatus.Internal
public final class ConnectionDrawer {
    private static final int MAX_DISTANCE = 16;
    private static final double BLOCKED_BY = .75;
    private static final int VALID = 0x38b764;
    private static final int DRAWING = 0xeeeeee;

    private record End(BlockPos pos, @Nullable FactoryPanelPosition panel, Direction surface, BlockPos cell) {}

    private static ClientLevel level;
    private static End start;
    private static final List<BlockPos> points = new ArrayList<>();
    private static boolean useHeld;
    private static boolean attackHeld;

    private ConnectionDrawer() {}

    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if(event.getHand() != InteractionHand.MAIN_HAND || !isHoldingConnector(mc)) return;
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

    private static boolean isHoldingConnector(Minecraft mc) {
        return mc.player != null && mc.level != null && mc.player.getMainHandItem().is(DeployerItems.GAUGE_CONNECTOR.get());
    }

    private static void click(Minecraft mc, @Nullable End end) {
        LocalPlayer player = mc.player;
        if(start == null) {
            start = end;
            level = mc.level;
            points.clear();
            player.playSound(SoundEvents.AMETHYST_BLOCK_HIT, .5f, 1);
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
        player.playSound(SoundEvents.AMETHYST_BLOCK_HIT, .5f, 1.5f);
    }

    private static boolean isSameEnd(End end) {
        return start.panel != null ? start.panel.equals(end.panel) : end.panel == null && start.pos.equals(end.pos);
    }

    private static void connect(LocalPlayer player, End end) {
        boolean intoEnd = end.panel != null;
        End holderEnd = intoEnd ? end : start;
        End otherEnd = intoEnd ? start : end;
        FactoryPanelBehaviour holder = holderEnd.panel == null ? null : FactoryPanelBehaviour.at(level, holderEnd.panel);
        if(holder == null) {
            deny(player, Component.translatable("deployer.gauge_connector.needs_gauge"));
            return;
        }
        if(!Create.LOGISTICS.mayInteract(holder.network, player)) {
            deny(player, CreateLang.translate("logistically_linked.protected").component());
            return;
        }
        BlockState state = holder.blockEntity.getBlockState();
        Direction.Axis axis = holderEnd.surface.getAxis();
        FactoryPanelPosition other = otherEnd.panel != null ? otherEnd.panel : new FactoryPanelPosition(otherEnd.pos,
                FactoryPanelBlock.getTargetedSlot(otherEnd.pos, state, ConnectionPath.centerOf(otherEnd.cell, axis, otherEnd.pos.get(axis) + .5)));

        boolean connected = ConnectionPath.find(holder, other) != null;
        String issue = connected ? null : findIssue(holder, otherEnd, other);
        if(issue != null) {
            deny(player, CreateLang.translate(issue).component());
            return;
        }

        List<BlockPos> cells = route(end.cell);
        if(intoEnd) cells = cells.reversed();
        List<Direction> path = ConnectionPath.toPath(cells, state);
        if(path.size() > ConnectionPath.MAX_LENGTH) {
            deny(player, Component.translatable("deployer.gauge_connector.too_long"));
            return;
        }
        CatnipServices.NETWORK.sendToServer(new DrawConnectionPacket(holder.getPanelPosition(), other, path));
        player.displayClientMessage(Component.translatable(connected ? "deployer.gauge_connector.path_changed" : "deployer.panel.panels_connected").withStyle(ChatFormatting.GREEN), true);
        level.playLocalSound(player.blockPosition(), SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, .5f, .5f, false);
        reset();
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
        if(start == null) return;
        if(mc.level != level) {
            reset();
            return;
        }
        boolean gone = start.panel != null ? FactoryPanelBehaviour.at(level, start.panel) == null : level.getBlockState(start.pos).isAir();
        if(!isHoldingConnector(mc) || gone || SableCompat.toWorld(Vec3.atCenterOf(start.pos), 1).distanceTo(mc.player.position()) > MAX_DISTANCE * 2) {
            abort(mc.player);
            return;
        }

        End end = findEnd(mc);
        boolean valid = end != null && !isSameEnd(end) && end.surface == start.surface;
        List<BlockPos> cells = route(valid ? end.cell : findCell(mc));
        Direction.Axis axis = start.surface.getAxis();
        double height = surfaceHeight() + start.surface.getAxisDirection().getStep() / 32d;
        int color = valid ? VALID : DRAWING;
        int line = 0;
        for(int from = 0; from < cells.size() - 1; ) {
            int to = from + 1;
            BlockPos step = cells.get(to).subtract(cells.get(from));
            while(to < cells.size() - 1 && cells.get(to + 1).subtract(cells.get(to)).equals(step)) to++;
            Outliner.getInstance()
                    .showLine("deployer_connection_" + line++, ConnectionPath.centerOf(cells.get(from), axis, height), ConnectionPath.centerOf(cells.get(to), axis, height))
                    .colored(color)
                    .disableLineNormals()
                    .lineWidth(1 / 16f);
            from = to;
        }
        mc.player.displayClientMessage(Component.translatable("deployer.gauge_connector.drawing",
                mc.options.keyUse.getTranslatedKeyMessage(), mc.options.keyAttack.getTranslatedKeyMessage()), true);
    }
}
