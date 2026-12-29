package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.Map;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.function.SetEnchantmentsLootFunction;
import net.minecraft.loot.provider.number.LootNumberProvider;
import net.minecraft.registry.entry.RegistryEntry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.utils.ADUtils;

/**
 * @description remove disabled enchantments from loot with fixed enchantments
 * @environment server
 */
@Mixin(
    value = SetEnchantmentsLootFunction.class)
public abstract class DisableEnchantmentsFixedLootMixin {

    @Shadow
    @Final
    private Map<RegistryEntry<Enchantment>, LootNumberProvider> enchantments;

    @ModifyReturnValue(
        method = "process(Lnet/minecraft/item/ItemStack;Lnet/minecraft/loot/context/LootContext;)Lnet/minecraft/item/ItemStack;",
        at = @At("RETURN"))
    private ItemStack enchanttweaker$disableEnchantments$filterFixedLoot(ItemStack stack) {
        if (this.enchantments.keySet().stream().noneMatch(entry -> ADUtils.isDisabled(entry.value())))
            return stack;
        ItemEnchantmentsComponent remaining = EnchantmentHelper.apply(stack, applied -> applied
            .remove(entry -> this.enchantments.containsKey(entry) && ADUtils.isDisabled(entry.value())));
        if (!stack.isOf(Items.ENCHANTED_BOOK) || !remaining.isEmpty())
            return stack;
        ItemStack book = stack.copyComponentsToNewStack(Items.BOOK, stack.getCount());
        book.set(DataComponentTypes.ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT);
        return book;
    }
}
