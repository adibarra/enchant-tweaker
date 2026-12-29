package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.Optional;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Util;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.utils.ADUtils;

/**
 * @description keep disabled enchantments out of librarian book offers
 * @environment server
 */
@Mixin(
    targets = "net.minecraft.village.TradeOffers$EnchantBookFactory")
public abstract class DisableEnchantmentsTradeMixin {

    /** picks again among the enabled enchantments when a disabled one comes up */
    @WrapOperation(
        method = "create(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/random/Random;)Lnet/minecraft/village/TradeOffer;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/registry/Registry;getRandomEntry(Lnet/minecraft/registry/tag/TagKey;Lnet/minecraft/util/math/random/Random;)Ljava/util/Optional;"))
    private Optional<RegistryEntry<Enchantment>> enchanttweaker$disableEnchantments$skipBookOffer(
        Registry<Enchantment> registry, TagKey<Enchantment> tag, Random random,
        Operation<Optional<RegistryEntry<Enchantment>>> original) {
        Optional<RegistryEntry<Enchantment>> picked = original.call(registry, tag, random);
        if (picked.isEmpty() || !ADUtils.isDisabled(picked.get().value()))
            return picked;
        return Util.getRandomOrEmpty(registry.getOptional(tag).stream().flatMap(RegistryEntryList::stream)
            .filter(entry -> !ADUtils.isDisabled(entry.value())).toList(), random);
    }
}
