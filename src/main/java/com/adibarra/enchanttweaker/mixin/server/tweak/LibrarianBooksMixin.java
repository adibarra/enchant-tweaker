package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.List;
import java.util.Set;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.utils.ADUtils;

/**
 * @description pick librarian books from the configured list
 * @environment server
 */
@Mixin(
    value = EnchantRandomlyFunction.class)
public abstract class LibrarianBooksMixin {

    @ModifyExpressionValue(
        method = "run(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/storage/loot/LootContext;)Lnet/minecraft/world/item/ItemStack;",
        at = @At(
            value = "INVOKE",
            target = "Ljava/util/stream/Stream;toList()Ljava/util/List;"))
    private List<Holder<Enchantment>> enchanttweaker$librarianBooks$pickFromList(List<Holder<Enchantment>> candidates,
        @Local(
            argsOnly = true) ItemStack stack,
        @Local(
            argsOnly = true) LootContext context) {
        Set<Identifier> books = ADUtils.librarianBooks();
        if (books.isEmpty() || !(stack.is(Items.ENCHANTED_BOOK) || stack.is(Items.BOOK))
            || !context.hasParameter(LootContextParams.ADDITIONAL_COST_COMPONENT_ALLOWED)
            || !ADUtils.isLibrarian(context.getOptionalParameter(LootContextParams.THIS_ENTITY)))
            return candidates;
        return context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements()
            .filter(entry -> ADUtils.containsEnchantment(books, entry.value())).<Holder<Enchantment>>map(entry -> entry)
            .toList();
    }
}
