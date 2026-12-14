package net.liukrast.deployer.lib.network;

import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

public interface ClientboundPacketPayload extends BasePacketPayload {
    @OnlyIn(Dist.CLIENT)
    void handle(LocalPlayer player);
}
