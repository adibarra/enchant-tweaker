package com.adibarra.enchanttweaker.mixin.server.enhanced;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.registry.entry.RegistryEntry;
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
        method = "setOnFireForTicks(I)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/LivingEntity;getAttributeValue(Lnet/minecraft/registry/entry/RegistryEntry;)D"))
    private double enchanttweaker$moreFireProtection$multiplicative(LivingEntity entity,
        RegistryEntry<EntityAttribute> attribute, Operation<Double> original) {
        if (!ETConfig.enabled("more_fire_protection"))
            return original.call(entity, attribute);
        int level = ADUtils.totalLevel(Enchantments.FIRE_PROTECTION, entity);
        if (level == 0)
            return original.call(entity, attribute);
        double others = ProtectionScaling.valueWithout(entity, attribute, Enchantments.FIRE_PROTECTION);
        return others * Math.pow(ETConfig.getOrDefault("more_fire_protection_base", 0.85), level);
    }
}
