package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description make mending and unbreaking enchantments mutually exclusive
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class NoMendingUnbreakingMixin {

    @Inject(
        method = "canAccept(Lnet/minecraft/enchantment/Enchantment;)Z",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$noMendingUnbreaking$blockCoexist(Enchantment other,
        CallbackInfoReturnable<Boolean> cir) {
        if (!ETConfig.enabled("no_mending_unbreaking"))
            return;
        Enchantment self = (Enchantment) (Object) this;
        if ((self == Enchantments.MENDING && other == Enchantments.UNBREAKING)
            || (self == Enchantments.UNBREAKING && other == Enchantments.MENDING)) {
            cir.setReturnValue(false);
        }
    }
}
