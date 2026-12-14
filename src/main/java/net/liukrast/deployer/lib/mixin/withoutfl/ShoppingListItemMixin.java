package net.liukrast.deployer.lib.mixin.withoutfl;

import com.simibubi.create.content.logistics.tableCloth.ShoppingListItem;
import net.liukrast.deployer.lib.logistics.tableCloth.GenericShops;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ShoppingListItem.class)
public class ShoppingListItemMixin {
    @Inject(method = "appendHoverText", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;empty()Lnet/minecraft/network/chat/MutableComponent;", ordinal = 0), remap = true)
    private void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag, CallbackInfo ci) {
        if(level == null) return;
        var baked = GenericShops.bake(ShoppingListItem.getList(stack), level, null);
        for(Component line : GenericShops.describeBaked(baked))
            tooltipComponents.add(line.copy().withStyle(ChatFormatting.GRAY));
    }
}
