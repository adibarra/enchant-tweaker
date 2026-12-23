package com.adibarra.enchanttweaker.mixin.server.tweak;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MiningToolItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description remove extra self-damage from axes when used as a weapon
 * @environment server
 */
@Mixin(
    value = MiningToolItem.class)
public abstract class AxesNotToolsMixin {

    @ModifyExpressionValue(
        method = "postDamageEntity(Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/entity/LivingEntity;)V",
        at = @At(
            ordinal = 0,
            value = "CONSTANT",
            args = "intValue=2"))
    private int enchanttweaker$axesNotTools$modifySelfDamage(int orig, @Local(
        argsOnly = true,
        ordinal = 0) ItemStack stack) {
        if (!ETConfig.enabled("axes_not_tools"))
            return orig;
        boolean isAxe = stack.getItem() instanceof AxeItem;
        return isAxe ? 1 : orig;
    }
}
