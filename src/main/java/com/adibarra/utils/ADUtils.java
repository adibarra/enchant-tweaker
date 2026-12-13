package com.adibarra.utils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.util.Identifier;
import net.minecraft.util.collection.DefaultedList;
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
     * parses a comma-separated list, bare names refer only to the minecraft
     * namespace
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
     * shared effective deny-list for generation, loot, and existing trade offers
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

    public static boolean isEnchantmentDisabled(Enchantment enchantment) {
        Set<Identifier> disabled = disabledEnchantments();
        if (disabled.isEmpty())
            return false;
        Identifier id = Registries.ENCHANTMENT.getId(enchantment);
        return id != null && disabled.contains(id);
    }

    /**
     * represents an inventory
     */
    public record Inventory(List<ItemStack> inv) {
        public Inventory(ItemStack inv) {
            this(List.of(inv));
        }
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
     * gets a player's hotbar
     *
     * @param player
     *            the player
     * @return the hotbar inventory
     */
    public static Inventory getPlayerHotbar(PlayerEntity player) {
        int size = PlayerInventory.getHotbarSize();
        List<ItemStack> list = DefaultedList.ofSize(size, ItemStack.EMPTY);
        for (int i = 0; i < size; i++) {
            list.set(i, player.getInventory().getStack(i));
        }
        return new Inventory(list);
    }

    /**
     * gets an item that matches the condition from the given inventories checks
     * inventories in order, returning a random matching item from the first
     * inventory that has one
     *
     * @param inventories
     *            the inventories to search
     * @param condition
     *            the condition
     * @return the matching item, or null if none was found
     */
    public static ItemStack getMatchingItem(List<Inventory> inventories, Predicate<ItemStack> condition) {
        for (Inventory inventory : inventories) {
            List<ItemStack> list = new ArrayList<>();
            for (ItemStack stack : inventory.inv()) {
                if (stack != null && !stack.isEmpty() && condition.test(stack)) {
                    list.add(stack);
                }
            }
            if (list.isEmpty())
                continue;
            return list.get(ThreadLocalRandom.current().nextInt(list.size()));
        }
        return null;
    }

    /**
     * returns whether a binding curse roll keeps the item instead of dropping it
     */
    public static boolean bindingKeepsItem(int level, double step, float roll) {
        double dropChance = Math.clamp(1.0 + step - step * level, 0.0, 1.0);
        return roll >= dropChance;
    }

    /** returns whether an infinity roll preserves the arrow */
    public static boolean infinityPreservesArrow(int level, double percentPerLevel, float roll) {
        double consumeChance = Math.clamp(1.0 - percentPerLevel * level, 0.0, 1.0);
        return roll >= consumeChance;
    }
}
