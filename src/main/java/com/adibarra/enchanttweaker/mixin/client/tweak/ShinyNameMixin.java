package com.adibarra.enchanttweaker.mixin.client.tweak;

import java.util.concurrent.ThreadLocalRandom;

import com.llamalad7.mixinextras.sugar.Local;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.EnchantmentTags;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADShiny;

/**
 * @description show max-level enchantments with a charged yellow name
 * @note cosmetic enablement is local, maximum levels follow the effective
 *       server settings
 * @environment client
 */
@Environment(EnvType.CLIENT)
@Mixin(
    value = Enchantment.class)
public abstract class ShinyNameMixin {

    @Inject(
        method = "getName(Lnet/minecraft/registry/entry/RegistryEntry;I)Lnet/minecraft/text/Text;",
        at = @At("TAIL"))
    private static void enchanttweaker$shinyName$styleName(RegistryEntry<Enchantment> enchantment, int level,
        CallbackInfoReturnable<Text> cir, @Local MutableText mutableText) {
        if (!ETConfig.enabled("shiny_name"))
            return;
        ADShiny.applyNameStyle(mutableText, level, enchantment.value().getMaxLevel(),
            enchantment.isIn(EnchantmentTags.CURSE), ThreadLocalRandom.current().nextFloat());
    }
}
