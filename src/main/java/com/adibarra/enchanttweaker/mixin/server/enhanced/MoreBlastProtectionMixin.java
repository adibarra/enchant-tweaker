package com.adibarra.enchanttweaker.mixin.server.enhanced;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.explosion.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ProtectionScaling;
import com.adibarra.utils.ADUtils;

/**
 * @description scale blast protection knockback multiplicatively
 * @environment server
 */
@Mixin(
    value = Explosion.class)
public abstract class MoreBlastProtectionMixin {

    @WrapOperation(
        method = "collectBlocksAndDamageEntities()V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/LivingEntity;getAttributeValue(Lnet/minecraft/registry/entry/RegistryEntry;)D"))
    private double enchanttweaker$moreBlastProtection$multiplicative(LivingEntity entity,
        RegistryEntry<EntityAttribute> attribute, Operation<Double> original) {
        if (!ETConfig.enabled("more_blast_protection"))
            return original.call(entity, attribute);
        int level = ADUtils.equipmentLevel(Enchantments.BLAST_PROTECTION, entity);
        if (level == 0)
            return original.call(entity, attribute);
        double others = ProtectionScaling.valueWithout(entity, attribute, Enchantments.BLAST_PROTECTION);
        return 1 - (1 - others) * Math.pow(ETConfig.getOrDefault("more_blast_protection_base", 0.85), level);
    }
}
