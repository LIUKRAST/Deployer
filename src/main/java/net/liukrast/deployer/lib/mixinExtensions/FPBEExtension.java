package net.liukrast.deployer.lib.mixinExtensions;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;

@ApiStatus.Internal
public interface FPBEExtension {
    List<FactoryPanelBehaviour> deployer$getPanelsToDrop();
}
