package net.liukrast.deployer.lib.network;

import com.simibubi.create.foundation.networking.SimplePacketBase;
import net.liukrast.deployer.lib.network.codec.StreamCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

public class PacketRegistry {
    private final String modId;
    private final String protocol;
    private final List<PacketType<?>> types = new ArrayList<>();
    private SimpleChannel channel;

    public PacketRegistry(String modId, String protocol) {
        this.modId = modId;
        this.protocol = protocol;
    }

    public void registerPacket(PacketType<?> type) {
        if(channel != null) throw new IllegalStateException("Packets of " + modId + " are already registered");
        types.add(type);
    }

    public void registerAllPackets() {
        channel = NetworkRegistry.ChannelBuilder.named(ResourceLocation.fromNamespaceAndPath(modId, "main"))
                .serverAcceptedVersions(protocol::equals)
                .clientAcceptedVersions(protocol::equals)
                .networkProtocolVersion(() -> protocol)
                .simpleChannel();
        int index = 0;
        for(PacketType<?> type : types) register(type, index++);
    }

    public SimpleChannel getChannel() {
        return channel;
    }

    private <T> void register(PacketType<T> type, int index) {
        type.registry = this;
        boolean clientbound = ClientboundPacketPayload.class.isAssignableFrom(type.clazz) || com.simibubi.create.foundation.networking.BlockEntityDataPacket.class.isAssignableFrom(type.clazz);
        NetworkDirection direction = clientbound ? NetworkDirection.PLAY_TO_CLIENT : NetworkDirection.PLAY_TO_SERVER;
        channel.messageBuilder(type.clazz, index, direction)
                .encoder((packet, buf) -> type.codec.encode(buf, packet))
                .decoder(type.codec::decode)
                .consumerNetworkThread((BiConsumer<T, Supplier<NetworkEvent.Context>>) PacketRegistry::handle)
                .add();
    }

    private static <T> void handle(T packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        if(packet instanceof SimplePacketBase simple) {
            if(simple.handle(context)) context.setPacketHandled(true);
            return;
        }
        if(packet instanceof ServerboundPacketPayload serverbound) {
            context.enqueueWork(() -> {
                ServerPlayer sender = context.getSender();
                if(sender != null) serverbound.handle(sender);
            });
        } else if(packet instanceof ClientboundPacketPayload clientbound) {
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Client.handle(clientbound)));
        }
        context.setPacketHandled(true);
    }

    static Optional<SimpleChannel> channelOf(Object packet) {
        if(!(packet instanceof BasePacketPayload payload)) return Optional.empty();
        PacketRegistry registry = payload.getTypeProvider().getType().registry;
        return Optional.ofNullable(registry == null ? null : registry.channel);
    }

    public static final class PacketType<T> {
        private final ResourceLocation id;
        private final Class<T> clazz;
        private final StreamCodec<FriendlyByteBuf, T> codec;
        private PacketRegistry registry;

        public PacketType(ResourceLocation id, Class<T> clazz, StreamCodec<? super FriendlyByteBuf, T> codec) {
            this.id = id;
            this.clazz = clazz;
            @SuppressWarnings("unchecked")
            StreamCodec<FriendlyByteBuf, T> cast = (StreamCodec<FriendlyByteBuf, T>) codec;
            this.codec = cast;
        }

        public ResourceLocation id() {
            return id;
        }

        public Class<T> clazz() {
            return clazz;
        }

        public StreamCodec<FriendlyByteBuf, T> codec() {
            return codec;
        }
    }

    private static final class Client {
        private static void handle(ClientboundPacketPayload packet) {
            var player = Minecraft.getInstance().player;
            if(player != null) packet.handle(player);
        }
    }
}
