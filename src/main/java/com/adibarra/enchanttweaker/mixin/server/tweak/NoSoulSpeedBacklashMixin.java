package com.adibarra.enchanttweaker.mixin.server.tweak;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentEffectContext;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.enchantment.effect.EnchantmentLocationBasedEffect;
import net.minecraft.enchantment.effect.entity.ChangeItemDamageEnchantmentEffect;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description disable soul speed enchant armor self-damage backlash
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class NoSoulSpeedBacklashMixin {

    @WrapWithCondition(
        method = "applyLocationBasedEffects",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/enchantment/effect/EnchantmentLocationBasedEffect;apply(Lnet/minecraft/server/world/ServerWorld;ILnet/minecraft/enchantment/EnchantmentEffectContext;Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/Vec3d;Z)V"))
    private boolean enchanttweaker$noSoulSpeedBacklash$noBacklash(EnchantmentLocationBasedEffect effect,
        ServerWorld world, int level, EnchantmentEffectContext context, Entity user, Vec3d pos, boolean newlyApplied) {
        return !(effect instanceof ChangeItemDamageEnchantmentEffect) || !ETConfig.enabled("no_soul_speed_backlash")
            || !ADUtils.is((Enchantment) (Object) this, Enchantments.SOUL_SPEED);
    }
}
