package com.adibarra.enchanttweaker.mixin.server.tweak;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.enchantment.ThornsEnchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description disable thorns enchant armor self-damage backlash
 * @environment server
 */
@Mixin(
    value = ThornsEnchantment.class)
public abstract class NoThornsBacklashMixin {
    @ModifyExpressionValue(
        method = "onUserDamaged(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/entity/Entity;I)V",
        at = @At(
            ordinal = 0,
            value = "CONSTANT",
            args = "intValue=2"))
    private int enchanttweaker$noThornsBacklash$noBacklash(int orig) {
        if (!ETConfig.enabled("no_thorns_backlash"))
            return orig;
        return 0;
    }
}
