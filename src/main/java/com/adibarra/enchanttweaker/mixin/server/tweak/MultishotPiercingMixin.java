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
 * @description allow multishot and piercing enchantments to co-exist
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class MultishotPiercingMixin {

    @Inject(
        method = "canBeCombined(Lnet/minecraft/registry/entry/RegistryEntry;Lnet/minecraft/registry/entry/RegistryEntry;)Z",
        at = @At("HEAD"),
        cancellable = true)
    private static void enchanttweaker$multishotPiercing$allowCoexist(RegistryEntry<Enchantment> first,
        RegistryEntry<Enchantment> second, CallbackInfoReturnable<Boolean> cir) {
        if (!ETConfig.enabled("multishot_piercing"))
            return;
        if (ADUtils.isPair(first, second, Enchantments.MULTISHOT, Enchantments.PIERCING))
            cir.setReturnValue(true);
    }
}
