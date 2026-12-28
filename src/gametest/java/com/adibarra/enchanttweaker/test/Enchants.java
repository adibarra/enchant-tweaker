package com.adibarra.enchanttweaker.test;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;

/**
 * the vanilla enchantments as loaded by the running test server, and one from
 * the test datapack that its tag disables
 */
final class Enchants {
    private Enchants() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
    }

    static final RegistryEntry<Enchantment> AQUA_AFFINITY = of(Enchantments.AQUA_AFFINITY);
    static final RegistryEntry<Enchantment> BANE_OF_ARTHROPODS = of(Enchantments.BANE_OF_ARTHROPODS);
    static final RegistryEntry<Enchantment> BINDING_CURSE = of(Enchantments.BINDING_CURSE);
    static final RegistryEntry<Enchantment> BLAST_PROTECTION = of(Enchantments.BLAST_PROTECTION);
    static final RegistryEntry<Enchantment> BREACH = of(Enchantments.BREACH);
    static final RegistryEntry<Enchantment> CHANNELING = of(Enchantments.CHANNELING);
    static final RegistryEntry<Enchantment> DENSITY = of(Enchantments.DENSITY);
    static final RegistryEntry<Enchantment> DEPTH_STRIDER = of(Enchantments.DEPTH_STRIDER);
    static final RegistryEntry<Enchantment> EFFICIENCY = of(Enchantments.EFFICIENCY);
    static final RegistryEntry<Enchantment> FEATHER_FALLING = of(Enchantments.FEATHER_FALLING);
    static final RegistryEntry<Enchantment> FIRE_ASPECT = of(Enchantments.FIRE_ASPECT);
    static final RegistryEntry<Enchantment> FIRE_PROTECTION = of(Enchantments.FIRE_PROTECTION);
    static final RegistryEntry<Enchantment> FLAME = of(Enchantments.FLAME);
    static final RegistryEntry<Enchantment> FORTUNE = of(Enchantments.FORTUNE);
    static final RegistryEntry<Enchantment> FROST_WALKER = of(Enchantments.FROST_WALKER);
    static final RegistryEntry<Enchantment> IMPALING = of(Enchantments.IMPALING);
    static final RegistryEntry<Enchantment> INFINITY = of(Enchantments.INFINITY);
    static final RegistryEntry<Enchantment> KNOCKBACK = of(Enchantments.KNOCKBACK);
    static final RegistryEntry<Enchantment> LOOTING = of(Enchantments.LOOTING);
    static final RegistryEntry<Enchantment> LOYALTY = of(Enchantments.LOYALTY);
    static final RegistryEntry<Enchantment> LUCK_OF_THE_SEA = of(Enchantments.LUCK_OF_THE_SEA);
    static final RegistryEntry<Enchantment> LURE = of(Enchantments.LURE);
    static final RegistryEntry<Enchantment> MENDING = of(Enchantments.MENDING);
    static final RegistryEntry<Enchantment> MULTISHOT = of(Enchantments.MULTISHOT);
    static final RegistryEntry<Enchantment> PIERCING = of(Enchantments.PIERCING);
    static final RegistryEntry<Enchantment> POWER = of(Enchantments.POWER);
    static final RegistryEntry<Enchantment> PROJECTILE_PROTECTION = of(Enchantments.PROJECTILE_PROTECTION);
    static final RegistryEntry<Enchantment> PROTECTION = of(Enchantments.PROTECTION);
    static final RegistryEntry<Enchantment> PUNCH = of(Enchantments.PUNCH);
    static final RegistryEntry<Enchantment> QUICK_CHARGE = of(Enchantments.QUICK_CHARGE);
    static final RegistryEntry<Enchantment> RESPIRATION = of(Enchantments.RESPIRATION);
    static final RegistryEntry<Enchantment> RIPTIDE = of(Enchantments.RIPTIDE);
    static final RegistryEntry<Enchantment> SHARPNESS = of(Enchantments.SHARPNESS);
    static final RegistryEntry<Enchantment> SILK_TOUCH = of(Enchantments.SILK_TOUCH);
    static final RegistryEntry<Enchantment> SMITE = of(Enchantments.SMITE);
    static final RegistryEntry<Enchantment> SOUL_SPEED = of(Enchantments.SOUL_SPEED);
    static final RegistryEntry<Enchantment> SWEEPING_EDGE = of(Enchantments.SWEEPING_EDGE);
    static final RegistryEntry<Enchantment> SWIFT_SNEAK = of(Enchantments.SWIFT_SNEAK);
    static final RegistryEntry<Enchantment> TAGGED = of(
        RegistryKey.of(RegistryKeys.ENCHANTMENT, Identifier.of("enchanttweaker", "tagged")));
    static final RegistryEntry<Enchantment> THORNS = of(Enchantments.THORNS);
    static final RegistryEntry<Enchantment> UNBREAKING = of(Enchantments.UNBREAKING);
    static final RegistryEntry<Enchantment> VANISHING_CURSE = of(Enchantments.VANISHING_CURSE);

    static Registry<Enchantment> registry() {
        return ETTestHelper.server.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT);
    }

    static RegistryEntry<Enchantment> of(RegistryKey<Enchantment> key) {
        return registry().getOrThrow(key);
    }

    /** the vanilla enchantment a setting's name ends with */
    static RegistryEntry<Enchantment> of(String path) {
        return of(RegistryKey.of(RegistryKeys.ENCHANTMENT, Identifier.ofVanilla(path)));
    }
}
