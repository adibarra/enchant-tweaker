package com.adibarra.enchanttweaker.client;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import com.adibarra.enchanttweaker.ETConfigSchema;

/**
 * player-facing text for config names and values, shared by the config screens
 */
@Environment(EnvType.CLIENT)
final class ETConfigText {

    private ETConfigText() {
    }

    /**
     * translatable text under the config prefix
     *
     * @param key
     *            the key after "config.enchanttweaker."
     * @param arguments
     *            the format arguments
     * @return a mutable translatable text
     */
    static MutableComponent uiText(String key, Object... arguments) {
        return Component.translatable("config.enchanttweaker." + key, arguments);
    }

    /** option name from the schema in the current language */
    static MutableComponent optionName(String key) {
        return Component.literal(translated(ETConfigSchema.option(key).name()));
    }

    /** schema label in the current language */
    static String translated(ETConfigSchema.Label label) {
        return label.resolve(Language.getInstance()::getOrDefault);
    }

    /** translated category name, or all categories when empty */
    static MutableComponent categoryName(String category) {
        return uiText(category.isEmpty() ? "category.all" : "category." + category);
    }

    /**
     * format a raw value for display
     *
     * @param key
     *            the option key, which decides the value type
     * @param value
     *            the raw value
     * @return on or off for booleans, an empty list label, an invalid label or the
     *         literal value
     */
    static Component valueText(String key, String value) {
        ETConfigSchema.ValueType type = ETConfigSchema.typeOf(key);
        if (type == ETConfigSchema.ValueType.BOOLEAN) {
            String normalized = ETConfigSchema.normalizeValue(key, value);
            if (normalized != null)
                return uiText(Boolean.parseBoolean(normalized) ? "value.on" : "value.off");
        } else if ((type == ETConfigSchema.ValueType.LIST || type == ETConfigSchema.ValueType.PAIRS)
            && value.isBlank()) {
            return uiText("value.empty");
        } else if (!value.isEmpty()) {
            return Component.literal(value);
        }
        return uiText("value.invalid", value);
    }

    /**
     * underline every case-insensitive occurrence of the search words
     *
     * @param text
     *            the plain text
     * @param words
     *            lowercase search words
     * @return the text with matches underlined
     */
    static MutableComponent highlighted(String text, List<String> words) {
        String lower = text.toLowerCase(Locale.ROOT);
        if (words.isEmpty() || lower.length() != text.length())
            return Component.literal(text);
        boolean[] marked = new boolean[text.length()];
        for (String word : words) {
            for (int i = lower.indexOf(word); i >= 0; i = lower.indexOf(word, i + 1))
                Arrays.fill(marked, i, i + word.length(), true);
        }
        MutableComponent result = Component.empty();
        int start = 0;
        for (int i = 1; i <= text.length(); i++) {
            if (i == text.length() || marked[i] != marked[start]) {
                MutableComponent part = Component.literal(text.substring(start, i));
                result.append(marked[start] ? part.withStyle(ChatFormatting.UNDERLINE) : part);
                start = i;
            }
        }
        return result;
    }
}
