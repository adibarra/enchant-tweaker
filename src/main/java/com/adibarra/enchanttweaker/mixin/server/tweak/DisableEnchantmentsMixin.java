package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.utils.ADUtils;

/**
 * @description prevent specific enchantments from appearing in enchanting
 *              tables, loot, trades, and anvils
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class DisableEnchantmentsMixin {

    @Unique
    private boolean enchanttweaker$isDisabled() {
        return ADUtils.containsEnchantment(ADUtils.disabledEnchantments(), (Enchantment) (Object) this);
    }

    @Inject(
        method = "isAvailableForRandomSelection()Z",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$disableEnchantments$blockRandomSelection(CallbackInfoReturnable<Boolean> cir) {
        if (enchanttweaker$isDisabled())
            cir.setReturnValue(false);
    }

    @Inject(
        method = "isAvailableForEnchantedBookOffer()Z",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$disableEnchantments$blockBookOffer(CallbackInfoReturnable<Boolean> cir) {
        if (enchanttweaker$isDisabled())
            cir.setReturnValue(false);
    }

    @Inject(
        method = "getMaxLevel()I",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$disableEnchantments$blockMaxLevel(CallbackInfoReturnable<Integer> cir) {
        if (enchanttweaker$isDisabled())
            cir.setReturnValue(0);
    }
}
