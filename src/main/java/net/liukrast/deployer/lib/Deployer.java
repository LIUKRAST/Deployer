package net.liukrast.deployer.lib;

import com.simibubi.create.AllCreativeModeTabs;
import net.liukrast.deployer.lib.compat.fluidlogistics.FluidLogisticsCompat;
import net.liukrast.deployer.lib.helper.Constants;
import net.liukrast.deployer.lib.logistics.board.PanelUpdateQueue;
import net.liukrast.deployer.lib.logistics.fluid.FluidAssociation;
import net.liukrast.deployer.lib.logistics.fluid.FluidAssociations;
import net.liukrast.deployer.lib.registry.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.registries.DataPackRegistryEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.registries.NewRegistryEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;

@Mod("deployer")
public class Deployer {

    public static boolean PSIC_INSTALLED;

    public static final Constants CONSTANTS = Constants.of("deployer");

    public Deployer() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.register(this);
        MinecraftForge.EVENT_BUS.addListener(this::loadLevel);
        MinecraftForge.EVENT_BUS.addListener(PanelUpdateQueue::levelTickPost);
        MinecraftForge.EVENT_BUS.addListener(PanelUpdateQueue::levelUnload);
        MinecraftForge.EVENT_BUS.addListener(PanelUpdateQueue::neighborNotify);
        MinecraftForge.EVENT_BUS.addListener(PanelUpdateQueue::vanillaGameEvent);
        bus.addListener((DataPackRegistryEvent.NewRegistry event) ->
                event.dataPackRegistry(FluidAssociations.REGISTRY, FluidAssociation.CODEC, FluidAssociation.CODEC));
        DeployerPanelConnections.register(bus);
        DeployerDisplaySources.register(bus);
        DeployerDataComponentTypes.register(bus);
        DeployerItems.register(bus);
        DeployerPartialModels.init();
        DeployerPackets.register();
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, DeployerConfig.Server.SPEC);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DeployerClient.init(bus));

        if(ModList.get().isLoaded("psic_compat")) PSIC_INSTALLED = true;
        if(ModList.get().isLoaded("fluidlogistics")) FluidLogisticsCompat.FLUID_LOGISTICS_INSTALLED = true;
    }

    /* MOD BUS EVENTS */
    @SubscribeEvent
    public void newRegistry(NewRegistryEvent event) {
        DeployerRegistries.init(event);
    }

    @SubscribeEvent
    public void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if(event.getTab() == AllCreativeModeTabs.BASE_CREATIVE_TAB.get()) event.accept(DeployerItems.CONNECTION_BRUSH.get());
    }

    /* FORGE EVENTS */
    private void loadLevel(LevelEvent.Load event) {
        DeployerExtraPanelConnections.register();
    }
}
