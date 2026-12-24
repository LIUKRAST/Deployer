package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelSupportBehaviour;
import com.simibubi.create.foundation.blockEntity.CachedRenderBBBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.liukrast.deployer.lib.logistics.board.connection.LinkConnections;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CachedRenderBBBlockEntity.class, remap = false)
public class CachedRenderBBBlockEntityMixin {
    @ModifyReturnValue(method = "getRenderBoundingBox", at = @At("RETURN"))
    private AABB deployer$includeLinkConnections(AABB original) {
        if(!((Object) this instanceof SmartBlockEntity smart)) return original;
        FactoryPanelSupportBehaviour link = smart.getBehaviour(FactoryPanelSupportBehaviour.TYPE);
        return link == null || LinkConnections.sourcesOf(link).isEmpty() ? original : original.inflate(16);
    }
}
