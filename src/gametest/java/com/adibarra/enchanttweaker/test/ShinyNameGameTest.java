package com.adibarra.enchanttweaker.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.registry.tag.EnchantmentTags;
import net.minecraft.test.TestContext;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import com.adibarra.utils.ADShiny;

public class ShinyNameGameTest {
    @GameTest
    public void thresholdBoundary(TestContext helper) {
        ETTestHelper.assertTrue(helper, !ADShiny.shouldColorGold(4, 5, false), "max-1 should NOT recolor");
        ETTestHelper.assertTrue(helper, ADShiny.shouldColorGold(5, 5, false), "max SHOULD recolor");
        ETTestHelper.assertTrue(helper, ADShiny.shouldColorGold(6, 5, false), "max+1 (over max) SHOULD recolor");

        ETTestHelper.assertTrue(helper, !ADShiny.shouldColorGold(0, 1, false), "level 0 of 1 should NOT recolor");
        ETTestHelper.assertTrue(helper, ADShiny.shouldColorGold(1, 1, false), "level 1 of 1 (at max) SHOULD recolor");
        ETTestHelper.assertTrue(helper, ADShiny.shouldColorGold(2, 1, false), "level 2 of 1 (over max) SHOULD recolor");
        helper.complete();
    }

    @GameTest
    public void cursedNeverColored(TestContext helper) {
        boolean cursed = Enchants.BINDING_CURSE.isIn(EnchantmentTags.CURSE);
        int maxLevel = Enchants.BINDING_CURSE.value().getMaxLevel();
        ETTestHelper.assertTrue(helper, cursed, "Binding Curse should be in the curse tag");

        ETTestHelper.assertTrue(helper, !ADShiny.shouldColorGold(maxLevel, maxLevel, cursed),
            "cursed enchant at max level should NOT recolor");
        ETTestHelper.assertTrue(helper, !ADShiny.shouldColorGold(maxLevel + 1, maxLevel, cursed),
            "cursed enchant over max level should NOT recolor");
        ETTestHelper.assertTrue(helper, ADShiny.shouldColorGold(maxLevel, maxLevel, false),
            "non-cursed enchant at max level SHOULD recolor");
        helper.complete();
    }

    @GameTest
    public void maxLevelZeroOrNegative(TestContext helper) {
        ETTestHelper.assertTrue(helper, ADShiny.shouldColorGold(0, 0, false),
            "level 0 of max 0 (not cursed) SHOULD recolor (0 is not < 0)");
        ETTestHelper.assertTrue(helper, !ADShiny.shouldColorGold(0, 0, true),
            "level 0 of max 0 (cursed) should NOT recolor");
        ETTestHelper.assertTrue(helper, ADShiny.shouldColorGold(5, 0, false),
            "level 5 of max 0 (not cursed) SHOULD recolor (above max)");
        ETTestHelper.assertTrue(helper, ADShiny.shouldColorGold(0, -5, false),
            "level 0 of max -5 (not cursed) SHOULD recolor (above max)");
        ETTestHelper.assertTrue(helper, !ADShiny.shouldColorGold(0, -5, true),
            "level 0 of max -5 (cursed) should NOT recolor");
        helper.complete();
    }

    @GameTest
    public void negativeLevels(TestContext helper) {
        ETTestHelper.assertTrue(helper, !ADShiny.shouldColorGold(-1, 5, false),
            "level -1 of max 5 should NOT recolor (below max)");
        ETTestHelper.assertTrue(helper, !ADShiny.shouldColorGold(Integer.MIN_VALUE, 5, false),
            "level MIN_VALUE of max 5 should NOT recolor (below max)");
        ETTestHelper.assertTrue(helper, ADShiny.shouldColorGold(-1, -1, false),
            "level -1 of max -1 (not cursed) SHOULD recolor");
        ETTestHelper.assertTrue(helper, !ADShiny.shouldColorGold(-5, -5, true),
            "level -5 of max -5 (cursed) should NOT recolor");
        helper.complete();
    }

    @GameTest
    public void extremeLevelsNoOverflow(TestContext helper) {
        ETTestHelper.assertTrue(helper, ADShiny.shouldColorGold(Integer.MAX_VALUE, Integer.MAX_VALUE, false),
            "MAX == MAX (not cursed) SHOULD recolor");
        ETTestHelper.assertTrue(helper, !ADShiny.shouldColorGold(Integer.MAX_VALUE, Integer.MAX_VALUE, true),
            "MAX == MAX (cursed) should NOT recolor");
        ETTestHelper.assertTrue(helper, ADShiny.shouldColorGold(Integer.MIN_VALUE, Integer.MIN_VALUE, false),
            "MIN == MIN (not cursed) SHOULD recolor");
        ETTestHelper.assertTrue(helper, !ADShiny.shouldColorGold(Integer.MIN_VALUE, Integer.MAX_VALUE, false),
            "MIN level vs MAX max should NOT recolor (below max, no overflow)");
        ETTestHelper.assertTrue(helper, ADShiny.shouldColorGold(Integer.MAX_VALUE, Integer.MIN_VALUE, false),
            "MAX level vs MIN max SHOULD recolor (above max, no overflow)");
        helper.complete();
    }

    @GameTest
    public void fullStyleBelowMaxIsUnchanged(TestContext helper) {
        MutableText text = Text.literal("Sharpness IV").formatted(Formatting.AQUA, Formatting.BOLD);
        ADShiny.applyNameStyle(text, 4, 5, false, 0.0f);
        ETTestHelper.assertTrue(helper,
            text.getStyle().getColor() != null
                && text.getStyle().getColor().getRgb() == Formatting.AQUA.getColorValue(),
            "below-max name should preserve its existing color");
        ETTestHelper.assertTrue(helper, text.getStyle().isBold(),
            "below-max name should preserve its existing bold style");
        ETTestHelper.assertFalse(helper, text.getStyle().isObfuscated(),
            "below-max name should never become obfuscated");
        helper.complete();
    }

    @GameTest
    public void fullStyleGoldBoundaryIsNotCharged(TestContext helper) {
        MutableText text = Text.literal("Sharpness V");
        ADShiny.applyNameStyle(text, 5, 5, false, 0.005f);
        ETTestHelper.assertTrue(helper,
            text.getStyle().getColor() != null
                && text.getStyle().getColor().getRgb() == Formatting.YELLOW.getColorValue(),
            "max-level name should be yellow");
        ETTestHelper.assertFalse(helper, text.getStyle().isObfuscated(),
            "the exact 0.005 charged boundary should not be obfuscated");
        helper.complete();
    }

    @GameTest
    public void fullStyleChargedAndCurseBranches(TestContext helper) {
        MutableText charged = Text.literal("Sharpness V");
        ADShiny.applyNameStyle(charged, 5, 5, false, Math.nextDown(0.005f));
        ETTestHelper.assertTrue(helper,
            charged.getStyle().getColor() != null
                && charged.getStyle().getColor().getRgb() == Formatting.YELLOW.getColorValue(),
            "charged max-level name should remain yellow");
        ETTestHelper.assertTrue(helper, charged.getStyle().isObfuscated(),
            "roll immediately below 0.005 should be obfuscated");

        MutableText cursed = Text.literal("Binding Curse");
        ADShiny.applyNameStyle(cursed, 2, 1, true, 0.0f);
        ETTestHelper.assertTrue(helper, cursed.getStyle().getColor() == null && !cursed.getStyle().isObfuscated(),
            "curses must remain unstyled even on a charged roll");
        helper.complete();
    }
}
