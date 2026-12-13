package com.adibarra.utils;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.util.Identifier;

import com.adibarra.enchanttweaker.ETConfig;

public class ADUtils {
    private ADUtils() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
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
            if (id != null)
                ids.add(id);
        }
        return ids;
    }

    /**
     * gets the shared deny-list for generation, loot and trade offers
     *
     * @return the disabled ids, or an empty set when the feature is off
     */
    public static Set<Identifier> disabledEnchantments() {
        if (!ETConfig.enabled("disable_enchantments_enabled"))
            return Set.of();
        return parseIds(ETConfig.getOrDefault("disable_enchantments", ""));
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
