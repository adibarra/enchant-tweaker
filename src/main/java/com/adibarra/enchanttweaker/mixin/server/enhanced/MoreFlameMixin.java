package com.adibarra.enchanttweaker.mixin.server.enhanced;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description scales flame burn time by enchantment level adds two seconds per
 *              level above one
 * @environment server
 */
@Mixin(
    value = PersistentProjectileEntity.class)
public abstract class MoreFlameMixin {

    @Shadow
    public abstract @Nullable ItemStack getWeaponStack();

    @ModifyExpressionValue(
        method = "onEntityHit(Lnet/minecraft/util/hit/EntityHitResult;)V",
        at = @At(
            value = "CONSTANT",
            args = "floatValue=5.0"))
    private float enchanttweaker$moreFlame$modifyBurnTime(float orig) {
        ItemStack weapon = getWeaponStack();
        if (weapon == null || !ETConfig.enabled("more_flame"))
            return orig;
        long extraLevels = Math.max(0L, (long) ADUtils.level(Enchantments.FLAME, weapon) - 1);
        double seconds = orig + (double) ETConfig.getOrDefault("more_flame_per_level", 2) * extraLevels;
        return (float) seconds;
    }
}
