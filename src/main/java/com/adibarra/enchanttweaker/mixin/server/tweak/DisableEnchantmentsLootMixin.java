package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.utils.ADUtils;

/**
 * @description filter disabled enchantments from explicit enchant_randomly loot
 *              lists
 * @environment server
 */
@Mixin(
    value = EnchantRandomlyFunction.class)
public abstract class DisableEnchantmentsLootMixin {

    @ModifyExpressionValue(
        method = "run(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/storage/loot/LootContext;)Lnet/minecraft/world/item/ItemStack;",
        at = @At(
            value = "INVOKE",
            target = "Ljava/util/stream/Stream;toList()Ljava/util/List;"))
    private List<Holder<Enchantment>> enchanttweaker$disableEnchantments$filterLoot(
        List<Holder<Enchantment>> candidates) {
        return candidates.stream().filter(entry -> !ADUtils.isDisabled(entry.value())).toList();
    }
}
