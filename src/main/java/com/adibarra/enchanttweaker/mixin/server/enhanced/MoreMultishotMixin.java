package com.adibarra.enchanttweaker.mixin.server.enhanced;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.item.RangedWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description scales multishot arrows fired according to enchantment level
 * @environment server
 */
@Mixin(
    value = RangedWeaponItem.class)
public abstract class MoreMultishotMixin {
    @ModifyExpressionValue(
        method = "load(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/LivingEntity;)Ljava/util/List;",
        at = @At(
            ordinal = 0,
            value = "CONSTANT",
            args = "intValue=3"))
    private static int enchanttweaker$moreMultishot$modifyNumProjectiles(int orig, @Local(
        argsOnly = true,
        ordinal = 0) ItemStack weaponStack) {
        if (!ETConfig.enabled("more_multishot"))
            return orig;
        int perLevel = ETConfig.getOrDefault("more_multishot_per_level", 2);
        int multishotLevel = EnchantmentHelper.getLevel(Enchantments.MULTISHOT, weaponStack);
        return (int) Math.min((long) multishotLevel * perLevel + 1, 256);
    }
}
