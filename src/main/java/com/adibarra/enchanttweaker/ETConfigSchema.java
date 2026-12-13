package com.adibarra.enchanttweaker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * schema describing config options shared by runtime validation, commands and
 * the client ui
 */
public final class ETConfigSchema {

    public enum ValueType {
        BOOLEAN, INTEGER, DECIMAL, LIST
    }

    public enum Scope {
        SERVER, CLIENT
    }

    /**
     * metadata for one config option, null bounds, unit, parent and override mean
     * the field does not apply
     */
    public record Option(String key, ValueType type, String defaultValue, String category, String name,
        String description, Double minimum, Double maximum, String unit, Scope scope, boolean restartRequired,
        String parentKey, String overriddenBy) {
    }

    private record EnchantmentOption(String path, String name, int vanillaMax, String scaling) {
    }

    // order matches the two enchantment sections of the properties file
    private static final List<EnchantmentOption> ENCHANTMENTS = List.of(
        new EnchantmentOption("aqua_affinity", "Aqua Affinity", 1,
            "Vanilla underwater mining is an on/off effect. Higher levels add no benefit."),
        new EnchantmentOption("blast_protection", "Blast Protection", 4,
            "Damage reduction shares the EPF cap. More Blast Protection separately scales explosion knockback."),
        new EnchantmentOption("depth_strider", "Depth Strider", 3,
            "Vanilla underwater movement benefits stop at level III."),
        new EnchantmentOption("feather_falling", "Feather Falling", 4,
            "Fall damage reduction shares the vanilla 20 EPF cap unless More Protection is enabled."),
        new EnchantmentOption("fire_protection", "Fire Protection", 4,
            "Damage reduction shares the EPF cap. More Fire Protection separately scales burn duration."),
        new EnchantmentOption("frost_walker", "Frost Walker", 2,
            "Higher levels increase the freezing radius up to vanilla's radius limit."),
        new EnchantmentOption("projectile_protection", "Projectile Protection", 4,
            "Projectile damage reduction shares the vanilla 20 EPF cap unless More Protection is enabled."),
        new EnchantmentOption("protection", "Protection", 4,
            "Vanilla damage reduction stops at 20 EPF. More Protection replaces that formula."),
        new EnchantmentOption("respiration", "Respiration", 3, "Higher levels extend underwater breathing."),
        new EnchantmentOption("soul_speed", "Soul Speed", 3, "Higher levels increase movement speed on soul blocks."),
        new EnchantmentOption("swift_sneak", "Swift Sneak", 3,
            "Higher levels increase sneaking speed up to vanilla's movement limit."),
        new EnchantmentOption("thorns", "Thorns", 3,
            "Higher levels increase retaliation probability. Very high levels also alter vanilla retaliation damage."),
        new EnchantmentOption("binding_curse", "Curse of Binding", 1,
            "Vanilla is on/off. More Binding adds death retention, reaching 100% at level XI with the default step."),
        new EnchantmentOption("vanishing_curse", "Curse of Vanishing", 1,
            "Vanilla disappearance on death is an on/off effect. Higher levels add no benefit."),
        new EnchantmentOption("bane_of_arthropods", "Bane of Arthropods", 5,
            "Higher levels increase damage and slowness against arthropods."),
        new EnchantmentOption("fire_aspect", "Fire Aspect", 2,
            "Higher levels extend the burn duration of melee attacks."),
        new EnchantmentOption("impaling", "Impaling", 5,
            "Higher levels increase trident damage against aquatic targets."),
        new EnchantmentOption("knockback", "Knockback", 2, "Higher levels increase melee knockback."),
        new EnchantmentOption("looting", "Looting", 3,
            "Higher levels improve mob loot. More Looting additionally scales XP drops."),
        new EnchantmentOption("sharpness", "Sharpness", 5, "Higher levels increase melee damage."),
        new EnchantmentOption("smite", "Smite", 5, "Higher levels increase damage against undead targets."),
        new EnchantmentOption("sweeping_edge", "Sweeping Edge", 3,
            "Higher levels increase the fraction of attack damage dealt by sweeping attacks."),
        new EnchantmentOption("channeling", "Channeling", 1,
            "More Channeling lets level II work in rain. Levels above II have no additional effect."),
        new EnchantmentOption("flame", "Flame", 1, "Vanilla is on/off. More Flame adds burn time per level above I."),
        new EnchantmentOption("infinity", "Infinity", 1,
            "Vanilla is on/off. More Infinity replaces it with a level-scaled free-arrow chance."),
        new EnchantmentOption("loyalty", "Loyalty", 3, "Higher levels increase a thrown trident's return speed."),
        new EnchantmentOption("multishot", "Multishot", 1,
            "Vanilla is on/off. More Multishot scales projectile count up to 256."),
        new EnchantmentOption("piercing", "Piercing", 4,
            "Higher levels let crossbow arrows pass through more entities."),
        new EnchantmentOption("power", "Power", 5, "Higher levels increase bow damage."),
        new EnchantmentOption("punch", "Punch", 2, "Higher levels increase arrow knockback."),
        new EnchantmentOption("quick_charge", "Quick Charge", 3,
            "Higher levels shorten crossbow charging. Very high values are limited by vanilla mechanics."),
        new EnchantmentOption("riptide", "Riptide", 3, "Higher levels increase trident propulsion strength."),
        new EnchantmentOption("efficiency", "Efficiency", 5,
            "Higher levels increase mining speed for suitable blocks."),
        new EnchantmentOption("fortune", "Fortune", 3,
            "Higher levels improve supported block drops, subject to each loot table's rules."),
        new EnchantmentOption("lure", "Lure", 3,
            "Higher levels shorten fishing waits. Extremely high values can interfere with vanilla fishing timers."),
        new EnchantmentOption("luck_of_the_sea", "Luck of the Sea", 3,
            "Higher levels change fishing loot probabilities."),
        new EnchantmentOption("mending", "Mending", 1,
            "Vanilla is on/off. More Mending scales XP efficiency and matches vanilla at level II by default."),
        new EnchantmentOption("silk_touch", "Silk Touch", 1,
            "Vanilla block preservation is an on/off effect. Higher levels add no benefit."),
        new EnchantmentOption("unbreaking", "Unbreaking", 3,
            "Higher levels reduce durability consumption. Armor uses a different vanilla probability."));

    private static final Pattern IDENTIFIER = Pattern.compile("(?:[a-z0-9_.-]+:)?[a-z0-9/._-]+");
    private static final Pattern DYNAMIC_TRADE = Pattern.compile("trade_[a-z0-9_.-]+:[a-z0-9/._-]+");
    private static final Pattern INTEGER = Pattern.compile("[+-]?[0-9]+");
    private static final Map<String, Option> ALL_OPTIONS = defineOptions();
    private static final Map<String, Option> OPTIONS;
    private static final Map<String, String> DEFAULTS;
    private static final Map<String, List<String>> CATEGORY_KEYS;
    private static final List<String> CATEGORIES;

    static {
        Map<String, Option> options = new LinkedHashMap<>();
        Map<String, String> defaults = new LinkedHashMap<>();
        Map<String, List<String>> categories = new LinkedHashMap<>();
        for (Option option : ALL_OPTIONS.values()) {
            if (isReserved(option.key()))
                continue;
            options.put(option.key(), option);
            defaults.put(option.key(), option.defaultValue());
            categories.computeIfAbsent(option.category(), key -> new ArrayList<>()).add(option.key());
        }
        categories.replaceAll((category, keys) -> List.copyOf(keys));
        OPTIONS = Collections.unmodifiableMap(options);
        DEFAULTS = Collections.unmodifiableMap(defaults);
        CATEGORY_KEYS = Collections.unmodifiableMap(categories);
        CATEGORIES = List.copyOf(categories.keySet());
    }

    private ETConfigSchema() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
    }

    private static Map<String, Option> defineOptions() {
        Map<String, Option> options = new LinkedHashMap<>();
        integer(options, "config_version", 1, "internal", "Configuration Version",
            "Internal migration version. Do not edit. Newer versions are preserved without downgrading the file.", 0,
            Integer.MAX_VALUE, "version", null, null);
        add(options, new Option("mod_enabled", ValueType.BOOLEAN, "true", "master_switch", "Enable Enchant Tweaker",
            "Enable the mod at startup. Changing this switch requires a game or server restart. All other settings reload live.",
            null, null, null, Scope.SERVER, true, null, null));

        String category = "anvil_tweaks";
        flag(options, "cheap_names", false, category, "Cheap Names",
            "Make a rename-only anvil operation cost one level instead of including prior-work penalties.",
            "mod_enabled", null);
        flag(options, "not_too_expensive", false, category, "Not Too Expensive",
            "Replace the anvil's vanilla 40-level Too Expensive threshold with Maximum Anvil Cost.", "mod_enabled",
            null);
        integer(options, "nte_max_cost", Integer.MAX_VALUE, category, "Maximum Anvil Cost",
            "The Too Expensive threshold in XP levels. Operations at or above this cost are blocked for survival players. 0 blocks all costs. 2147483647 effectively removes the limit.",
            0, Integer.MAX_VALUE, "XP levels", "not_too_expensive", null);
        flag(options, "prior_work_cheaper", false, category, "Cheaper Prior Work",
            "Scale the anvil's prior-work penalty with Prior Work Multiplier instead of vanilla's multiplier of 2.",
            "mod_enabled", null);
        decimal(options, "pw_cost_multiplier", 1.33, category, "Prior Work Multiplier",
            "Next stored prior-work penalty = round(multiplier * current penalty + 1), limited to the integer cost range. Vanilla uses 2. 1 grows linearly, and values below 1 reduce growth. Free Prior Work waives the XP charge but does not change the stored penalty.",
            0, Double.MAX_VALUE, "multiplier", "prior_work_cheaper", null);
        flag(options, "prior_work_free", false, category, "Free Prior Work",
            "Waive the anvil's prior-work XP charge. Stored penalties still grow, using Cheaper Prior Work when enabled.",
            "mod_enabled", null);
        flag(options, "sturdy_anvils", false, category, "Sturdy Anvils",
            "Customize the probability that using an anvil damages it. Vanilla's probability is 0.12.", "mod_enabled",
            null);
        decimal(options, "anvil_damage_chance", 0.06, category, "Anvil Damage Chance",
            "Damage probability per use, from 0 (never damages) to 1 (always damages). An anvil breaks after three damage steps.",
            0, 1, "probability per use", "sturdy_anvils", null);
        flag(options, "anvil_repair", false, category, "Repair Anvils",
            "Sneak-use iron on a damaged anvil to reverse one degradation step. The full repair cost must be held in one stack.",
            "mod_enabled", null);
        integer(options, "anvil_repair_ingot_cost", 9, category, "Anvil Repair Cost",
            "Iron ingots consumed per repaired degradation step. 0 disables repair. Iron blocks are accepted only when the cost is divisible by 9. One block counts as nine ingots.",
            0, Integer.MAX_VALUE, "iron ingots", "anvil_repair", null);

        category = "enhanced_enchantments";
        flag(options, "more_binding", false, category, "More Binding",
            "Let Curse of Binding retain worn armor on death with a level-scaled probability. Binding I is unchanged.",
            "mod_enabled", null);
        decimal(options, "more_binding_step", 0.1, category, "Binding Retention Step",
            "Drop chance = clamp(1 - step * (Binding level - 1), 0, 1). Retention is its complement. Default 0.1 retains 90% at X and 100% at XI. 0 removes retention. Steps at least 1 saturate from II. The output is clamped, not the finite coefficient.",
            -Double.MAX_VALUE, Double.MAX_VALUE, "probability per extra level", "more_binding", null);
        flag(options, "more_channeling", false, category, "More Channeling",
            "Channeling I still needs a thunderstorm. Channeling II also works in rain. Higher levels add no benefit.",
            "mod_enabled", null);
        flag(options, "more_flame", false, category, "More Flame",
            "Scale burning-arrow duration above Flame I instead of always using five seconds.", "mod_enabled", null);
        integer(options, "more_flame_per_level", 2, category, "Flame Duration per Level",
            "Extra burn seconds per level above Flame I: 5 + increment * (level - 1). 0 keeps five seconds. Total duration is capped at 107374182 seconds to keep fire ticks in range.",
            0, Integer.MAX_VALUE, "seconds per extra level", "more_flame", null);
        flag(options, "more_infinity", false, category, "More Infinity",
            "Replace guaranteed Infinity arrow preservation with a level-scaled chance. Takes precedence over Bow Infinity Fix. Creative shots remain free.",
            "mod_enabled", null);
        decimal(options, "more_infinity_pct", 0.03, category, "Infinity Chance per Level",
            "Free-arrow probability = clamp(chance * Infinity level, 0, 1). Nonpositive values consume arrows. Values at least 1 make every positive level free. For maximum level N, 1/N reaches 100% there. The output is clamped, not the finite coefficient.",
            -Double.MAX_VALUE, Double.MAX_VALUE, "probability per level", "more_infinity", null);
        flag(options, "more_looting", false, category, "More Looting",
            "Increase mob XP drops with Looting, in addition to its normal item-drop benefits.", "mod_enabled", null);
        decimal(options, "more_looting_multiplier", 0.5, category, "Looting XP Multiplier",
            "Mob XP = original XP * (1 + Looting level * multiplier), limited to the integer XP range. 0 adds no XP. 0.5 adds 50% per level.",
            0, Double.MAX_VALUE, "bonus per level", "more_looting", null);
        flag(options, "more_mending", false, category, "More Mending",
            "Scale Mending's XP cost with level. With default settings, Mending II matches vanilla. I is less efficient and higher levels are more efficient.",
            "mod_enabled", null);
        decimal(options, "more_mending_step", 0.05, category, "Mending Cost Step",
            "XP cost per repaired durability = clamp(0.6 - step * Mending level, Mending Cost Floor, 0.6). 0 removes level scaling. Negative steps approach the upper cost bound. The default reaches the default floor at X. Only the resulting cost is clamped.",
            -Double.MAX_VALUE, Double.MAX_VALUE, "XP per durability per level", "more_mending", null);
        decimal(options, "more_mending_floor", 0.1, category, "Mending Cost Floor",
            "Minimum XP cost per repaired durability, from 0 to 0.6. Lower values allow more efficient high-level Mending. 0 permits zero XP cost after sufficient scaling.",
            0, 0.6, "XP per durability", "more_mending", null);
        flag(options, "more_multishot", false, category, "More Multishot",
            "Scale crossbow projectile count with Multishot level, with a total safety limit of 256 projectiles.",
            "mod_enabled", null);
        integer(options, "more_multishot_per_level", 2, category, "Multishot Projectiles per Level",
            "Projectile count = clamp(Multishot level * increment + 1, 1, 256). 0 fires only one projectile. The default gives three at level I.",
            0, Integer.MAX_VALUE, "projectiles per level", "more_multishot", null);
        flag(options, "more_protection", false, category, "More Protection",
            "Replace additive damage reduction and its 20 EPF cap with damage * Protection Base^EPF. EPF means enchantment protection factor.",
            "mod_enabled", null);
        decimal(options, "more_protection_base", 0.96, category, "Protection Damage Base",
            "Damage multiplier per EPF, from 0 to 1. Lower is stronger: 0 gives immunity at positive EPF, 1 gives no reduction. Bases strictly between 0 and 1 approach zero damage as EPF rises.",
            0, 1, "damage multiplier per EPF", "more_protection", null);
        flag(options, "more_fire_protection", false, category, "More Fire Protection",
            "Replace additive fire-duration reduction with duration * Fire Protection Base^level.", "mod_enabled",
            null);
        decimal(options, "more_fire_protection_base", 0.85, category, "Fire Protection Duration Base",
            "Fire-duration multiplier per level, from 0 to 1. 0 removes duration at positive levels. 1 leaves duration unchanged. Default 0.85 reduces it by 15% per level.",
            0, 1, "duration multiplier per level", "more_fire_protection", null);
        flag(options, "more_blast_protection", false, category, "More Blast Protection",
            "Replace additive explosion-knockback reduction with knockback * Blast Protection Base^level.",
            "mod_enabled", null);
        decimal(options, "more_blast_protection_base", 0.85, category, "Blast Protection Knockback Base",
            "Explosion-knockback multiplier per level, from 0 to 1. 0 removes knockback at positive levels. 1 leaves it unchanged. Default 0.85 reduces it by 15% per level.",
            0, 1, "knockback multiplier per level", "more_blast_protection", null);

        category = "other_tweaks";
        flag(options, "disable_enchantments_enabled", false, category, "Disable Enchantments",
            "Prevent the listed enchantments in enchanting, loot, anvils and villager trades, including existing enchanted offers. Takes precedence over trade-use allowances.",
            "mod_enabled", null);
        list(options, "disable_enchantments", category, "Disabled Enchantment IDs",
            "Comma-separated enchantment IDs to block. Empty blocks none. Bare paths such as mending mean minecraft:mending, while example:mending matches only that full ID.",
            "disable_enchantments_enabled");
        flag(options, "axes_not_tools", false, category, "Axes Are Not Tools",
            "Remove axes' double durability penalty when used as melee weapons. Combine with Axe Weapons to add weapon enchantments.",
            "mod_enabled", null);
        flag(options, "axe_weapons", false, category, "Axe Weapons",
            "Allow Fire Aspect, Knockback and Looting on axes.", "mod_enabled", null);
        flag(options, "better_mending", false, category, "Better Mending",
            "Let Mending repair beyond held and worn items, in order: main hand, off hand, armor, hotbar, then inventory.",
            "mod_enabled", null);
        flag(options, "bow_infinity_fix", false, category, "Bow Infinity Fix",
            "Allow Infinity bows to shoot without arrows in inventory. More Infinity takes precedence when enabled.",
            "mod_enabled", "more_infinity");
        flag(options, "bow_looting", false, category, "Bow Looting", "Allow Looting on bows and crossbows.",
            "mod_enabled", null);
        flag(options, "grindstone_disenchant", false, category, "Grindstone Disenchanting",
            "Combine an enchanted item and a regular book in a grindstone to extract enchantments. A multi-enchantment book can be split. Curses remain on the source.",
            "mod_enabled", null);
        flag(options, "grindstone_disenchant_keep_item", true, category, "Keep Disenchanted Item",
            "Keep the original item after extraction, retaining curses or unextracted book enchantments. When false, extraction consumes the original item or book, including everything not extracted.",
            "grindstone_disenchant", null);
        flag(options, "god_armor", false, category, "God Armor",
            "Allow Protection, Blast Protection, Fire Protection and Projectile Protection together. More Protection is needed to replace vanilla's combined 20 EPF damage-reduction cap.",
            "mod_enabled", null);
        flag(options, "god_weapons", false, category, "God Weapons",
            "Allow Sharpness, Smite and Bane of Arthropods together.", "mod_enabled", null);
        flag(options, "infinite_mending", false, category, "Infinite Mending",
            "Allow Mending and Infinity together. This alone does not remove the need to carry arrows.", "mod_enabled",
            null);
        flag(options, "no_mending_unbreaking", false, category, "No Mending with Unbreaking",
            "Make Mending and Unbreaking mutually exclusive on the same item.", "mod_enabled", null);
        flag(options, "loyal_void_tridents", false, category, "Loyal Void Tridents",
            "Return Loyalty tridents thrown into the void instead of losing them.", "mod_enabled", null);
        flag(options, "multishot_piercing", false, category, "Multishot with Piercing",
            "Allow Multishot and Piercing together. More Multishot can increase the number of piercing arrows.",
            "mod_enabled", null);
        flag(options, "no_soul_speed_backlash", false, category, "No Soul Speed Backlash",
            "Prevent Soul Speed movement from damaging boots.", "mod_enabled", null);
        flag(options, "no_thorns_backlash", false, category, "No Thorns Backlash",
            "Prevent Thorns retaliation from damaging armor.", "mod_enabled", null);
        flag(options, "protection_bypass_enabled", false, category, "Protection Bypass",
            "Let the listed damage types ignore Protection damage reduction, including More Protection.", "mod_enabled",
            null);
        list(options, "protection_bypass_types", category, "Protection Bypass Damage IDs",
            "Comma-separated damage type IDs that ignore Protection. Empty bypasses nothing. Bare paths target minecraft, while namespaced IDs such as example:custom_damage match exactly.",
            "protection_bypass_enabled");
        add(options, new Option("roman_numerals", ValueType.BOOLEAN, "true", category, "Extended Roman Numerals",
            "Display enchantment levels above X using generated Roman numerals. Client-local cosmetic preference. The server cannot override it.",
            null, null, null, Scope.CLIENT, false, "mod_enabled", null));
        add(options, new Option("shiny_name", ValueType.BOOLEAN, "false", category, "Highlight Maximum Levels",
            "Color maximum-level enchantment names yellow. Client-local cosmetic preference. The server cannot override it.",
            null, null, null, Scope.CLIENT, false, "mod_enabled", null));
        flag(options, "xp_scaling", false, category, "Linear XP Scaling",
            "Replace all three vanilla XP tiers with XP per level = XP Base + XP Step * current level, limited to 1 through 2147483647 XP.",
            "mod_enabled", null);
        integer(options, "xp_scaling_base", 7, category, "XP Base",
            "Starting term of XP Base + XP Step * current level. The default 7 matches vanilla's first level. Negative inputs remain supported. The computed requirement, not this coefficient, is clamped to 1 through 2147483647 XP.",
            Integer.MIN_VALUE, Integer.MAX_VALUE, "XP", "xp_scaling", null);
        integer(options, "xp_scaling_step", 2, category, "XP Step",
            "Change in required XP per current level. 0 gives flat costs. Negative steps give decreasing curves. The default 2 continues vanilla's first-tier growth. The computed requirement is clamped to 1 through 2147483647 XP.",
            Integer.MIN_VALUE, Integer.MAX_VALUE, "XP per level", "xp_scaling", null);
        flag(options, "trident_weapons", false, category, "Trident Weapons",
            "Allow Sharpness, Smite, Bane of Arthropods, Fire Aspect, Knockback and Looting on tridents.",
            "mod_enabled", null);

        category = "villager_trade_limits";
        flag(options, "villager_trade_limits", false, category, "Villager Trade Limits",
            "Limit uses and restocking for villager offers selling enchanted books, tools, weapons or armor. Non-enchantment offers are unaffected.",
            "mod_enabled", null);
        integer(options, "enchant_trade_max_uses", -1, category, "Global Enchanted Trade Uses",
            "Default maximum uses for enchanted offers: -1 keeps vanilla, 0 disables the offer, and positive values set a use limit. Per-enchantment limits take precedence. The lowest resolved limit wins for multi-enchantment offers.",
            -1, Integer.MAX_VALUE, "trade uses", "villager_trade_limits", "disable_enchantments_enabled");
        flag(options, "enchant_trade_restock", true, category, "Restock Enchanted Trades",
            "Allow enchanted offers to restock. When false, none restock. When true, No-Restock Enchantment IDs can still block particular offers.",
            "villager_trade_limits", null);
        list(options, "enchant_trade_no_restock", category, "No-Restock Enchantment IDs",
            "Comma-separated enchantment IDs whose offers never restock. Empty adds no restrictions. Bare paths mean minecraft and namespaced IDs match exactly. Restock Enchanted Trades must also be enabled to restock any offer.",
            "villager_trade_limits");
        for (EnchantmentOption enchantment : ENCHANTMENTS)
            add(options,
                tradeOption("trade_" + enchantment.path(), "minecraft:" + enchantment.path(), enchantment.name()));

        category = "modify_max_enchantment_levels";
        flag(options, "capmod_enabled", false, category, "Modify Maximum Enchantment Levels",
            "Override maximum levels of the listed vanilla enchantments. Bare cap keys affect only the minecraft namespace. Raising a cap does not automatically extend a capped or on/off effect.",
            "mod_enabled", null);
        for (EnchantmentOption enchantment : ENCHANTMENTS) {
            integer(options, enchantment.path(), -1, category, enchantment.name() + " Maximum Level",
                "Maximum level for minecraft:" + enchantment.path() + ": -1 keeps the registered default (vanilla "
                    + enchantment.vanillaMax() + "), 0 disables application, and 1-255 sets a custom cap. "
                    + enchantment.scaling(),
                -1, 255, "enchantment levels", "capmod_enabled", "disable_enchantments_enabled");
        }
        return Collections.unmodifiableMap(options);
    }

    private static Option tradeOption(String key, String id, String name) {
        String inheritance = id.startsWith("minecraft:") && key.indexOf(':') >= 0
            ? "-1 inherits the bare vanilla override when present, then the global limit"
            : "-1 inherits the global limit";
        return new Option(key, ValueType.INTEGER, "-1", "villager_trade_limits", name + " Trade Uses",
            "Maximum uses for offers containing " + id + ": " + inheritance
                + ", 0 disables the offer, and positive values set a use limit. A namespaced setting takes precedence over a bare vanilla setting. The lowest resolved limit wins for multi-enchantment offers. Disabled enchantments cannot be traded regardless of this value.",
            -1.0, (double) Integer.MAX_VALUE, "trade uses", Scope.SERVER, false, "villager_trade_limits",
            "disable_enchantments_enabled");
    }

    private static void add(Map<String, Option> options, Option option) {
        if (options.putIfAbsent(option.key(), option) != null)
            throw new IllegalStateException("Duplicate config option: " + option.key());
    }

    private static void flag(Map<String, Option> options, String key, boolean value, String category, String name,
        String description, String parent, String override) {
        add(options, new Option(key, ValueType.BOOLEAN, Boolean.toString(value), category, name, description, null,
            null, null, Scope.SERVER, false, parent, override));
    }

    private static void integer(Map<String, Option> options, String key, int value, String category, String name,
        String description, int minimum, int maximum, String unit, String parent, String override) {
        add(options, new Option(key, ValueType.INTEGER, Integer.toString(value), category, name, description,
            (double) minimum, (double) maximum, unit, Scope.SERVER, false, parent, override));
    }

    private static void decimal(Map<String, Option> options, String key, double value, String category, String name,
        String description, double minimum, double maximum, String unit, String parent, String override) {
        add(options, new Option(key, ValueType.DECIMAL, Double.toString(value), category, name, description, minimum,
            maximum, unit, Scope.SERVER, false, parent, override));
    }

    private static void list(Map<String, Option> options, String key, String category, String name, String description,
        String parent) {
        add(options, new Option(key, ValueType.LIST, "", category, name, description, null, null, null, Scope.SERVER,
            false, parent, null));
    }

    private static String normalizeKey(String key) {
        return key == null ? null : key.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * gets metadata for a bundled option or a validated namespaced trade override
     */
    public static Option option(String key) {
        Option option = ALL_OPTIONS.get(normalizeKey(key));
        if (option != null || !isDynamicKey(key))
            return option;
        String normalized = key.trim();
        String id = normalized.substring("trade_".length());
        return tradeOption(normalized, id, id);
    }

    /**
     * gets the non-reserved bundled options in file order, dynamic keys use
     * option(key)
     */
    public static Map<String, Option> options() {
        return OPTIONS;
    }

    /** reports whether a key is a bundled option or a namespaced trade override */
    public static boolean isKnown(String key) {
        return ALL_OPTIONS.containsKey(normalizeKey(key)) || isDynamicKey(key);
    }

    /**
     * reports whether a key is a namespaced trade override with a valid identifier
     */
    public static boolean isDynamicKey(String key) {
        return key != null && DYNAMIC_TRADE.matcher(key.trim()).matches();
    }

    /** reports whether a key is a client preference that is never synced */
    public static boolean isClientLocal(String key) {
        Option option = ALL_OPTIONS.get(normalizeKey(key));
        return option != null && option.scope() == Scope.CLIENT;
    }

    /** gets the inferred type of a config key */
    public static ValueType typeOf(String key) {
        Option option = option(key);
        return option == null ? null : option.type();
    }

    /** reports whether a key is reserved */
    public static boolean isReserved(String key) {
        return "config_version".equals(normalizeKey(key));
    }

    /** gets the bundled default value for a key */
    public static String defaultOf(String key) {
        Option option = option(key);
        return option == null ? null : option.defaultValue();
    }

    /** gets non-reserved defaults in file order */
    public static Map<String, String> defaults() {
        return DEFAULTS;
    }

    /** gets the bundled description associated with a config key */
    public static String descriptionOf(String key) {
        Option option = option(key);
        return option == null ? "" : option.description();
    }

    /** gets the category slug a key belongs to */
    public static String categoryOf(String key) {
        Option option = option(key);
        return option == null ? null : option.category();
    }

    /**
     * gets the category slugs in file order, excluding categories that contain no
     * non-reserved keys
     */
    public static List<String> categories() {
        return CATEGORIES;
    }

    /** gets the non-reserved keys in a category, in file order */
    public static List<String> keysIn(String categorySlug) {
        return CATEGORY_KEYS.getOrDefault(normalizeKey(categorySlug), List.of());
    }

    /** validates a value against its key's type and bounds */
    public static boolean isValid(String key, String value) {
        return normalizeValue(key, value) != null;
    }

    /**
     * canonicalizes typed input, valid identifier-list text is returned without
     * rewriting its content
     */
    public static String normalizeValue(String key, String value) {
        Option option = option(key);
        return option == null ? null : parseValue(option, value, false);
    }

    /**
     * clamps legacy numbers and retains valid list entries without rewriting saved
     * text
     */
    public static String effectiveValue(String key, String raw) {
        Option option = option(key);
        if (option == null)
            return null;
        String value = parseValue(option, raw, true);
        return value == null ? option.defaultValue() : value;
    }

    private static String parseValue(Option option, String raw, boolean clamp) {
        if (raw == null || raw.indexOf('\n') >= 0 || raw.indexOf('\r') >= 0)
            return null;
        String value = raw.trim();
        try {
            return switch (option.type()) {
                case BOOLEAN ->
                    value.equalsIgnoreCase("true") ? "true" : value.equalsIgnoreCase("false") ? "false" : null;
                case INTEGER -> {
                    if (!INTEGER.matcher(value).matches())
                        yield null;
                    int number = Integer.parseInt(value);
                    int minimum = option.minimum().intValue();
                    int maximum = option.maximum().intValue();
                    if (!clamp && (number < minimum || number > maximum))
                        yield null;
                    yield Integer.toString(Math.clamp(number, minimum, maximum));
                }
                case DECIMAL -> {
                    double number = Double.parseDouble(value);
                    if (!Double.isFinite(number))
                        yield null;
                    if (!clamp && (number < option.minimum() || number > option.maximum()))
                        yield null;
                    number = Math.max(option.minimum(), Math.min(option.maximum(), number));
                    yield Double.toString(number == 0 ? 0 : number);
                }
                case LIST -> validIdentifiers(value) ? raw : clamp ? salvageIdentifiers(raw) : null;
            };
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean validIdentifiers(String value) {
        if (value.isEmpty())
            return true;
        for (String id : value.split(",", -1)) {
            if (!IDENTIFIER.matcher(id.trim()).matches())
                return false;
        }
        return true;
    }

    private static String salvageIdentifiers(String raw) {
        List<String> valid = new ArrayList<>();
        for (String id : raw.split(",", -1)) {
            if (IDENTIFIER.matcher(id.trim()).matches())
                valid.add(id.trim());
        }
        return String.join(",", valid);
    }

    /**
     * gets a human-readable hint describing the values accepted for a key, using
     * the same bounds enforced by normalizeValue
     */
    public static String expected(String key) {
        Option option = option(key);
        if (option == null)
            return "";
        return switch (option.type()) {
            case BOOLEAN -> "true/false";
            case INTEGER -> "an integer from " + option.minimum().longValue() + " to " + option.maximum().longValue()
                + (option.unit() == null ? "" : " (" + option.unit() + ")");
            case DECIMAL -> "a finite number from " + option.minimum() + " to " + option.maximum()
                + (option.unit() == null ? "" : " (" + option.unit() + ")");
            case LIST -> "a comma-separated list of lowercase IDs (namespace:path or a vanilla path), or empty";
        };
    }
}
