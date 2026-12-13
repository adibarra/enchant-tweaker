package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description disable soul speed enchant armor self-damage backlash
 * @environment server
 */
@Mixin(
    value = LivingEntity.class)
public abstract class NoSoulSpeedBacklashMixin {

    @SuppressWarnings("SameReturnValue")
    @ModifyConstant(
        method = "addSoulSpeedBoostIfNeeded()V",
        constant = @Constant(
            intValue = 1,
            ordinal = 0))
    private int enchanttweaker$noSoulSpeedBacklash$noBacklash(int orig) {
        if (!ETConfig.enabled("no_soul_speed_backlash"))
            return orig;
        return 0;
    }
}
