package com.adibarra.enchanttweaker.test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.random.Random;
import net.minecraft.village.TradeOffer;
import net.minecraft.world.GameMode;

public class BookPriceGameTest implements ETGameTest {

    private static final int SEEDS = 200;

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bookPriceOffMatchesVanilla(TestContext helper) {
        ETTestHelper
            .setConfig(Map.of("book_price_enabled", "false", "book_price_multiplier", "1.0", "book_price_max", "64"));
        int[] sharpness = prices(helper, Enchantments.SHARPNESS, 5);
        int[] mending = prices(helper, Enchantments.MENDING, 1);
        helper.assertTrue(Arrays.stream(sharpness).anyMatch(price -> price == 64),
            "Some vanilla Sharpness V books should hit the 64 emerald cap");

        ETTestHelper.setConfig(Map.of("book_price_multiplier", "0.5", "book_price_max", "20"));
        helper.assertTrue(Arrays.equals(sharpness, prices(helper, Enchantments.SHARPNESS, 5)),
            "Sharpness prices must match vanilla while the setting is off, whatever its sub-settings are");
        helper.assertTrue(Arrays.equals(mending, prices(helper, Enchantments.MENDING, 1)),
            "Mending prices must match vanilla while the setting is off, whatever its sub-settings are");

        ETTestHelper
            .setConfig(Map.of("book_price_enabled", "true", "book_price_multiplier", "1.0", "book_price_max", "64"));
        helper.assertTrue(Arrays.equals(sharpness, prices(helper, Enchantments.SHARPNESS, 5)),
            "Multiplier 1 and max 64 must give vanilla Sharpness prices");
        helper.assertTrue(Arrays.equals(mending, prices(helper, Enchantments.MENDING, 1)),
            "Multiplier 1 and max 64 must give vanilla Mending prices");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bookPriceHalfMultiplierRoundsHalvesUp(TestContext helper) {
        ETTestHelper.setConfigValue("book_price_enabled", "false");
        int[] vanilla = prices(helper, Enchantments.EFFICIENCY, 1);
        helper.assertTrue(Arrays.stream(vanilla).anyMatch(price -> price % 2 == 1),
            "The seeds should include odd vanilla prices so rounding is checked");

        ETTestHelper
            .setConfig(Map.of("book_price_enabled", "true", "book_price_multiplier", "0.5", "book_price_max", "64"));
        int[] halved = prices(helper, Enchantments.EFFICIENCY, 1);
        for (int i = 0; i < SEEDS; i++)
            helper.assertTrue(halved[i] == (vanilla[i] + 1) / 2, "Multiplier 0.5 should halve " + vanilla[i]
                + " emeralds to " + (vanilla[i] + 1) / 2 + " (got " + halved[i] + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bookPriceMultiplierAppliesBeforeCap(TestContext helper) {
        ETTestHelper
            .setConfig(Map.of("book_price_enabled", "true", "book_price_multiplier", "0.5", "book_price_max", "64"));
        int[] halved = prices(helper, Enchantments.SHARPNESS, 5);
        helper.assertTrue(Arrays.stream(halved).anyMatch(price -> price > 32),
            "Halving must use the uncapped Sharpness V price, so some books cost more than half of 64");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bookPriceNeverBelowOne(TestContext helper) {
        ETTestHelper
            .setConfig(Map.of("book_price_enabled", "true", "book_price_multiplier", "0", "book_price_max", "64"));
        helper.assertTrue(Arrays.stream(prices(helper, Enchantments.EFFICIENCY, 1)).allMatch(price -> price == 1),
            "Multiplier 0 should make every book cost 1 emerald");
        helper.assertTrue(Arrays.stream(prices(helper, Enchantments.MENDING, 1)).allMatch(price -> price == 1),
            "Multiplier 0 should make every treasure book cost 1 emerald");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bookPriceMaxCapsPrices(TestContext helper) {
        ETTestHelper.setConfigValue("book_price_enabled", "false");
        int[] vanilla = prices(helper, Enchantments.EFFICIENCY, 2);
        helper.assertTrue(
            Arrays.stream(vanilla).anyMatch(price -> price < 20)
                && Arrays.stream(vanilla).anyMatch(price -> price > 20),
            "The seeds should include vanilla Efficiency II prices on both sides of 20");

        ETTestHelper
            .setConfig(Map.of("book_price_enabled", "true", "book_price_multiplier", "1.0", "book_price_max", "20"));
        int[] capped = prices(helper, Enchantments.EFFICIENCY, 2);
        for (int i = 0; i < SEEDS; i++)
            helper.assertTrue(capped[i] == Math.min(vanilla[i], 20), "Max 20 should turn " + vanilla[i]
                + " emeralds into " + Math.min(vanilla[i], 20) + " (got " + capped[i] + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bookPriceTreasureDoublesBeforeCap(TestContext helper) {
        ETTestHelper.setConfigValue("book_price_enabled", "false");
        int[] vanilla = prices(helper, Enchantments.MENDING, 1);
        helper.assertTrue(Arrays.stream(vanilla).anyMatch(price -> price > 20),
            "The seeds should include doubled Mending prices over 20");

        ETTestHelper
            .setConfig(Map.of("book_price_enabled", "true", "book_price_multiplier", "1.0", "book_price_max", "20"));
        int[] capped = prices(helper, Enchantments.MENDING, 1);
        for (int i = 0; i < SEEDS; i++)
            helper.assertTrue(capped[i] == Math.min(vanilla[i], 20), "Mending must double before max 20 applies, so "
                + vanilla[i] + " emeralds should become " + Math.min(vanilla[i], 20) + " (got " + capped[i] + ")");

        ETTestHelper.setConfig(Map.of("book_price_multiplier", "0.5", "book_price_max", "64"));
        int[] halved = prices(helper, Enchantments.MENDING, 1);
        for (int i = 0; i < SEEDS; i++)
            helper.assertTrue(halved[i] == vanilla[i] / 2, "Halving the doubled Mending price " + vanilla[i]
                + " should give " + vanilla[i] / 2 + " (got " + halved[i] + ")");
        helper.complete();
    }

    /**
     * creates one book offer per seed from a vanilla factory locked to one
     * enchantment and level
     */
    private static int[] prices(TestContext helper, Enchantment enchantment, int level) {
        try {
            Class<?> cls = Class.forName("net.minecraft.village.TradeOffers$EnchantBookFactory");
            Constructor<?> ctor = cls.getDeclaredConstructor(int.class, int.class, int.class, Enchantment[].class);
            ctor.setAccessible(true);
            Object factory = ctor.newInstance(1, level, level, new Enchantment[]{enchantment});
            Method create = cls.getDeclaredMethod("create", Entity.class, Random.class);
            create.setAccessible(true);
            Entity anchor = helper.createMockPlayer(GameMode.SURVIVAL);
            int[] prices = new int[SEEDS];
            for (int seed = 0; seed < SEEDS; seed++) {
                TradeOffer offer = (TradeOffer) create.invoke(factory, anchor, Random.create(seed));
                helper.assertTrue(EnchantmentHelper.getEnchantments(offer.getSellItem()).getLevel(enchantment) == level,
                    "The factory should sell the requested enchantment at level " + level);
                helper.assertTrue(offer.getOriginalFirstBuyItem().isOf(Items.EMERALD),
                    "Book offers should cost emeralds");
                prices[seed] = offer.getOriginalFirstBuyItem().getCount();
            }
            return prices;
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
