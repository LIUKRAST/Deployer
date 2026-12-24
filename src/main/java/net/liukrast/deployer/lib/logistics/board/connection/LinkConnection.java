package net.liukrast.deployer.lib.logistics.board.connection;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelConnection;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.ApiStatus;

/**
 * A connection between two links, saved in the one that receives.
 *
 * @param slot the corner of the receiving block the line ends in
 */
@ApiStatus.Internal
public record LinkConnection(FactoryPanelConnection connection, FactoryPanelBlock.PanelSlot slot) {
    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        tag.put("connection", connection.write());
        tag.putInt("slot", slot.ordinal());
        return tag;
    }

    public static LinkConnection read(CompoundTag tag) {
        FactoryPanelBlock.PanelSlot[] slots = FactoryPanelBlock.PanelSlot.values();
        return new LinkConnection(FactoryPanelConnection.read(tag.getCompound("connection")), slots[Mth.clamp(tag.getInt("slot"), 0, slots.length - 1)]);
    }
}
