package com.adibarra.enchanttweaker;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * looks up and validates config options for gameplay, commands and the client
 * ui. the options themselves are listed in ETConfigOptions, and their names and
 * descriptions are translation labels resolved by the caller
 */
public final class ETConfigSchema {

    public enum ValueType {
        BOOLEAN, INTEGER, DECIMAL, LIST, PAIRS
    }

    public enum Scope {
        SERVER, CLIENT
    }

    /**
     * metadata for one config option, null bounds, unit, parent and override mean
     * the field does not apply. name and description are translation labels
     */
    public record Option(String key, ValueType type, String defaultValue, String category, Label name,
        Label description, Double minimum, Double maximum, String unit, Scope scope, boolean restartRequired,
        String parentKey, String overriddenBy) {
    }

    /**
     * a translation key with its format arguments, each another label, a string or
     * a number
     */
    public record Label(String key, List<Object> arguments) {

        /**
         * fills in the translated text the way the game formats translatable text
         *
         * @param translations
         *            gets the text for a translation key
         * @return the text with %s and %1$s replaced by the arguments and %% by a
         *         percent sign
         */
        public String resolve(Function<String, String> translations) {
            int[] next = {0};
            return FORMAT.matcher(translations.apply(key)).replaceAll(match -> {
                if (match.group().equals("%%"))
                    return "%";
                int index = match.group(1) == null ? next[0]++ : Integer.parseInt(match.group(1)) - 1;
                if (index < 0 || index >= arguments.size())
                    return Matcher.quoteReplacement(match.group());
                Object argument = arguments.get(index);
                return Matcher.quoteReplacement(
                    argument instanceof Label label ? label.resolve(translations) : argument.toString());
            });
        }
    }

    private static final Pattern FORMAT = Pattern.compile("%(?:(\\d+)\\$)?s|%%");
    private static final Pattern IDENTIFIER = Pattern.compile("(?:[a-z0-9_.-]+:)?[a-z0-9/._-]+");
    private static final Pattern DYNAMIC_TRADE = Pattern.compile("trade_[a-z0-9_.-]+:[a-z0-9/._-]+");
    private static final Pattern INTEGER = Pattern.compile("[+-]?[0-9]+");
    private static final Map<String, Option> ALL_OPTIONS = ETConfigOptions.define();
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
        return ETConfigOptions.tradeOption(normalized, id, id);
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

    /**
     * reports whether a value only takes effect after a restart
     *
     * @param key
     *            the config key
     * @param value
     *            the saved or draft value
     * @param startupEnabled
     *            whether the mod was enabled at startup
     * @return true when the key needs a restart and the value differs from startup
     */
    public static boolean needsRestart(String key, String value, boolean startupEnabled) {
        return option(key).restartRequired() && Boolean.parseBoolean(effectiveValue(key, value)) != startupEnabled;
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

    /** reports whether a key is config_version, which only the file format uses */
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

    /** gets the description label of a config key */
    public static Label descriptionOf(String key) {
        Option option = option(key);
        return option == null ? null : option.description();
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
     * rewriting its content and pair lists get trimmed spacing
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
                    number = Math.clamp(number, option.minimum(), option.maximum());
                    yield Double.toString(number == 0 ? 0 : number);
                }
                case LIST -> validIdentifiers(value) ? raw : clamp ? salvageIdentifiers(raw) : null;
                case PAIRS -> pairs(value, clamp);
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

    /**
     * tidies comma-separated a+b pairs, dropping bad pairs when salvaging and
     * rejecting the whole text otherwise
     */
    private static String pairs(String value, boolean salvage) {
        if (value.isEmpty())
            return "";
        List<String> valid = new ArrayList<>();
        for (String entry : value.split(",", -1)) {
            String[] ids = entry.split("\\+", -1);
            if (ids.length == 2 && IDENTIFIER.matcher(ids[0].trim()).matches()
                && IDENTIFIER.matcher(ids[1].trim()).matches())
                valid.add(ids[0].trim() + "+" + ids[1].trim());
            else if (!salvage)
                return null;
        }
        return String.join(", ", valid);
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
     * gets a player-facing hint describing the values accepted for a key, using the
     * same bounds enforced by normalizeValue
     */
    public static String expected(String key) {
        Option option = option(key);
        if (option == null)
            return "";
        String unit = option.unit() == null ? "" : " (" + option.unit() + ")";
        return switch (option.type()) {
            case BOOLEAN -> "true or false";
            case INTEGER ->
                "a whole number from " + option.minimum().longValue() + " to " + option.maximum().longValue() + unit;
            case DECIMAL -> decimalRange(option.minimum(), option.maximum()) + unit;
            case LIST -> "lowercase IDs separated by commas, such as mending or example:frost, or leave it empty";
            case PAIRS -> "pairs of lowercase IDs joined by + and separated by commas, such as sharpness+smite, "
                + "or leave it empty";
        };
    }

    /** decimal bounds at Double.MAX_VALUE mean no limit */
    private static String decimalRange(double minimum, double maximum) {
        if (maximum < Double.MAX_VALUE)
            return "a number from " + plain(minimum) + " to " + plain(maximum);
        return minimum > -Double.MAX_VALUE ? "a number of " + plain(minimum) + " or more" : "any number";
    }

    private static String plain(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
