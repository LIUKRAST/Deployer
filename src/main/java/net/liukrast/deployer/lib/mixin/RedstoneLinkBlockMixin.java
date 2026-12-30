package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlock;
import net.liukrast.deployer.lib.logistics.board.connection.LinkConnections;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = RedstoneLinkBlock.class, remap = false)
public class RedstoneLinkBlockMixin {
    @ModifyVariable(method = "updateTransmittedSignal", at = @At("STORE"), name = "powerFromPanels")
    private int deployer$keepSignalStrength(int powerFromPanels, @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        var link = LinkConnections.linkAt(level, pos);
        if(powerFromPanels <= 0 || link == null) return powerFromPanels;
        int strength = Math.max(LinkConnections.panelStrength(link), LinkConnections.signalStrength(link));
        return strength == 0 && LinkConnections.sourcesOf(link).isEmpty() ? powerFromPanels : strength;
    }
}
