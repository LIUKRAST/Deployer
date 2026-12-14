package net.liukrast.deployer.lib.mixin.withoutfl;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.logistics.packager.IdentifiedInventory;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.content.logistics.stockTicker.PackageOrder;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.simibubi.create.content.logistics.stockTicker.StockTickerInteractionHandler;
import com.simibubi.create.content.logistics.tableCloth.ShoppingListItem.ShoppingList;
import com.simibubi.create.foundation.utility.CreateLang;
import net.liukrast.deployer.lib.logistics.packager.StockInventoryType;
import net.liukrast.deployer.lib.logistics.stockTicker.GenericOrderContained;
import net.liukrast.deployer.lib.logistics.tableCloth.GenericShops;
import net.liukrast.deployer.lib.mixinExtensions.STBEExtension;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(value = StockTickerInteractionHandler.class, remap = false)
public class StockTickerInteractionHandlerMixin {
    @Inject(method = "interactWithShop", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/logistics/stockTicker/StockTickerBlockEntity;getAccurateSummary()Lcom/simibubi/create/content/logistics/packager/InventorySummary;", shift = At.Shift.AFTER), cancellable = true)
    private static void interactWithShop(Player player, Level level, BlockPos targetPos, ItemStack mainHandItem, CallbackInfo ci, @Local StockTickerBlockEntity tickerBE, @Local ShoppingList list, @Share("deployer$orders") LocalRef<Map<StockInventoryType<?,?,?>, GenericOrderContained<?>>> orders) {
        var baked = GenericShops.bake(list, level, null);
        orders.set(GenericShops.toOrders(baked));
        if(GenericShops.inStock(tickerBE, baked)) return;
        AllSoundEvents.DENY.playOnServer(level, player.blockPosition());
        CreateLang.translate("stock_keeper.stock_level_too_low")
                .style(ChatFormatting.RED)
                .sendStatus(player);
        ci.cancel();
    }

    @WrapOperation(method = "interactWithShop", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/logistics/stockTicker/StockTickerBlockEntity;broadcastPackageRequest(Lcom/simibubi/create/content/logistics/packagerLink/LogisticallyLinkedBehaviour$RequestType;Lcom/simibubi/create/content/logistics/stockTicker/PackageOrder;Lcom/simibubi/create/content/logistics/packager/IdentifiedInventory;Ljava/lang/String;)Z"))
    private static boolean interactWithShop(StockTickerBlockEntity instance, LogisticallyLinkedBehaviour.RequestType type, PackageOrder order, IdentifiedInventory ignoredHandler, String address, Operation<Boolean> original, @Share("deployer$orders") LocalRef<Map<StockInventoryType<?,?,?>, GenericOrderContained<?>>> orders) {
        var genericOrders = orders.get();
        if(genericOrders == null || genericOrders.isEmpty()) return original.call(instance, type, order, ignoredHandler, address);
        return ((STBEExtension) instance).deployer$broadcastAllPackageRequest(PackageOrderWithCrafts.simple(order.stacks()), type, genericOrders, address);
    }

    @ModifyExpressionValue(method = "interactWithShop", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/logistics/stockTicker/PackageOrder;isEmpty()Z"))
    private static boolean interactWithShop(boolean original, @Share("deployer$orders") LocalRef<Map<StockInventoryType<?,?,?>, GenericOrderContained<?>>> orders) {
        var genericOrders = orders.get();
        return original && (genericOrders == null || genericOrders.isEmpty());
    }
}
