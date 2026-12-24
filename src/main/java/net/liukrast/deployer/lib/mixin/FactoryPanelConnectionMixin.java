package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelConnection;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;
import net.liukrast.deployer.lib.logistics.board.connection.ConnectionPath;
import net.liukrast.deployer.lib.logistics.board.connection.PanelConnection;
import net.liukrast.deployer.lib.mixinExtensions.FPCExtension;
import net.liukrast.deployer.lib.registry.DeployerRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = FactoryPanelConnection.class, remap = false)
public class FactoryPanelConnectionMixin implements FPCExtension {
    @Shadow public int arrowBendMode;

    @Unique private PanelConnection<?> deployer$id;
    @Unique private List<Direction> deployer$drawnPath = List.of();

    @ModifyReturnValue(method = "read", at = @At("RETURN"))
    private static FactoryPanelConnection read(FactoryPanelConnection original, @Local(argsOnly = true) CompoundTag nbt) {
        if(nbt.contains("deployer$id")) {
            ResourceLocation rl = ResourceLocation.tryParse(nbt.getString("deployer$id"));
            if(rl != null) ((FPCExtension)original).deployer$setLinkMode(DeployerRegistries.PANEL_CONNECTION.get(rl));
        }
        if(nbt.contains("deployer$path"))
            ConnectionPath.decode(nbt.getString("deployer$path")).result().ifPresent(((FPCExtension)original)::deployer$setDrawnPath);
        return original;
    }

    @ModifyReturnValue(method = "write", at = @At("RETURN"))
    private CompoundTag write(CompoundTag original) {
        var conn = deployer$getLinkMode();
        ResourceLocation id = conn == null ? null : DeployerRegistries.PANEL_CONNECTION.getKey(conn);
        if(id != null) original.putString("deployer$id", id.toString());
        if(!deployer$drawnPath.isEmpty()) original.putString("deployer$path", ConnectionPath.encode(deployer$drawnPath));
        return original;
    }

    // Cycling the arrows with the wrench locks arrowBendMode, which drops the drawn path
    @Inject(method = "getPath", at = @At("HEAD"), cancellable = true)
    private void deployer$useDrawnPath(Level level, BlockState state, FactoryPanelPosition to, CallbackInfoReturnable<List<Direction>> cir) {
        if(arrowBendMode != -1 || deployer$drawnPath.isEmpty()) return;
        if(ConnectionPath.matches(deployer$drawnPath, FactoryPanelConnection.class.cast(this), state, to)) cir.setReturnValue(deployer$drawnPath);
    }

    @Override
    public void deployer$setDrawnPath(List<Direction> path) {
        deployer$drawnPath = path;
    }

    @Override
    public List<Direction> deployer$getDrawnPath() {
        return deployer$drawnPath;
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
