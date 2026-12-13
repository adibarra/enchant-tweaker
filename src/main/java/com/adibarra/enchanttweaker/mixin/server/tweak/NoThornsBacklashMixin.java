package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.enchantment.ThornsEnchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description disable thorns enchant armor self-damage backlash
 * @environment server
 */
@Mixin(
    value = ThornsEnchantment.class)
public abstract class NoThornsBacklashMixin {
    @ModifyConstant(
        method = "onUserDamaged(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/entity/Entity;I)V",
        constant = @Constant(
            intValue = 2,
            ordinal = 0))
    private int enchanttweaker$noThornsBacklash$noBacklash(int orig) {
        if (!ETConfig.enabled("no_thorns_backlash"))
            return orig;
        return 0;
    }
}
