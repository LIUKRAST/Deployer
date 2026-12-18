package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.schematics.SchematicExport;
import net.liukrast.deployer.lib.helper.SchematicLinks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

import java.nio.file.Path;

@Mixin(value = SchematicExport.class, remap = false)
public class SchematicExportMixin {
    @WrapMethod(method = "saveSchematic")
    private static SchematicExport.SchematicExportResult deployer$saveLinksRelative(Path dir, String fileName, boolean overwrite, Level level, BlockPos first, BlockPos second, Operation<SchematicExport.SchematicExportResult> original) {
        SchematicLinks.saving(true);
        try {
            return original.call(dir, fileName, overwrite, level, first, second);
        } finally {
            SchematicLinks.saving(false);
        }
    }
}
