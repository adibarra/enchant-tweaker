package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.core.Holder;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description allow armor to be enchanted with multiple protection
 *              enchantments
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class GodArmorMixin {

    @Inject(
        method = "areCompatible(Lnet/minecraft/core/Holder;Lnet/minecraft/core/Holder;)Z",
        at = @At("HEAD"),
        cancellable = true)
    private static void enchanttweaker$godArmor$allowAllProtectionEnchants(Holder<Enchantment> first,
        Holder<Enchantment> second, CallbackInfoReturnable<Boolean> cir) {
        if (!ETConfig.enabled("god_armor"))
            return;
        if (first.is(EnchantmentTags.ARMOR_EXCLUSIVE) && second.is(EnchantmentTags.ARMOR_EXCLUSIVE))
            cir.setReturnValue(!first.equals(second));
    }
}
