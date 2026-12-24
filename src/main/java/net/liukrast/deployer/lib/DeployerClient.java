package net.liukrast.deployer.lib;

import net.liukrast.deployer.lib.network.Network;
import net.liukrast.deployer.lib.client.Capes;
import net.liukrast.deployer.lib.client.ConnectionDrawer;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelConnection;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;
import net.createmod.catnip.config.ui.BaseConfigScreen;
import net.liukrast.deployer.lib.helper.ClientRegisterHelpers;
import net.liukrast.deployer.lib.logistics.board.connection.LinkSetupPacket;
import net.liukrast.deployer.lib.logistics.board.connection.PanelSpecialSetupPacket;
import net.liukrast.deployer.lib.logistics.board.renderer.ScrollPanelRenderer;
import net.liukrast.deployer.lib.logistics.board.renderer.PanelNameRenderer;
import net.liukrast.deployer.lib.logistics.board.renderer.StockPanelRenderer;
import net.liukrast.deployer.lib.registry.DeployerKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.common.MinecraftForge;


public class DeployerClient {

    public static FactoryPanelConnection SELECTED_CONNECTION = null;
    public static FactoryPanelPosition SELECTED_SOURCE = null;

    private DeployerClient() {}

    static void init(IEventBus eventBus) {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, DeployerConfig.Client.SPEC);
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class, () -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> new BaseConfigScreen(parent, Deployer.CONSTANTS.getModId())));
        eventBus.addListener(DeployerClient::fMLClientSetup);
        eventBus.addListener(DeployerKeys::registerKeys);
        MinecraftForge.EVENT_BUS.addListener(DeployerClient::clientPlayerNetworkLoggingOut);
        MinecraftForge.EVENT_BUS.addListener(DeployerClient::onTickPost);
        MinecraftForge.EVENT_BUS.addListener(ConnectionDrawer::onInteraction);
        MinecraftForge.EVENT_BUS.addListener(ConnectionDrawer::tick);
        MinecraftForge.EVENT_BUS.addListener(ConnectionDrawer::render);
    }

    private static void fMLClientSetup(FMLClientSetupEvent event) {
        ClientRegisterHelpers.registerPanelTicker(ScrollPanelRenderer::tick);
        ClientRegisterHelpers.registerPanelTicker(StockPanelRenderer::tick);
        ClientRegisterHelpers.registerPanelTicker(PanelNameRenderer::tick);
        ClientRegisterHelpers.registerPanelRenderer(StockPanelRenderer::render);

        if(FMLEnvironment.production) return;
        /*var rs = RandomSource.create();
        for(int i = 0; i < 30; i++) {
            var opt =  BuiltInRegistries.ITEM.getRandom(rs);
            Item item = opt.map(Holder.Reference::value).orElse(Items.STONE);
            ClientRegisterHelpers.registerStockKeeperTab(a -> new KeeperTabScreen(a, Component.literal("Dev test"), item));
            ClientRegisterHelpers.registerRedstoneRequesterTab(null, (menu,type, data)-> new RequesterTabScreen<>(menu, Component.literal("Dev test"), item, type, data));
        }*/
    }

    private static void clientPlayerNetworkLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        Capes.clearTextures();
    }

    private static void setupSelected(boolean disconnect) {
        boolean panel = Minecraft.getInstance().level.getBlockEntity(SELECTED_SOURCE.pos()) instanceof FactoryPanelBlockEntity;
        Network.sendToServer(panel ? new PanelSpecialSetupPacket(SELECTED_SOURCE, SELECTED_CONNECTION.from, disconnect)
                : new LinkSetupPacket(SELECTED_SOURCE.pos(), SELECTED_CONNECTION.from.pos(), disconnect));
    }

    private static void onTickPost(InputEvent.InteractionKeyMappingTriggered event) {
        if(SELECTED_CONNECTION == null) return;
        assert Minecraft.getInstance().player != null;
        ItemStack handItem = Minecraft.getInstance().player.getItemInHand(event.getHand());
        if(!handItem.is(AllItems.WRENCH.get())) return;
        if(event.getKeyMapping() == Minecraft.getInstance().options.keyAttack) {
            event.setCanceled(true);
            setupSelected(true);
        } else if(event.getKeyMapping() == Minecraft.getInstance().options.keyUse) {
            event.setCanceled(true);
            setupSelected(false);
        }
    }
}
