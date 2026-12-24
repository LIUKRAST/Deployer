package net.liukrast.deployer.lib.mixinExtensions;

import net.liukrast.deployer.lib.logistics.board.connection.LinkConnection;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.ApiStatus;

import java.util.Map;

@ApiStatus.Internal
public interface FPSBExtension {
    Map<BlockPos, LinkConnection> deployer$getSources();
}
