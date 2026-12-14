package net.liukrast.deployer.lib.network;

public interface BasePacketPayload {
    PacketTypeProvider getTypeProvider();

    interface PacketTypeProvider {
        PacketRegistry.PacketType<?> getType();
    }
}
