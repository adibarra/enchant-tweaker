package com.adibarra.enchanttweaker.mixin.server.tweak;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentEffectContext;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.enchantment.effect.AllOfEnchantmentEffects;
import net.minecraft.enchantment.effect.EnchantmentEntityEffect;
import net.minecraft.enchantment.effect.TargetedEnchantmentEffect;
import net.minecraft.enchantment.effect.entity.ChangeItemDamageEnchantmentEffect;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description disable thorns enchant armor self-damage backlash
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class NoThornsBacklashMixin {

    @WrapOperation(
        method = "onTargetDamaged",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/enchantment/Enchantment;applyTargetedEffect(Lnet/minecraft/enchantment/effect/TargetedEnchantmentEffect;Lnet/minecraft/server/world/ServerWorld;ILnet/minecraft/enchantment/EnchantmentEffectContext;Lnet/minecraft/entity/Entity;Lnet/minecraft/entity/damage/DamageSource;)V"))
    private void enchanttweaker$noThornsBacklash$noBacklash(TargetedEnchantmentEffect<EnchantmentEntityEffect> effect,
        ServerWorld world, int level, EnchantmentEffectContext context, Entity user, DamageSource source,
        Operation<Void> original) {
        TargetedEnchantmentEffect<EnchantmentEntityEffect> applied = effect;
        if (ETConfig.enabled("no_thorns_backlash") && ADUtils.is((Enchantment) (Object) this, Enchantments.THORNS))
            applied = new TargetedEnchantmentEffect<>(effect.enchanted(), effect.affected(),
                enchanttweaker$withoutWear(effect.effect()), effect.requirements());
        original.call(applied, world, level, context, user, source);
    }

    /** the effect without the parts that wear down the item */
    @Unique
    private static EnchantmentEntityEffect enchanttweaker$withoutWear(EnchantmentEntityEffect effect) {
        if (effect instanceof ChangeItemDamageEnchantmentEffect)
            return AllOfEnchantmentEffects.allOf(new EnchantmentEntityEffect[0]);
        if (effect instanceof AllOfEnchantmentEffects.EntityEffects all)
            return new AllOfEnchantmentEffects.EntityEffects(
                all.effects().stream().filter(part -> !(part instanceof ChangeItemDamageEnchantmentEffect)).toList());
        return effect;
    }
}
