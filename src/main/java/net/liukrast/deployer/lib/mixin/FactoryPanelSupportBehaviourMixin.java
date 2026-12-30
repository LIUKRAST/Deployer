package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.Codec;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelSupportBehaviour;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.createmod.catnip.codecs.CatnipCodecUtils;
import net.liukrast.deployer.lib.logistics.board.AbstractPanelBehaviour;
import net.liukrast.deployer.lib.logistics.board.PanelUpdateQueue;
import net.liukrast.deployer.lib.logistics.board.connection.LinkConnection;
import net.liukrast.deployer.lib.logistics.board.connection.LinkConnections;
import net.liukrast.deployer.lib.logistics.board.connection.LinkedPositions;
import net.liukrast.deployer.lib.mixinExtensions.FPCExtension;
import net.liukrast.deployer.lib.mixinExtensions.FPSBExtension;
import net.liukrast.deployer.lib.registry.DeployerPanelConnections;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.*;

@Mixin(FactoryPanelSupportBehaviour.class)
public abstract class FactoryPanelSupportBehaviourMixin extends BlockEntityBehaviour implements FPSBExtension {
    @Unique private static final int deployer$CHECK_INTERVAL = 10;
    @Unique private final Map<BlockPos, LinkConnection> deployer$sources = new LinkedHashMap<>();
    @Unique private List<Object> deployer$lastValues = List.of();
    @Unique private int deployer$checkTimer;

    @Shadow public abstract boolean isOutput();
    @Shadow public abstract void notifyLink();

    public FactoryPanelSupportBehaviourMixin(SmartBlockEntity be) {
        super(be);
    }

    @Override
    public Map<BlockPos, LinkConnection> deployer$getSources() {
        return deployer$sources;
    }

    @ModifyReturnValue(method = "shouldBePoweredTristate", at = @At("RETURN"))
    private Boolean deployer$readLinks(Boolean original) {
        if(original == null || original || isOutput() || deployer$sources.isEmpty()) return original;
        var values = LinkConnections.values(FactoryPanelSupportBehaviour.class.cast(this), DeployerPanelConnections.REDSTONE.get());
        if(values != null && blockEntity instanceof RedstoneLinkBlockEntity) return LinkConnections.signalStrength(FactoryPanelSupportBehaviour.class.cast(this)) > 0;
        return values == null ? null : (Boolean) values.stream().anyMatch(AbstractPanelBehaviour.ConnectionValue::value);
    }

    @Inject(method = "notifyPanels", at = @At("TAIL"))
    private void deployer$notifyLinks(CallbackInfo ci) {
        var queue = PanelUpdateQueue.getOrNull(getWorld());
        if(queue != null) queue.notifySource(getPos());
    }

    // Finds the sources that were removed, loaded or that changed without telling anyone
    @Inject(method = "tick", at = @At("TAIL"))
    private void deployer$checkSources(CallbackInfo ci) {
        if(deployer$sources.isEmpty() || deployer$checkTimer-- > 0) return;
        deployer$checkTimer = deployer$CHECK_INTERVAL;
        var level = getWorld();
        var queue = PanelUpdateQueue.getOrNull(level);
        if(queue == null) return;
        boolean removed = deployer$sources.keySet().removeIf(pos -> level.isLoaded(pos) && !LinkConnections.canBeSource(level, pos));
        List<Object> values = new ArrayList<>();
        for(var link : deployer$sources.values()) {
            BlockPos source = link.connection().from.pos();
            queue.registerLink(source, getPos());
            var type = level.isLoaded(source) ? LinkConnections.typeOf(level, FactoryPanelSupportBehaviour.class.cast(this), link.connection()) : null;
            values.add(type == null ? Optional.empty() : LinkConnections.read(level, source, type));
        }
        if(removed) blockEntity.notifyUpdate();
        if(!removed && values.equals(deployer$lastValues)) return;
        deployer$lastValues = values;
        if(!isOutput()) notifyLink();
    }

    @Inject(method = "write", at = @At("TAIL"))
    private void deployer$writeSources(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        if(deployer$sources.isEmpty()) return;
        nbt.put(LinkedPositions.LINKED_SOURCES, CatnipCodecUtils.encode(Codec.list(LinkConnection.CODEC), registries, List.copyOf(deployer$sources.values())).orElseThrow());
        nbt.putBoolean(LinkedPositions.STRENGTH_MODES, true);
    }

    @Inject(method = "read", at = @At("TAIL"))
    private void deployer$readSources(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        deployer$sources.clear();
        if(nbt.contains(LinkedPositions.LINKED_SOURCES))
            CatnipCodecUtils.decode(Codec.list(LinkConnection.CODEC), registries, nbt.get(LinkedPositions.LINKED_SOURCES)).orElse(List.of())
                    .forEach(link -> deployer$sources.put(link.connection().from.pos(), link));
        if(nbt.getBoolean(LinkedPositions.STRENGTH_MODES) || !(blockEntity instanceof RedstoneLinkBlockEntity)) return;
        for(var link : deployer$sources.values()) {
            var connection = (FPCExtension) link.connection();
            if(connection.deployer$getLinkMode() == DeployerPanelConnections.REDSTONE.get()) connection.deployer$setLinkMode(null);
        }
    }

    @Definition(id = "behaviour", local = @Local(type = FactoryPanelBehaviour.class))
    @Definition(id = "satisfied", field = "Lcom/simibubi/create/content/logistics/factoryBoard/FactoryPanelBehaviour;satisfied:Z")
    @Expression("behaviour.satisfied")
    @ModifyExpressionValue(method = "shouldBePoweredTristate", at = @At("MIXINEXTRAS:EXPRESSION"))
    private boolean shouldBePoweredTristate(boolean original, @Local(name = "behaviour") FactoryPanelBehaviour behaviour) {
        FactoryPanelSupportBehaviour link = FactoryPanelSupportBehaviour.class.cast(this);
        if(LinkConnections.carriesStrength(link, behaviour)) return LinkConnections.panelStrength(link, behaviour) > 0;
        if(behaviour instanceof AbstractPanelBehaviour apb) return apb.getConnectionValue(DeployerPanelConnections.REDSTONE.get()).orElse(false);
        return original;
    }

    @Definition(id = "behaviour", local = @Local(type = FactoryPanelBehaviour.class))
    @Definition(id = "count", field = "Lcom/simibubi/create/content/logistics/factoryBoard/FactoryPanelBehaviour;count:I")
    @Expression("behaviour.count != 0")
    @ModifyExpressionValue(method = "shouldBePoweredTristate", at = @At("MIXINEXTRAS:EXPRESSION"))
    private boolean shouldBePoweredTriState$1(boolean original, @Local(name = "behaviour") FactoryPanelBehaviour behaviour) {
        if(LinkConnections.carriesStrength(FactoryPanelSupportBehaviour.class.cast(this), behaviour)) return true;
        return behaviour instanceof AbstractPanelBehaviour panel ? panel.getOutputConnections().contains(DeployerPanelConnections.REDSTONE.get()) : original;
    }
}
