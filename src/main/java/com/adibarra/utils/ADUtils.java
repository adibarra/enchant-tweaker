package com.adibarra.utils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

import com.adibarra.enchanttweaker.ETConfig;

public class ADUtils {
    /** datapack tag of enchantments disabled on top of the config list */
    public static final TagKey<Enchantment> DISABLED_TAG = TagKey.of(RegistryKeys.ENCHANTMENT,
        new Identifier("enchanttweaker", "disabled"));

    private static volatile ParsedIds disabledCache = new ParsedIds("", Set.of());
    private static volatile ParsedPairs compatibleCache = new ParsedPairs("", Set.of());

    private ADUtils() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
    }

    private record ParsedIds(String raw, Set<Identifier> ids) {
    }

    private record ParsedPairs(String raw, Set<List<Identifier>> pairs) {
    }

    /**
     * parses a comma-separated id list where bare names mean the minecraft
     * namespace
     *
     * @param raw
     *            the comma-separated list
     * @return the parsed ids, skipping malformed entries
     */
    public static Set<Identifier> parseIds(String raw) {
        Set<Identifier> ids = new HashSet<>();
        for (String entry : raw.split(",")) {
            Identifier id = Identifier.tryParse(entry.trim());
            if (id != null && !id.getPath().isEmpty())
                ids.add(id);
        }
        return ids;
    }

    /** the only books librarians may sell, or an empty set for no limit */
    public static Set<Identifier> librarianBooks() {
        if (!ETConfig.enabled("librarian_books_enabled"))
            return Set.of();
        return parseIds(ETConfig.getOrDefault("librarian_books", ""));
    }

    /**
     * gets the shared deny-list for generation, loot and trade offers
     *
     * @return the disabled ids, or an empty set when the feature is off
     */
    private static Set<Identifier> disabledEnchantments() {
        if (!ETConfig.enabled("disable_enchantments_enabled"))
            return Set.of();
        String raw = ETConfig.getOrDefault("disable_enchantments", "");
        ParsedIds cached = disabledCache;
        if (!cached.raw().equals(raw)) {
            cached = new ParsedIds(raw, Set.copyOf(parseIds(raw)));
            disabledCache = cached;
        }
        return cached.ids();
    }

    /**
     * parses comma-separated a+b pairs where bare names mean the minecraft
     * namespace, storing each pair in both orders
     *
     * @param raw
     *            the comma-separated pairs
     * @return the parsed pairs, skipping malformed entries and pairs of one id
     */
    private static Set<List<Identifier>> parsePairs(String raw) {
        Set<List<Identifier>> pairs = new HashSet<>();
        for (String entry : raw.split(",")) {
            String[] ids = entry.split("\\+");
            if (ids.length != 2)
                continue;
            Identifier first = Identifier.tryParse(ids[0].trim());
            Identifier second = Identifier.tryParse(ids[1].trim());
            if (first != null && second != null && !first.equals(second)) {
                pairs.add(List.of(first, second));
                pairs.add(List.of(second, first));
            }
        }
        return Set.copyOf(pairs);
    }

    /**
     * checks whether the config lists two enchantments as a compatible pair
     *
     * @param first
     *            one enchantment
     * @param second
     *            the other enchantment
     * @return true if the pair is listed in either order and the feature is on
     */
    public static boolean areCompatible(Enchantment first, Enchantment second) {
        if (!ETConfig.enabled("compatible_enchantments_enabled"))
            return false;
        String raw = ETConfig.getOrDefault("compatible_enchantments", "");
        ParsedPairs cached = compatibleCache;
        if (!cached.raw().equals(raw)) {
            cached = new ParsedPairs(raw, parsePairs(raw));
            compatibleCache = cached;
        }
        if (cached.pairs().isEmpty())
            return false;
        Identifier firstId = Registries.ENCHANTMENT.getId(first);
        Identifier secondId = Registries.ENCHANTMENT.getId(second);
        return firstId != null && secondId != null && cached.pairs().contains(List.of(firstId, secondId));
    }

    /**
     * the level an enchantment acts at when existing items are enforced
     *
     * @param enchantment
     *            the enchantment
     * @param level
     *            the level stored on the item
     * @return 0 for disabled enchantments, the cap for levels above it, otherwise
     *         the stored level
     */
    public static int enforcedLevel(Enchantment enchantment, int level) {
        if (level <= 0 || !ETConfig.enabled("enforce_existing"))
            return level;
        if (isDisabled(enchantment))
            return 0;
        if (!ETConfig.enabled("capmod_enabled"))
            return level;
        int cap = ETConfig.getCapmodLevel(Registries.ENCHANTMENT.getId(enchantment), -1);
        return cap < 0 ? level : Math.min(level, cap);
    }

    /**
     * checks whether an enchantment is disabled by the config list or the datapack
     * tag
     *
     * @param enchantment
     *            the enchantment
     * @return true if the enchantment can no longer be obtained
     */
    public static boolean isDisabled(Enchantment enchantment) {
        return containsEnchantment(disabledEnchantments(), enchantment)
            || ETConfig.enabled("mod_enabled") && Registries.ENCHANTMENT.getEntry(enchantment).isIn(DISABLED_TAG);
    }

    /**
     * checks whether an enchantment's registry id is in a set
     *
     * @param ids
     *            the ids to search
     * @param enchantment
     *            the enchantment
     * @return true if the enchantment is registered under one of the ids
     */
    public static boolean containsEnchantment(Set<Identifier> ids, Enchantment enchantment) {
        if (ids.isEmpty())
            return false;
        Identifier id = Registries.ENCHANTMENT.getId(enchantment);
        return id != null && ids.contains(id);
    }

    /**
     * decides whether a binding curse roll keeps the item instead of dropping it
     *
     * @param level
     *            the binding level
     * @param step
     *            the keep chance gained per level above one
     * @param roll
     *            a uniform roll in [0, 1)
     * @return true if the item stays with the player
     */
    public static boolean bindingKeepsItem(int level, double step, float roll) {
        double dropChance = Math.clamp(1.0 - step * (level - 1.0), 0.0, 1.0);
        return roll >= dropChance;
    }

    /**
     * decides whether an infinity roll preserves the arrow
     *
     * @param level
     *            the infinity level
     * @param percentPerLevel
     *            the save chance per level
     * @param roll
     *            a uniform roll in [0, 1)
     * @return true if the arrow is not consumed
     */
    public static boolean infinityPreservesArrow(int level, double percentPerLevel, float roll) {
        double consumeChance = Math.clamp(1.0 - percentPerLevel * level, 0.0, 1.0);
        return roll >= consumeChance;
    }
}
