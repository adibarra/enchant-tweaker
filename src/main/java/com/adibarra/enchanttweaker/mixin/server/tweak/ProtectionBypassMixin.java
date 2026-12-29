package com.adibarra.enchanttweaker.mixin.server.tweak;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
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
        method = "getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterMagicAbsorb(FF)F"))
    private float enchanttweaker$protectionBypass$check(float damage, float epf, Operation<Float> original, @Local(
        argsOnly = true) DamageSource source) {
        if (ETConfig.enabled("protection_bypass_enabled")) {
            for (Identifier id : ADUtils.parseIds(ETConfig.getOrDefault("protection_bypass_types", ""))) {
                if (source.is(ResourceKey.create(Registries.DAMAGE_TYPE, id)))
                    return damage;
            }
        }
        return original.call(damage, epf);
    }
}
