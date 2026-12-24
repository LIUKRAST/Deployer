package net.liukrast.deployer.lib.logistics.board.connection;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.ApiStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Shows the values of the links connected to a Display Link, one for each line
 */
@ApiStatus.Internal
public class LinkValuesDisplaySource extends DisplaySource {
    @Override
    public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
        Level level = context.level();
        var receiver = context.blockEntity().factoryPanelSupport;
        return LinkConnections.sourcesOf(receiver).values().stream().limit(stats.maxRows()).map(link -> {
            BlockPos source = link.connection().from.pos();
            PanelConnection<?> type = level.isLoaded(source) ? LinkConnections.typeOf(level, receiver, link.connection()) : null;
            return type == null ? Component.empty() : LinkConnections.read(level, source, type).map(LinkValuesDisplaySource::format).orElseGet(Component::empty);
        }).toList();
    }

    private static MutableComponent format(Object value) {
        if(value instanceof Boolean powered) return (powered ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF).copy();
        if(value instanceof Float number && Float.isFinite(number))
            return Component.literal(new BigDecimal(number.toString()).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString());
        return Component.literal(value.toString());
    }
}
