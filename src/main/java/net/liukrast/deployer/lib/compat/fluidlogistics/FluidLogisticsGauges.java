package net.liukrast.deployer.lib.compat.fluidlogistics;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.yision.fluidlogistics.content.logistics.factoryGauge.FactoryGaugeDropPolicy;
import com.yision.fluidlogistics.content.logistics.factoryGauge.FactoryGaugeHostHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;

final class FluidLogisticsGauges {
    private FluidLogisticsGauges() {}

    static ItemStack getPanelDrop(FactoryPanelBehaviour panel) {
        return FactoryGaugeDropPolicy.stackFor(panel);
    }

    static ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos) {
        return FactoryGaugeHostHooks.pickStackFor(state, target, level, pos);
    }
}
