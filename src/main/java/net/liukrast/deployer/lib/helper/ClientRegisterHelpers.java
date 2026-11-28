package net.liukrast.deployer.lib.helper;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.api.equipment.goggles.IHaveHoveringInformation;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorPackage;
import com.simibubi.create.content.logistics.box.PackageEntity;
import com.simibubi.create.content.logistics.redstoneRequester.RedstoneRequesterMenu;
import com.simibubi.create.content.logistics.stockTicker.StockKeeperRequestMenu;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import net.createmod.catnip.render.SuperByteBuffer;
import net.liukrast.deployer.lib.helper.client.PackageVisualExtension;
import net.liukrast.deployer.lib.logistics.board.AbstractPanelBehaviour;
import net.liukrast.deployer.lib.logistics.board.PanelType;
import net.liukrast.deployer.lib.logistics.board.connection.PanelConnection;
import net.liukrast.deployer.lib.logistics.board.screen.GaugeSlot;
import net.liukrast.deployer.lib.logistics.packager.StockInventoryType;
import net.liukrast.deployer.lib.logistics.packager.screen.KeeperSourceContext;
import net.liukrast.deployer.lib.logistics.packager.screen.KeeperTabScreen;
import net.liukrast.deployer.lib.logistics.packager.screen.RequesterTabScreen;
import net.liukrast.deployer.lib.logistics.stockTicker.GenericOrderContained;
import net.minecraft.client.renderer.MultiBufferSource;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import com.simibubi.create.content.logistics.redstoneRequester.RedstoneRequesterScreen;
import net.liukrast.deployer.lib.mixinExtensions.RRSExtension;
import oshi.util.tuples.Pair;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

public class ClientRegisterHelpers {
    /* HELPERS */
    public static void registerPackageRenderer4ChainConveyor(SuperByteBufferFactory renderer) {
        CHAIN_RENDERERS.add(renderer);
    }
    /**
     * Registers a renderer for custom packages flying as entities (for example thrown by a Frogport)
     */
    public static void registerPackageRenderer4Entity(EntityRenderer renderer) {
        ENTITY_RENDERERS.add(renderer);
    }
    /**
     * Registers a Flywheel visual for custom packages on chain conveyors
     */
    public static void registerPackageVisual4ChainConveyor(ChainConveyorFactory factory) {
        CHAIN_VISUALS.add(factory);
    }
    /**
     * Registers a Flywheel visual for package entities matching the predicate
     */
    public static void registerPackageVisual4Entity(EntityFactory.Simple factory, Predicate<PackageEntity> predicate) {
        registerPackageVisual4Entity(new EntityFactory() {
            @Override
            public PackageVisualExtension.Entity create(VisualizationContext context, PackageEntity entity, float partialTicks) {
                return factory.create(context, entity, partialTicks);
            }

            @Override
            public boolean validForPackage(PackageEntity box) {
                return predicate.test(box);
            }
        });
    }

    /**
     * Registers a Flywheel visual for package entities
     */
    public static void registerPackageVisual4Entity(EntityFactory factory) {
        ENTITY_VISUALS.add(factory);
    }
    /**
     * Registers how gauges of this type are drawn when used as an input of a factory gauge, in its screen
     */
    public static <A extends AbstractPanelBehaviour> void registerGaugeSlot(PanelType<A> type, PanelFactory<A> factory) {
        GAUGE_MAP.put(type, factory);
    }
    /**
     * Registers a Stock Keeper tab. The factory is called every time a Stock Keeper screen is opened
     */
    public static void registerStockKeeperTab(Function<KeeperSourceContext, KeeperTabScreen> screenFactory) {
        KEEPER_TABS.add(screenFactory);
    }
    /**
     * Registers a Stock Keeper tab that needs the Stock Keeper menu. These tabs only show in the Stock Keeper screen,
     * not in other screens that host tabs through {@link #getKeeperTabs()}
     * @deprecated Kept so that mods built against Deployer 0.1 keep working. Use {@link #registerStockKeeperTab(Function)}
     */
    @Deprecated(since = "1.0.1", forRemoval = true)
    public static void registerStockKeeperTab(BiFunction<KeeperSourceContext, StockKeeperRequestMenu, KeeperTabScreen> screenFactory) {
        MENU_KEEPER_TABS.add(screenFactory);
    }
    /**
     * Registers a Redstone Requester tab for a stock inventory type
     */
    public static <V> void registerRedstoneRequesterTab(StockInventoryType<?, V, ?> type, RequesterFactory<V> factory) {
        REQUESTER_TABS.add(new RequesterBuilder<>(type, factory));
    }

    /**
     * Registers code run every client tick for the Deployer gauge the player is looking at
     */
    public static void registerPanelTicker(Consumer<AbstractPanelBehaviour> ticker) {
        PANEL_TICKERS.add(ticker);
    }

    /**
     * Registers a renderer called while every Deployer gauge is rendered
     */
    public static void registerPanelRenderer(PanelRenderer renderer) {
        PANEL_RENDERERS.add(renderer);
    }

    /**
     * Adds hovering information shown while the flag is true
     */
    public static void registerSpecialHovering(BooleanSupplier flag, IHaveHoveringInformation info) {
        SPECIAL_HOVERS.add(new Pair<>(flag, info));
    }

    /**
     * Adds goggle information shown while the flag is true
     */
    public static void registerSpecialGoggle(BooleanSupplier flag, IHaveGoggleInformation info) {
        registerSpecialHovering(flag, (IHaveHoveringInformation) info);
    }



    /* INTERNAL CONTAINERS */
    private static final Map<PanelType<?>, PanelFactory<?>> GAUGE_MAP = new HashMap<>();
    private static final List<SuperByteBufferFactory> CHAIN_RENDERERS = new ArrayList<>();
    private static final List<EntityRenderer> ENTITY_RENDERERS = new ArrayList<>();
    private static final List<ChainConveyorFactory> CHAIN_VISUALS = new ArrayList<>();
    private static final List<EntityFactory> ENTITY_VISUALS = new ArrayList<>();
    private static final List<Function<KeeperSourceContext, KeeperTabScreen>> KEEPER_TABS = new ArrayList<>();
    @SuppressWarnings("removal")
    private static final List<BiFunction<KeeperSourceContext, StockKeeperRequestMenu, KeeperTabScreen>> MENU_KEEPER_TABS = new ArrayList<>();
    private static final List<Consumer<AbstractPanelBehaviour>> PANEL_TICKERS = new ArrayList<>();
    private static final List<PanelRenderer> PANEL_RENDERERS = new ArrayList<>();
    private static final List<RequesterBuilder<?>> REQUESTER_TABS = new ArrayList<>();
    private static final List<Pair<BooleanSupplier, IHaveHoveringInformation>> SPECIAL_HOVERS = new ArrayList<>();

    private ClientRegisterHelpers() {}


    /* INTERNAL GETTERS */
    @SuppressWarnings("unchecked")
    private static <A extends AbstractPanelBehaviour> GaugeSlot<A> createSlot(
            PanelFactory<?> factory, A panel, PanelConnection<?> connection) {
        return ((PanelFactory<A>) factory).create(panel, connection);
    }

    @ApiStatus.Internal
    public static <A extends AbstractPanelBehaviour> GaugeSlot<A> getSlot(
            A panel, PanelConnection<?> connection) {
        if (panel == null) return null;
        PanelFactory<?> factory = GAUGE_MAP.get(panel.getPanelType());
        if(factory == null) return null;
        return createSlot(factory, panel, connection);
    }

    @ApiStatus.Internal
    public static Iterable<SuperByteBufferFactory> getChainRenderers() {
        return CHAIN_RENDERERS;
    }

    @ApiStatus.Internal
    public static Iterable<EntityRenderer> getEntityRenderers() {
        return ENTITY_RENDERERS;
    }

    @ApiStatus.Internal
    public static Stream<ChainConveyorFactory> getChainVisuals() {
        return CHAIN_VISUALS.stream();
    }

    @ApiStatus.Internal
    public static Stream<EntityFactory> getEntityVisuals() {
        return ENTITY_VISUALS.stream();
    }

    /**
     * @return The factories of every registered Stock Keeper tab, for screens that host them with their own {@link KeeperSourceContext}
     * */
    public static Stream<Function<KeeperSourceContext, KeeperTabScreen>> getKeeperTabs() {
        return KEEPER_TABS.stream();
    }

    /**
     * @return The tabs registered with the deprecated menu-based {@link #registerStockKeeperTab(BiFunction)}, for the Stock Keeper screen
     * */
    @ApiStatus.Internal
    public static Stream<BiFunction<KeeperSourceContext, StockKeeperRequestMenu, KeeperTabScreen>> getMenuKeeperTabs() {
        return MENU_KEEPER_TABS.stream();
    }

    @ApiStatus.Internal
    public static Iterable<Consumer<AbstractPanelBehaviour>> getPanelTickers() {
        return PANEL_TICKERS;
    }

    @ApiStatus.Internal
    public static Iterable<PanelRenderer> getPanelRenderers() {
        return PANEL_RENDERERS;
    }

    @ApiStatus.Internal
    public static Stream<RequesterBuilder<?>> getRequesterTabs() {
        return REQUESTER_TABS.stream();
    }

    @ApiStatus.Internal
    public static Iterable<Pair<BooleanSupplier, IHaveHoveringInformation>> getSpecialHovers() {
        return SPECIAL_HOVERS;
    }

    /* FUNCTIONAL INTERFACES */
    @FunctionalInterface
    public interface SuperByteBufferFactory {
        SuperByteBuffer[] create(ChainConveyorBlockEntity be, ChainConveyorPackage box, float partialTicks);
    }

    @FunctionalInterface
    public interface EntityRenderer {
        void render(PackageEntity entity, float yaw, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light);
    }

    @FunctionalInterface
    public interface ChainConveyorFactory {
        PackageVisualExtension.ChainConveyor create(VisualizationContext context, ChainConveyorBlockEntity be, float partialTicks);
    }

    @FunctionalInterface
    public interface EntityFactory {
        PackageVisualExtension.Entity create(VisualizationContext context, PackageEntity entity, float partialTicks);
        default boolean validForPackage(PackageEntity box) {
            return true;
        }

        interface Simple {
            PackageVisualExtension.Entity create(VisualizationContext context, PackageEntity entity, float partialTicks);
        }
    }

    @FunctionalInterface
    public interface PanelRenderer {
        void render(AbstractPanelBehaviour apb, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay);
    }

    @FunctionalInterface
    public interface PanelFactory<A extends AbstractPanelBehaviour> {
        GaugeSlot<A> create(A panel, PanelConnection<?> connection);
    }

    public record RequesterBuilder<V>(StockInventoryType<?,V,?> type, RequesterFactory<V> factory) {}

    @FunctionalInterface
    public interface RequesterFactory<V> {
        RequesterTabScreen<V> create(RedstoneRequesterMenu menu, StockInventoryType<?, V, ?> type, GenericOrderContained<V> orderData);
    }

    /**
     * @return the Deployer tab currently open in a redstone requester screen, or {@code null} when the default tab is shown
     */
    @Nullable
    public static RequesterTabScreen<?> getSelectedRequesterTab(RedstoneRequesterScreen screen) {
        return ((RRSExtension) screen).deployer$getTab();
    }
}
