package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.Optional;
import java.util.Set;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.function.EnchantRandomlyLootFunction;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.adibarra.utils.ADUtils;

/**
 * @description filter disabled enchantments from explicit enchant_randomly loot
 *              lists
 * @environment server
 */
@Mixin(
    value = EnchantRandomlyLootFunction.class)
public abstract class DisableEnchantmentsLootMixin {

    @Shadow
    @Final
    private Optional<RegistryEntryList<Enchantment>> enchantments;

    @ModifyVariable(
        method = "process(Lnet/minecraft/item/ItemStack;Lnet/minecraft/loot/context/LootContext;)Lnet/minecraft/item/ItemStack;",
        at = @At("STORE"),
        index = 4,
        require = 1)
    private Optional<RegistryEntry<Enchantment>> enchanttweaker$disableEnchantments$filterExplicitLoot(
        Optional<RegistryEntry<Enchantment>> selected, ItemStack stack, LootContext context) {
        if (enchantments.isEmpty() || enchantments.get().size() == 0 || selected.isEmpty()) {
            return selected;
        }

        Set<Identifier> disabled = ADUtils.disabledEnchantments();
        if (disabled.isEmpty())
            return selected;
        Identifier selectedId = Registries.ENCHANTMENT.getId(selected.get().value());
        if (selectedId == null || !disabled.contains(selectedId))
            return selected;

        return Util.getRandomOrEmpty(enchantments.get().stream().filter(entry -> {
            Identifier id = Registries.ENCHANTMENT.getId(entry.value());
            return id == null || !disabled.contains(id);
        }).toList(), context.getRandom());
    }
}
