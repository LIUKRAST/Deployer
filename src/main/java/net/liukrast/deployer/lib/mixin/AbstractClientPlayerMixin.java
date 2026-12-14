package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.liukrast.deployer.lib.client.Capes;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractClientPlayer.class)
public class AbstractClientPlayerMixin {
    @ModifyReturnValue(method = "isCapeLoaded", at = @At("RETURN"))
    private boolean isCapeLoaded(boolean original) {
        return original || Capes.getTexture((AbstractClientPlayer) (Object) this) != null;
    }

    @ModifyReturnValue(method = "getCloakTextureLocation", at = @At("RETURN"))
    private ResourceLocation getCloakTextureLocation(ResourceLocation original) {
        var capeTexture = Capes.getTexture((AbstractClientPlayer) (Object) this);
        return capeTexture == null ? original : capeTexture;
    }
}
