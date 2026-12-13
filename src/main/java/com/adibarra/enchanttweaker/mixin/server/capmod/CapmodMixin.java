package com.adibarra.enchanttweaker.mixin.server.capmod;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.Registries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description modify enchantment level cap
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class CapmodMixin {
    @ModifyReturnValue(
        method = "getMaxLevel()I",
        at = @At("RETURN"))
    private int enchanttweaker$capmod$modifyMaxLevel(int orig) {
        if (!ETConfig.enabled("capmod_enabled"))
            return orig;
        return ETConfig.getCapmodLevel(Registries.ENCHANTMENT.getId((Enchantment) (Object) this), orig);
    }
}
