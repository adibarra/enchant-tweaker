package com.adibarra.enchanttweaker.commands.suggestions;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;

/** tab-completion for the `/et config ` value argument */
public final class ValueSuggestion {

    private ValueSuggestion() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
    }

    /**
     * suggests values for a key, completing only the last entry of a list value or
     * the last id of a pair list
     *
     * @param key
     *            the config key
     * @param registryManager
     *            the registries used for enchantment and damage type ids
     * @param builder
     *            the suggestions builder positioned at the value
     * @return the suggestions
     */
    public static CompletableFuture<Suggestions> suggest(String key, RegistryAccess registryManager,
        SuggestionsBuilder builder) {
        List<String> candidates = candidatesFor(key, registryManager);
        String remaining = builder.getRemaining();
        String prefix = "";
        ETConfigSchema.ValueType type = ETConfigSchema.typeOf(key);
        if (type == ETConfigSchema.ValueType.LIST || type == ETConfigSchema.ValueType.PAIRS) {
            int segmentStart = Math.max(remaining.lastIndexOf(','),
                type == ETConfigSchema.ValueType.PAIRS ? remaining.lastIndexOf('+') : -1) + 1;
            if (segmentStart > 0) {
                while (segmentStart < remaining.length() && Character.isWhitespace(remaining.charAt(segmentStart)))
                    segmentStart++;
                prefix = remaining.substring(0, segmentStart);
            }
        }

        String query = remaining.substring(prefix.length()).toLowerCase(Locale.ROOT);
        for (String candidate : candidates) {
            if (candidate.toLowerCase(Locale.ROOT).startsWith(query))
                builder.suggest(prefix + candidate);
        }
        return builder.buildFuture();
    }

    /**
     * gets the values worth suggesting for a key, ignoring what has been typed
     *
     * @param key
     *            the config key
     * @param registryManager
     *            the registries used for enchantment and damage type ids
     * @return the candidates, empty for unknown and reserved keys
     */
    public static List<String> candidatesFor(String key, RegistryAccess registryManager) {
        ETConfigSchema.Option option = ETConfigSchema.option(key);
        if (option == null || ETConfigSchema.isReserved(option.key()))
            return List.of();
        key = option.key();
        return switch (option.type()) {
            case BOOLEAN -> List.of("true", "false");
            case INTEGER, DECIMAL -> currentAndDefault(key);
            case LIST -> switch (key) {
                case "disable_enchantments", "enchant_trade_no_restock", "librarian_books" ->
                    registryPaths(registryManager, Registries.ENCHANTMENT);
                case "protection_bypass_types" -> registryPaths(registryManager, Registries.DAMAGE_TYPE);
                default -> currentAndDefault(key);
            };
            case PAIRS -> registryPaths(registryManager, Registries.ENCHANTMENT);
        };
    }

    private static List<String> currentAndDefault(String key) {
        List<String> out = new ArrayList<>();
        String current = ETConfig.savedValues().get(key);
        if (current != null && !current.isEmpty())
            out.add(current);
        String def = ETConfigSchema.defaultOf(key);
        if (!def.isEmpty() && !out.contains(def))
            out.add(def);
        return out;
    }

    /** vanilla ids drop their namespace, as players write them */
    private static <T> List<String> registryPaths(RegistryAccess registryManager, ResourceKey<Registry<T>> registry) {
        return registryManager.lookupOrThrow(registry).keySet().stream()
            .map(id -> Identifier.DEFAULT_NAMESPACE.equals(id.getNamespace()) ? id.getPath() : id.toString()).sorted()
            .toList();
    }
}
