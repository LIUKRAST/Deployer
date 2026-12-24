package net.liukrast.deployer.lib;

import net.liukrast.deployer.lib.client.Capes;
import net.liukrast.deployer.lib.client.ConnectionDrawer;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelConnection;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;
import net.createmod.catnip.config.ui.BaseConfigScreen;
import net.createmod.catnip.platform.CatnipServices;
import net.liukrast.deployer.lib.helper.ClientRegisterHelpers;
import net.liukrast.deployer.lib.logistics.board.connection.LinkSetupPacket;
import net.liukrast.deployer.lib.logistics.board.connection.PanelSpecialSetupPacket;
import net.liukrast.deployer.lib.logistics.board.renderer.ScrollPanelRenderer;
import net.liukrast.deployer.lib.logistics.board.renderer.PanelNameRenderer;
import net.liukrast.deployer.lib.logistics.board.renderer.StockPanelRenderer;
import net.liukrast.deployer.lib.registry.DeployerKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;


@Mod(value = "deployer", dist = Dist.CLIENT)
public class DeployerClient {

    public static FactoryPanelConnection SELECTED_CONNECTION = null;
    public static FactoryPanelPosition SELECTED_SOURCE = null;

    public DeployerClient(IEventBus eventBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, DeployerConfig.Client.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, (modContainer, parent) -> new BaseConfigScreen(parent, modContainer.getModId()));
        eventBus.register(this);
        eventBus.addListener(DeployerKeys::registerKeys);
        NeoForge.EVENT_BUS.addListener(this::clientPlayerNetworkLoggingOut);
        NeoForge.EVENT_BUS.addListener(this::onTickPost);
        NeoForge.EVENT_BUS.addListener(ConnectionDrawer::onInteraction);
        NeoForge.EVENT_BUS.addListener(ConnectionDrawer::tick);
        NeoForge.EVENT_BUS.addListener(ConnectionDrawer::render);
    }

    @SubscribeEvent
    private void fMLClientSetup(FMLClientSetupEvent event) {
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

    private void clientPlayerNetworkLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        Capes.clearTextures();
    }

    private static void setupSelected(boolean disconnect) {
        boolean panel = Minecraft.getInstance().level.getBlockEntity(SELECTED_SOURCE.pos()) instanceof FactoryPanelBlockEntity;
        CatnipServices.NETWORK.sendToServer(panel ? new PanelSpecialSetupPacket(SELECTED_SOURCE, SELECTED_CONNECTION.from, disconnect)
                : new LinkSetupPacket(SELECTED_SOURCE.pos(), SELECTED_CONNECTION.from.pos(), disconnect));
    }

    private void onTickPost(InputEvent.InteractionKeyMappingTriggered event) {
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
