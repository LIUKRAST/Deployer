package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.schematics.SchematicPrinter;
import net.liukrast.deployer.lib.helper.SchematicLinks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = SchematicPrinter.class, remap = false)
public class SchematicPrinterMixin {
    @WrapMethod(method = "loadSchematic")
    private void deployer$placeLinks(ItemStack blueprint, Level originalWorld, boolean processNBT, Operation<Void> original) {
        SchematicLinks.placing(true);
        try {
            original.call(blueprint, originalWorld, processNBT);
        } finally {
            SchematicLinks.placing(false);
        }
    }
}
