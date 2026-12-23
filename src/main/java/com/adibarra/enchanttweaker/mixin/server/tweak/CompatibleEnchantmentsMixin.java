package com.adibarra.enchanttweaker.mixin.server.tweak;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.enchantment.Enchantment;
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
        method = "canCombine(Lnet/minecraft/enchantment/Enchantment;)Z",
        at = @At("RETURN"))
    private boolean enchanttweaker$compatibleEnchantments$allowListedPair(boolean original, Enchantment other) {
        return original || ADUtils.areCompatible((Enchantment) (Object) this, other);
    }
}
