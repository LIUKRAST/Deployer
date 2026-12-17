package net.liukrast.deployer.lib.compat.fluidlogistics;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;

public class FluidLogisticsCompat {
    public static boolean FLUID_LOGISTICS_INSTALLED = false;

    public static ItemStack getPanelDrop(FactoryPanelBehaviour panel, ItemStack original) {
        if(!FLUID_LOGISTICS_INSTALLED || !AllBlocks.FACTORY_GAUGE.isIn(original)) return original;
        return FluidLogisticsGauges.getPanelDrop(panel);
    }

    public static ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos) {
        if(!FLUID_LOGISTICS_INSTALLED) return ItemStack.EMPTY;
        return FluidLogisticsGauges.getCloneItemStack(state, target, level, pos);
    }
}
