package com.adibarra.enchanttweaker.mixin.client.tweak;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description show each enchantment's maximum level on item tooltips and mark
 *              enchantments that can no longer be obtained
 * @note cosmetic enablement is local, maximum levels follow the effective
 *       server settings
 * @environment client
 */
@Environment(EnvType.CLIENT)
@Mixin(ItemEnchantments.class)
public abstract class MaxLevelTooltipMixin {

    /** append the maximum level or an unobtainable note to each enchantment line */
    @WrapOperation(
        method = "addToTooltip",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;getFullname(Lnet/minecraft/core/Holder;I)Lnet/minecraft/network/chat/Component;"))
    private Component enchanttweaker$maxLevelTooltip$appendMax(Holder<Enchantment> entry, int level,
        Operation<Component> original) {
        Component name = original.call(entry, level);
        if (!ETConfig.enabled("max_level_tooltips"))
            return name;
        Enchantment enchantment = entry.value();
        boolean cappedAtZero = ETConfig.enabled("capmod_enabled")
            && ETConfig.getCapmodLevel(ADUtils.id(enchantment), -1) == 0;
        Component suffix;
        if (cappedAtZero || ADUtils.isDisabled(enchantment)) {
            suffix = Component.translatable(ETConfig.enabled("enforce_existing")
                ? "enchanttweaker.tooltip.inactive"
                : "enchanttweaker.tooltip.unobtainable");
        } else {
            int max = enchantment.getMaxLevel();
            if (max <= 1 && level <= max)
                return name;
            suffix = Component.translatable(level > max && ETConfig.enabled("enforce_existing")
                ? "enchanttweaker.tooltip.capped"
                : "enchanttweaker.tooltip.max", Component.translatable("enchantment.level." + max));
        }
        return Component.empty().append(name).append(" ").append(suffix.copy().withStyle(ChatFormatting.DARK_GRAY));
    }
}
