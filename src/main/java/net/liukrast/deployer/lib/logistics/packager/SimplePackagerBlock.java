package net.liukrast.deployer.lib.logistics.packager;

import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;

import java.util.Optional;
import java.util.function.Supplier;

public class SimplePackagerBlock extends AbstractPackagerBlock {
    private final Supplier<BlockEntityType<? extends PackagerBlockEntity>> blockEntityTypeSupplier;
    private final Capability<?> cap;
    private final Optional<PartialModel> trayModel;

    public SimplePackagerBlock(Properties properties, Supplier<BlockEntityType<? extends PackagerBlockEntity>> blockEntityTypeSupplier, Capability<?> cap) {
        this(properties, blockEntityTypeSupplier, cap, Optional.empty());
    }

    public SimplePackagerBlock(Properties properties, Supplier<BlockEntityType<? extends PackagerBlockEntity>> blockEntityTypeSupplier, Capability<?> cap, Optional<PartialModel> trayModel) {
        super(properties);
        this.blockEntityTypeSupplier = blockEntityTypeSupplier;
        this.cap = cap;
        this.trayModel = trayModel;
    }

    @Override
    public BlockEntityType<? extends PackagerBlockEntity> getBlockEntityType() {
        return blockEntityTypeSupplier.get();
    }

    @Override
    public boolean isSideValid(BlockEntity be) {
        return be.getCapability(cap).isPresent();
    }

    @Override
    public PartialModel getTrayModel(BlockState blockState, PartialModel original) {
        return trayModel.orElse(original);
    }
}
