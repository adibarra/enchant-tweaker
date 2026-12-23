package com.adibarra.enchanttweaker.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.adibarra.enchanttweaker.ETConfigSchema;

class ETConfigPairsTest {
    private static final String KEY = "compatible_enchantments";

    @Test
    void malformedPairsAreRejected() {
        for (String value : new String[]{"sharpness", "sharpness+", "+smite", "bad id+smite",
                "sharpness+smite+bane_of_arthropods", "sharpness+smite,", "Sharpness+smite",
                "sharpness+smite\nfortune+silk_touch"})
            assertFalse(ETConfigSchema.isValid(KEY, value), value);
    }

    @Test
    void wellFormedPairsAreAcceptedWithTidySpacing() {
        assertEquals("", ETConfigSchema.normalizeValue(KEY, " "));
        assertEquals("sharpness+smite", ETConfigSchema.normalizeValue(KEY, "sharpness+smite"));
        assertEquals("minecraft:silk_touch+fortune, loyalty+riptide",
            ETConfigSchema.normalizeValue(KEY, " minecraft:silk_touch + fortune ,loyalty+riptide "));
        assertTrue(ETConfigSchema.isValid(KEY, "example:frost+depth_strider"));
    }

    @Test
    void savedTextKeepsOnlyItsGoodPairs() {
        assertEquals("sharpness+smite, loyalty+riptide",
            ETConfigSchema.effectiveValue(KEY, "sharpness+smite, sharpness, +smite, loyalty + riptide"));
        assertEquals("", ETConfigSchema.effectiveValue(KEY, "bad id+smite"));
    }
}
