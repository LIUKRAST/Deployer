package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelSupportBehaviour;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import net.liukrast.deployer.lib.logistics.board.connection.LinkConnections;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = DisplayLinkBlockEntity.class, remap = false)
public class DisplayLinkBlockEntityMixin {
    @Shadow public FactoryPanelSupportBehaviour factoryPanelSupport;

    @Inject(method = "getSourcePosition", at = @At("HEAD"), cancellable = true)
    private void deployer$readConnectedLink(CallbackInfoReturnable<BlockPos> cir) {
        if(!factoryPanelSupport.getLinkedPanels().isEmpty()) return;
        LinkConnections.sourcesOf(factoryPanelSupport).keySet().stream().findFirst().ifPresent(cir::setReturnValue);
    }

    @ModifyExpressionValue(method = "updateGatheredData", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/api/behaviour/display/DisplaySource;getAll(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;)Ljava/util/List;"))
    private List<DisplaySource> deployer$addLinkValues(List<DisplaySource> original) {
        return LinkConnections.withLinkValues((DisplayLinkBlockEntity) (Object) this, original);
    }
}
