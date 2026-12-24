package net.liukrast.deployer.lib.registry;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;
import net.liukrast.deployer.lib.Deployer;
import net.liukrast.deployer.lib.logistics.board.connection.LinkValuesDisplaySource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public class DeployerDisplaySources {
    private DeployerDisplaySources() {}

    private static final DeferredRegister<DisplaySource> REGISTER = DeferredRegister.create(CreateRegistries.DISPLAY_SOURCE, Deployer.CONSTANTS.getModId());

    public static final DeferredHolder<DisplaySource, LinkValuesDisplaySource> LINK_VALUES = REGISTER.register("link_values", LinkValuesDisplaySource::new);

    public static void register(IEventBus eventBus) {
        REGISTER.register(eventBus);
    }
}
