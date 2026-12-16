package net.liukrast.deployer.lib.logistics.board;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;
import net.liukrast.deployer.lib.network.BlockEntityConfigurationPacket;
import net.liukrast.deployer.lib.registry.DeployerPackets;
import net.minecraft.network.FriendlyByteBuf;
import net.liukrast.deployer.lib.network.codec.ByteBufCodecs;
import net.liukrast.deployer.lib.network.codec.StreamCodec;
import net.liukrast.deployer.lib.network.codec.StreamCodecs;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public class PanelRenamePacket extends BlockEntityConfigurationPacket<FactoryPanelBlockEntity> {
    public static final StreamCodec<FriendlyByteBuf, PanelRenamePacket> STREAM_CODEC = StreamCodec.composite(
            StreamCodecs.FACTORY_PANEL_POSITION, packet -> packet.position,
            ByteBufCodecs.stringUtf8(AbstractPanelBehaviour.MAX_NAME_LENGTH * 4), packet -> packet.name,
            PanelRenamePacket::new
    );

    private final FactoryPanelPosition position;
    private final String name;

    public PanelRenamePacket(FactoryPanelPosition position, String name) {
        super(position.pos());
        this.position = position;
        this.name = name;
    }

    @Override
    public PacketTypeProvider getTypeProvider() {
        return DeployerPackets.RENAME_PANEL;
    }

    @Override
    protected void applySettings(ServerPlayer player, FactoryPanelBlockEntity be) {
        if(!(be.panels.get(position.slot()) instanceof AbstractPanelBehaviour panel)) return;
        panel.setCustomName(name);
        be.notifyUpdate();
    }
}
