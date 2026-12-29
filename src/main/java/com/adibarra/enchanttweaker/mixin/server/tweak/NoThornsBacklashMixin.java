package com.adibarra.enchanttweaker.mixin.server.tweak;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.TargetedConditionalEffect;
import net.minecraft.world.item.enchantment.effects.ChangeItemDamage;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.EnchantmentEffects;
import com.adibarra.utils.ADUtils;

/**
 * @description disable thorns enchant armor self-damage backlash
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class NoThornsBacklashMixin {

    @WrapOperation(
        method = "doPostAttack(Lnet/minecraft/server/level/ServerLevel;ILnet/minecraft/world/item/enchantment/EnchantedItemInUse;Lnet/minecraft/world/item/enchantment/EnchantmentTarget;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;doPostAttack(Lnet/minecraft/world/item/enchantment/TargetedConditionalEffect;Lnet/minecraft/server/level/ServerLevel;ILnet/minecraft/world/item/enchantment/EnchantedItemInUse;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void enchanttweaker$noThornsBacklash$noBacklash(TargetedConditionalEffect<EnchantmentEntityEffect> effect,
        ServerLevel world, int level, EnchantedItemInUse context, Entity user, DamageSource source,
        Operation<Void> original) {
        TargetedConditionalEffect<EnchantmentEntityEffect> applied = effect;
        if (ETConfig.enabled("no_thorns_backlash") && ADUtils.is((Enchantment) (Object) this, Enchantments.THORNS))
            applied = new TargetedConditionalEffect<>(effect.enchanted(), effect.affected(),
                EnchantmentEffects.without(effect.effect(), ChangeItemDamage.class), effect.requirements());
        original.call(applied, world, level, context, user, source);
    }
}
