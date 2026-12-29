package com.adibarra.enchanttweaker;

import java.util.List;

import net.minecraft.enchantment.effect.AllOfEnchantmentEffects;
import net.minecraft.enchantment.effect.EnchantmentEffectEntry;
import net.minecraft.enchantment.effect.EnchantmentEntityEffect;

/** leaves single parts out of an enchantment's effects */
public final class EnchantmentEffects {
    private EnchantmentEffects() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
    }

    /** the effect without the parts of a type */
    public static EnchantmentEntityEffect without(EnchantmentEntityEffect effect,
        Class<? extends EnchantmentEntityEffect> type) {
        if (type.isInstance(effect))
            return AllOfEnchantmentEffects.allOf(new EnchantmentEntityEffect[0]);
        if (effect instanceof AllOfEnchantmentEffects.EntityEffects all)
            return new AllOfEnchantmentEffects.EntityEffects(
                all.effects().stream().filter(part -> !type.isInstance(part)).toList());
        return effect;
    }

    /** the effects without the parts of a type, under the same requirements */
    public static List<EnchantmentEffectEntry<EnchantmentEntityEffect>> without(
        List<EnchantmentEffectEntry<EnchantmentEntityEffect>> effects, Class<? extends EnchantmentEntityEffect> type) {
        return effects.stream()
            .map(entry -> new EnchantmentEffectEntry<>(without(entry.effect(), type), entry.requirements())).toList();
    }
}
