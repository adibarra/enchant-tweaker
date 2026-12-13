package com.adibarra.enchanttweaker.config;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import com.adibarra.enchanttweaker.ETConfigSchema;

/**
 * worked examples of a setting's effect, not an alternate gameplay
 * implementation
 */
public final class ETConfigPreview {

    /**
     * a translatable preview line
     *
     * @param id
     *            the translation key suffix under "preview."
     * @param arguments
     *            the formatted values substituted into the text
     */
    public record Hint(String id, List<String> arguments) {
    }

    private ETConfigPreview() {
    }

    /**
     * compute the example effect of an option or of the feature it belongs to
     *
     * @param key
     *            the option key being previewed
     * @param values
     *            looks up the raw value to use for any option key
     * @return the preview hint, or null when the feature has no computed example
     */
    public static Hint effect(String key, Function<String, String> values) {
        String parent = ETConfigSchema.option(key).parentKey();
        String family = parent == null || parent.equals("mod_enabled") ? key : parent;
        return switch (family) {
            case "not_too_expensive", "prior_work_cheaper", "prior_work_free" -> anvilExample(values);
            case "cheap_names" -> hint("rename");
            case "sturdy_anvils" -> hint("anvil_damage", format(100 * numeric(values, "anvil_damage_chance")));
            case "anvil_repair" -> hint("repair", number(values, "anvil_repair_ingot_cost"));
            case "more_binding" ->
                hint("binding", format(100 * Math.clamp(4 * numeric(values, "more_binding_step"), 0, 1)));
            case "more_flame" -> hint("flame",
                format(Math.min(Integer.MAX_VALUE / 20, 5 + 2 * numeric(values, "more_flame_per_level"))));
            case "more_infinity" ->
                hint("infinity", format(100 * Math.clamp(5 * numeric(values, "more_infinity_pct"), 0, 1)));
            case "more_looting" ->
                hint("looting", Integer.toString((int) (10 * (1 + 3 * numeric(values, "more_looting_multiplier")))));
            case "more_mending" -> hint("mending", format(Math.clamp(0.6 - 3 * numeric(values, "more_mending_step"),
                numeric(values, "more_mending_floor"), 0.6)));
            case "more_multishot" ->
                hint("multishot", format(Math.clamp(3 * numeric(values, "more_multishot_per_level") + 1, 1, 256)));
            case "more_protection" ->
                hint("protection", format(100 * (1 - Math.pow(numeric(values, "more_protection_base"), 20))));
            case "more_fire_protection" ->
                hint("fire_protection", format(100 * (1 - Math.pow(numeric(values, "more_fire_protection_base"), 4))));
            case "more_blast_protection" -> hint("blast_protection",
                format(100 * (1 - Math.pow(numeric(values, "more_blast_protection_base"), 4))));
            case "xp_scaling" -> hint("xp",
                format(Math.clamp(numeric(values, "xp_scaling_base") + 30 * numeric(values, "xp_scaling_step"), 1,
                    Integer.MAX_VALUE)));
            default -> null;
        };
    }

    /**
     * cost of adding a Mending book to a sword already used on an anvil five times,
     * which is 33 levels in vanilla
     */
    private static Hint anvilExample(Function<String, String> values) {
        boolean cheaper = flag(values, "prior_work_cheaper");
        double multiplier = numeric(values, "pw_cost_multiplier");
        long penalty = 0;
        for (int use = 0; use < 5; use++)
            penalty = cheaper
                ? Math.clamp(Math.round(multiplier * penalty + 1), 0, Integer.MAX_VALUE)
                : 2 * penalty + 1;
        if (flag(values, "prior_work_free"))
            penalty = 0;
        long cost = penalty + 2;
        double limit = flag(values, "not_too_expensive") ? numeric(values, "nte_max_cost") : 40;
        return cost >= limit ? hint("anvil_example_blocked") : hint("anvil_example", Long.toString(cost));
    }

    /**
     * effective boolean value of a key, with schema defaults applied to bad input
     */
    private static boolean flag(Function<String, String> values, String key) {
        return Boolean.parseBoolean(ETConfigSchema.effectiveValue(key, values.apply(key)));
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
    private static Hint hint(String id, String... arguments) {
        return new Hint(id, List.of(arguments));
    }
}
