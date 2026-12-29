package com.adibarra.enchanttweaker;

import java.util.List;

import net.minecraft.world.item.enchantment.ConditionalEffect;
import net.minecraft.world.item.enchantment.effects.AllOf;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;

/** leaves single parts out of an enchantment's effects */
public final class EnchantmentEffects {
    private EnchantmentEffects() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
    }

    /** the effect without the parts of a type */
    public static EnchantmentEntityEffect without(EnchantmentEntityEffect effect,
        Class<? extends EnchantmentEntityEffect> type) {
        if (type.isInstance(effect))
            return AllOf.entityEffects(new EnchantmentEntityEffect[0]);
        if (effect instanceof AllOf.EntityEffects all)
            return new AllOf.EntityEffects(all.effects().stream().filter(part -> !type.isInstance(part)).toList());
        return effect;
    }

    /** the effects without the parts of a type, under the same requirements */
    public static List<ConditionalEffect<EnchantmentEntityEffect>> without(
        List<ConditionalEffect<EnchantmentEntityEffect>> effects, Class<? extends EnchantmentEntityEffect> type) {
        return effects.stream()
            .map(entry -> new ConditionalEffect<>(without(entry.effect(), type), entry.requirements())).toList();
    }
}
