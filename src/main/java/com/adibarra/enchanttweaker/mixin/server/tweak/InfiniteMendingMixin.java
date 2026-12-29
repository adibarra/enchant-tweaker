package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description allow infinity and mending enchantments to co-exist
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class InfiniteMendingMixin {

    @Inject(
        method = "areCompatible(Lnet/minecraft/core/Holder;Lnet/minecraft/core/Holder;)Z",
        at = @At("HEAD"),
        cancellable = true)
    private static void enchanttweaker$infiniteMending$allowCoexist(Holder<Enchantment> first,
        Holder<Enchantment> second, CallbackInfoReturnable<Boolean> cir) {
        if (!ETConfig.enabled("infinite_mending"))
            return;
        if (ADUtils.isPair(first, second, Enchantments.INFINITY, Enchantments.MENDING))
            cir.setReturnValue(true);
    }
}
