package com.adibarra.enchanttweaker.mixin.server.tweak;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.entry.RegistryEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.utils.ADUtils;

/**
 * @description let enchantment pairs listed in the config combine even when
 *              vanilla marks them incompatible
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class CompatibleEnchantmentsMixin {

    @ModifyReturnValue(
        method = "canBeCombined(Lnet/minecraft/registry/entry/RegistryEntry;Lnet/minecraft/registry/entry/RegistryEntry;)Z",
        at = @At("RETURN"))
    private static boolean enchanttweaker$compatibleEnchantments$allowListedPair(boolean original,
        RegistryEntry<Enchantment> first, RegistryEntry<Enchantment> second) {
        return original || ADUtils.areCompatible(first.value(), second.value());
    }
}
