package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelConnection;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;
import net.liukrast.deployer.lib.logistics.board.connection.ConnectionPath;
import net.liukrast.deployer.lib.logistics.board.connection.PanelConnection;
import net.liukrast.deployer.lib.mixinExtensions.FPCExtension;
import net.liukrast.deployer.lib.registry.DeployerRegistries;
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

@Mixin(FactoryPanelConnection.class)
public class FactoryPanelConnectionMixin implements FPCExtension {
    @Shadow public int arrowBendMode;

    @Unique private PanelConnection<?> deployer$id;
    @Unique private List<Direction> deployer$drawnPath = List.of();

    @ModifyExpressionValue(
            method = "<clinit>",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;create(Ljava/util/function/Function;)Lcom/mojang/serialization/Codec;"
            )
    )
    private static Codec<FactoryPanelConnection> clinit(Codec<FactoryPanelConnection> original) {
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<FactoryPanelConnection, T>> decode(DynamicOps<T> ops, T input) {
                return original.decode(ops, input).flatMap(pair -> {
                    FactoryPanelConnection connection = pair.getFirst();
                    ops.get(input, "deployer$id").result().flatMap(nodeID -> ResourceLocation.CODEC.parse(ops, nodeID).result())
                            .ifPresent(rl -> ((FPCExtension)connection).deployer$setLinkMode(DeployerRegistries.PANEL_CONNECTION.get(rl)));
                    ops.get(input, "deployer$path").result().flatMap(path -> ConnectionPath.CODEC.parse(ops, path).result())
                            .ifPresent(((FPCExtension)connection)::deployer$setDrawnPath);
                    return DataResult.success(pair);
                });
            }

            @Override
            public <T> DataResult<T> encode(FactoryPanelConnection input, DynamicOps<T> ops, T prefix) {
                return original.encode(input, ops, prefix).flatMap(encodeBase -> {
                    var conn = ((FPCExtension)input).deployer$getLinkMode();
                    ResourceLocation id = conn == null ? null : DeployerRegistries.PANEL_CONNECTION.getKey(conn);
                    DataResult<T> result = DataResult.success(encodeBase);
                    if(id != null) result = ResourceLocation.CODEC.encode(id, ops, ops.empty())
                            .flatMap(idElement -> ops.mergeToMap(encodeBase, ops.createString("deployer$id"), idElement));
                    var path = ((FPCExtension)input).deployer$getDrawnPath();
                    if(path.isEmpty()) return result;
                    return result.flatMap(base -> ConnectionPath.CODEC.encodeStart(ops, path)
                            .flatMap(pathElement -> ops.mergeToMap(base, ops.createString("deployer$path"), pathElement)));
                });
            }
        };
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
