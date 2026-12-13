package com.adibarra.utils;

import net.minecraft.text.MutableText;
import net.minecraft.util.Formatting;

/** decides whether enchantment names should use the shiny color */
public class ADShiny {

    private ADShiny() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
    }

    /** checks whether an enchantment is at its non-curse maximum */
    public static boolean shouldColorGold(int level, int maxLevel, boolean cursed) {
        return level >= maxLevel && !cursed;
    }

    /**
     * styles a max-level name yellow, rarely adding the obfuscated charge effect
     *
     * @param text
     *            the enchantment name to style in place
     * @param level
     *            the displayed level
     * @param maxLevel
     *            the effective maximum level
     * @param cursed
     *            whether the enchantment is a curse
     * @param chargedRoll
     *            a uniform roll in [0, 1), below 0.005 adds the charge effect
     */
    public static void applyNameStyle(MutableText text, int level, int maxLevel, boolean cursed, float chargedRoll) {
        if (!shouldColorGold(level, maxLevel, cursed))
            return;
        text.formatted(Formatting.YELLOW);
        if (chargedRoll < 0.005f) {
            text.formatted(Formatting.OBFUSCATED);
        }
    }
}
