package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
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

    /** a maximum of 0 keeps it out of enchanting tables and enchanted gear */
    @Inject(
        method = "getMaxLevel()I",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$disableEnchantments$blockMaxLevel(CallbackInfoReturnable<Integer> cir) {
        if (ADUtils.isDisabled((Enchantment) (Object) this))
            cir.setReturnValue(0);
    }
}
