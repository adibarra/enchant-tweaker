package com.adibarra.enchanttweaker.test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.LongStream;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.EnchantmentTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.random.Random;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOffers;
import net.minecraft.world.GameMode;

public class LibrarianBooksGameTest implements ETGameTest {

    private static final TradeOffers.Factory ANY_LEVEL = new TradeOffers.EnchantBookFactory(1,
        EnchantmentTags.TRADEABLE);
    private static final TradeOffers.Factory LEVEL_THREE = new TradeOffers.EnchantBookFactory(1, 3, 3,
        EnchantmentTags.TRADEABLE);

    @GameTest
    public void librarianBooksOnlySellsListedBooks(TestContext helper) {
        list("mending, minecraft:soul_speed,swift_sneak , wind_burst,not_real");
        ETTestHelper.assertTrue(helper,
            sold(helper)
                .equals(Set.of(Enchants.MENDING, Enchants.SOUL_SPEED, Enchants.SWIFT_SNEAK, Enchants.of("wind_burst"))),
            "Librarians should sell every listed book, including treasure ones, and no others (got " + sold(helper)
                + ")");
        helper.complete();
    }

    @GameTest
    public void librarianBooksKeepsUsualBooksWhenOffOrEmpty(TestContext helper) {
        ETTestHelper.setConfig(Map.of("librarian_books_enabled", "false", "librarian_books", ""));
        List<String> usual = offers(helper);
        ETTestHelper.setConfigValue("librarian_books", "mending");
        ETTestHelper.assertTrue(helper, usual.equals(offers(helper)),
            "The list must do nothing while the setting is off");
        for (String empty : List.of("", " ", " , ,")) {
            list(empty);
            ETTestHelper.assertTrue(helper, usual.equals(offers(helper)),
                "An empty list must keep the usual books (list was \"" + empty + "\")");
        }
        ETTestHelper.assertFalse(helper, sold(helper).contains(Enchants.SOUL_SPEED),
            "Librarians normally never sell Soul Speed");
        helper.complete();
    }

    @GameTest
    public void librarianBooksNeverSellsDisabledEnchantments(TestContext helper) {
        list("mending,soul_speed,enchanttweaker:tagged");
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "true", "disable_enchantments", "mending"));
        ETTestHelper.assertTrue(helper, sold(helper).equals(Set.of(Enchants.SOUL_SPEED)),
            "Books disabled by the config or a datapack must not be sold even when listed (got " + sold(helper) + ")");
        helper.complete();
    }

    @GameTest
    public void librarianBooksKeepsLevelsAndTreasurePrices(TestContext helper) {
        list("soul_speed");
        ETTestHelper.setConfig(Map.of("book_price_enabled", "false", "capmod_enabled", "false"));
        Set<Integer> levels = new HashSet<>();
        for (long roll = 1; roll <= 200; roll++) {
            TradeOffer offer = book(helper, ANY_LEVEL, roll);
            int level = level(offer, Enchants.SOUL_SPEED);
            int price = offer.getOriginalFirstBuyItem().getCount();
            levels.add(level);
            ETTestHelper.assertTrue(helper,
                price % 2 == 0 && price >= Math.min(64, 2 * (2 + 3 * level))
                    && price <= Math.min(64, 2 * (6 + 13 * level)),
                "A Soul Speed " + level + " book should cost double like other treasure books (got " + price + ")");
        }
        ETTestHelper.assertTrue(helper, levels.equals(Set.of(1, 2, 3)),
            "Listed books should come in every level (got " + levels + ")");

        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "soul_speed", "5", "book_price_enabled", "true",
            "book_price_multiplier", "1.0", "book_price_max", "7"));
        levels.clear();
        for (long roll = 1; roll <= 200; roll++) {
            TradeOffer offer = book(helper, ANY_LEVEL, roll);
            levels.add(level(offer, Enchants.SOUL_SPEED));
            ETTestHelper.assertTrue(helper, offer.getOriginalFirstBuyItem().getCount() == 7,
                "The maximum book price should still apply to listed books");
        }
        ETTestHelper.assertTrue(helper, levels.equals(Set.of(1, 2, 3, 4, 5)),
            "Listed books should reach a raised maximum level (got " + levels + ")");
        helper.complete();
    }

    @GameTest
    public void librarianBooksKeepsTradeLevelsWithinMaximum(TestContext helper) {
        list("mending");
        ETTestHelper.assertTrue(helper, level(book(helper, LEVEL_THREE, 1), Enchants.MENDING) == 1,
            "A trade for level III books must not sell Mending III");
        list("soul_speed");
        for (long roll = 1; roll <= 20; roll++)
            ETTestHelper.assertTrue(helper, level(book(helper, LEVEL_THREE, roll), Enchants.SOUL_SPEED) == 3,
                "A trade for level III books should keep its level when the enchantment has it");
        helper.complete();
    }

    @GameTest
    public void librarianBooksSkipsTradesWithNothingToSell(TestContext helper) {
        list("not_real");
        ETTestHelper.assertTrue(helper, book(helper, ANY_LEVEL, 1) == null,
            "With no real enchantment on the list there is no book to offer");
        list("mending");
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "true", "disable_enchantments", "mending"));
        ETTestHelper.assertTrue(helper, book(helper, ANY_LEVEL, 1) == null,
            "With every listed enchantment disabled there is no book to offer");
        helper.complete();
    }

    private static void list(String ids) {
        ETTestHelper.setConfig(
            Map.of("librarian_books_enabled", "true", "librarian_books", ids, "disable_enchantments_enabled", "false"));
    }

    /** the book for a roll, with seeds spread out so the first picks vary */
    private static TradeOffer book(TestContext helper, TradeOffers.Factory factory, long roll) {
        Entity buyer = helper.createMockPlayer(GameMode.SURVIVAL);
        return factory.create((ServerWorld) buyer.getEntityWorld(), buyer, Random.create(roll * 0x9E3779B97F4A7C15L));
    }

    private static Set<RegistryEntry<Enchantment>> sold(TestContext helper) {
        Set<RegistryEntry<Enchantment>> sold = new HashSet<>();
        for (long roll = 1; roll <= 300; roll++)
            sold.addAll(enchantments(book(helper, ANY_LEVEL, roll)).getEnchantments());
        return sold;
    }

    private static List<String> offers(TestContext helper) {
        return LongStream.rangeClosed(1, 200).mapToObj(roll -> book(helper, ANY_LEVEL, roll))
            .map(offer -> offer.getOriginalFirstBuyItem().getCount() + " " + enchantments(offer)).toList();
    }

    private static ItemEnchantmentsComponent enchantments(TradeOffer offer) {
        return EnchantmentHelper.getEnchantments(offer.getSellItem());
    }

    private static int level(TradeOffer offer, RegistryEntry<Enchantment> enchantment) {
        return enchantments(offer).getLevel(enchantment);
    }
}
