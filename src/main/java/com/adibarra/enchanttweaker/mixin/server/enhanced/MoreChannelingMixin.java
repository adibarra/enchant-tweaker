package com.adibarra.enchanttweaker.mixin.server.enhanced;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentEffectContext;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.enchantment.effect.EnchantmentEntityEffect;
import net.minecraft.enchantment.effect.TargetedEnchantmentEffect;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ChannelingWeather;
import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description enables channeling during rain at level 2
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class MoreChannelingMixin {

    @WrapOperation(
        method = "onTargetDamaged",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/enchantment/Enchantment;applyTargetedEffect(Lnet/minecraft/enchantment/effect/TargetedEnchantmentEffect;Lnet/minecraft/server/world/ServerWorld;ILnet/minecraft/enchantment/EnchantmentEffectContext;Lnet/minecraft/entity/Entity;Lnet/minecraft/entity/damage/DamageSource;)V"))
    private void enchanttweaker$moreChanneling$allowRain(TargetedEnchantmentEffect<EnchantmentEntityEffect> effect,
        ServerWorld world, int level, EnchantmentEffectContext context, Entity user, DamageSource source,
        Operation<Void> original) {
        if (level > 1 && ETConfig.enabled("more_channeling")
            && ADUtils.is((Enchantment) (Object) this, Enchantments.CHANNELING))
            ChannelingWeather.withRain(() -> original.call(effect, world, level, context, user, source));
        else
            original.call(effect, world, level, context, user, source);
    }
}
