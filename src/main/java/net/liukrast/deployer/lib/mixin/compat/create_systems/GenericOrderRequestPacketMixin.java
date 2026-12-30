package net.liukrast.deployer.lib.mixin.compat.create_systems;

import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import net.liukrast.deployer.lib.logistics.stockTicker.GenericOrderRequestPacket;
import net.mc_orion.create_systems.content.hatch.OrderTracker;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GenericOrderRequestPacket.class)
public abstract class GenericOrderRequestPacketMixin {
    @Shadow @Final private PackageOrderWithCrafts defaultOrder;
    @Shadow @Final private String address;
    @Shadow @Final private boolean encodeRequester;

    @Inject(method = "applySettings(Lnet/minecraft/server/level/ServerPlayer;Lcom/simibubi/create/content/logistics/stockTicker/StockTickerBlockEntity;)V", at = @At("HEAD"))
    private void deployer$trackOrder(ServerPlayer player, StockTickerBlockEntity be, CallbackInfo ci) {
        if(encodeRequester) return;
        for(BigItemStack stack : defaultOrder.orderedStacks().stacks())
            OrderTracker.expect(player, address, stack.stack, stack.count);
    }
}
