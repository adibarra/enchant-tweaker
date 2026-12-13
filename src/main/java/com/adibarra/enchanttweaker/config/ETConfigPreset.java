package com.adibarra.enchanttweaker.config;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * small explicit patches, unlisted settings and the master switch are never
 * changed
 */
public enum ETConfigPreset {
    VANILLA_QOL("Vanilla QoL",
        "One-level renaming, returning void tridents, readable Roman numerals, and highlighted max-level names. No level caps or combat rules are changed.",
        patch("cheap_names", "true", "loyal_void_tridents", "true", "roman_numerals", "true", "shiny_name",
            "true")), EXPANDED_PROGRESSION("Expanded Progression",
                "A 100-level anvil threshold, gentler prior-work growth, and higher Channeling, Flame, Looting, Mending, and Multishot caps with their scaling effects enabled.",
                patch("not_too_expensive", "true", "nte_max_cost", "100", "prior_work_cheaper", "true",
                    "pw_cost_multiplier", "1.33", "prior_work_free", "false", "capmod_enabled", "true", "channeling",
                    "2", "flame", "3", "looting", "5", "mending", "3", "multishot", "3", "more_channeling", "true",
                    "more_flame", "true", "more_flame_per_level", "2", "more_looting", "true",
                    "more_looting_multiplier", "0.5", "more_mending", "true", "more_mending_step", "0.05",
                    "more_mending_floor", "0.1", "more_multishot", "true", "more_multishot_per_level", "2",
                    "roman_numerals", "true")), RESTRICTED_TRADING("Restricted Trading",
                        "Set four uses as the global fallback for enchanted offers, disable their restocking, and block Mending trades. Other per-enchantment limits take precedence, even above four; ordinary trades are unaffected.",
                        patch("villager_trade_limits", "true", "enchant_trade_max_uses", "4", "enchant_trade_restock",
                            "false", "trade_mending", "0", "trade_minecraft:mending", "0"));

    private final String displayName;
    private final String description;
    private final Map<String, String> patch;

    /**
     * create a preset with its fallback text and settings patch
     *
     * @param displayName
     *            the fallback name shown in the preset list
     * @param description
     *            the fallback description shown in the tooltip and preview
     * @param patch
     *            the setting keys and values the preset applies
     */
    ETConfigPreset(String displayName, String description, Map<String, String> patch) {
        this.displayName = displayName;
        this.description = description;
        this.patch = patch;
    }

    /** lowercase preset id used in translation keys */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** fallback display name of the preset */
    public String displayName() {
        return displayName;
    }

    /** fallback description of the preset */
    public String description() {
        return description;
    }

    /** read-only map of setting keys to the values the preset applies */
    public Map<String, String> patch() {
        return patch;
    }

    /**
     * build an ordered read-only patch from alternating keys and values
     *
     * @param entries
     *            keys at even indexes, each followed by its value
     * @return an unmodifiable map that keeps the given order
     */
    private static Map<String, String> patch(String... entries) {
        Map<String, String> result = new LinkedHashMap<>();
        for (int i = 0; i < entries.length; i += 2)
            result.put(entries[i], entries[i + 1]);
        return Collections.unmodifiableMap(result);
    }
}
