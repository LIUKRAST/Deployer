package net.liukrast.deployer.lib.network;

import net.minecraft.server.level.ServerPlayer;

public interface ServerboundPacketPayload extends BasePacketPayload {
    void handle(ServerPlayer player);
}
