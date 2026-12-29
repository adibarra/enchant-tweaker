package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.Map;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.SetEnchantmentsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.utils.ADUtils;

/**
 * @description remove disabled enchantments from loot with fixed enchantments.
 *              trades are left to DisableEnchantmentsTradeMixin
 * @environment server
 */
@Mixin(
    value = SetEnchantmentsFunction.class)
public abstract class DisableEnchantmentsFixedLootMixin {

    @Shadow
    @Final
    private Map<Holder<Enchantment>, NumberProvider> enchantments;

    @ModifyReturnValue(
        method = "run(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/storage/loot/LootContext;)Lnet/minecraft/world/item/ItemStack;",
        at = @At("RETURN"))
    private ItemStack enchanttweaker$disableEnchantments$filterFixedLoot(ItemStack stack, @Local(
        argsOnly = true) LootContext context) {
        if (context.hasParameter(LootContextParams.ADDITIONAL_COST_COMPONENT_ALLOWED)
            || this.enchantments.keySet().stream().noneMatch(entry -> ADUtils.isDisabled(entry.value())))
            return stack;
        ItemEnchantments remaining = EnchantmentHelper.updateEnchantments(stack, applied -> applied
            .removeIf(entry -> this.enchantments.containsKey(entry) && ADUtils.isDisabled(entry.value())));
        return stack.is(Items.ENCHANTED_BOOK) && remaining.isEmpty() ? stack.transmuteCopy(Items.BOOK) : stack;
    }
}
