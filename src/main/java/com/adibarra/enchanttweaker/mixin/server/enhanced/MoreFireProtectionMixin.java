package com.adibarra.enchanttweaker.mixin.server.enhanced;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ProtectionScaling;
import com.adibarra.utils.ADUtils;

/**
 * @description scale fire protection duration multiplicatively
 * @environment server
 */
@Mixin(
    value = LivingEntity.class)
public abstract class MoreFireProtectionMixin {

    @WrapOperation(
        method = "igniteForTicks(I)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/Mth;ceil(D)I"))
    private int enchanttweaker$moreFireProtection$multiplicative(double burnTime, Operation<Integer> original, @Local(
        argsOnly = true) int ticks) {
        if (!ETConfig.enabled("more_fire_protection"))
            return original.call(burnTime);
        LivingEntity self = (LivingEntity) (Object) this;
        int level = ADUtils.equipmentLevel(Enchantments.FIRE_PROTECTION, self);
        if (level == 0)
            return original.call(burnTime);
        double others = ProtectionScaling.valueWithout(self, Attributes.BURNING_TIME, Enchantments.FIRE_PROTECTION);
        return (int) (ticks * others * Math.pow(ETConfig.getOrDefault("more_fire_protection_base", 0.85), level));
    }
}
