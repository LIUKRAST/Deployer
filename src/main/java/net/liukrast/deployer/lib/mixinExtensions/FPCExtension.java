package net.liukrast.deployer.lib.mixinExtensions;

import org.jetbrains.annotations.ApiStatus;
import net.liukrast.deployer.lib.logistics.board.connection.PanelConnection;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

import java.util.List;

@ApiStatus.Internal
public interface FPCExtension {
    void deployer$setLinkMode(@Nullable PanelConnection<?> conn);
    @Nullable PanelConnection<?> deployer$getLinkMode();
    void deployer$setDrawnPath(List<Direction> path);
    List<Direction> deployer$getDrawnPath();
}
