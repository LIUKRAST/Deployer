package net.liukrast.deployer.lib.network;

import com.simibubi.create.AllPackets;
import com.simibubi.create.foundation.networking.SimplePacketBase;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Network {
    private Network() {}

    private static SimpleChannel channel(Object packet) {
        if(packet instanceof SimplePacketBase && !(packet instanceof BasePacketPayload)) return AllPackets.getChannel();
        return PacketRegistry.channelOf(packet).orElseThrow(() -> new IllegalStateException("Packet " + packet.getClass().getName() + " is not registered"));
    }

    public static void sendToServer(Object packet) {
        channel(packet).sendToServer(packet);
    }

    public static void sendToClient(ServerPlayer player, Object packet) {
        channel(packet).send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendToAllClients(Object packet) {
        channel(packet).send(PacketDistributor.ALL.noArg(), packet);
    }

    public static void sendToClientsTrackingChunk(LevelChunk chunk, Object packet) {
        channel(packet).send(PacketDistributor.TRACKING_CHUNK.with(() -> chunk), packet);
    }

    public static void sendToClientsAround(ServerLevel level, Vec3i pos, double range, Object packet) {
        channel(packet).send(PacketDistributor.NEAR.with(PacketDistributor.TargetPoint.p(pos.getX(), pos.getY(), pos.getZ(), range, level.dimension())), packet);
    }
}
