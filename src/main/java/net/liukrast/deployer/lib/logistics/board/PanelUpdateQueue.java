package net.liukrast.deployer.lib.logistics.board;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelSupportBehaviour;
import net.liukrast.deployer.lib.logistics.board.connection.LinkConnections;
import net.liukrast.deployer.lib.mixinExtensions.FPBExtension;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.TickEvent;
import org.jetbrains.annotations.ApiStatus;

import java.util.*;

/**
 * Delivers panel updates on the server without recursion.
 * <p>
 * {@link AbstractPanelBehaviour#notifyOutputs()} queues its targets here and the queue is drained right away, so targets
 * are still updated within the same tick. Every server update of an {@link AbstractPanelBehaviour} goes through the queue,
 * lazy ticks included. A panel queued several times before it is updated is updated once.
 * A panel reached again within the same drain is deferred to the next tick, so a loop of gauges advances one
 * step per drain (20 Hz) instead of spinning until {@code factoryPanelMaxCyclesPerTick} and stopping until the next lazy tick.
 * Panels updated by an earlier drain of the same tick can be updated again, so a chain fed by a loop never falls a tick behind.
 * <p>
 * It also indexes the blocks read through extra connections, so that {@link net.liukrast.deployer.lib.logistics.board.connection.PanelConnection#notifySource}
 * and block changes update the panels reading them right away, instead of waiting for their lazy tick.
 */
@ApiStatus.Internal
public final class PanelUpdateQueue {
    private static final Map<LevelAccessor, PanelUpdateQueue> QUEUES = new WeakHashMap<>();

    private final ServerLevel level;
    private final Set<FactoryPanelPosition> pending = new LinkedHashSet<>();
    private final Set<FactoryPanelPosition> nextTick = new LinkedHashSet<>();
    private final Set<FactoryPanelPosition> updatedThisDrain = new HashSet<>();
    private final Map<BlockPos, Set<FactoryPanelPosition>> sources = new HashMap<>();
    private final Set<BlockPos> pendingLinks = new LinkedHashSet<>();
    private final Set<BlockPos> nextTickLinks = new LinkedHashSet<>();
    private final Set<BlockPos> linksUpdatedThisDrain = new HashSet<>();
    private final Map<BlockPos, Set<BlockPos>> linkSources = new HashMap<>();
    private boolean draining;
    private FactoryPanelPosition current;

    private PanelUpdateQueue(ServerLevel level) {
        this.level = level;
    }

    public static PanelUpdateQueue get(ServerLevel level) {
        return QUEUES.computeIfAbsent(level, l -> new PanelUpdateQueue(level));
    }

    /**
     * Updates the panel at {@code pos} within this tick
     */
    public void enqueue(FactoryPanelPosition pos) {
        pending.add(pos);
        drain();
    }

    /**
     * Updates the panels at {@code positions} within this tick, after all of them are queued
     */
    public void enqueueAll(Collection<FactoryPanelPosition> positions) {
        pending.addAll(positions);
        drain();
    }

    /**
     * Updates the panel at {@code pos} on the next tick
     */
    public void defer(FactoryPanelPosition pos) {
        nextTick.add(pos);
    }

    private void drain() {
        if (draining) return;
        draining = true;
        updatedThisDrain.clear();
        try {
            while (!pending.isEmpty() || !pendingLinks.isEmpty()) {
                if (pending.isEmpty()) {
                    updateNextLink();
                    continue;
                }
                Iterator<FactoryPanelPosition> iterator = pending.iterator();
                FactoryPanelPosition pos = iterator.next();
                iterator.remove();
                if (!level.isLoaded(pos.pos())) continue;
                if (!updatedThisDrain.add(pos)) {
                    nextTick.add(pos);
                    continue;
                }
                FactoryPanelBehaviour behaviour = FactoryPanelBehaviour.at(level, pos);
                if (behaviour == null) continue;
                current = pos;
                try {
                    behaviour.checkForRedstoneInput();
                } finally {
                    current = null;
                }
            }
        } finally {
            draining = false;
            updatedThisDrain.clear();
            linksUpdatedThisDrain.clear();
        }
    }

    private void updateNextLink() {
        Iterator<BlockPos> iterator = pendingLinks.iterator();
        BlockPos pos = iterator.next();
        iterator.remove();
        if (!level.isLoaded(pos)) return;
        if (!linksUpdatedThisDrain.add(pos)) {
            nextTickLinks.add(pos);
            return;
        }
        FactoryPanelSupportBehaviour link = LinkConnections.linkAt(level, pos);
        if (link != null && !link.isOutput()) link.notifyLink();
    }

    /**
     * Remembers that the link at {@code link} reads the link or block at {@code source}
     */
    public void registerLink(BlockPos source, BlockPos link) {
        linkSources.computeIfAbsent(source.immutable(), p -> new LinkedHashSet<>()).add(link.immutable());
    }

    private void queueLinksOf(BlockPos source) {
        Set<BlockPos> links = linkSources.get(source);
        if (links == null) return;
        links.removeIf(pos -> {
            if (!level.isLoaded(pos)) return false;
            FactoryPanelSupportBehaviour link = LinkConnections.linkAt(level, pos);
            return link == null || !LinkConnections.sourcesOf(link).containsKey(source);
        });
        if (links.isEmpty()) linkSources.remove(source);
        pendingLinks.addAll(links);
    }

    /**
     * @return {@code true} if the queue is updating the panel at {@code pos} right now
     */
    public boolean isUpdating(FactoryPanelPosition pos) {
        return pos.equals(current);
    }

    /**
     * Remembers that the panel at {@code panel} reads the block at {@code source} through an extra connection
     */
    public void registerSource(BlockPos source, FactoryPanelPosition panel) {
        sources.computeIfAbsent(source.immutable(), p -> new LinkedHashSet<>()).add(panel);
    }

    /**
     * Updates the panels that read the block at {@code source}, forgetting the ones that no longer read it
     */
    public void notifySource(BlockPos source) {
        queueLinksOf(source);
        Set<FactoryPanelPosition> panels = sources.get(source);
        if (panels == null) {
            drain();
            return;
        }
        List<FactoryPanelPosition> toUpdate = new ArrayList<>(panels.size());
        Iterator<FactoryPanelPosition> iterator = panels.iterator();
        while (iterator.hasNext()) {
            FactoryPanelPosition panel = iterator.next();
            // Panels in unloaded chunks stay indexed: they read their sources again when they load
            if (!level.isLoaded(panel.pos())) continue;
            FactoryPanelBehaviour behaviour = FactoryPanelBehaviour.at(level, panel);
            if (behaviour == null || !((FPBExtension) behaviour).deployer$getExtra().containsKey(source)) {
                iterator.remove();
                continue;
            }
            toUpdate.add(panel);
        }
        if (panels.isEmpty()) sources.remove(source);
        pending.addAll(toUpdate);
        drain();
    }

    private boolean hasSources() {
        return !sources.isEmpty() || !linkSources.isEmpty();
    }

    /* EVENTS */

    public static void levelTickPost(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.level instanceof ServerLevel level)) return;
        PanelUpdateQueue queue = QUEUES.get(level);
        if (queue == null || queue.nextTick.isEmpty() && queue.nextTickLinks.isEmpty()) return;
        queue.pending.addAll(queue.nextTick);
        queue.nextTick.clear();
        queue.pendingLinks.addAll(queue.nextTickLinks);
        queue.nextTickLinks.clear();
        queue.drain();
    }

    public static void levelUnload(LevelEvent.Unload event) {
        QUEUES.remove(event.getLevel());
    }

    // Levers, buttons, redstone and any other block that changes its state and updates its neighbours
    public static void neighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        PanelUpdateQueue queue = QUEUES.get(level);
        if (queue != null && queue.hasSources()) queue.notifySource(event.getPos());
    }

    // Changes that do not update neighbours, like editing a sign
    public static void vanillaGameEvent(VanillaGameEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        PanelUpdateQueue queue = QUEUES.get(level);
        if (queue != null && queue.hasSources()) queue.notifySource(BlockPos.containing(event.getEventPosition()));
    }

    /**
     * @return The queue of {@code level}, or {@code null} on the client
     */
    public static PanelUpdateQueue getOrNull(Level level) {
        return level instanceof ServerLevel serverLevel ? get(serverLevel) : null;
    }
}
