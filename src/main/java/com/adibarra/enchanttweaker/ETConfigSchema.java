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
            "Aqua Affinity is either on or off, so higher levels do nothing extra."),
        new EnchantmentOption("blast_protection", "Blast Protection", 4,
            "Its damage reduction counts toward the EPF cap. More Blast Protection also lets it cut more explosion knockback."),
        new EnchantmentOption("depth_strider", "Depth Strider", 3,
            "Levels above III don't make you any faster underwater."),
        new EnchantmentOption("feather_falling", "Feather Falling", 4,
            "Its fall damage reduction counts toward the 20 EPF cap unless More Protection is on."),
        new EnchantmentOption("fire_protection", "Fire Protection", 4,
            "Its damage reduction counts toward the EPF cap. More Fire Protection also lets it shorten burning more."),
        new EnchantmentOption("frost_walker", "Frost Walker", 2,
            "Higher levels freeze a wider area, up to the game's size limit."),
        new EnchantmentOption("projectile_protection", "Projectile Protection", 4,
            "Its projectile damage reduction counts toward the 20 EPF cap unless More Protection is on."),
        new EnchantmentOption("protection", "Protection", 4,
            "Damage reduction normally stops at 20 EPF. More Protection removes that cap."),
        new EnchantmentOption("respiration", "Respiration", 3, "Higher levels extend underwater breathing."),
        new EnchantmentOption("soul_speed", "Soul Speed", 3, "Higher levels increase movement speed on soul blocks."),
        new EnchantmentOption("swift_sneak", "Swift Sneak", 3,
            "Higher levels let you sneak faster, up to normal walking speed."),
        new EnchantmentOption("thorns", "Thorns", 3,
            "Higher levels make Thorns hit back more often. Very high levels also change how much damage it deals."),
        new EnchantmentOption("binding_curse", "Curse of Binding", 1,
            "Normally it's either on or off. More Binding gives higher levels a chance to keep armor on death, reaching 100% at level XI by default."),
        new EnchantmentOption("vanishing_curse", "Curse of Vanishing", 1,
            "The item vanishes on death either way, so higher levels do nothing extra."),
        new EnchantmentOption("bane_of_arthropods", "Bane of Arthropods", 5,
            "Higher levels deal more damage to arthropods and slow them for longer."),
        new EnchantmentOption("fire_aspect", "Fire Aspect", 2, "Higher levels set targets on fire for longer."),
        new EnchantmentOption("impaling", "Impaling", 5,
            "Higher levels make tridents deal more damage to aquatic mobs."),
        new EnchantmentOption("knockback", "Knockback", 2, "Higher levels increase melee knockback."),
        new EnchantmentOption("looting", "Looting", 3,
            "Higher levels improve mob drops. More Looting also makes mobs drop more XP."),
        new EnchantmentOption("sharpness", "Sharpness", 5, "Higher levels increase melee damage."),
        new EnchantmentOption("smite", "Smite", 5, "Higher levels deal more damage to undead mobs."),
        new EnchantmentOption("sweeping_edge", "Sweeping Edge", 3,
            "Higher levels make sweep attacks deal more of your attack damage."),
        new EnchantmentOption("channeling", "Channeling", 1,
            "More Channeling lets level II work in rain. Levels above II do nothing extra."),
        new EnchantmentOption("flame", "Flame", 1,
            "Normally it's either on or off. More Flame makes each level above I burn longer."),
        new EnchantmentOption("infinity", "Infinity", 1,
            "Normally it's either on or off. More Infinity turns it into a chance to save arrows that grows with level."),
        new EnchantmentOption("loyalty", "Loyalty", 3, "Higher levels make a thrown trident come back faster."),
        new EnchantmentOption("multishot", "Multishot", 1,
            "Normally it's either on or off. More Multishot adds projectiles per level, up to 256."),
        new EnchantmentOption("piercing", "Piercing", 4,
            "Higher levels let crossbow arrows pass through more entities."),
        new EnchantmentOption("power", "Power", 5, "Higher levels increase bow damage."),
        new EnchantmentOption("punch", "Punch", 2, "Higher levels increase arrow knockback."),
        new EnchantmentOption("quick_charge", "Quick Charge", 3,
            "Higher levels make crossbows load faster. Level V loads instantly, and above that the crossbow can't load at all."),
        new EnchantmentOption("riptide", "Riptide", 3, "Higher levels launch you farther."),
        new EnchantmentOption("efficiency", "Efficiency", 5, "Higher levels mine faster with the right tool."),
        new EnchantmentOption("fortune", "Fortune", 3,
            "Higher levels give more drops from blocks that support Fortune."),
        new EnchantmentOption("lure", "Lure", 3,
            "Higher levels mean shorter waits for a bite. At level VI and above, fish never bite."),
        new EnchantmentOption("luck_of_the_sea", "Luck of the Sea", 3,
            "Higher levels make treasure more likely when fishing."),
        new EnchantmentOption("mending", "Mending", 1,
            "Normally it's either on or off. More Mending makes higher levels repair more per XP, and level II matches vanilla by default."),
        new EnchantmentOption("silk_touch", "Silk Touch", 1,
            "Silk Touch is either on or off, so higher levels do nothing extra."),
        new EnchantmentOption("unbreaking", "Unbreaking", 3,
            "Higher levels make items lose durability more slowly. Armor benefits less than tools and weapons."));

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
            "Tracks the config file version. Don't edit it. A file from a newer version is left as it is.", 0,
            Integer.MAX_VALUE, "version", null, null);
        add(options, new Option("mod_enabled", ValueType.BOOLEAN, "true", "master_switch", "Enable Enchant Tweaker",
            "Turns the mod on at startup. Changing this needs a game or server restart. Every other setting applies right away.",
            null, null, null, Scope.SERVER, true, null, null));

        String category = "anvil_tweaks";
        flag(options, "cheap_names", false, category, "Cheap Names",
            "Renaming an item on an anvil costs one level, no matter how many times it's been worked on.",
            "mod_enabled", null);
        flag(options, "not_too_expensive", false, category, "Not Too Expensive",
            "Use Maximum Anvil Cost in place of the usual 40-level Too Expensive limit.", "mod_enabled", null);
        integer(options, "nte_max_cost", Integer.MAX_VALUE, category, "Maximum Anvil Cost",
            "The level cost where the anvil says Too Expensive. Survival players can't do anything that costs this much or more. Set this to 0 to block every anvil use, or 2147483647 to remove the limit.",
            0, Integer.MAX_VALUE, "XP levels", "not_too_expensive", null);
        flag(options, "prior_work_cheaper", false, category, "Cheaper Prior Work",
            "Grow the anvil's repeat-use penalty by Prior Work Multiplier instead of doubling it.", "mod_enabled",
            null);
        decimal(options, "pw_cost_multiplier", 1.33, category, "Prior Work Multiplier",
            "Each anvil use sets the penalty to round(multiplier * current penalty + 1). Vanilla uses 2. At 1 the penalty grows by one each time, and below 1 it grows even more slowly. Free Prior Work skips the XP charge, but the penalty still grows.",
            0, Double.MAX_VALUE, "multiplier", "prior_work_cheaper", null);
        flag(options, "prior_work_free", false, category, "Free Prior Work",
            "Don't charge XP for the anvil's repeat-use penalty. The penalty still grows in the background, following Cheaper Prior Work if that's on.",
            "mod_enabled", null);
        flag(options, "sturdy_anvils", false, category, "Sturdy Anvils",
            "Change how likely an anvil is to get damaged when used. Vanilla uses 0.12.", "mod_enabled", null);
        decimal(options, "anvil_damage_chance", 0.06, category, "Anvil Damage Chance",
            "The chance each use damages the anvil, from 0 (never) to 1 (every time). An anvil breaks after being damaged three times.",
            0, 1, "probability per use", "sturdy_anvils", null);
        flag(options, "anvil_repair", false, category, "Repair Anvils",
            "Sneak and use iron on a damaged anvil to undo one stage of damage. You need the whole cost in one stack.",
            "mod_enabled", null);
        integer(options, "anvil_repair_ingot_cost", 9, category, "Anvil Repair Cost",
            "Iron ingots needed to undo one stage of damage. Set this to 0 to turn repair off. Iron blocks work only when the cost is a multiple of 9, with each block counting as nine ingots.",
            0, Integer.MAX_VALUE, "iron ingots", "anvil_repair", null);

        category = "enhanced_enchantments";
        flag(options, "more_binding", false, category, "More Binding",
            "Give Curse of Binding a chance to keep armor on you when you die, growing with level. Binding I works as usual.",
            "mod_enabled", null);
        decimal(options, "more_binding_step", 0.1, category, "Binding Retention Step",
            "Drop chance = 1 - step * (Binding level - 1), kept between 0 and 1. With the default of 0.1, Binding X keeps armor 90% of the time and Binding XI always keeps it. At 0, armor always drops. At 1 or more, Binding II already keeps it every time.",
            -Double.MAX_VALUE, Double.MAX_VALUE, "probability per extra level", "more_binding", null);
        flag(options, "more_channeling", false, category, "More Channeling",
            "Channeling I still needs a thunderstorm, but Channeling II also works in rain. Higher levels do nothing extra.",
            "mod_enabled", null);
        flag(options, "more_flame", false, category, "More Flame",
            "Make arrows burn longer for each Flame level above I, instead of always five seconds.", "mod_enabled",
            null);
        integer(options, "more_flame_per_level", 2, category, "Flame Duration per Level",
            "Extra seconds of burning per level above Flame I. Burn time = 5 + increment * (level - 1). At 0, arrows always burn for five seconds. Burning can't last longer than 107374182 seconds.",
            0, Integer.MAX_VALUE, "seconds per extra level", "more_flame", null);
        flag(options, "more_infinity", false, category, "More Infinity",
            "Give Infinity a chance to save each arrow that grows with level, instead of always saving it. This replaces Bow Infinity Fix. Arrows stay free in Creative.",
            "mod_enabled", null);
        decimal(options, "more_infinity_pct", 0.03, category, "Infinity Chance per Level",
            "Chance to save an arrow = chance * Infinity level, up to 100%. At 0 or below, arrows are always used up. At 1 or more, every level saves every arrow. To reach 100% at level N, use 1/N.",
            -Double.MAX_VALUE, Double.MAX_VALUE, "probability per level", "more_infinity", null);
        flag(options, "more_looting", false, category, "More Looting",
            "Make Looting increase XP drops as well as item drops.", "mod_enabled", null);
        decimal(options, "more_looting_multiplier", 0.5, category, "Looting XP Multiplier",
            "Mob XP = original XP * (1 + Looting level * multiplier). At 0, Looting adds no XP. At 0.5, each level adds 50%.",
            0, Double.MAX_VALUE, "bonus per level", "more_looting", null);
        flag(options, "more_mending", false, category, "More Mending",
            "Make higher Mending levels repair more per XP. With the defaults, Mending II works like vanilla, Mending I repairs less and higher levels repair more.",
            "mod_enabled", null);
        decimal(options, "more_mending_step", 0.05, category, "Mending Cost Step",
            "XP per point of durability = 0.6 - step * Mending level, kept between Mending Cost Floor and 0.6. At 0, every level costs the same. With the defaults, the cost bottoms out at Mending X.",
            -Double.MAX_VALUE, Double.MAX_VALUE, "XP per durability per level", "more_mending", null);
        decimal(options, "more_mending_floor", 0.1, category, "Mending Cost Floor",
            "The lowest XP cost per point of durability, from 0 to 0.6. Lower values let high Mending levels repair more per XP. At 0, high enough levels repair for free.",
            0, 0.6, "XP per durability", "more_mending", null);
        flag(options, "more_multishot", false, category, "More Multishot",
            "Make crossbows fire more projectiles at higher Multishot levels, up to 256.", "mod_enabled", null);
        integer(options, "more_multishot_per_level", 2, category, "Multishot Projectiles per Level",
            "Projectiles = Multishot level * increment + 1, from 1 to 256. At 0, crossbows fire one projectile. The default fires three at level I.",
            0, Integer.MAX_VALUE, "projectiles per level", "more_multishot", null);
        flag(options, "more_protection", false, category, "More Protection",
            "Remove the 20 EPF cap on damage reduction. Damage taken = damage * Protection Base^EPF, where EPF is the total protection from your armor enchantments.",
            "mod_enabled", null);
        decimal(options, "more_protection_base", 0.96, category, "Protection Damage Base",
            "How much damage each point of EPF lets through, from 0 to 1. Lower values protect more. At 0, any protection makes you immune. At 1, protection does nothing.",
            0, 1, "damage multiplier per EPF", "more_protection", null);
        flag(options, "more_fire_protection", false, category, "More Fire Protection",
            "Change how Fire Protection shortens burning. Burn time = duration * Fire Protection Base^level.",
            "mod_enabled", null);
        decimal(options, "more_fire_protection_base", 0.85, category, "Fire Protection Duration Base",
            "How much burn time each level keeps, from 0 to 1. At 0, you stop burning as soon as you leave the fire. At 1, burning lasts as long as usual. The default 0.85 cuts it by 15% per level.",
            0, 1, "duration multiplier per level", "more_fire_protection", null);
        flag(options, "more_blast_protection", false, category, "More Blast Protection",
            "Change how Blast Protection reduces explosion knockback. Knockback = knockback * Blast Protection Base^level.",
            "mod_enabled", null);
        decimal(options, "more_blast_protection_base", 0.85, category, "Blast Protection Knockback Base",
            "How much explosion knockback each level keeps, from 0 to 1. At 0, explosions don't push you at all. At 1, knockback is unchanged. The default 0.85 cuts it by 15% per level.",
            0, 1, "knockback multiplier per level", "more_blast_protection", null);

        category = "other_tweaks";
        flag(options, "disable_enchantments_enabled", false, category, "Disable Enchantments",
            "Stop the listed enchantments from showing up in enchanting, loot, anvils and villager trades, including offers villagers already have. This applies even if a trade limit would allow them.",
            "mod_enabled", null);
        list(options, "disable_enchantments", category, "Disabled Enchantment IDs",
            "Enchantment IDs to block, separated by commas. Leave it empty to block nothing. An ID like mending means minecraft:mending, and example:mending matches only that exact ID.",
            "disable_enchantments_enabled");
        flag(options, "axes_not_tools", false, category, "Axes Are Not Tools",
            "Axes no longer lose double durability when you hit mobs with them. Turn on Axe Weapons too if you want weapon enchantments on axes.",
            "mod_enabled", null);
        flag(options, "axe_weapons", false, category, "Axe Weapons",
            "Allow Fire Aspect, Knockback and Looting on axes.", "mod_enabled", null);
        flag(options, "better_mending", false, category, "Better Mending",
            "Let Mending repair items anywhere in your inventory. It goes in this order (main hand, off hand, armor, hotbar, then the rest).",
            "mod_enabled", null);
        flag(options, "bow_infinity_fix", false, category, "Bow Infinity Fix",
            "Let Infinity bows shoot with no arrows in your inventory. More Infinity replaces this when it's on.",
            "mod_enabled", "more_infinity");
        flag(options, "bow_looting", false, category, "Bow Looting", "Allow Looting on bows and crossbows.",
            "mod_enabled", null);
        flag(options, "grindstone_disenchant", false, category, "Grindstone Disenchanting",
            "Put an enchanted item and a regular book in a grindstone to move its enchantments onto the book. This also splits up books with several enchantments. Curses stay on the original item.",
            "mod_enabled", null);
        flag(options, "grindstone_disenchant_keep_item", true, category, "Keep Disenchanted Item",
            "Keep the original item after disenchanting, along with its curses or any book enchantments that weren't moved. When off, the original item or book is used up, along with anything left on it.",
            "grindstone_disenchant", null);
        flag(options, "god_armor", false, category, "God Armor",
            "Allow all four Protection enchantments on the same armor. They still share the 20 EPF cap unless More Protection is on.",
            "mod_enabled", null);
        flag(options, "god_weapons", false, category, "God Weapons",
            "Allow Sharpness, Smite and Bane of Arthropods together.", "mod_enabled", null);
        flag(options, "infinite_mending", false, category, "Infinite Mending",
            "Allow Mending and Infinity on the same bow. You still need to carry an arrow unless Bow Infinity Fix is on.",
            "mod_enabled", null);
        flag(options, "no_mending_unbreaking", false, category, "No Mending with Unbreaking",
            "Stop Mending and Unbreaking from going on the same item.", "mod_enabled", null);
        flag(options, "loyal_void_tridents", false, category, "Loyal Void Tridents",
            "Return Loyalty tridents thrown into the void instead of losing them.", "mod_enabled", null);
        flag(options, "multishot_piercing", false, category, "Multishot with Piercing",
            "Allow Multishot and Piercing on the same crossbow. With More Multishot, you can fire even more piercing arrows.",
            "mod_enabled", null);
        flag(options, "no_soul_speed_backlash", false, category, "No Soul Speed Backlash",
            "Stop Soul Speed from wearing down your boots.", "mod_enabled", null);
        flag(options, "no_thorns_backlash", false, category, "No Thorns Backlash",
            "Stop Thorns from wearing down your armor when it hits back.", "mod_enabled", null);
        flag(options, "protection_bypass_enabled", false, category, "Protection Bypass",
            "Let the listed damage types ignore Protection, including More Protection.", "mod_enabled", null);
        list(options, "protection_bypass_types", category, "Protection Bypass Damage IDs",
            "Damage type IDs that ignore Protection, separated by commas. Leave it empty to turn this off. IDs without a namespace mean minecraft, and an ID like example:custom_damage must match exactly.",
            "protection_bypass_enabled");
        add(options, new Option("roman_numerals", ValueType.BOOLEAN, "true", category, "Extended Roman Numerals",
            "Show enchantment levels above X as Roman numerals. This only affects your own client, and servers can't change it.",
            null, null, null, Scope.CLIENT, false, "mod_enabled", null));
        add(options, new Option("shiny_name", ValueType.BOOLEAN, "false", category, "Highlight Maximum Levels",
            "Show enchantments at their maximum level in yellow. This only affects your own client, and servers can't change it.",
            null, null, null, Scope.CLIENT, false, "mod_enabled", null));
        flag(options, "xp_scaling", false, category, "Linear XP Scaling",
            "Use one steady formula for the XP needed per level in place of the three vanilla tiers. XP needed = XP Base + XP Step * current level, from 1 to 2147483647.",
            "mod_enabled", null);
        integer(options, "xp_scaling_base", 7, category, "XP Base",
            "The XP needed for the first level. The default 7 matches vanilla. Negative values are allowed, but a level always costs at least 1 XP.",
            Integer.MIN_VALUE, Integer.MAX_VALUE, "XP", "xp_scaling", null);
        integer(options, "xp_scaling_step", 2, category, "XP Step",
            "How much more XP each level needs than the one before. At 0, every level costs the same. Negative values make later levels cheaper. The default 2 matches vanilla's early levels.",
            Integer.MIN_VALUE, Integer.MAX_VALUE, "XP per level", "xp_scaling", null);
        flag(options, "trident_weapons", false, category, "Trident Weapons",
            "Allow Sharpness, Smite, Bane of Arthropods, Fire Aspect, Knockback and Looting on tridents.",
            "mod_enabled", null);

        category = "villager_trade_limits";
        flag(options, "villager_trade_limits", false, category, "Villager Trade Limits",
            "Limit how often villagers can sell enchanted books and gear, and whether those offers restock. Other trades are unaffected.",
            "mod_enabled", null);
        integer(options, "enchant_trade_max_uses", -1, category, "Global Enchanted Trade Uses",
            "How many times villagers can sell an enchanted item. Set this to -1 to keep vanilla limits, or 0 to stop these trades. Limits for specific enchantments win over this one. If an item has several enchantments, the lowest limit applies.",
            -1, Integer.MAX_VALUE, "trade uses", "villager_trade_limits", "disable_enchantments_enabled");
        flag(options, "enchant_trade_restock", true, category, "Restock Enchanted Trades",
            "Let enchanted offers restock. When off, none of them restock. When on, No-Restock Enchantment IDs can still stop some from restocking.",
            "villager_trade_limits", null);
        list(options, "enchant_trade_no_restock", category, "No-Restock Enchantment IDs",
            "Enchantment IDs whose offers never restock, separated by commas. Leave it empty to allow all. IDs without a namespace mean minecraft, and namespaced IDs must match exactly. Nothing restocks unless Restock Enchanted Trades is on.",
            "villager_trade_limits");
        for (EnchantmentOption enchantment : ENCHANTMENTS)
            add(options,
                tradeOption("trade_" + enchantment.path(), "minecraft:" + enchantment.path(), enchantment.name()));

        category = "modify_max_enchantment_levels";
        flag(options, "capmod_enabled", false, category, "Modify Maximum Enchantment Levels",
            "Change the maximum level of vanilla enchantments. These settings only affect minecraft enchantments. Some enchantments stop getting stronger past a point, even with a higher maximum.",
            "mod_enabled", null);
        for (EnchantmentOption enchantment : ENCHANTMENTS) {
            integer(options, enchantment.path(), -1, category, enchantment.name() + " Maximum Level",
                "Set this to -1 to keep the usual maximum of " + enchantment.vanillaMax()
                    + ", 0 to disable the enchantment, or anything from 1 to 255 for a new maximum. "
                    + enchantment.scaling(),
                -1, 255, "enchantment levels", "capmod_enabled", "disable_enchantments_enabled");
        }
        return Collections.unmodifiableMap(options);
    }

    private static Option tradeOption(String key, String id, String name) {
        String inheritance = id.startsWith("minecraft:") && key.indexOf(':') >= 0
            ? "Set this to -1 to use the vanilla setting for this enchantment if there is one, or the global limit if not"
            : "Set this to -1 to use the global limit";
        return new Option(key, ValueType.INTEGER, "-1", "villager_trade_limits", name + " Trade Uses",
            "How many times villagers can sell " + id + ". " + inheritance
                + ", or 0 to stop villagers from selling it. A namespaced setting wins over a plain vanilla one. If an item has several enchantments, the lowest limit applies. Disabled enchantments can never be traded.",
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
