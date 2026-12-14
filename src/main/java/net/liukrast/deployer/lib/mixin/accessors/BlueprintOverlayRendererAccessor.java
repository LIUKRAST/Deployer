package net.liukrast.deployer.lib.mixin.accessors;

import com.simibubi.create.content.equipment.blueprint.BlueprintOverlayRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(value = BlueprintOverlayRenderer.class, remap = false)
public interface BlueprintOverlayRendererAccessor {
    @Accessor("results")
    static List<ItemStack> getResults() {
        throw new AssertionError();
    }

    @Accessor("active")
    static boolean isActive() {
        throw new AssertionError();
    }
}
