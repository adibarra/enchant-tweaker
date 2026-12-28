package com.adibarra.enchanttweaker.mixin.server.tweak;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description remove extra self-damage from axes when used as a weapon
 * @environment server
 */
@Mixin(
    value = ItemStack.class)
public abstract class AxesNotToolsMixin {

    @Shadow
    public abstract Item getItem();

    @ModifyExpressionValue(
        method = "postDamageEntity(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/entity/LivingEntity;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/component/type/WeaponComponent;itemDamagePerAttack()I"))
    private int enchanttweaker$axesNotTools$modifySelfDamage(int orig) {
        if (!ETConfig.enabled("axes_not_tools") || !(getItem() instanceof AxeItem))
            return orig;
        return Math.min(orig, 1);
    }
}
