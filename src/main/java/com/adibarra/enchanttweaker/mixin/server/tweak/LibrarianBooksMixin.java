package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.Optional;
import java.util.Set;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Items;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.random.Random;
import net.minecraft.village.TradeOffer;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.utils.ADUtils;

/**
 * @description pick librarian books from the configured list
 * @environment server
 */
@Mixin(
    targets = "net.minecraft.village.TradeOffers$EnchantBookFactory")
public abstract class LibrarianBooksMixin {

    @WrapOperation(
        method = "create(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/random/Random;)Lnet/minecraft/village/TradeOffer;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/registry/Registry;getRandomEntry(Lnet/minecraft/registry/tag/TagKey;Lnet/minecraft/util/math/random/Random;)Ljava/util/Optional;"))
    private Optional<RegistryEntry<Enchantment>> enchanttweaker$librarianBooks$pickFromList(
        Registry<Enchantment> registry, TagKey<Enchantment> tag, Random random,
        Operation<Optional<RegistryEntry<Enchantment>>> original) {
        Set<Identifier> books = ADUtils.librarianBooks();
        if (books.isEmpty())
            return original.call(registry, tag, random);
        return Util
            .getRandomOrEmpty(
                registry.streamEntries()
                    .filter(entry -> ADUtils.containsEnchantment(books, entry.value())
                        && !ADUtils.isDisabled(entry.value()))
                    .<RegistryEntry<Enchantment>>map(entry -> entry).toList(),
                random);
    }

    /** some trades ask for more levels than a listed enchantment has */
    @WrapOperation(
        method = "create(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/random/Random;)Lnet/minecraft/village/TradeOffer;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/math/MathHelper;nextInt(Lnet/minecraft/util/math/random/Random;II)I"))
    private int enchanttweaker$librarianBooks$limitLevel(Random random, int min, int max, Operation<Integer> original) {
        return original.call(random, ADUtils.librarianBooks().isEmpty() ? min : Math.min(min, max), max);
    }

    /** a plain book means nothing on the list can be sold */
    @ModifyReturnValue(
        method = "create(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/random/Random;)Lnet/minecraft/village/TradeOffer;",
        at = @At("RETURN"))
    private @Nullable TradeOffer enchanttweaker$librarianBooks$skipPlainBook(TradeOffer offer) {
        return offer.getSellItem().isOf(Items.BOOK) && !ADUtils.librarianBooks().isEmpty() ? null : offer;
    }
}
