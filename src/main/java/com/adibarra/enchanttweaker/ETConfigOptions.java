package com.adibarra.enchanttweaker;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.adibarra.enchanttweaker.ETConfigSchema.Label;
import com.adibarra.enchanttweaker.ETConfigSchema.Option;
import com.adibarra.enchanttweaker.ETConfigSchema.Scope;
import com.adibarra.enchanttweaker.ETConfigSchema.ValueType;

/**
 * the bundled options with the translation keys of their player-facing names
 * and descriptions. each option uses config.enchanttweaker.option.key and
 * config.enchanttweaker.option.key.description, and the per-enchantment options
 * share the template keys with the game's enchantment name as an argument
 */
final class ETConfigOptions {

    private record EnchantmentOption(String path, int vanillaMax, int vanillaWeight) {
    }

    private static final String PREFIX = "config.enchanttweaker.";
    private static final List<EnchantmentOption> ENCHANTMENTS = List.of(new EnchantmentOption("aqua_affinity", 1, 2),
        new EnchantmentOption("blast_protection", 4, 2), new EnchantmentOption("depth_strider", 3, 2),
        new EnchantmentOption("feather_falling", 4, 5), new EnchantmentOption("fire_protection", 4, 5),
        new EnchantmentOption("frost_walker", 2, 2), new EnchantmentOption("projectile_protection", 4, 5),
        new EnchantmentOption("protection", 4, 10), new EnchantmentOption("respiration", 3, 2),
        new EnchantmentOption("soul_speed", 3, 1), new EnchantmentOption("swift_sneak", 3, 1),
        new EnchantmentOption("thorns", 3, 1), new EnchantmentOption("binding_curse", 1, 1),
        new EnchantmentOption("vanishing_curse", 1, 1), new EnchantmentOption("bane_of_arthropods", 5, 5),
        new EnchantmentOption("breach", 4, 2), new EnchantmentOption("density", 5, 5),
        new EnchantmentOption("fire_aspect", 2, 2), new EnchantmentOption("impaling", 5, 2),
        new EnchantmentOption("knockback", 2, 5), new EnchantmentOption("looting", 3, 2),
        new EnchantmentOption("lunge", 3, 5), new EnchantmentOption("sharpness", 5, 10),
        new EnchantmentOption("smite", 5, 5), new EnchantmentOption("sweeping_edge", 3, 2),
        new EnchantmentOption("wind_burst", 3, 2), new EnchantmentOption("channeling", 1, 1),
        new EnchantmentOption("flame", 1, 2), new EnchantmentOption("infinity", 1, 1),
        new EnchantmentOption("loyalty", 3, 5), new EnchantmentOption("multishot", 1, 2),
        new EnchantmentOption("piercing", 4, 10), new EnchantmentOption("power", 5, 10),
        new EnchantmentOption("punch", 2, 2), new EnchantmentOption("quick_charge", 3, 5),
        new EnchantmentOption("riptide", 3, 2), new EnchantmentOption("efficiency", 5, 10),
        new EnchantmentOption("fortune", 3, 2), new EnchantmentOption("lure", 3, 2),
        new EnchantmentOption("luck_of_the_sea", 3, 2), new EnchantmentOption("mending", 1, 2),
        new EnchantmentOption("silk_touch", 1, 1), new EnchantmentOption("unbreaking", 3, 5));

    private ETConfigOptions() {
    }

    /** builds every bundled option in properties file order */
    static Map<String, Option> define() {
        Map<String, Option> options = new LinkedHashMap<>();
        integer(options, "config_version", 1, "internal", 0, Integer.MAX_VALUE, "version", null, null);
        add(options, new Option("mod_enabled", ValueType.BOOLEAN, "true", "master_switch", name("mod_enabled"),
            description("mod_enabled"), null, null, null, Scope.SERVER, true, null, null));

        String category = "anvil_tweaks";
        flag(options, "cheap_names", false, category, "mod_enabled", null);
        flag(options, "not_too_expensive", false, category, "mod_enabled", null);
        integer(options, "nte_max_cost", Integer.MAX_VALUE, category, 0, Integer.MAX_VALUE, "XP levels",
            "not_too_expensive", null);
        flag(options, "prior_work_cheaper", false, category, "mod_enabled", null);
        decimal(options, "pw_cost_multiplier", 1.33, category, 0, Double.MAX_VALUE, "multiplier", "prior_work_cheaper",
            null);
        flag(options, "prior_work_free", false, category, "mod_enabled", null);
        flag(options, "sturdy_anvils", false, category, "mod_enabled", null);
        decimal(options, "anvil_damage_chance", 0.06, category, 0, 1, "probability per use", "sturdy_anvils", null);
        flag(options, "anvil_repair", false, category, "mod_enabled", null);
        integer(options, "anvil_repair_ingot_cost", 9, category, 0, Integer.MAX_VALUE, "iron ingots", "anvil_repair",
            null);

        category = "enhanced_enchantments";
        flag(options, "more_binding", false, category, "mod_enabled", null);
        decimal(options, "more_binding_step", 0.1, category, -Double.MAX_VALUE, Double.MAX_VALUE,
            "probability per extra level", "more_binding", null);
        flag(options, "more_channeling", false, category, "mod_enabled", null);
        flag(options, "more_flame", false, category, "mod_enabled", null);
        integer(options, "more_flame_per_level", 2, category, 0, Integer.MAX_VALUE, "seconds per extra level",
            "more_flame", null);
        flag(options, "more_infinity", false, category, "mod_enabled", null);
        decimal(options, "more_infinity_pct", 0.03, category, -Double.MAX_VALUE, Double.MAX_VALUE,
            "probability per level", "more_infinity", null);
        flag(options, "more_looting", false, category, "mod_enabled", null);
        decimal(options, "more_looting_multiplier", 0.5, category, 0, Double.MAX_VALUE, "bonus per level",
            "more_looting", null);
        flag(options, "more_mending", false, category, "mod_enabled", null);
        decimal(options, "more_mending_step", 0.05, category, -Double.MAX_VALUE, Double.MAX_VALUE,
            "XP per durability per level", "more_mending", null);
        decimal(options, "more_mending_floor", 0.1, category, 0, 0.6, "XP per durability", "more_mending", null);
        flag(options, "more_multishot", false, category, "mod_enabled", null);
        integer(options, "more_multishot_per_level", 2, category, 0, Integer.MAX_VALUE, "projectiles per level",
            "more_multishot", null);
        flag(options, "more_protection", false, category, "mod_enabled", null);
        decimal(options, "more_protection_base", 0.96, category, 0, 1, "damage multiplier per EPF", "more_protection",
            null);
        flag(options, "more_fire_protection", false, category, "mod_enabled", null);
        decimal(options, "more_fire_protection_base", 0.85, category, 0, 1, "duration multiplier per level",
            "more_fire_protection", null);
        flag(options, "more_blast_protection", false, category, "mod_enabled", null);
        decimal(options, "more_blast_protection_base", 0.85, category, 0, 1, "knockback multiplier per level",
            "more_blast_protection", null);

        category = "other_tweaks";
        flag(options, "disable_enchantments_enabled", false, category, "mod_enabled", null);
        list(options, "disable_enchantments", category, "disable_enchantments_enabled");
        flag(options, "enforce_existing", false, category, "mod_enabled", null);
        flag(options, "axes_not_tools", false, category, "mod_enabled", null);
        flag(options, "axe_weapons", false, category, "mod_enabled", null);
        flag(options, "better_mending", false, category, "mod_enabled", null);
        flag(options, "bow_infinity_fix", false, category, "mod_enabled", "more_infinity");
        flag(options, "bow_looting", false, category, "mod_enabled", null);
        flag(options, "grindstone_disenchant", false, category, "mod_enabled", null);
        flag(options, "grindstone_disenchant_keep_item", true, category, "grindstone_disenchant", null);
        integer(options, "grindstone_disenchant_cost", 0, category, 0, 100, "levels per enchantment",
            "grindstone_disenchant", null);
        flag(options, "grindstone_remove_curses", false, category, "mod_enabled", null);
        integer(options, "grindstone_curse_cost", 5, category, 0, 100, "levels per curse", "grindstone_remove_curses",
            null);
        flag(options, "free_lunge", false, category, "mod_enabled", null);
        flag(options, "god_armor", false, category, "mod_enabled", null);
        flag(options, "god_weapons", false, category, "mod_enabled", null);
        flag(options, "compatible_enchantments_enabled", false, category, "mod_enabled", null);
        pairs(options, "compatible_enchantments", category, "compatible_enchantments_enabled");
        flag(options, "infinite_mending", false, category, "mod_enabled", null);
        flag(options, "no_mending_unbreaking", false, category, "mod_enabled", null);
        flag(options, "loyal_void_tridents", false, category, "mod_enabled", null);
        flag(options, "multishot_piercing", false, category, "mod_enabled", null);
        flag(options, "no_lunge_backlash", false, category, "mod_enabled", null);
        flag(options, "no_soul_speed_backlash", false, category, "mod_enabled", null);
        flag(options, "no_thorns_backlash", false, category, "mod_enabled", null);
        flag(options, "protection_bypass_enabled", false, category, "mod_enabled", null);
        list(options, "protection_bypass_types", category, "protection_bypass_enabled");
        clientFlag(options, "roman_numerals", true, category);
        clientFlag(options, "shiny_name", false, category);
        clientFlag(options, "max_level_tooltips", true, category);
        flag(options, "xp_scaling", false, category, "mod_enabled", null);
        integer(options, "xp_scaling_base", 7, category, Integer.MIN_VALUE, Integer.MAX_VALUE, "XP", "xp_scaling",
            null);
        integer(options, "xp_scaling_step", 2, category, Integer.MIN_VALUE, Integer.MAX_VALUE, "XP per level",
            "xp_scaling", null);
        flag(options, "trident_weapons", false, category, "mod_enabled", null);
        flag(options, "mace_weapons", false, category, "mod_enabled", null);

        category = "villager_trade_limits";
        flag(options, "villager_trade_limits", false, category, "mod_enabled", null);
        integer(options, "enchant_trade_max_uses", -1, category, -1, Integer.MAX_VALUE, "trade uses",
            "villager_trade_limits", "disable_enchantments_enabled");
        flag(options, "enchant_trade_restock", true, category, "villager_trade_limits", null);
        list(options, "enchant_trade_no_restock", category, "villager_trade_limits");
        for (EnchantmentOption enchantment : ENCHANTMENTS)
            add(options, tradeOption("trade_" + enchantment.path(), "minecraft:" + enchantment.path(),
                enchantmentName(enchantment.path())));
        flag(options, "book_price_enabled", false, category, "mod_enabled", null);
        decimal(options, "book_price_multiplier", 1.0, category, 0, 10, "multiplier", "book_price_enabled", null);
        integer(options, "book_price_max", 64, category, 1, 64, "emeralds", "book_price_enabled", null);
        flag(options, "librarian_books_enabled", false, category, "mod_enabled", null);
        list(options, "librarian_books", category, "librarian_books_enabled");

        category = "modify_max_enchantment_levels";
        flag(options, "capmod_enabled", false, category, "mod_enabled", null);
        flag(options, "capmod_table_levels", false, category, "capmod_enabled", null);
        for (EnchantmentOption enchantment : ENCHANTMENTS) {
            Label scaling = label("scaling." + enchantment.path());
            add(options,
                new Option(enchantment.path(), ValueType.INTEGER, "-1", category,
                    label("template.max_level", enchantmentName(enchantment.path())),
                    label("template.max_level.description", enchantment.vanillaMax(), scaling), -1.0, 255.0,
                    "enchantment levels", Scope.SERVER, false, "capmod_enabled", "disable_enchantments_enabled"));
        }

        category = "enchantment_rarity";
        flag(options, "enchant_weights_enabled", false, category, "mod_enabled", null);
        for (EnchantmentOption enchantment : ENCHANTMENTS) {
            Label name = enchantmentName(enchantment.path());
            add(options, new Option("weight_" + enchantment.path(), ValueType.INTEGER, "-1", category,
                label("template.weight", name), label("template.weight.description", name, enchantment.vanillaWeight()),
                -1.0, 100.0, "weight", Scope.SERVER, false, "enchant_weights_enabled", "disable_enchantments_enabled"));
        }
        return Collections.unmodifiableMap(options);
    }

    /**
     * describes a per-enchantment trade limit, bundled or namespaced
     *
     * @param key
     *            the config key
     * @param id
     *            the enchantment id shown in the description
     * @param name
     *            the enchantment name argument, a label for bundled keys and the id
     *            for namespaced ones
     * @return the trade limit option
     */
    static Option tradeOption(String key, String id, Object name) {
        String description = id.startsWith("minecraft:") && key.indexOf(':') >= 0
            ? "template.trade.description.vanilla"
            : "template.trade.description";
        return new Option(key, ValueType.INTEGER, "-1", "villager_trade_limits", label("template.trade", name),
            label(description, id), -1.0, (double) Integer.MAX_VALUE, "trade uses", Scope.SERVER, false,
            "villager_trade_limits", "disable_enchantments_enabled");
    }

    private static Label label(String key, Object... arguments) {
        return new Label(PREFIX + key, List.of(arguments));
    }

    private static Label name(String key) {
        return label("option." + key);
    }

    private static Label description(String key) {
        return label("option." + key + ".description");
    }

    private static Label enchantmentName(String path) {
        return new Label("enchantment.minecraft." + path, List.of());
    }

    private static void add(Map<String, Option> options, Option option) {
        if (options.putIfAbsent(option.key(), option) != null)
            throw new IllegalStateException("Duplicate config option: " + option.key());
    }

    private static void flag(Map<String, Option> options, String key, boolean value, String category, String parent,
        String override) {
        add(options, new Option(key, ValueType.BOOLEAN, Boolean.toString(value), category, name(key), description(key),
            null, null, null, Scope.SERVER, false, parent, override));
    }

    private static void clientFlag(Map<String, Option> options, String key, boolean value, String category) {
        add(options, new Option(key, ValueType.BOOLEAN, Boolean.toString(value), category, name(key), description(key),
            null, null, null, Scope.CLIENT, false, "mod_enabled", null));
    }

    private static void integer(Map<String, Option> options, String key, int value, String category, int minimum,
        int maximum, String unit, String parent, String override) {
        add(options, new Option(key, ValueType.INTEGER, Integer.toString(value), category, name(key), description(key),
            (double) minimum, (double) maximum, unit, Scope.SERVER, false, parent, override));
    }

    private static void decimal(Map<String, Option> options, String key, double value, String category, double minimum,
        double maximum, String unit, String parent, String override) {
        add(options, new Option(key, ValueType.DECIMAL, Double.toString(value), category, name(key), description(key),
            minimum, maximum, unit, Scope.SERVER, false, parent, override));
    }

    private static void list(Map<String, Option> options, String key, String category, String parent) {
        add(options, new Option(key, ValueType.LIST, "", category, name(key), description(key), null, null, null,
            Scope.SERVER, false, parent, null));
    }

    private static void pairs(Map<String, Option> options, String key, String category, String parent) {
        add(options, new Option(key, ValueType.PAIRS, "", category, name(key), description(key), null, null, null,
            Scope.SERVER, false, parent, null));
    }
}
