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
    VANILLA_QOL("cheap_names", "true", "loyal_void_tridents", "true", "roman_numerals", "true", "shiny_name",
        "true"), EXPANDED_PROGRESSION("not_too_expensive", "true", "nte_max_cost", "100", "prior_work_cheaper", "true",
            "pw_cost_multiplier", "1.33", "prior_work_free", "false", "capmod_enabled", "true", "channeling", "2",
            "flame", "3", "looting", "5", "mending", "3", "multishot", "3", "more_channeling", "true", "more_flame",
            "true", "more_flame_per_level", "2", "more_looting", "true", "more_looting_multiplier", "0.5",
            "more_mending", "true", "more_mending_step", "0.05", "more_mending_floor", "0.1", "more_multishot", "true",
            "more_multishot_per_level", "2", "roman_numerals", "true"), RESTRICTED_TRADING("villager_trade_limits",
                "true", "enchant_trade_max_uses", "4", "enchant_trade_restock", "false", "trade_mending", "0",
                "trade_minecraft:mending", "0");

    private final Map<String, String> patch;

    /**
     * create a preset from alternating keys and values
     *
     * @param entries
     *            setting keys at even indexes, each followed by the value the
     *            preset applies
     */
    ETConfigPreset(String... entries) {
        Map<String, String> patch = new LinkedHashMap<>();
        for (int i = 0; i < entries.length; i += 2)
            patch.put(entries[i], entries[i + 1]);
        this.patch = Collections.unmodifiableMap(patch);
    }

    /** lowercase preset id used in translation keys */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * read-only map of setting keys to the values the preset applies, in display
     * order
     */
    public Map<String, String> patch() {
        return patch;
    }
}
