package com.adibarra.enchanttweaker.mixin.server.tweak;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description allow configured damage types to bypass protection
 * @environment server
 */
@Mixin(
    value = LivingEntity.class)
public abstract class ProtectionBypassMixin {
    @WrapOperation(
        method = "modifyAppliedDamage(Lnet/minecraft/entity/damage/DamageSource;F)F",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/DamageUtil;getInflictedDamage(FF)F"))
    private float enchanttweaker$protectionBypass$check(float damage, float epf, Operation<Float> original, @Local(
        argsOnly = true) DamageSource source) {
        if (ETConfig.enabled("protection_bypass_enabled")) {
            for (Identifier id : ADUtils.parseIds(ETConfig.getOrDefault("protection_bypass_types", ""))) {
                if (source.isOf(RegistryKey.of(RegistryKeys.DAMAGE_TYPE, id)))
                    return damage;
            }
        }
        return original.call(damage, epf);
    }
}
