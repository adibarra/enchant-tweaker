package com.adibarra.enchanttweaker.mixin.server.tweak;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.VillagerTrade;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.utils.ADUtils;

/**
 * @description keep trades that always give a disabled enchantment from being
 *              offered
 * @environment server
 */
@Mixin(
    value = VillagerTrade.class)
public abstract class DisableEnchantmentsTradeMixin {

    @ModifyReturnValue(
        method = "getOffer(Lnet/minecraft/world/level/storage/loot/LootContext;)Lnet/minecraft/world/item/trading/MerchantOffer;",
        at = @At("RETURN"))
    private @Nullable MerchantOffer enchanttweaker$disableEnchantments$skipOffer(@Nullable MerchantOffer offer) {
        if (offer == null || EnchantmentHelper.getEnchantmentsForCrafting(offer.getResult()).keySet().stream()
            .noneMatch(enchantment -> ADUtils.isDisabled(enchantment.value())))
            return offer;
        return null;
    }
}
