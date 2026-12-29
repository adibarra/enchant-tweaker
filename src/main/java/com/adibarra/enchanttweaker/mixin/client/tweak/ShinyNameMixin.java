package com.adibarra.enchanttweaker.mixin.client.tweak;

import java.util.concurrent.ThreadLocalRandom;

import com.llamalad7.mixinextras.sugar.Local;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.enchantment.Enchantment;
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
        method = "getFullname(Lnet/minecraft/core/Holder;I)Lnet/minecraft/network/chat/Component;",
        at = @At("TAIL"))
    private static void enchanttweaker$shinyName$styleName(Holder<Enchantment> enchantment, int level,
        CallbackInfoReturnable<Component> cir, @Local MutableComponent mutableText) {
        if (!ETConfig.enabled("shiny_name"))
            return;
        ADShiny.applyNameStyle(mutableText, level, enchantment.value().getMaxLevel(),
            enchantment.is(EnchantmentTags.CURSE), ThreadLocalRandom.current().nextFloat());
    }
}
