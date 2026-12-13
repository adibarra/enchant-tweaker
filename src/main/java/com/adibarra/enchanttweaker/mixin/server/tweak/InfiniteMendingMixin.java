package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.enchantment.InfinityEnchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description allow infinity and mending enchantments to co-exist
 * @environment server
 */
@Mixin(
    value = InfinityEnchantment.class)
public abstract class InfiniteMendingMixin {

    @Inject(
        method = "canAccept(Lnet/minecraft/enchantment/Enchantment;)Z",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$infiniteMending$allowCoexist(Enchantment other, CallbackInfoReturnable<Boolean> cir) {
        if (!ETConfig.enabled("infinite_mending"))
            return;
        Enchantment self = (Enchantment) (Object) this;
        if ((self == Enchantments.INFINITY && other == Enchantments.MENDING)
            || (self == Enchantments.MENDING && other == Enchantments.INFINITY)) {
            cir.setReturnValue(true);
        }
    }
}
