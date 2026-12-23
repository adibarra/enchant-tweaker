package com.adibarra.enchanttweaker.mixin.server.enhanced;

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
 * @description scales multishot arrows fired according to enchantment level
 * @environment server
 */
@Mixin(
    value = RangedWeaponItem.class)
public abstract class MoreMultishotMixin {
    @ModifyExpressionValue(
        method = "load(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/LivingEntity;)Ljava/util/List;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/enchantment/EnchantmentHelper;getProjectileCount(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/Entity;I)I"))
    private static int enchanttweaker$moreMultishot$modifyNumProjectiles(int orig, @Local(
        argsOnly = true,
        ordinal = 0) ItemStack weaponStack) {
        int level = ADUtils.level(Enchantments.MULTISHOT, weaponStack);
        if (level == 0 || !ETConfig.enabled("more_multishot"))
            return orig;
        int perLevel = ETConfig.getOrDefault("more_multishot_per_level", 2);
        return (int) Math.min((long) level * perLevel + 1, 256);
    }
}
