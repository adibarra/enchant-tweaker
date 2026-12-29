package com.adibarra.enchanttweaker.test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.TradeCost;
import net.minecraft.world.item.trading.VillagerTrade;

public class BookPriceGameTest implements ETGameTest {

    private static final int SEEDS = 200;

    @GameTest
    public void bookPriceOffMatchesVanilla(GameTestHelper helper) {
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
        helper.succeed();
    }

    @GameTest
    public void bookPriceHalfMultiplierRoundsHalvesUp(GameTestHelper helper) {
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
        helper.succeed();
    }

    @GameTest
    public void bookPriceMultiplierAppliesBeforeCap(GameTestHelper helper) {
        ETTestHelper
            .setConfig(Map.of("book_price_enabled", "true", "book_price_multiplier", "0.5", "book_price_max", "64"));
        int[] halved = prices(helper, Enchants.SHARPNESS, 5);
        ETTestHelper.assertTrue(helper, Arrays.stream(halved).anyMatch(price -> price > 32),
            "Halving must use the uncapped Sharpness V price, so some books cost more than half of 64");
        helper.succeed();
    }

    @GameTest
    public void bookPriceNeverBelowOne(GameTestHelper helper) {
        ETTestHelper
            .setConfig(Map.of("book_price_enabled", "true", "book_price_multiplier", "0", "book_price_max", "64"));
        ETTestHelper.assertTrue(helper,
            Arrays.stream(prices(helper, Enchants.EFFICIENCY, 1)).allMatch(price -> price == 1),
            "Multiplier 0 should make every book cost 1 emerald");
        ETTestHelper.assertTrue(helper,
            Arrays.stream(prices(helper, Enchants.MENDING, 1)).allMatch(price -> price == 1),
            "Multiplier 0 should make every treasure book cost 1 emerald");
        helper.succeed();
    }

    @GameTest
    public void bookPriceMaxCapsPrices(GameTestHelper helper) {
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
        helper.succeed();
    }

    @GameTest
    public void bookPriceTreasureDoublesBeforeCap(GameTestHelper helper) {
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
        helper.succeed();
    }

    /**
     * the prices of the first books a novice librarian would sell with one
     * enchantment at one level, always for the same seeds
     */
    private static int[] prices(GameTestHelper helper, Holder<Enchantment> enchantment, int level) {
        int[] prices = new int[SEEDS];
        int found = 0;
        for (long seed = 1; found < SEEDS; seed++) {
            MerchantOffer offer = ETTestHelper.librarianBook(helper, seed);
            if (EnchantmentHelper.getEnchantmentsForCrafting(offer.getResult()).getLevel(enchantment) != level)
                continue;
            ETTestHelper.assertTrue(helper, offer.getBaseCostA().is(Items.EMERALD), "Book offers should cost emeralds");
            prices[found++] = offer.getBaseCostA().getCount();
        }
        return prices;
    }

    @GameTest
    public void bookPriceOnlyChangesLibrarians(GameTestHelper helper) {
        ETTestHelper
            .setConfig(Map.of("book_price_enabled", "true", "book_price_multiplier", "0.5", "book_price_max", "64"));
        VillagerTrade trade = new VillagerTrade(new TradeCost(Items.EMERALD, 20),
            new ItemStackTemplate(Items.ENCHANTED_BOOK), 12, 1, 0.2f, Optional.empty(), List.of());
        int librarian = ETTestHelper.offer(helper, trade, ETTestHelper.librarian(helper.getLevel()), 1).getBaseCostA()
            .getCount();
        int wandering = ETTestHelper
            .offer(helper, trade, EntityType.WANDERING_TRADER.create(helper.getLevel(), EntitySpawnReason.LOAD), 1)
            .getBaseCostA().getCount();
        ETTestHelper.assertTrue(helper, librarian == 10,
            "A librarian's 20 emerald book should cost 10 (got " + librarian + ")");
        ETTestHelper.assertTrue(helper, wandering == 20,
            "A wandering trader's 20 emerald book should keep its price (got " + wandering + ")");
        helper.succeed();
    }
}
