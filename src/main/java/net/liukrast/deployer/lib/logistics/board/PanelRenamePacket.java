package net.liukrast.deployer.lib.logistics.board;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;
import com.simibubi.create.foundation.networking.BlockEntityConfigurationPacket;
import net.liukrast.deployer.lib.registry.DeployerPackets;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public class PanelRenamePacket extends BlockEntityConfigurationPacket<FactoryPanelBlockEntity> {
    public static final StreamCodec<RegistryFriendlyByteBuf, PanelRenamePacket> STREAM_CODEC = StreamCodec.composite(
            FactoryPanelPosition.STREAM_CODEC, packet -> packet.position,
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
