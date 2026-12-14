package net.liukrast.deployer.lib.mixin;

import com.simibubi.create.content.logistics.box.PackageEntity;
import net.liukrast.deployer.lib.helper.client.DeployerGoggleInformation;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = PackageEntity.class, remap = false)
public class PackageEntityMixin implements DeployerGoggleInformation {
}
