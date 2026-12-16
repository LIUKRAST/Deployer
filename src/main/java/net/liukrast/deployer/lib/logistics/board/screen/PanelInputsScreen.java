package net.liukrast.deployer.lib.logistics.board.screen;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelConnection;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;
import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.widget.IconButton;
import net.createmod.catnip.platform.CatnipServices;
import net.liukrast.deployer.lib.logistics.board.AbstractPanelBehaviour;
import net.liukrast.deployer.lib.logistics.board.connection.PanelConnection;
import net.liukrast.deployer.lib.logistics.board.connection.PanelSpecialSetupPacket;
import net.liukrast.deployer.lib.mixinExtensions.FPCExtension;
import net.liukrast.deployer.lib.registry.DeployerRegistries;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@ApiStatus.Internal
public class PanelInputsScreen extends BasicPanelScreen<AbstractPanelBehaviour> {
    private static final int ROW_HEIGHT = 20;
    private static final int VISIBLE_ROWS = 6;

    private final List<Entry> entries = new ArrayList<>();
    private int scroll;

    private record Entry(FactoryPanelPosition from, Map<?, FactoryPanelConnection> source, Object key, ItemStack icon, Component name, Component type) {}

    public PanelInputsScreen(AbstractPanelBehaviour behaviour) {
        super(Component.translatable("deployer.gui.factory_panel.inputs_of", behaviour.getPanelName()), behaviour, false, false);
        collect();
    }

    private void collect() {
        entries.clear();
        ClientLevel level = minecraft != null ? minecraft.level : net.minecraft.client.Minecraft.getInstance().level;
        if(level == null) return;
        for(var entry : behaviour.targetedBy.entrySet()) {
            FactoryPanelBehaviour source = FactoryPanelBehaviour.at(level, entry.getKey());
            ItemStack icon;
            Component name;
            if(source instanceof AbstractPanelBehaviour panel) {
                icon = panel.getItem().getDefaultInstance();
                name = panel.getPanelName();
            } else if(source != null && !source.getFilter().isEmpty()) {
                icon = source.getFilter();
                name = source.getFilter().getHoverName();
            } else {
                icon = AllBlocks.FACTORY_GAUGE.asStack();
                name = AllBlocks.FACTORY_GAUGE.get().getName();
            }
            entries.add(new Entry(entry.getKey(), behaviour.targetedBy, entry.getKey(), icon, name, typeOf(entry.getValue())));
        }
        addBlocks(level, behaviour.targetedByLinks);
        addBlocks(level, behaviour.getTargetedByExtra());
        scroll = Math.max(0, Math.min(scroll, entries.size() - VISIBLE_ROWS));
    }

    private void addBlocks(ClientLevel level, Map<BlockPos, FactoryPanelConnection> map) {
        for(var entry : map.entrySet()) {
            BlockState state = level.getBlockState(entry.getKey());
            entries.add(new Entry(entry.getValue().from, map, entry.getKey(), new ItemStack(state.getBlock()), state.getBlock().getName(), typeOf(entry.getValue())));
        }
    }

    private static Component typeOf(FactoryPanelConnection connection) {
        PanelConnection<?> mode = ((FPCExtension) connection).deployer$getLinkMode();
        if(mode == null) return Component.empty();
        var id = DeployerRegistries.PANEL_CONNECTION.getKey(mode);
        if(id == null) return Component.empty();
        return Component.translatable("panel_connection." + id.getNamespace() + "." + id.getPath());
    }

    @Override
    public int getWindowWidth() {
        return 94;
    }

    @Override
    public int getWindowHeight() {
        return Math.max(1, Math.min(entries.size(), VISIBLE_ROWS)) * ROW_HEIGHT + 6;
    }

    @Override
    protected void init() {
        super.init();
        clearWidgets();
        nameBox = null;
        int x = guiLeft;
        int y = guiTop;

        IconButton backButton = new IconButton(x + windowWidth - 25, y + windowHeight - 24, AllIcons.I_CONFIG_BACK);
        backButton.withCallback(() -> {
            assert minecraft != null;
            minecraft.setScreen(null);
            behaviour.displayScreen(minecraft.player);
        });
        backButton.setToolTip(Component.translatable("deployer.gui.factory_panel.back"));
        addRenderableWidget(backButton);

        for(int row = 0; row < VISIBLE_ROWS && scroll + row < entries.size(); row++) {
            Entry entry = entries.get(scroll + row);
            IconButton remove = new IconButton(x + windowWidth - 30, y + 19 + row * ROW_HEIGHT, AllIcons.I_TRASH);
            remove.withCallback(() -> disconnect(entry));
            remove.setToolTip(Component.translatable("deployer.gui.factory_panel.disconnect_input"));
            addRenderableWidget(remove);
        }
    }

    private void disconnect(Entry entry) {
        CatnipServices.NETWORK.sendToServer(new PanelSpecialSetupPacket(behaviour.getPanelPosition(), entry.from(), true));
        entry.source().remove(entry.key());
        collect();
        rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int max = Math.max(0, entries.size() - VISIBLE_ROWS);
        int next = Math.max(0, Math.min(max, scroll - (int) Math.signum(scrollY)));
        if(next != scroll) {
            scroll = next;
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void renderWindow(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.renderWindow(graphics, mouseX, mouseY, partialTicks);
        int x = guiLeft;
        int y = guiTop;
        graphics.drawString(font, title, x + (windowWidth - font.width(title)) / 2, y + 4, 0x3D3C48, false);

        if(entries.isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable("deployer.gui.factory_panel.no_inputs"), x + windowWidth / 2, y + 25, 0xFFFFFF);
            return;
        }

        int textWidth = windowWidth - 64;
        for(int row = 0; row < VISIBLE_ROWS && scroll + row < entries.size(); row++) {
            Entry entry = entries.get(scroll + row);
            int rowY = y + 19 + row * ROW_HEIGHT;
            graphics.renderItem(entry.icon(), x + 8, rowY + 1);
            graphics.drawString(font, font.substrByWidth(entry.name(), textWidth).getString(), x + 28, rowY + 1, 0xFFFFFF);
            graphics.drawString(font, font.substrByWidth(entry.type(), textWidth).getString(), x + 28, rowY + 10, 0xAAAAAA);
        }
        if(scroll > 0)
            graphics.drawCenteredString(font, "▲", x + windowWidth / 2, y + 12, 0xFFFFFF);
        if(scroll + VISIBLE_ROWS < entries.size())
            graphics.drawCenteredString(font, "▼", x + windowWidth / 2, y + 19 + VISIBLE_ROWS * ROW_HEIGHT - 4, 0xFFFFFF);
    }
}
