package net.liukrast.deployer.lib.mixin.accessors;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelConnectionHandler;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelSupportBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = FactoryPanelConnectionHandler.class, remap = false)
public interface FactoryPanelConnectionHandlerAccessor {
    @Invoker("checkForIssues")
    static String deployer$checkForIssues(FactoryPanelBehaviour from, FactoryPanelBehaviour to) {
        throw new AssertionError("Mixin injection failed");
    }

    @Invoker("checkForIssues")
    static String deployer$checkForIssues(FactoryPanelBehaviour from, FactoryPanelSupportBehaviour to) {
        throw new AssertionError("Mixin injection failed");
    }
}
