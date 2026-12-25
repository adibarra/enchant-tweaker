package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.loot.function.EnchantRandomlyLootFunction;
import net.minecraft.registry.entry.RegistryEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.utils.ADUtils;

/**
 * @description filter disabled enchantments from explicit enchant_randomly loot
 *              lists
 * @environment server
 */
@Mixin(
    value = EnchantRandomlyLootFunction.class)
public abstract class DisableEnchantmentsLootMixin {

    @ModifyExpressionValue(
        method = "process(Lnet/minecraft/item/ItemStack;Lnet/minecraft/loot/context/LootContext;)Lnet/minecraft/item/ItemStack;",
        at = @At(
            value = "INVOKE",
            target = "Ljava/util/stream/Stream;toList()Ljava/util/List;"))
    private List<RegistryEntry<Enchantment>> enchanttweaker$disableEnchantments$filterLoot(
        List<RegistryEntry<Enchantment>> candidates) {
        return candidates.stream().filter(entry -> !ADUtils.isDisabled(entry.value())).toList();
    }
}
