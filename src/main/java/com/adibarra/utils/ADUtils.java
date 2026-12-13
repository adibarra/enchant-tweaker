package com.adibarra.utils;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import com.adibarra.enchanttweaker.ETConfig;

@SuppressWarnings("unused")
public class ADUtils {

    private static final Map<Enchantment, String> ENCHANTMENT_PATH_CACHE = new ConcurrentHashMap<>();

    private record IdentifierList(String raw, Set<Identifier> ids) {
    }

    private static volatile IdentifierList disabledEnchantments = new IdentifierList("", Set.of());

    private ADUtils() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
    }

    /**
     * parses a comma-separated list of enchantment ids, bare names refer only to
     * the minecraft namespace
     *
     * @param raw
     *            the comma-separated list
     * @return the parsed ids, skipping malformed entries
     */
    public static Set<Identifier> parseEnchantmentIds(String raw) {
        Set<Identifier> ids = new HashSet<>();
        for (String entry : raw.split(",")) {
            Identifier id = Identifier.tryParse(entry.trim());
            if (id != null)
                ids.add(id);
        }
        return Set.copyOf(ids);
    }

    /**
     * gets the shared deny-list for generation, loot, and existing trade offers
     *
     * @return the disabled ids, or an empty set when the feature is off
     */
    public static Set<Identifier> disabledEnchantments() {
        if (!ETConfig.enabled("disable_enchantments_enabled"))
            return Set.of();
        String raw = ETConfig.getOrDefault("disable_enchantments", "");
        IdentifierList cached = disabledEnchantments;
        if (!cached.raw().equals(raw)) {
            cached = new IdentifierList(raw, parseEnchantmentIds(raw));
            disabledEnchantments = cached;
        }
        return cached.ids();
    }

    /**
     * checks if an enchantment is on the deny-list
     *
     * @param enchantment
     *            the enchantment
     * @return true if the enchantment is disabled
     */
    public static boolean isEnchantmentDisabled(Enchantment enchantment) {
        Set<Identifier> disabled = disabledEnchantments();
        if (disabled.isEmpty())
            return false;
        Identifier id = Registries.ENCHANTMENT.getId(enchantment);
        return id != null && disabled.contains(id);
    }

    /**
     * checks if a stack carries any disabled enchantment
     *
     * @param stack
     *            the item stack
     * @return true if any enchantment on the stack is disabled
     */
    public static boolean hasDisabledEnchantment(ItemStack stack) {
        Set<Identifier> disabled = disabledEnchantments();
        if (disabled.isEmpty())
            return false;
        for (var entry : EnchantmentHelper.getEnchantments(stack).getEnchantments()) {
            Identifier id = Registries.ENCHANTMENT.getId(entry.value());
            if (id != null && disabled.contains(id))
                return true;
        }
        return false;
    }

    /**
     * gets the registry path of an enchantment (e.g. "sharpness", "mending")
     *
     * @param ench
     *            the enchantment
     * @return the path, or empty if not registered
     */
    public static @Nullable String getEnchantmentPath(Enchantment enchantment) {
        String cached = ENCHANTMENT_PATH_CACHE.get(enchantment);
        if (cached != null)
            return cached;
        String path = Registries.ENCHANTMENT.getKey(enchantment).map(key -> key.getValue().getPath()).orElse(null);
        if (path != null)
            ENCHANTMENT_PATH_CACHE.put(enchantment, path);
        return path;
    }

    /**
     * broadcasts a message to all ops on the server
     *
     * @param server
     *            the server to broadcast to
     * @param msg
     *            the message to broadcast
     */
    public static void broadcastOps(MinecraftServer server, MutableText msg) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (server.getPlayerManager().isOperator(player.getGameProfile())) {
                player.sendMessage(msg);
            }
        }
    }

    /**
     * gets a random matching item from the first tier that has one, checking main
     * hand, offhand, armor, hotbar, then the rest of the inventory
     *
     * @param inventory
     *            the player inventory
     * @param condition
     *            the condition
     * @return the matching item, or null if none was found
     */
    public static @Nullable ItemStack getMatchingItem(PlayerInventory inventory, Predicate<ItemStack> condition) {
        ItemStack mainHand = inventory.getMainHandStack();
        if (!mainHand.isEmpty() && condition.test(mainHand))
            return mainHand;
        ItemStack selected = getMatchingItem(inventory.offHand, 0, inventory.offHand.size(), condition);
        if (selected != null)
            return selected;
        selected = getMatchingItem(inventory.armor, 0, inventory.armor.size(), condition);
        if (selected != null)
            return selected;
        selected = getMatchingItem(inventory.main, 0, PlayerInventory.getHotbarSize(), condition);
        if (selected != null)
            return selected;
        return getMatchingItem(inventory.main, PlayerInventory.getHotbarSize(), inventory.main.size(), condition);
    }

    /**
     * gets a random matching item from a slot range
     *
     * @param inventory
     *            the slots to search
     * @param start
     *            the first slot, inclusive
     * @param end
     *            the last slot, exclusive
     * @param condition
     *            the condition
     * @return the matching item, or null if none was found
     */
    private static @Nullable ItemStack getMatchingItem(List<ItemStack> inventory, int start, int end,
        Predicate<ItemStack> condition) {
        ItemStack selected = null;
        int matches = 0;
        for (int slot = start; slot < end; slot++) {
            ItemStack stack = inventory.get(slot);
            if (!stack.isEmpty() && condition.test(stack)
                && (++matches == 1 || ThreadLocalRandom.current().nextInt(matches) == 0)) {
                selected = stack;
            }
        }
        return selected;
    }

    /**
     * returns whether a binding curse roll keeps the item instead of dropping it
     */
    public static boolean bindingKeepsItem(int level, double step, float roll) {
        double dropChance = Math.clamp(1.0 - step * (level - 1.0), 0.0, 1.0);
        return roll >= dropChance;
    }

    /** returns whether an infinity roll preserves the arrow */
    public static boolean infinityPreservesArrow(int level, double percentPerLevel, float roll) {
        double consumeChance = Math.clamp(1.0 - percentPerLevel * level, 0.0, 1.0);
        return roll >= consumeChance;
    }
}
