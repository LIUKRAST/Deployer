package net.liukrast.deployer.lib.logistics.board.renderer;

import com.simibubi.create.CreateClient;
import com.simibubi.create.foundation.utility.CreateLang;
import net.liukrast.deployer.lib.DeployerClient;
import net.liukrast.deployer.lib.logistics.board.AbstractPanelBehaviour;
import net.liukrast.deployer.lib.logistics.board.RenderFilterSlot;
import net.liukrast.deployer.lib.logistics.board.ScrollPanelBehaviour;
import net.liukrast.deployer.lib.logistics.board.StockPanelBehaviour;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.List;

@ApiStatus.Internal
public class PanelNameRenderer {
    public static void tick(AbstractPanelBehaviour behaviour) {
        if (behaviour instanceof ScrollPanelBehaviour scroll && scroll.hasValueBox())
            return;
        if (behaviour instanceof StockPanelBehaviour)
            return;
        if (behaviour instanceof RenderFilterSlot slot && slot.renderSlot())
            return;
        if (DeployerClient.SELECTED_CONNECTION != null)
            return;
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.hitResult instanceof BlockHitResult target) || !behaviour.testHit(target.getLocation()))
            return;

        List<MutableComponent> tip = new ArrayList<>();
        tip.add(behaviour.getPanelName().copy());
        behaviour.addHoverInformation(tip);
        tip.add(CreateLang.translateDirect("factory_panel.click_to_configure"));
        CreateClient.VALUE_SETTINGS_HANDLER.showHoverTip(tip);
    }
}
