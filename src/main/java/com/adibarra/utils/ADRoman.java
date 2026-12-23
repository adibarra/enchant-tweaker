package com.adibarra.utils;

import org.jetbrains.annotations.Nullable;

/** converts enchantment levels to roman numerals */
public class ADRoman {

    private static final int[] ROMAN_VALUES = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};

    private static final String[] ROMAN_SYMBOLS = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV",
            "I"};

    private static final String LEVEL_PREFIX = "enchantment.level.";

    private static final int MAX_ROMAN = 3999;

    private ADRoman() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
    }

    /**
     * converts an integer to roman numerals
     *
     * @param num
     *            the value to convert
     * @return the numeral, empty for values below one and capped at 3999
     */
    public static String toRoman(int num) {
        if (num <= 0)
            return "";
        num = Math.min(num, MAX_ROMAN);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ROMAN_VALUES.length; i++) {
            while (num >= ROMAN_VALUES[i]) {
                sb.append(ROMAN_SYMBOLS[i]);
                num -= ROMAN_VALUES[i];
            }
        }
        return sb.toString();
    }

    /**
     * gets the display text for an enchantment level that vanilla has no
     * translation for
     *
     * @param level
     *            the enchantment level
     * @return "0" for level zero, a numeral above ten, or null to keep vanilla
     */
    public static @Nullable String enchantmentLevelOverride(int level) {
        if (level == 0)
            return "0";
        if (level > 10)
            return toRoman(level);
        return null;
    }

    /**
     * gets the override for an enchantment level translation key
     *
     * @param key
     *            the translation key, possibly null
     * @return the override, or null when the key is not an overridden level
     */
    public static @Nullable String levelKeyOverride(String key) {
        if (key == null || !key.startsWith(LEVEL_PREFIX))
            return null;
        try {
            int level = Integer.parseInt(key.substring(LEVEL_PREFIX.length()));
            return enchantmentLevelOverride(level);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
