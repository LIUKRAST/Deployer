package net.liukrast.deployer.lib.network;

import com.simibubi.create.foundation.blockEntity.SyncedBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public abstract class BlockEntityConfigurationPacket<BE extends SyncedBlockEntity> extends com.simibubi.create.foundation.networking.BlockEntityConfigurationPacket<BE> implements BasePacketPayload {

    public BlockEntityConfigurationPacket(BlockPos pos) {
        super(pos);
    }

    @Override
    protected void writeSettings(FriendlyByteBuf buffer) {
    }

    @Override
    protected void readSettings(FriendlyByteBuf buffer) {
    }

    @Override
    protected void applySettings(BE be) {
    }
}
