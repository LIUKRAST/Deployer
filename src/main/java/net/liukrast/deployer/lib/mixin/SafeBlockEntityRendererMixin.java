package net.liukrast.deployer.lib.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.liukrast.deployer.lib.client.LinkConnectionRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SafeBlockEntityRenderer.class)
public class SafeBlockEntityRendererMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void deployer$renderLinkConnections(BlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay, CallbackInfo ci) {
        LinkConnectionRenderer.render(be, partialTicks, ms, buffer, light, overlay);
    }
}
