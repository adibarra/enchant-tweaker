package com.adibarra.enchanttweaker.test;

import java.util.Arrays;
import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOffers;
import net.minecraft.world.GameMode;

public class BookPriceGameTest implements ETGameTest {

    private static final int SEEDS = 200;

    @GameTest
    public void bookPriceOffMatchesVanilla(TestContext helper) {
        ETTestHelper
            .setConfig(Map.of("book_price_enabled", "false", "book_price_multiplier", "1.0", "book_price_max", "64"));
        int[] sharpness = prices(helper, Enchants.SHARPNESS, 5);
        int[] mending = prices(helper, Enchants.MENDING, 1);
        ETTestHelper.assertTrue(helper, Arrays.stream(sharpness).anyMatch(price -> price == 64),
            "Some vanilla Sharpness V books should hit the 64 emerald cap");

        ETTestHelper.setConfig(Map.of("book_price_multiplier", "0.5", "book_price_max", "20"));
        ETTestHelper.assertTrue(helper, Arrays.equals(sharpness, prices(helper, Enchants.SHARPNESS, 5)),
            "Sharpness prices must match vanilla while the setting is off, whatever its sub-settings are");
        ETTestHelper.assertTrue(helper, Arrays.equals(mending, prices(helper, Enchants.MENDING, 1)),
            "Mending prices must match vanilla while the setting is off, whatever its sub-settings are");

        ETTestHelper
            .setConfig(Map.of("book_price_enabled", "true", "book_price_multiplier", "1.0", "book_price_max", "64"));
        ETTestHelper.assertTrue(helper, Arrays.equals(sharpness, prices(helper, Enchants.SHARPNESS, 5)),
            "Multiplier 1 and max 64 must give vanilla Sharpness prices");
        ETTestHelper.assertTrue(helper, Arrays.equals(mending, prices(helper, Enchants.MENDING, 1)),
            "Multiplier 1 and max 64 must give vanilla Mending prices");
        helper.complete();
    }

    @GameTest
    public void bookPriceHalfMultiplierRoundsHalvesUp(TestContext helper) {
        ETTestHelper.setConfigValue("book_price_enabled", "false");
        int[] vanilla = prices(helper, Enchants.EFFICIENCY, 1);
        ETTestHelper.assertTrue(helper, Arrays.stream(vanilla).anyMatch(price -> price % 2 == 1),
            "The seeds should include odd vanilla prices so rounding is checked");

        ETTestHelper
            .setConfig(Map.of("book_price_enabled", "true", "book_price_multiplier", "0.5", "book_price_max", "64"));
        int[] halved = prices(helper, Enchants.EFFICIENCY, 1);
        for (int i = 0; i < SEEDS; i++)
            ETTestHelper.assertTrue(helper, halved[i] == (vanilla[i] + 1) / 2, "Multiplier 0.5 should halve "
                + vanilla[i] + " emeralds to " + (vanilla[i] + 1) / 2 + " (got " + halved[i] + ")");
        helper.complete();
    }

    @GameTest
    public void bookPriceMultiplierAppliesBeforeCap(TestContext helper) {
        ETTestHelper
            .setConfig(Map.of("book_price_enabled", "true", "book_price_multiplier", "0.5", "book_price_max", "64"));
        int[] halved = prices(helper, Enchants.SHARPNESS, 5);
        ETTestHelper.assertTrue(helper, Arrays.stream(halved).anyMatch(price -> price > 32),
            "Halving must use the uncapped Sharpness V price, so some books cost more than half of 64");
        helper.complete();
    }

    @GameTest
    public void bookPriceNeverBelowOne(TestContext helper) {
        ETTestHelper
            .setConfig(Map.of("book_price_enabled", "true", "book_price_multiplier", "0", "book_price_max", "64"));
        ETTestHelper.assertTrue(helper,
            Arrays.stream(prices(helper, Enchants.EFFICIENCY, 1)).allMatch(price -> price == 1),
            "Multiplier 0 should make every book cost 1 emerald");
        ETTestHelper.assertTrue(helper,
            Arrays.stream(prices(helper, Enchants.MENDING, 1)).allMatch(price -> price == 1),
            "Multiplier 0 should make every treasure book cost 1 emerald");
        helper.complete();
    }

    @GameTest
    public void bookPriceMaxCapsPrices(TestContext helper) {
        ETTestHelper.setConfigValue("book_price_enabled", "false");
        int[] vanilla = prices(helper, Enchants.EFFICIENCY, 2);
        ETTestHelper.assertTrue(helper,
            Arrays.stream(vanilla).anyMatch(price -> price < 20)
                && Arrays.stream(vanilla).anyMatch(price -> price > 20),
            "The seeds should include vanilla Efficiency II prices on both sides of 20");

        ETTestHelper
            .setConfig(Map.of("book_price_enabled", "true", "book_price_multiplier", "1.0", "book_price_max", "20"));
        int[] capped = prices(helper, Enchants.EFFICIENCY, 2);
        for (int i = 0; i < SEEDS; i++)
            ETTestHelper.assertTrue(helper, capped[i] == Math.min(vanilla[i], 20), "Max 20 should turn " + vanilla[i]
                + " emeralds into " + Math.min(vanilla[i], 20) + " (got " + capped[i] + ")");
        helper.complete();
    }

    @GameTest
    public void bookPriceTreasureDoublesBeforeCap(TestContext helper) {
        ETTestHelper.setConfigValue("book_price_enabled", "false");
        int[] vanilla = prices(helper, Enchants.MENDING, 1);
        ETTestHelper.assertTrue(helper, Arrays.stream(vanilla).anyMatch(price -> price > 20),
            "The seeds should include doubled Mending prices over 20");

        ETTestHelper
            .setConfig(Map.of("book_price_enabled", "true", "book_price_multiplier", "1.0", "book_price_max", "20"));
        int[] capped = prices(helper, Enchants.MENDING, 1);
        for (int i = 0; i < SEEDS; i++)
            ETTestHelper.assertTrue(helper, capped[i] == Math.min(vanilla[i], 20),
                "Mending must double before max 20 applies, so " + vanilla[i] + " emeralds should become "
                    + Math.min(vanilla[i], 20) + " (got " + capped[i] + ")");

        ETTestHelper.setConfig(Map.of("book_price_multiplier", "0.5", "book_price_max", "64"));
        int[] halved = prices(helper, Enchants.MENDING, 1);
        for (int i = 0; i < SEEDS; i++)
            ETTestHelper.assertTrue(helper, halved[i] == vanilla[i] / 2, "Halving the doubled Mending price "
                + vanilla[i] + " should give " + vanilla[i] / 2 + " (got " + halved[i] + ")");
        helper.complete();
    }

    /**
     * creates one book offer per seed from a vanilla factory locked to one
     * enchantment and level
     */
    private static int[] prices(TestContext helper, RegistryEntry<Enchantment> enchantment, int level) {
        TagKey<Enchantment> only = TagKey.of(RegistryKeys.ENCHANTMENT,
            Identifier.of("enchanttweaker", "only_" + enchantment.getKey().orElseThrow().getValue().getPath()));
        TradeOffers.Factory factory = new TradeOffers.EnchantBookFactory(1, level, level, only);
        Entity anchor = helper.createMockPlayer(GameMode.SURVIVAL);
        int[] prices = new int[SEEDS];
        for (int seed = 0; seed < SEEDS; seed++) {
            TradeOffer offer = factory.create((ServerWorld) anchor.getEntityWorld(), anchor, Random.create(seed));
            ETTestHelper.assertTrue(helper,
                EnchantmentHelper.getEnchantments(offer.getSellItem()).getLevel(enchantment) == level,
                "The factory should sell the requested enchantment at level " + level);
            ETTestHelper.assertTrue(helper, offer.getOriginalFirstBuyItem().isOf(Items.EMERALD),
                "Book offers should cost emeralds");
            prices[seed] = offer.getOriginalFirstBuyItem().getCount();
        }
        return prices;
    }
}
