package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelConfigurationPacket;
import net.liukrast.deployer.lib.logistics.board.AbstractPanelBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FactoryPanelConfigurationPacket.class, remap = false)
public class FactoryPanelConfigurationPacketMixin {
    @Inject(
            method = "applySettings(Lcom/simibubi/create/content/logistics/factoryBoard/FactoryPanelBlockEntity;)V",
            at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/logistics/factoryBoard/FactoryPanelBehaviour;disconnectAll()V")
    )
    private void applySettings(FactoryPanelBlockEntity be, CallbackInfo ci, @Local(name = "behaviour") FactoryPanelBehaviour fpb) {
        if(!(fpb instanceof AbstractPanelBehaviour apb)) return;
        apb.reset();
    }
}
