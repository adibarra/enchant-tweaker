package com.adibarra.enchanttweaker.mixin.server.enhanced;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ServerExplosion;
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
    value = ServerExplosion.class)
public abstract class MoreBlastProtectionMixin {

    @WrapOperation(
        method = "hurtEntities()V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double enchanttweaker$moreBlastProtection$multiplicative(LivingEntity entity, Holder<Attribute> attribute,
        Operation<Double> original) {
        if (!ETConfig.enabled("more_blast_protection"))
            return original.call(entity, attribute);
        int level = ADUtils.equipmentLevel(Enchantments.BLAST_PROTECTION, entity);
        if (level == 0)
            return original.call(entity, attribute);
        double others = ProtectionScaling.valueWithout(entity, attribute, Enchantments.BLAST_PROTECTION);
        return 1 - (1 - others) * Math.pow(ETConfig.getOrDefault("more_blast_protection_base", 0.85), level);
    }
}
