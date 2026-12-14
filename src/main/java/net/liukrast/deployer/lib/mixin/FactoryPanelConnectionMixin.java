package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelConnection;
import net.liukrast.deployer.lib.logistics.board.connection.PanelConnection;
import net.liukrast.deployer.lib.mixinExtensions.FPCExtension;
import net.liukrast.deployer.lib.registry.DeployerRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = FactoryPanelConnection.class, remap = false)
public class FactoryPanelConnectionMixin implements FPCExtension {
    @Unique private PanelConnection<?> deployer$id;

    @ModifyReturnValue(method = "read", at = @At("RETURN"))
    private static FactoryPanelConnection read(FactoryPanelConnection original, @Local(argsOnly = true) CompoundTag nbt) {
        if(nbt.contains("deployer$id")) {
            ResourceLocation rl = ResourceLocation.tryParse(nbt.getString("deployer$id"));
            if(rl != null) ((FPCExtension)original).deployer$setLinkMode(DeployerRegistries.PANEL_CONNECTION.get(rl));
        }
        return original;
    }

    @ModifyReturnValue(method = "write", at = @At("RETURN"))
    private CompoundTag write(CompoundTag original) {
        var conn = deployer$getLinkMode();
        ResourceLocation id = conn == null ? null : DeployerRegistries.PANEL_CONNECTION.getKey(conn);
        if(id != null) original.putString("deployer$id", id.toString());
        return original;
    }

    @Override
    public @Nullable PanelConnection<?> deployer$getLinkMode() {
        return deployer$id;
    }

    @Override
    public void deployer$setLinkMode(@Nullable PanelConnection<?> rl) {
        deployer$id = rl;
    }
}
