package com.adibarra.utils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jetbrains.annotations.Nullable;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.EnchantmentHolderAccess;

public class ADUtils {
    /** datapack tag of enchantments disabled on top of the config list */
    public static final TagKey<Enchantment> DISABLED_TAG = TagKey.create(Registries.ENCHANTMENT,
        Identifier.fromNamespaceAndPath("enchanttweaker", "disabled"));

    private static volatile ParsedIds disabledCache = new ParsedIds("", Set.of());
    private static volatile ParsedPairs compatibleCache = new ParsedPairs("", Set.of());

    private ADUtils() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
    }

    private static @Nullable Holder<Enchantment> entry(Enchantment enchantment) {
        return ((EnchantmentHolderAccess) (Object) enchantment).enchanttweaker$getEntry();
    }

    /**
     * the id an enchantment is registered under
     *
     * @param enchantment
     *            the enchantment
     * @return the id, or null for an unregistered enchantment
     */
    public static @Nullable Identifier id(Enchantment enchantment) {
        Holder<Enchantment> entry = entry(enchantment);
        return entry == null ? null : entry.unwrapKey().map(ResourceKey::identifier).orElse(null);
    }

    /** checks whether an enchantment is registered under a key */
    public static boolean is(Enchantment enchantment, ResourceKey<Enchantment> key) {
        Holder<Enchantment> entry = entry(enchantment);
        return entry != null && entry.is(key);
    }

    /** checks for sharpness, smite and bane of arthropods */
    public static boolean isWeaponDamage(Enchantment enchantment) {
        return is(enchantment, Enchantments.SHARPNESS) || is(enchantment, Enchantments.SMITE)
            || is(enchantment, Enchantments.BANE_OF_ARTHROPODS);
    }

    /** checks whether two enchantments are the given pair in either order */
    public static boolean isPair(Holder<Enchantment> first, Holder<Enchantment> second, ResourceKey<Enchantment> one,
        ResourceKey<Enchantment> other) {
        return first.is(one) && second.is(other) || first.is(other) && second.is(one);
    }

    /**
     * the level an enchantment acts at on an item
     *
     * @param key
     *            the enchantment
     * @param stack
     *            the item
     * @return the level after enforcing limits, or 0 when the item lacks it
     */
    public static int level(ResourceKey<Enchantment> key, ItemStack stack) {
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
            if (entry.getKey().is(key))
                return enforcedLevel(entry.getKey().value(), entry.getIntValue());
        }
        return 0;
    }

    /** the highest level of an enchantment across an entity's equipment */
    public static int equipmentLevel(ResourceKey<Enchantment> key, LivingEntity entity) {
        int highest = 0;
        for (EquipmentSlot slot : EquipmentSlot.values())
            highest = Math.max(highest, slotLevel(key, entity, slot));
        return highest;
    }

    /** the level in one slot, or 0 when the enchantment doesn't work there */
    private static int slotLevel(ResourceKey<Enchantment> key, LivingEntity entity, EquipmentSlot slot) {
        ItemEnchantments enchantments = entity.getItemBySlot(slot).getOrDefault(DataComponents.ENCHANTMENTS,
            ItemEnchantments.EMPTY);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
            if (entry.getKey().is(key) && entry.getKey().value().matchingSlot(slot))
                return enforcedLevel(entry.getKey().value(), entry.getIntValue());
        }
        return 0;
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

    public static boolean isLibrarian(@Nullable Entity entity) {
        return entity instanceof Villager villager
            && villager.getVillagerData().profession().is(VillagerProfession.LIBRARIAN);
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
        Identifier firstId = id(first);
        Identifier secondId = id(second);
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
        int cap = ETConfig.getCapmodLevel(id(enchantment), -1);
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
        if (containsEnchantment(disabledEnchantments(), enchantment))
            return true;
        Holder<Enchantment> entry = entry(enchantment);
        return entry != null && ETConfig.enabled("mod_enabled") && entry.is(DISABLED_TAG);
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
        Identifier id = id(enchantment);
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
