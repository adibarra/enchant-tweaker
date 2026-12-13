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
            case "not_too_expensive" ->
                hint("anvil", "When enabled, survival anvil operations must cost less than %s levels.",
                    number(values, "nte_max_cost"));
            case "prior_work_cheaper", "prior_work_free" -> {
                boolean free = family.equals("prior_work_free") || Boolean
                    .parseBoolean(ETConfigSchema.effectiveValue("prior_work_free", values.apply("prior_work_free")));
                double multiplier = family.equals("prior_work_free") && !Boolean.parseBoolean(
                    ETConfigSchema.effectiveValue("prior_work_cheaper", values.apply("prior_work_cheaper")))
                        ? 2
                        : numeric(values, "pw_cost_multiplier");
                String penalty = format(Math.min(Integer.MAX_VALUE, Math.floor(15 * multiplier + 1.5)));
                yield hint("prior_work",
                    "Next stored penalty from 15: %s. That penalty costs %s XP levels on a later use; free charges do not erase the stored penalty.",
                    penalty, free ? "0" : penalty);
            }
            case "sturdy_anvils" ->
                hint("anvil_damage", "When enabled, each use has a %s%% chance to damage the anvil.",
                    format(100 * numeric(values, "anvil_damage_chance")));
            case "anvil_repair" -> hint("repair", "One anvil degradation step costs %s iron ingots; 0 disables repair.",
                number(values, "anvil_repair_ingot_cost"));
            case "more_binding" ->
                hint("binding", "When enabled, Binding V keeps the item on death with %s%% probability.",
                    format(100 * Math.clamp(4 * numeric(values, "more_binding_step"), 0, 1)));
            case "more_channeling" ->
                hint("channeling", "Channeling II works in rain when enabled; higher levels add no effect.");
            case "more_flame" -> hint("flame", "When enabled, Flame III burns for %s seconds.",
                format(Math.min(Integer.MAX_VALUE / 20, 5 + 2 * numeric(values, "more_flame_per_level"))));
            case "more_infinity" -> hint("infinity",
                "When enabled, Infinity V has a %s%% free-arrow chance; this overrides Bow Infinity Fix.",
                format(100 * Math.clamp(5 * numeric(values, "more_infinity_pct"), 0, 1)));
            case "more_looting" ->
                hint("looting", "When enabled, a 10-XP mob drops %s XP with Looting III (integer XP limit applies).",
                    Integer.toString((int) (10 * (1 + 3 * numeric(values, "more_looting_multiplier")))));
            case "more_mending" ->
                hint("mending", "When enabled, Mending III uses %s XP per durability before integer rounding.",
                    format(Math.clamp(0.6 - 3 * numeric(values, "more_mending_step"),
                        numeric(values, "more_mending_floor"), 0.6)));
            case "more_multishot" ->
                hint("multishot", "When enabled, Multishot III fires %s projectiles (safety maximum: 256).",
                    format(Math.clamp(3 * numeric(values, "more_multishot_per_level") + 1, 1, 256)));
            case "more_protection" -> hint("protection", "When enabled, 20 EPF reduces damage by %s%%.",
                format(100 * (1 - Math.pow(numeric(values, "more_protection_base"), 20))));
            case "more_fire_protection" ->
                hint("fire_protection", "When enabled, level IV shortens fire duration by %s%%.",
                    format(100 * (1 - Math.pow(numeric(values, "more_fire_protection_base"), 4))));
            case "more_blast_protection" ->
                hint("blast_protection", "When enabled, level IV reduces blast knockback by %s%%.",
                    format(100 * (1 - Math.pow(numeric(values, "more_blast_protection_base"), 4))));
            case "xp_scaling" ->
                hint("xp", "When enabled, advancing from level 30 costs %s XP (not the total to reach level 30).",
                    format(Math.clamp(numeric(values, "xp_scaling_base") + 30 * numeric(values, "xp_scaling_step"), 1,
                        Integer.MAX_VALUE)));
            case "capmod_enabled" -> hint("cap",
                "-1 keeps the vanilla maximum; 0 disables this enchantment; 1–255 sets its maximum. Some effects need a scaling tweak.");
            case "villager_trade_limits" -> hint("trade",
                "-1 inherits the global/vanilla limit; 0 blocks a trade. The lowest limit on a multi-enchantment item wins. Disabled enchantments override trade limits.");
            case "grindstone_disenchant" -> hint("grindstone",
                "An enchanted item plus a regular book extracts non-curse enchantments. Keep Item controls whether the original item survives extraction.");
            case "disable_enchantments_enabled" -> hint("disabled",
                "Listed IDs are blocked in generation, loot, trades, and anvils when enabled. Bare IDs mean minecraft; namespaces match exactly.");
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
