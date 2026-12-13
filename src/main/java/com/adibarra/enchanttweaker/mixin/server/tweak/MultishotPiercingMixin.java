package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.enchantment.MultishotEnchantment;
import net.minecraft.enchantment.PiercingEnchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description allow multishot and piercing enchantments to co-exist
 * @environment server
 */
@Mixin(
    value = {MultishotEnchantment.class, PiercingEnchantment.class})
public abstract class MultishotPiercingMixin {

    @Inject(
        method = "canAccept(Lnet/minecraft/enchantment/Enchantment;)Z",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$multishotPiercing$allowCoexist(Enchantment other, CallbackInfoReturnable<Boolean> cir) {
        if (!ETConfig.enabled("multishot_piercing"))
            return;
        Enchantment self = (Enchantment) (Object) this;
        if ((self == Enchantments.MULTISHOT && other == Enchantments.PIERCING)
            || (self == Enchantments.PIERCING && other == Enchantments.MULTISHOT)) {
            cir.setReturnValue(true);
        }
    }
}
