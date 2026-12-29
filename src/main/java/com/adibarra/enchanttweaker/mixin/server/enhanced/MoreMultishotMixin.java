package com.adibarra.enchanttweaker.mixin.server.enhanced;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description scales multishot arrows fired according to enchantment level
 * @environment server
 */
@Mixin(
    value = ProjectileWeaponItem.class)
public abstract class MoreMultishotMixin {
    @ModifyExpressionValue(
        method = "draw(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/List;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;processProjectileCount(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/Entity;I)I"))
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
