package net.liukrast.deployer.lib.mixin.accessors;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.gui.AllIcons;
import net.createmod.catnip.theme.Color;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = AllIcons.class, remap = false)
public interface AllIconsAccessor {

    @Accessor("iconX") int getIconX();
    @Accessor("iconY") int getIconY();

    @Invoker("vertex")
    void invokeVertex(VertexConsumer builder, Matrix4f matrix, Vec3 vec, Color rgb, float u, float v, int light);
}