package net.liukrast.deployer.lib.registry;

import net.liukrast.deployer.lib.Deployer;
import net.liukrast.deployer.lib.logistics.board.PanelType;
import net.liukrast.deployer.lib.logistics.board.connection.PanelConnection;
import net.liukrast.deployer.lib.logistics.packager.StockInventoryType;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraftforge.registries.NewRegistryEvent;
import net.minecraftforge.registries.RegistryBuilder;

public class DeployerRegistries {
    private DeployerRegistries() {}
    public static final ResourceKey<Registry<PanelType<?>>> PANEL_KEY = ResourceKey.createRegistryKey(Deployer.CONSTANTS.id("panels"));
    public static final DeployerRegistry<PanelType<?>> PANEL = new DeployerRegistry<>(PANEL_KEY);

    public static final ResourceKey<Registry<PanelConnection<?>>> PANEL_CONNECTION_KEY = ResourceKey.createRegistryKey(Deployer.CONSTANTS.id("panel_connections"));
    public static final DeployerRegistry<PanelConnection<?>> PANEL_CONNECTION = new DeployerRegistry<>(PANEL_CONNECTION_KEY);

    public static final ResourceKey<Registry<StockInventoryType<?,?,?>>> STOCK_INVENTORY_KEY = ResourceKey.createRegistryKey(Deployer.CONSTANTS.id("stock_inventory"));
    public static final DeployerRegistry<StockInventoryType<?,?,?>> STOCK_INVENTORY = new DeployerRegistry<>(STOCK_INVENTORY_KEY);

    public static void init(NewRegistryEvent event) {
        PANEL.bind(event.create(new RegistryBuilder<PanelType<?>>().setName(PANEL_KEY.location())));
        PANEL_CONNECTION.bind(event.create(new RegistryBuilder<PanelConnection<?>>().setName(PANEL_CONNECTION_KEY.location()).setDefaultKey(Deployer.CONSTANTS.id("redstone"))));
        STOCK_INVENTORY.bind(event.create(new RegistryBuilder<StockInventoryType<?,?,?>>().setName(STOCK_INVENTORY_KEY.location())));
    }
}
