package com.adibarra.enchanttweaker.mixin.server.tweak;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description scale and cap librarian enchanted book prices
 * @environment server
 */
@Mixin(
    targets = "net.minecraft.village.TradeOffers$EnchantBookFactory")
public abstract class BookPriceMixin {

    /**
     * scales the price after treasure doubling and caps it before the vanilla 64
     * check
     */
    @ModifyVariable(
        method = "create(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/random/Random;)Lnet/minecraft/village/TradeOffer;",
        at = @At(
            value = "LOAD",
            ordinal = 1),
        index = 5)
    private int enchanttweaker$bookPrice$scale(int price) {
        if (!ETConfig.enabled("book_price_enabled"))
            return price;
        return Math.clamp(Math.round(price * ETConfig.getOrDefault("book_price_multiplier", 1.0)), 1,
            ETConfig.getOrDefault("book_price_max", 64));
    }
}
