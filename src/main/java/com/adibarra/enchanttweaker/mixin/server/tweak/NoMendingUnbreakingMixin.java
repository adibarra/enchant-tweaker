package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.registry.entry.RegistryEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description make mending and unbreaking enchantments mutually exclusive
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class NoMendingUnbreakingMixin {

    @Inject(
        method = "canBeCombined(Lnet/minecraft/registry/entry/RegistryEntry;Lnet/minecraft/registry/entry/RegistryEntry;)Z",
        at = @At("HEAD"),
        cancellable = true)
    private static void enchanttweaker$noMendingUnbreaking$blockCoexist(RegistryEntry<Enchantment> first,
        RegistryEntry<Enchantment> second, CallbackInfoReturnable<Boolean> cir) {
        if (!ETConfig.enabled("no_mending_unbreaking"))
            return;
        if (ADUtils.isPair(first, second, Enchantments.MENDING, Enchantments.UNBREAKING))
            cir.setReturnValue(false);
    }
}
