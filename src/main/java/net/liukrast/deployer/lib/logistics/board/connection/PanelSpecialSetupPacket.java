package net.liukrast.deployer.lib.logistics.board.connection;

import net.liukrast.deployer.lib.network.codec.StreamCodecs;
import net.liukrast.deployer.lib.logistics.board.AbstractPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.*;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import net.liukrast.deployer.lib.network.BlockEntityConfigurationPacket;
import net.liukrast.deployer.lib.mixinExtensions.FPBExtension;
import net.liukrast.deployer.lib.mixinExtensions.FPCExtension;
import net.liukrast.deployer.lib.registry.DeployerPackets;
import net.liukrast.deployer.lib.registry.DeployerPanelConnections;
import net.liukrast.deployer.lib.registry.DeployerRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.liukrast.deployer.lib.network.codec.ByteBufCodecs;
import net.liukrast.deployer.lib.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

public class PanelSpecialSetupPacket extends BlockEntityConfigurationPacket<FactoryPanelBlockEntity> {
    public static final StreamCodec<FriendlyByteBuf, PanelSpecialSetupPacket> STREAM_CODEC = StreamCodec.composite(
            StreamCodecs.FACTORY_PANEL_POSITION, packet -> packet.to,
            StreamCodecs.FACTORY_PANEL_POSITION, packet -> packet.from,
            ByteBufCodecs.BOOL, packet -> packet.disconnect,
            PanelSpecialSetupPacket::new
    );

    private final FactoryPanelPosition to;
    private final FactoryPanelPosition from;
    private final boolean disconnect;

    public PanelSpecialSetupPacket(FactoryPanelPosition to, FactoryPanelPosition from, boolean disconnect) {
        super(to.pos());
        this.to = to;
        this.from = from;
        this.disconnect = disconnect;
    }

    @Override
    public PacketTypeProvider getTypeProvider() {
        return DeployerPackets.DISCONNECT_PANEL;
    }

    @Override
    protected void applySettings(ServerPlayer player, FactoryPanelBlockEntity be) {
        FactoryPanelBehaviour behaviour = be.panels.get(to.slot());
        if(behaviour == null)
            return;
        assert be.getLevel() != null;

        if(behaviour.targetedBy.containsKey(from)) {
            FactoryPanelBehaviour source = FactoryPanelBehaviour.at(be.getLevel(), from);

            if(!disconnect) {
                FactoryPanelConnection conn = behaviour.targetedBy.get(from);
                var set = ProvidesConnection.getPossibleConnections(source, behaviour);
                var pc = ProvidesConnection.getCurrentConnection(conn, () -> set.stream().findFirst().orElse(null));
                if(pc != null) {
                    List<PanelConnection<?>> li = new ArrayList<>(set);
                    int current = li.indexOf(pc);
                    int nextIndex = (current + 1) % li.size();
                    PanelConnection<?> pc1 = li.get(nextIndex);
                    ((FPCExtension)conn).deployer$setLinkMode(pc1);
                    var id = DeployerRegistries.PANEL_CONNECTION.getKey(pc1);
                    if(id != null)
                        player.displayClientMessage(
                                Component.translatable(
                                        "deployer.factory_panel.transferring_switch",
                                        Component.translatable(
                                                "panel_connection." + id.getNamespace() + "." + id.getPath()))
                                        .withStyle(ChatFormatting.GREEN),
                                true
                        );
                } else
                    player.displayClientMessage(
                            Component.translatable("deployer.factory_panel.no_connection_available")
                                    .withStyle(ChatFormatting.RED),
                            true
                    );
            } else {
                behaviour.targetedBy.remove(from);
                if(source != null) {
                    source.targeting.remove(behaviour.getPanelPosition());
                    source.blockEntity.sendData();
                }
            }
        } else if(behaviour.targetedByLinks.containsKey(from.pos())) {
            FactoryPanelSupportBehaviour source = FactoryPanelBehaviour.linkAt(be.getLevel(), from);
            if(!disconnect) {
                if(source == null) return;
                if(source instanceof AbstractPanelSupportBehaviour apsb) {
                    FactoryPanelConnection conn = behaviour.targetedByLinks.get(from.pos());
                    var set = source.isOutput() ? ProvidesConnection.getPossibleConnections(apsb, behaviour) : ProvidesConnection.getPossibleConnections(behaviour, apsb);
                    var pc = ProvidesConnection.getCurrentConnection(conn, () -> set.stream().findFirst().orElse(null));
                    if(pc != null) {
                        List<PanelConnection<?>> li = new ArrayList<>(set);
                        int current = li.indexOf(pc);
                        int nextIndex = (current + 1) % li.size();
                        PanelConnection<?> pc1 = li.get(nextIndex);
                        ((FPCExtension)conn).deployer$setLinkMode(pc1);
                        var id = DeployerRegistries.PANEL_CONNECTION.getKey(pc1);
                        if(id != null)
                            player.displayClientMessage(
                                    Component.translatable(
                                                    "deployer.factory_panel.transferring_switch",
                                                    Component.translatable(
                                                            "panel_connection." + id.getNamespace() + "." + id.getPath()))
                                            .withStyle(ChatFormatting.GREEN),
                                    true
                            );
                    } else
                        player.displayClientMessage(
                                Component.translatable("deployer.factory_panel.no_connection_available")
                                        .withStyle(ChatFormatting.RED),
                                true
                        );
                } else if(LinkConnections.panelModes(source, (ProvidesConnection) behaviour).size() > 1) {
                    FactoryPanelConnection conn = behaviour.targetedByLinks.get(from.pos());
                    List<PanelConnection<?>> li = LinkConnections.panelModes(source, (ProvidesConnection) behaviour);
                    var pc = LinkConnections.panelMode(source, (ProvidesConnection) behaviour, conn);
                    PanelConnection<?> pc1 = li.get((li.indexOf(pc) + 1) % li.size());
                    ((FPCExtension)conn).deployer$setLinkMode(pc1);
                    if(!source.isOutput()) source.notifyLink();
                    var id = DeployerRegistries.PANEL_CONNECTION.getKey(pc1);
                    if(id != null)
                        player.displayClientMessage(
                                Component.translatable(
                                                "deployer.factory_panel.transferring_switch",
                                                Component.translatable("panel_connection." + id.getNamespace() + "." + id.getPath()))
                                        .withStyle(ChatFormatting.GREEN),
                                true
                        );
                } else {
                    List<PanelConnection<?>> li = LinkConnections.panelModes(source, (ProvidesConnection) behaviour);
                    var id = li.isEmpty() ? null : DeployerRegistries.PANEL_CONNECTION.getKey(li.get(0));
                    if(id != null) {
                        player.displayClientMessage(
                                Component.translatable(
                                                "deployer.factory_panel.transferring_switch",
                                                source.blockEntity instanceof DisplayLinkBlockEntity ?
                                                        Component.translatable("panel_connection.deployer.display") :
                                                        Component.translatable("panel_connection." + id.getNamespace() + "." + id.getPath()))
                                        .withStyle(ChatFormatting.GREEN),
                                true
                        );
                    } else {
                        player.displayClientMessage(
                                Component.translatable("deployer.factory_panel.no_connection_available")
                                        .withStyle(ChatFormatting.RED),
                                true
                        );
                    }
                }
            } else {
                behaviour.targetedByLinks.remove(from.pos());
                if (source != null) {
                    source.disconnect(behaviour);
                }
            }
        } else {
            var extra = ((FPBExtension)behaviour).deployer$getExtra();
            FactoryPanelConnection conn = extra.get(from.pos());
            if(conn == null) return;
            if(disconnect) extra.remove(from.pos());
            else {
                List<PanelConnection<?>> li = AbstractPanelBehaviour.extraModes((ProvidesConnection) behaviour, be.getLevel().getBlockState(from.pos()));
                if(li.isEmpty()) {
                    player.displayClientMessage(
                            Component.translatable("deployer.factory_panel.no_connection_available")
                                    .withStyle(ChatFormatting.RED),
                            true
                    );
                    return;
                }
                var pc = ProvidesConnection.getCurrentConnection(conn, () -> li.get(0));
                PanelConnection<?> pc1 = li.get((li.indexOf(pc) + 1) % li.size());
                ((FPCExtension)conn).deployer$setLinkMode(pc1);
                var id = DeployerRegistries.PANEL_CONNECTION.getKey(pc1);
                if(id != null)
                    player.displayClientMessage(
                            Component.translatable(
                                            "deployer.factory_panel.transferring_switch",
                                            Component.translatable("panel_connection." + id.getNamespace() + "." + id.getPath()))
                                    .withStyle(ChatFormatting.GREEN),
                            true
                    );
                behaviour.checkForRedstoneInput();
            }
        }

        be.notifyUpdate();
    }
}
