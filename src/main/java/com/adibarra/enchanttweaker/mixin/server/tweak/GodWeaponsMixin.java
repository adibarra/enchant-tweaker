package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.EnchantmentTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description allow weapons to be enchanted with multiple damage enchantments
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class GodWeaponsMixin {

    @Inject(
        method = "canBeCombined(Lnet/minecraft/registry/entry/RegistryEntry;Lnet/minecraft/registry/entry/RegistryEntry;)Z",
        at = @At("HEAD"),
        cancellable = true)
    private static void enchanttweaker$godWeapons$allowAllDamageEnchants(RegistryEntry<Enchantment> first,
        RegistryEntry<Enchantment> second, CallbackInfoReturnable<Boolean> cir) {
        if (!ETConfig.enabled("god_weapons"))
            return;
        if (first.isIn(EnchantmentTags.DAMAGE_EXCLUSIVE_SET) && second.isIn(EnchantmentTags.DAMAGE_EXCLUSIVE_SET))
            cir.setReturnValue(!first.equals(second));
    }
}
