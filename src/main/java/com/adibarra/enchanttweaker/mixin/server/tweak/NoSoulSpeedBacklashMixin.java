package com.adibarra.enchanttweaker.mixin.server.tweak;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description disable soul speed enchant armor self-damage backlash
 * @environment server
 */
@Mixin(
    value = LivingEntity.class)
public abstract class NoSoulSpeedBacklashMixin {
    @ModifyExpressionValue(
        method = "addSoulSpeedBoostIfNeeded()V",
        at = @At(
            ordinal = 0,
            value = "CONSTANT",
            args = "intValue=1"))
    private int enchanttweaker$noSoulSpeedBacklash$noBacklash(int orig) {
        if (!ETConfig.enabled("no_soul_speed_backlash"))
            return orig;
        return 0;
    }
}
