package com.adibarra.enchanttweaker.config;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.ETConfigSchema.Option;

/** informational examples, not an alternate gameplay implementation */
public final class ETConfigPreview {

    /**
     * a translatable preview line
     *
     * @param id
     *            the translation key suffix under "preview."
     * @param fallback
     *            the english text used when no translation exists
     * @param arguments
     *            the formatted values substituted into the text
     */
    public record Hint(String id, String fallback, List<String> arguments) {
    }

    private ETConfigPreview() {
    }

    /**
     * describe the example effect of an option or of the feature it belongs to
     *
     * @param key
     *            the option key being previewed
     * @param values
     *            looks up the raw value to use for any option key
     * @return the preview hint, or null when the option has no example
     */
    public static Hint effect(String key, Function<String, String> values) {
        Option option = ETConfigSchema.option(key);
        String family = option.parentKey() == null ? key : option.parentKey();
        if (family.equals("mod_enabled"))
            family = key;
        return switch (family) {
            case "cheap_names" -> hint("rename", "When enabled, renaming alone costs 1 level.");
            case "not_too_expensive" -> hint("anvil",
                "When enabled, anvil jobs in survival must cost less than %s levels.", number(values, "nte_max_cost"));
            case "prior_work_cheaper", "prior_work_free" -> {
                boolean free = family.equals("prior_work_free") || Boolean
                    .parseBoolean(ETConfigSchema.effectiveValue("prior_work_free", values.apply("prior_work_free")));
                double multiplier = family.equals("prior_work_free") && !Boolean.parseBoolean(
                    ETConfigSchema.effectiveValue("prior_work_cheaper", values.apply("prior_work_cheaper")))
                        ? 2
                        : numeric(values, "pw_cost_multiplier");
                String penalty = format(Math.min(Integer.MAX_VALUE, Math.floor(15 * multiplier + 1.5)));
                yield hint("prior_work",
                    "Starting from a penalty of 15, the next penalty is %s. The next anvil use then costs %s extra levels. Free Prior Work skips the charge, but the penalty still grows.",
                    penalty, free ? "0" : penalty);
            }
            case "sturdy_anvils" ->
                hint("anvil_damage", "When enabled, each use has a %s%% chance to damage the anvil.",
                    format(100 * numeric(values, "anvil_damage_chance")));
            case "anvil_repair" ->
                hint("repair", "Each anvil repair step costs %s iron ingots. Set this to 0 to turn repair off.",
                    number(values, "anvil_repair_ingot_cost"));
            case "more_binding" ->
                hint("binding", "When enabled, Binding V has a %s%% chance to keep the item when you die.",
                    format(100 * Math.clamp(4 * numeric(values, "more_binding_step"), 0, 1)));
            case "more_channeling" ->
                hint("channeling", "Channeling II works in rain when enabled. Higher levels add no effect.");
            case "more_flame" -> hint("flame", "When enabled, Flame III burns for %s seconds.",
                format(Math.min(Integer.MAX_VALUE / 20, 5 + 2 * numeric(values, "more_flame_per_level"))));
            case "more_infinity" -> hint("infinity",
                "When enabled, Infinity V has a %s%% chance to save each arrow. This replaces Bow Infinity Fix.",
                format(100 * Math.clamp(5 * numeric(values, "more_infinity_pct"), 0, 1)));
            case "more_looting" -> hint("looting", "When enabled, a mob worth 10 XP drops %s XP with Looting III.",
                Integer.toString((int) (10 * (1 + 3 * numeric(values, "more_looting_multiplier")))));
            case "more_mending" ->
                hint("mending", "When enabled, Mending III uses about %s XP per point of durability.",
                    format(Math.clamp(0.6 - 3 * numeric(values, "more_mending_step"),
                        numeric(values, "more_mending_floor"), 0.6)));
            case "more_multishot" -> hint("multishot", "When enabled, Multishot III fires %s projectiles, up to 256.",
                format(Math.clamp(3 * numeric(values, "more_multishot_per_level") + 1, 1, 256)));
            case "more_protection" -> hint("protection", "When enabled, 20 EPF reduces damage by %s%%.",
                format(100 * (1 - Math.pow(numeric(values, "more_protection_base"), 20))));
            case "more_fire_protection" ->
                hint("fire_protection", "When enabled, level IV makes you burn %s%% shorter.",
                    format(100 * (1 - Math.pow(numeric(values, "more_fire_protection_base"), 4))));
            case "more_blast_protection" ->
                hint("blast_protection", "When enabled, level IV reduces blast knockback by %s%%.",
                    format(100 * (1 - Math.pow(numeric(values, "more_blast_protection_base"), 4))));
            case "xp_scaling" -> hint("xp", "When enabled, going from level 30 to 31 costs %s XP.",
                format(Math.clamp(numeric(values, "xp_scaling_base") + 30 * numeric(values, "xp_scaling_step"), 1,
                    Integer.MAX_VALUE)));
            case "capmod_enabled" -> hint("cap",
                "Set this to -1 to keep the vanilla maximum, 0 to disable the enchantment, or anything from 1 to 255 for a new maximum. Some enchantments stop getting stronger past a point unless you also turn on their scaling tweak.");
            case "villager_trade_limits" -> hint("trade",
                "Set this to -1 to use the global limit, or 0 to stop villagers from selling it. If an item has several enchantments, the lowest limit applies. Disabled enchantments can never be traded.");
            case "grindstone_disenchant" -> hint("grindstone",
                "Put an enchanted item and a regular book in a grindstone to move its enchantments, except curses, onto the book. Keep Disenchanted Item decides whether you keep the original.");
            case "disable_enchantments_enabled" -> hint("disabled",
                "When enabled, the listed enchantments can't show up in enchanting, loot, trades or anvils. IDs without a namespace mean minecraft.");
            default -> null;
        };
    }

    /**
     * effective numeric value of a key, with schema defaults applied to bad input
     */
    private static double numeric(Function<String, String> values, String key) {
        return Double.parseDouble(ETConfigSchema.effectiveValue(key, values.apply(key)));
    }

    /** effective numeric value of a key formatted for display */
    private static String number(Function<String, String> values, String key) {
        return format(numeric(values, key));
    }

    /** format with at most two decimals and no trailing zeros */
    private static String format(double value) {
        return String.format(Locale.ROOT, "%.2f", value).replaceAll("\\.?0+$", "");
    }

    /** build a hint with an immutable argument list */
    private static Hint hint(String id, String fallback, String... arguments) {
        return new Hint(id, fallback, List.of(arguments));
    }
}
