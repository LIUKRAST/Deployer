package net.liukrast.deployer.lib.network;

import com.simibubi.create.foundation.blockEntity.SyncedBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public abstract class BlockEntityDataPacket<BE extends SyncedBlockEntity> extends com.simibubi.create.foundation.networking.BlockEntityDataPacket<BE> implements BasePacketPayload {

    public BlockEntityDataPacket(BlockPos pos) {
        super(pos);
    }

    @Override
    protected void writeData(FriendlyByteBuf buffer) {
    }
}
