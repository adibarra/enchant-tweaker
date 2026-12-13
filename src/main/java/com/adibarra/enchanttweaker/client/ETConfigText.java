package com.adibarra.enchanttweaker.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;

/**
 * player-facing text for config names, values and sources, shared by the config
 * screens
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
    static MutableText uiText(String key, Object... arguments) {
        return Text.translatable("config.enchanttweaker." + key, arguments);
    }

    /** option name from the schema */
    static MutableText optionName(String key) {
        return Text.literal(ETConfigSchema.option(key).name());
    }

    /** translated category name, or all categories when empty */
    static MutableText categoryName(String category) {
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
    static Text valueText(String key, String value) {
        ETConfigSchema.ValueType type = ETConfigSchema.typeOf(key);
        if (type == ETConfigSchema.ValueType.BOOLEAN) {
            String normalized = ETConfigSchema.normalizeValue(key, value);
            if (normalized != null)
                return uiText(Boolean.parseBoolean(normalized) ? "value.on" : "value.off");
        } else if (type == ETConfigSchema.ValueType.LIST && value.isBlank()) {
            return uiText("value.empty");
        } else if (!value.isEmpty()) {
            return Text.literal(value);
        }
        return uiText("value.invalid", value);
    }

    /** where the effective value of a key comes from */
    static Text sourceName(String key) {
        if (ETConfigSchema.isClientLocal(key))
            return uiText("source.cosmetic");
        return uiText(switch (ETConfig.connectionState()) {
            case LOCAL -> "source.local";
            case WAITING -> "source.waiting";
            case SYNCED -> "source.server";
            case UNSUPPORTED -> "source.unsupported";
        });
    }
}
