package net.liukrast.deployer.lib.logistics.board.connection;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelConnection;
import org.jetbrains.annotations.ApiStatus;

/**
 * A connection between two links, saved in the one that receives.
 *
 * @param slot the corner of the receiving block the line ends in
 */
@ApiStatus.Internal
public record LinkConnection(FactoryPanelConnection connection, FactoryPanelBlock.PanelSlot slot) {
    private static final Codec<FactoryPanelBlock.PanelSlot> SLOT_CODEC = Codec.intRange(0, FactoryPanelBlock.PanelSlot.values().length - 1)
            .xmap(i -> FactoryPanelBlock.PanelSlot.values()[i], Enum::ordinal);

    public static final Codec<LinkConnection> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            FactoryPanelConnection.CODEC.fieldOf("connection").forGetter(LinkConnection::connection),
            SLOT_CODEC.fieldOf("slot").forGetter(LinkConnection::slot)
    ).apply(instance, LinkConnection::new));
}
