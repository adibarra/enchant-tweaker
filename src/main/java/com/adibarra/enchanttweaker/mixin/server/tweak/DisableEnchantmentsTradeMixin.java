package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.Set;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.item.trading.VillagerTrades;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.utils.ADUtils;

/**
 * @description replace books that always have a disabled enchantment, or one
 *              librarians may not sell, with a random librarian book, and skip
 *              other such trades
 * @environment server
 */
@Mixin(
    value = VillagerTrade.class)
public abstract class DisableEnchantmentsTradeMixin {

    @ModifyReturnValue(
        method = "getOffer(Lnet/minecraft/world/level/storage/loot/LootContext;)Lnet/minecraft/world/item/trading/MerchantOffer;",
        at = @At("RETURN"))
    private @Nullable MerchantOffer enchanttweaker$disableEnchantments$replaceOffer(@Nullable MerchantOffer offer,
        @Local(
            argsOnly = true) LootContext context) {
        if (offer == null)
            return null;
        boolean fromLibrarian = offer.getResult().is(Items.ENCHANTED_BOOK)
            && ADUtils.isLibrarian(context.getOptionalParameter(LootContextParams.THIS_ENTITY));
        Set<Identifier> books = fromLibrarian ? ADUtils.librarianBooks() : Set.of();
        if (EnchantmentHelper.getEnchantmentsForCrafting(offer.getResult()).keySet().stream()
            .noneMatch(enchantment -> ADUtils.isDisabled(enchantment.value())
                || !books.isEmpty() && !ADUtils.containsEnchantment(books, enchantment.value())))
            return offer;
        VillagerTrade randomBook = context.getLevel().registryAccess().lookupOrThrow(Registries.VILLAGER_TRADE)
            .getValue(VillagerTrades.LIBRARIAN_1_EMERALD_AND_BOOK_ENCHANTED_BOOK);
        if (randomBook == null || randomBook == (Object) this || !offer.getResult().is(Items.ENCHANTED_BOOK))
            return null;
        return randomBook.getOffer(context);
    }
}
