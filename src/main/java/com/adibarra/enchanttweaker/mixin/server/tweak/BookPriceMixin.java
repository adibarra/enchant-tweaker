package com.adibarra.enchanttweaker.mixin.server.tweak;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.TradeCost;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description scale and cap librarian enchanted book prices
 * @environment server
 */
@Mixin(
    value = VillagerTrade.class)
public abstract class BookPriceMixin {

    /**
     * scales the price after treasure doubling and caps it before the vanilla 64
     * check
     */
    @WrapOperation(
        method = "getOffer(Lnet/minecraft/world/level/storage/loot/LootContext;)Lnet/minecraft/world/item/trading/MerchantOffer;",
        at = @At(
            ordinal = 0,
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/trading/TradeCost;toItemCost(Lnet/minecraft/world/level/storage/loot/LootContext;I)Lnet/minecraft/world/item/trading/ItemCost;"))
    private ItemCost enchanttweaker$bookPrice$scale(TradeCost wants, LootContext context, int extraCost,
        Operation<ItemCost> original, @Local ItemStack result) {
        if (!ETConfig.enabled("book_price_enabled") || !result.is(Items.ENCHANTED_BOOK)
            || !(context.getOptionalParameter(LootContextParams.THIS_ENTITY) instanceof Villager villager)
            || !villager.getVillagerData().profession().is(VillagerProfession.LIBRARIAN))
            return original.call(wants, context, extraCost);
        int price = wants.count().getInt(context) + extraCost;
        int scaled = Math.clamp(Math.round(price * ETConfig.getOrDefault("book_price_multiplier", 1.0)), 1,
            ETConfig.getOrDefault("book_price_max", 64));
        return new ItemCost(wants.item(), scaled, wants.components());
    }
}
