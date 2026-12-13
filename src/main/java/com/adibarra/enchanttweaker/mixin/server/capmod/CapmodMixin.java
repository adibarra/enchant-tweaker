package com.adibarra.enchanttweaker.mixin.server.capmod;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.Registries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description modify enchantment level cap
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class CapmodMixin {

    @Inject(
        method = "getMaxLevel()I",
        at = @At("RETURN"),
        cancellable = true)
    private void enchanttweaker$capmod$modifyMaxLevel(CallbackInfoReturnable<Integer> cir) {
        if (!ETConfig.enabled("capmod_enabled"))
            return;
        cir.setReturnValue(
            ETConfig.getCapmodLevel(Registries.ENCHANTMENT.getId((Enchantment) (Object) this), cir.getReturnValue()));
    }
}
