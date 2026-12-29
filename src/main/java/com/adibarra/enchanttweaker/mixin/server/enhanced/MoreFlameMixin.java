package com.adibarra.enchanttweaker.mixin.server.enhanced;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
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
    value = AbstractArrow.class)
public abstract class MoreFlameMixin {

    @Shadow
    public abstract @Nullable ItemStack getWeaponItem();

    @ModifyExpressionValue(
        method = "onHitEntity(Lnet/minecraft/world/phys/EntityHitResult;)V",
        at = @At(
            value = "CONSTANT",
            args = "floatValue=5.0"))
    private float enchanttweaker$moreFlame$modifyBurnTime(float orig) {
        ItemStack weapon = getWeaponItem();
        if (weapon == null || !ETConfig.enabled("more_flame"))
            return orig;
        long extraLevels = Math.max(0L, (long) ADUtils.level(Enchantments.FLAME, weapon) - 1);
        double seconds = orig + (double) ETConfig.getOrDefault("more_flame_per_level", 2) * extraLevels;
        return (float) seconds;
    }
}
