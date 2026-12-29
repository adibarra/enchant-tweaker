package com.adibarra.enchanttweaker.mixin.server.tweak;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.effects.ChangeItemDamage;
import net.minecraft.world.item.enchantment.effects.EnchantmentLocationBasedEffect;
import net.minecraft.world.phys.Vec3;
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
        method = "runLocationChangedEffects",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/effects/EnchantmentLocationBasedEffect;onChangedBlock(Lnet/minecraft/server/level/ServerLevel;ILnet/minecraft/world/item/enchantment/EnchantedItemInUse;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Z)V"))
    private boolean enchanttweaker$noSoulSpeedBacklash$noBacklash(EnchantmentLocationBasedEffect effect,
        ServerLevel world, int level, EnchantedItemInUse context, Entity user, Vec3 pos, boolean newlyApplied) {
        return !(effect instanceof ChangeItemDamage) || !ETConfig.enabled("no_soul_speed_backlash")
            || !ADUtils.is((Enchantment) (Object) this, Enchantments.SOUL_SPEED);
    }
}
