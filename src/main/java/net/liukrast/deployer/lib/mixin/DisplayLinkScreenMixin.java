package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkScreen;
import net.liukrast.deployer.lib.logistics.board.connection.LinkConnections;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(value = DisplayLinkScreen.class, remap = false)
public class DisplayLinkScreenMixin {
    @Shadow private DisplayLinkBlockEntity blockEntity;

    @ModifyExpressionValue(method = "initGathererOptions", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/api/behaviour/display/DisplaySource;getAll(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;)Ljava/util/List;"))
    private List<DisplaySource> deployer$addLinkValues(List<DisplaySource> original) {
        return LinkConnections.withLinkValues(blockEntity, original);
    }
}
