package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description allow bows and crossbows to be enchanted with looting
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class BowLootingMixin {

    @Inject(
        method = {"isAcceptableItem(Lnet/minecraft/item/ItemStack;)Z",
                "isPrimaryItem(Lnet/minecraft/item/ItemStack;)Z"},
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$bowLooting$allowLooting(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!ETConfig.enabled("bow_looting"))
            return;
        boolean isBowOrCrossbow = stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem;
        if (!isBowOrCrossbow)
            return;

        Enchantment enchantment = (Enchantment) (Object) this;
        if (ADUtils.is(enchantment, Enchantments.LOOTING)) {
            cir.setReturnValue(true);
        }
    }
}
