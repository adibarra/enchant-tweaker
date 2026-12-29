package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.List;
import java.util.Set;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.registry.Registries;
import net.minecraft.resource.featuretoggle.FeatureSet;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import net.minecraft.village.TradeOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.utils.ADUtils;

/**
 * @description pick librarian books from the configured list
 * @environment server
 */
@Mixin(
    targets = "net.minecraft.village.TradeOffers$EnchantBookFactory")
public abstract class LibrarianBooksMixin {

    @ModifyExpressionValue(
        method = "chooseEnchantment(Lnet/minecraft/util/math/random/Random;Lnet/minecraft/resource/featuretoggle/FeatureSet;)Lnet/minecraft/enchantment/Enchantment;",
        at = @At(
            value = "INVOKE",
            target = "Ljava/util/stream/Stream;toList()Ljava/util/List;"))
    private List<Enchantment> enchanttweaker$librarianBooks$pickFromList(List<Enchantment> candidates, @Local(
        argsOnly = true) FeatureSet features) {
        Set<Identifier> books = ADUtils.librarianBooks();
        return books.isEmpty() ? candidates : enchanttweaker$listed(books, features);
    }

    @Inject(
        method = "create(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/random/Random;)Lnet/minecraft/village/TradeOffer;",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$librarianBooks$skipWithoutBooks(Entity entity, Random random,
        CallbackInfoReturnable<TradeOffer> cir) {
        Set<Identifier> books = ADUtils.librarianBooks();
        if (!books.isEmpty() && enchanttweaker$listed(books, entity.getWorld().getEnabledFeatures()).isEmpty())
            cir.setReturnValue(null);
    }

    /** some trades ask for more levels than a listed enchantment has */
    @WrapOperation(
        method = "create(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/random/Random;)Lnet/minecraft/village/TradeOffer;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/math/MathHelper;nextInt(Lnet/minecraft/util/math/random/Random;II)I"))
    private int enchanttweaker$librarianBooks$limitLevel(Random random, int min, int max, Operation<Integer> original) {
        return original.call(random, ADUtils.librarianBooks().isEmpty() ? min : Math.min(min, max), max);
    }

    @Unique
    private static List<Enchantment> enchanttweaker$listed(Set<Identifier> books, FeatureSet features) {
        return Registries.ENCHANTMENT.stream().filter(enchantment -> ADUtils.containsEnchantment(books, enchantment)
            && enchantment.isEnabled(features) && !ADUtils.isDisabled(enchantment)).toList();
    }
}
