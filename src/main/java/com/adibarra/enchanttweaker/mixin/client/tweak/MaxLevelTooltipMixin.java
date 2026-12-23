package com.adibarra.enchanttweaker.mixin.client.tweak;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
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
@Mixin(ItemEnchantmentsComponent.class)
public abstract class MaxLevelTooltipMixin {

    /** append the maximum level or an unobtainable note to each enchantment line */
    @WrapOperation(
        method = "appendTooltip",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/enchantment/Enchantment;getName(Lnet/minecraft/registry/entry/RegistryEntry;I)Lnet/minecraft/text/Text;"))
    private Text enchanttweaker$maxLevelTooltip$appendMax(RegistryEntry<Enchantment> entry, int level,
        Operation<Text> original) {
        Text name = original.call(entry, level);
        if (!ETConfig.enabled("max_level_tooltips"))
            return name;
        Enchantment enchantment = entry.value();
        boolean cappedAtZero = ETConfig.enabled("capmod_enabled")
            && ETConfig.getCapmodLevel(ADUtils.id(enchantment), -1) == 0;
        Text suffix;
        if (cappedAtZero || ADUtils.isDisabled(enchantment)) {
            suffix = Text.translatable(ETConfig.enabled("enforce_existing")
                ? "enchanttweaker.tooltip.inactive"
                : "enchanttweaker.tooltip.unobtainable");
        } else {
            int max = enchantment.getMaxLevel();
            if (max <= 1 && level <= max)
                return name;
            suffix = Text.translatable(level > max && ETConfig.enabled("enforce_existing")
                ? "enchanttweaker.tooltip.capped"
                : "enchanttweaker.tooltip.max", Text.translatable("enchantment.level." + max));
        }
        return Text.empty().append(name).append(" ").append(suffix.copy().formatted(Formatting.DARK_GRAY));
    }
}
