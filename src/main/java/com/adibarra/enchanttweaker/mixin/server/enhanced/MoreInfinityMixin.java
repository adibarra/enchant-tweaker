package com.adibarra.enchanttweaker.mixin.server.enhanced;

import java.util.concurrent.ThreadLocalRandom;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.item.RangedWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description lets infinity bows sometimes preserve arrows
 * @environment server
 */
@Mixin(
    value = RangedWeaponItem.class)
public abstract class MoreInfinityMixin {

    @ModifyExpressionValue(
        method = "getProjectile(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/LivingEntity;Z)Lnet/minecraft/item/ItemStack;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/enchantment/EnchantmentHelper;getAmmoUse(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;I)I"))
    private static int enchanttweaker$moreInfinity$freeArrow(int orig, @Local(
        argsOnly = true,
        ordinal = 0) ItemStack weaponStack) {
        if (orig != 0 || !ETConfig.enabled("more_infinity"))
            return orig;
        int level = ADUtils.level(Enchantments.INFINITY, weaponStack);
        if (level == 0)
            return orig;
        double pct = ETConfig.getOrDefault("more_infinity_pct", 0.03);
        return ADUtils.infinityPreservesArrow(level, pct, ThreadLocalRandom.current().nextFloat()) ? 0 : 1;
    }
}
