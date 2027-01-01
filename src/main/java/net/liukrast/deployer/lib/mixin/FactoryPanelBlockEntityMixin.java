package net.liukrast.deployer.lib.mixin;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.utility.CreateLang;
import net.liukrast.deployer.lib.Deployer;
import net.liukrast.deployer.lib.logistics.board.AbstractPanelBehaviour;
import net.liukrast.deployer.lib.mixin.accessors.SmartBlockEntityAccessor;
import net.liukrast.deployer.lib.mixinExtensions.FPBEExtension;
import net.liukrast.deployer.lib.registry.DeployerRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.EnumMap;
import java.util.List;
import java.util.UUID;

import static com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot;

@Mixin(FactoryPanelBlockEntity.class)
public abstract class FactoryPanelBlockEntityMixin extends SmartBlockEntity implements FPBEExtension {

    @Shadow public EnumMap<PanelSlot, FactoryPanelBehaviour> panels;
    @Unique private List<FactoryPanelBehaviour> deployer$destroyedPanels;

    public FactoryPanelBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "read", at = @At("HEAD"))
    private void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        var instance = FactoryPanelBlockEntity.class.cast(this);
        var customPanels = tag.getCompound("CustomPanels");
        for(PanelSlot slot : PanelSlot.values()) {
            String key = CreateLang.asId(slot.name());
            if(!customPanels.contains(key)) {
                if(panels.get(slot) instanceof AbstractPanelBehaviour)
                    deployer$resetToDefaultPanel(slot);
                continue;
            }
            ResourceLocation id = ResourceLocation.parse(customPanels.getString(key));
            var type = DeployerRegistries.PANEL.get(id);
            if(type == null) {
                Deployer.CONSTANTS.getLogger().error("Unable to find panel registry key {} for panel slot {} at pos {}", id, slot, getBlockPos());
                continue;
            }
            var current = panels.get(slot);
            if(current != null && type.asClass().equals(current.getClass())) continue; //No need to re-initialize behavior
            var behaviour = type.create(instance, slot);
            if(behaviour == null) continue;
            panels.put(slot, behaviour);
            deployer$attach(behaviour);
        }
    }

    @Inject(method = "addPanel", at = @At("HEAD"))
    private void deployer$dropDisabledCustomPanel(PanelSlot slot, UUID frequency, CallbackInfoReturnable<Boolean> cir) {
        if(panels.get(slot) instanceof AbstractPanelBehaviour custom && !custom.isActive())
            deployer$resetToDefaultPanel(slot);
    }

    @Unique
    private void deployer$resetToDefaultPanel(PanelSlot slot) {
        var instance = FactoryPanelBlockEntity.class.cast(this);
        var behaviour = new FactoryPanelBehaviour(instance, slot);
        deployer$attach(behaviour);
        panels.put(slot, behaviour);
    }

    // Block entities are read before they have a level when a chunk loads or a Ponder scene restarts: the first tick initializes them
    @Unique
    private void deployer$attach(FactoryPanelBehaviour behaviour) {
        if(hasLevel()) attachBehaviourLate(behaviour);
        else ((SmartBlockEntityAccessor) this).deployer$getBehaviours().put(behaviour.getType(), behaviour);
    }

    @Unique
    private List<FactoryPanelBehaviour> deployer$activePanels() {
        return panels.values().stream().filter(FactoryPanelBehaviour::isActive).toList();
    }

    @Override
    public List<FactoryPanelBehaviour> deployer$getPanelsToDrop() {
        return deployer$destroyedPanels != null ? deployer$destroyedPanels : deployer$activePanels();
    }

    @Inject(method = "destroy", at = @At("HEAD"))
    private void deployer$keepPanelsToDrop(CallbackInfo ci) {
        if(deployer$destroyedPanels == null) deployer$destroyedPanels = deployer$activePanels();
    }

    @Inject(method = "destroy", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/foundation/blockEntity/SmartBlockEntity;destroy()V", shift = At.Shift.AFTER), cancellable = true)
    private void destroy(CallbackInfo ci) {
        ci.cancel();
    }
}
