package net.liukrast.deployer.lib.registry;

import net.liukrast.deployer.lib.network.BasePacketPayload;
import net.liukrast.deployer.lib.network.PacketRegistry;
import net.liukrast.deployer.lib.Deployer;
import net.liukrast.deployer.lib.blockEntity.behaviour.advancedValueSettings.AdvancedValueSettingsPacket;
import net.liukrast.deployer.lib.logistics.board.PanelRenamePacket;
import net.liukrast.deployer.lib.logistics.board.connection.DrawConnectionPacket;
import net.liukrast.deployer.lib.logistics.board.connection.LinkSetupPacket;
import net.liukrast.deployer.lib.logistics.board.connection.PanelSpecialSetupPacket;
import net.liukrast.deployer.lib.logistics.requester.RequesterExtraDataC2SPacket;
import net.liukrast.deployer.lib.logistics.requester.RequesterExtraDataS2CPacket;
import net.liukrast.deployer.lib.logistics.requester.RequesterRequestDataPacket;
import net.liukrast.deployer.lib.logistics.stockTicker.GenericOrderRequestPacket;
import net.liukrast.deployer.lib.logistics.stockTicker.LogisticalStockGenericRequestPacket;
import net.liukrast.deployer.lib.logistics.stockTicker.LogisticalStockGenericResponsePacket;
import net.minecraft.network.FriendlyByteBuf;
import net.liukrast.deployer.lib.network.codec.StreamCodec;

import java.util.Locale;

public enum DeployerPackets implements BasePacketPayload.PacketTypeProvider {
    LOGISTICS_STOCK_RESPONSE(LogisticalStockGenericResponsePacket.class, LogisticalStockGenericResponsePacket.STREAM_CODEC),
    LOGISTICS_STOCK_GENERIC_REQUEST(LogisticalStockGenericRequestPacket.class, LogisticalStockGenericRequestPacket.STREAM_CODEC),
    GENERIC_ORDER_REQUEST(GenericOrderRequestPacket.class, GenericOrderRequestPacket.STREAM_CODEC),
    REQUESTER_EXTRA_DATA_C2S(RequesterExtraDataC2SPacket.class, RequesterExtraDataC2SPacket.STREAM_CODEC),
    REQUESTER_REQUEST_DATA(RequesterRequestDataPacket.class, RequesterRequestDataPacket.STREAM_CODEC),
    REQUESTER_EXTRA_DATA_S2C(RequesterExtraDataS2CPacket.class, RequesterExtraDataS2CPacket.STREAM_CODEC),
    DISCONNECT_PANEL(PanelSpecialSetupPacket.class, PanelSpecialSetupPacket.STREAM_CODEC),
    ADVANCED_VALUE_SETTINGS(AdvancedValueSettingsPacket.class, AdvancedValueSettingsPacket.STREAM_CODEC),
    RENAME_PANEL(PanelRenamePacket.class, PanelRenamePacket.STREAM_CODEC),
    DRAW_CONNECTION(DrawConnectionPacket.class, DrawConnectionPacket.STREAM_CODEC),
    LINK_SETUP(LinkSetupPacket.class, LinkSetupPacket.STREAM_CODEC)
    ;

    private final PacketRegistry.PacketType<?> type;

    <T extends BasePacketPayload> DeployerPackets(Class<T> clazz, StreamCodec<? super FriendlyByteBuf, ? extends T> codec) {
        String name = this.name().toLowerCase(Locale.ROOT);
        @SuppressWarnings("unchecked")
        StreamCodec<? super FriendlyByteBuf, T> unchecked = (StreamCodec<? super FriendlyByteBuf, T>) codec;
        this.type = new PacketRegistry.PacketType<>(Deployer.CONSTANTS.id(name), clazz, unchecked);
    }

    @Override
    public PacketRegistry.PacketType<?> getType() {
        return this.type;
    }

    public static void register() {
        PacketRegistry packetRegistry = new PacketRegistry(Deployer.CONSTANTS.getModId(), Deployer.CONSTANTS.getProtocol());
        for (DeployerPackets packet : values()) {
            packetRegistry.registerPacket(packet.type);
        }
        packetRegistry.registerAllPackets();
    }
}
