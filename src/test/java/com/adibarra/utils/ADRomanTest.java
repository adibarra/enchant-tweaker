package com.adibarra.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ADRomanTest {

    @ParameterizedTest
    @CsvSource({"444, CDXLIV", "999, CMXCIX", "3888, MMMDCCCLXXXVIII"})
    void convertsSubtractiveAndRepeatedAdditiveNumerals(int value, String expected) {
        assertEquals(expected, ADRoman.toRoman(value));
    }

    @Test
    void nonPositiveValuesAreEmptyButOneIsNot() {
        assertEquals("", ADRoman.toRoman(Integer.MIN_VALUE));
        assertEquals("", ADRoman.toRoman(0));
        assertEquals("I", ADRoman.toRoman(1));
    }

    @Test
    void capsAtTheLargestSupportedNumeral() {
        assertEquals("MMMCMXCIX", ADRoman.toRoman(3999));
        assertEquals("MMMCMXCIX", ADRoman.toRoman(4000));
        assertEquals("MMMCMXCIX", ADRoman.toRoman(Integer.MAX_VALUE));
    }

    @Test
    void onlyOverridesZeroAndLevelsBeyondVanillaTranslations() {
        assertNull(ADRoman.enchantmentLevelOverride(-1));
        assertEquals("0", ADRoman.enchantmentLevelOverride(0));
        assertNull(ADRoman.enchantmentLevelOverride(1));
        assertNull(ADRoman.enchantmentLevelOverride(10));
        assertEquals("XI", ADRoman.enchantmentLevelOverride(11));
    }

    @Test
    void levelKeysUseBoundedNumerals() {
        assertEquals("XI", ADRoman.levelKeyOverride("enchantment.level.11"));
        assertEquals("MMMCMXCIX", ADRoman.levelKeyOverride("enchantment.level.2147483647"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(
        strings = {"gui.done", "enchantment.level", "enchantment.level.", "enchantment.level.max",
                "enchantment.level.2147483648"})
    void unrelatedOrMalformedLevelKeysDeferToVanilla(String key) {
        assertNull(ADRoman.levelKeyOverride(key));
    }
}
