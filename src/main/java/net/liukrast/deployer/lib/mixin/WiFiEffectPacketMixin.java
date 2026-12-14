package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.packagerLink.WiFiEffectPacket;
import net.liukrast.deployer.lib.logistics.WiFiParticleProvider;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WiFiEffectPacket.class, remap = false)
public class WiFiEffectPacketMixin {
    @Inject(method = "lambda$handle$0", at = @At("TAIL"))
    private void handle(CallbackInfo ci, @Local(name = "blockEntity") BlockEntity blockEntity) {
        if(blockEntity instanceof WiFiParticleProvider wFPP)
            wFPP.playWifiEffect();
    }
}
