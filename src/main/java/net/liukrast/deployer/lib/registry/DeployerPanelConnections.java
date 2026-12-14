package net.liukrast.deployer.lib.registry;

import net.liukrast.deployer.lib.Deployer;
import net.liukrast.deployer.lib.logistics.board.connection.ConnectionLine;
import net.liukrast.deployer.lib.logistics.board.connection.PanelConnection;
import net.liukrast.deployer.lib.logistics.board.connection.StockConnection;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import org.jetbrains.annotations.ApiStatus;

/**
 * Defines all the default connections. You can obviously register your own
 * */
public class DeployerPanelConnections {
    private DeployerPanelConnections() {}
    private static final DeferredRegister<PanelConnection<?>> REGISTER = DeferredRegister.create(DeployerRegistries.PANEL_CONNECTION_KEY, Deployer.CONSTANTS.getModId());

    public static final RegistryObject<PanelConnection<StockConnection<?>>> STOCK_CONNECTION = REGISTER.register("stock_connection", () -> new PanelConnection<>(ConnectionLine.createStatic(0x888898, false, true)));
    public static final RegistryObject<PanelConnection<Boolean>> REDSTONE = REGISTER.register("redstone", () -> new PanelConnection<>(bl -> ConnectionLine.pack(bl ? 0xEF0000 : 0x580101)));
    public static final RegistryObject<PanelConnection<Float>> NUMBERS = REGISTER.register("numbers", () -> new PanelConnection<>(ConnectionLine.createStatic(0x4572e3, false, true)));
    public static final RegistryObject<PanelConnection<String>> STRING = REGISTER.register("string", () -> new PanelConnection<>(ConnectionLine.createStatic(0xFFFFFF, true, false)));
    @ApiStatus.Internal
    public static void register(IEventBus eventBus) {
        REGISTER.register(eventBus);
    }
}
