package com.adibarra.enchanttweaker.test;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * the vanilla enchantments as loaded by the running test server, and one from
 * the test datapack that its tag disables
 */
final class Enchants {
    private Enchants() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
    }

    static final Holder<Enchantment> AQUA_AFFINITY = of(Enchantments.AQUA_AFFINITY);
    static final Holder<Enchantment> BANE_OF_ARTHROPODS = of(Enchantments.BANE_OF_ARTHROPODS);
    static final Holder<Enchantment> BINDING_CURSE = of(Enchantments.BINDING_CURSE);
    static final Holder<Enchantment> BLAST_PROTECTION = of(Enchantments.BLAST_PROTECTION);
    static final Holder<Enchantment> BREACH = of(Enchantments.BREACH);
    static final Holder<Enchantment> CHANNELING = of(Enchantments.CHANNELING);
    static final Holder<Enchantment> DENSITY = of(Enchantments.DENSITY);
    static final Holder<Enchantment> DEPTH_STRIDER = of(Enchantments.DEPTH_STRIDER);
    static final Holder<Enchantment> EFFICIENCY = of(Enchantments.EFFICIENCY);
    static final Holder<Enchantment> FEATHER_FALLING = of(Enchantments.FEATHER_FALLING);
    static final Holder<Enchantment> FIRE_ASPECT = of(Enchantments.FIRE_ASPECT);
    static final Holder<Enchantment> FIRE_PROTECTION = of(Enchantments.FIRE_PROTECTION);
    static final Holder<Enchantment> FLAME = of(Enchantments.FLAME);
    static final Holder<Enchantment> FORTUNE = of(Enchantments.FORTUNE);
    static final Holder<Enchantment> FROST_WALKER = of(Enchantments.FROST_WALKER);
    static final Holder<Enchantment> IMPALING = of(Enchantments.IMPALING);
    static final Holder<Enchantment> INFINITY = of(Enchantments.INFINITY);
    static final Holder<Enchantment> KNOCKBACK = of(Enchantments.KNOCKBACK);
    static final Holder<Enchantment> LOOTING = of(Enchantments.LOOTING);
    static final Holder<Enchantment> LOYALTY = of(Enchantments.LOYALTY);
    static final Holder<Enchantment> LUCK_OF_THE_SEA = of(Enchantments.LUCK_OF_THE_SEA);
    static final Holder<Enchantment> LURE = of(Enchantments.LURE);
    static final Holder<Enchantment> MENDING = of(Enchantments.MENDING);
    static final Holder<Enchantment> MULTISHOT = of(Enchantments.MULTISHOT);
    static final Holder<Enchantment> PIERCING = of(Enchantments.PIERCING);
    static final Holder<Enchantment> POWER = of(Enchantments.POWER);
    static final Holder<Enchantment> PROJECTILE_PROTECTION = of(Enchantments.PROJECTILE_PROTECTION);
    static final Holder<Enchantment> PROTECTION = of(Enchantments.PROTECTION);
    static final Holder<Enchantment> PUNCH = of(Enchantments.PUNCH);
    static final Holder<Enchantment> QUICK_CHARGE = of(Enchantments.QUICK_CHARGE);
    static final Holder<Enchantment> RESPIRATION = of(Enchantments.RESPIRATION);
    static final Holder<Enchantment> RIPTIDE = of(Enchantments.RIPTIDE);
    static final Holder<Enchantment> SHARPNESS = of(Enchantments.SHARPNESS);
    static final Holder<Enchantment> SILK_TOUCH = of(Enchantments.SILK_TOUCH);
    static final Holder<Enchantment> SMITE = of(Enchantments.SMITE);
    static final Holder<Enchantment> SOUL_SPEED = of(Enchantments.SOUL_SPEED);
    static final Holder<Enchantment> SWEEPING_EDGE = of(Enchantments.SWEEPING_EDGE);
    static final Holder<Enchantment> SWIFT_SNEAK = of(Enchantments.SWIFT_SNEAK);
    static final Holder<Enchantment> TAGGED = of(
        ResourceKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath("enchanttweaker", "tagged")));
    static final Holder<Enchantment> THORNS = of(Enchantments.THORNS);
    static final Holder<Enchantment> UNBREAKING = of(Enchantments.UNBREAKING);
    static final Holder<Enchantment> VANISHING_CURSE = of(Enchantments.VANISHING_CURSE);

    static Registry<Enchantment> registry() {
        return ETTestHelper.server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
    }

    static Holder<Enchantment> of(ResourceKey<Enchantment> key) {
        return registry().getOrThrow(key);
    }

    /** the vanilla enchantment a setting's name ends with */
    static Holder<Enchantment> of(String path) {
        return of(ResourceKey.create(Registries.ENCHANTMENT, Identifier.withDefaultNamespace(path)));
    }
}
