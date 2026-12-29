package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MaceItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description allow maces to be enchanted with sharpness, knockback, and
 *              looting
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class MaceWeaponsMixin {

    @Inject(
        method = {"isAcceptableItem(Lnet/minecraft/item/ItemStack;)Z",
                "isPrimaryItem(Lnet/minecraft/item/ItemStack;)Z"},
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$maceWeapons$allowSharpnessKnockbackLooting(ItemStack stack,
        CallbackInfoReturnable<Boolean> cir) {
        if (!ETConfig.enabled("mace_weapons") || !(stack.getItem() instanceof MaceItem))
            return;

        Enchantment enchantment = (Enchantment) (Object) this;
        if (ADUtils.is(enchantment, Enchantments.SHARPNESS) || ADUtils.is(enchantment, Enchantments.KNOCKBACK)
            || ADUtils.is(enchantment, Enchantments.LOOTING)) {
            cir.setReturnValue(true);
        }
    }
}
