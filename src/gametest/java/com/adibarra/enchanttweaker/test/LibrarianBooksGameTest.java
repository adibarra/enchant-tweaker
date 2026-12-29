package com.adibarra.enchanttweaker.test;

import java.lang.reflect.Constructor;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.LongStream;

import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.random.Random;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOffers;
import net.minecraft.world.GameMode;

public class LibrarianBooksGameTest implements ETGameTest {

    private static final TradeOffers.Factory ANY_LEVEL = factory(0, Integer.MAX_VALUE);
    private static final TradeOffers.Factory LEVEL_THREE = factory(3, 3);

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void librarianBooksOnlySellsListedBooks(TestContext helper) {
        list("mending, minecraft:soul_speed,swift_sneak , wind_burst,not_real");
        helper.assertTrue(
            sold(helper).equals(Set.of(Enchantments.MENDING, Enchantments.SOUL_SPEED, Enchantments.SWIFT_SNEAK,
                Enchantments.WIND_BURST)),
            "Librarians should sell every listed book, including treasure ones, and no others (got " + sold(helper)
                + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void librarianBooksKeepsUsualBooksWhenOffOrEmpty(TestContext helper) {
        ETTestHelper.setConfig(Map.of("librarian_books_enabled", "false", "librarian_books", ""));
        List<String> usual = offers(helper);
        ETTestHelper.setConfigValue("librarian_books", "mending");
        helper.assertTrue(usual.equals(offers(helper)), "The list must do nothing while the setting is off");
        for (String empty : List.of("", " ", " , ,")) {
            list(empty);
            helper.assertTrue(usual.equals(offers(helper)),
                "An empty list must keep the usual books (list was \"" + empty + "\")");
        }
        helper.assertFalse(sold(helper).contains(Enchantments.SOUL_SPEED), "Librarians normally never sell Soul Speed");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void librarianBooksNeverSellsDisabledEnchantments(TestContext helper) {
        list("mending,soul_speed");
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "true", "disable_enchantments", "mending"));
        helper.assertTrue(sold(helper).equals(Set.of(Enchantments.SOUL_SPEED)),
            "Disabled books must not be sold even when listed (got " + sold(helper) + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void librarianBooksKeepsLevelsAndTreasurePrices(TestContext helper) {
        list("soul_speed");
        ETTestHelper.setConfig(Map.of("book_price_enabled", "false", "capmod_enabled", "false"));
        Set<Integer> levels = new HashSet<>();
        for (long roll = 1; roll <= 200; roll++) {
            TradeOffer offer = book(helper, ANY_LEVEL, roll);
            int level = level(offer, Enchantments.SOUL_SPEED);
            int price = offer.getOriginalFirstBuyItem().getCount();
            levels.add(level);
            helper.assertTrue(
                price % 2 == 0 && price >= Math.min(64, 2 * (2 + 3 * level))
                    && price <= Math.min(64, 2 * (6 + 13 * level)),
                "A Soul Speed " + level + " book should cost double like other treasure books (got " + price + ")");
        }
        helper.assertTrue(levels.equals(Set.of(1, 2, 3)),
            "Listed books should come in every level (got " + levels + ")");

        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "soul_speed", "5", "book_price_enabled", "true",
            "book_price_multiplier", "1.0", "book_price_max", "7"));
        levels.clear();
        for (long roll = 1; roll <= 200; roll++) {
            TradeOffer offer = book(helper, ANY_LEVEL, roll);
            levels.add(level(offer, Enchantments.SOUL_SPEED));
            helper.assertTrue(offer.getOriginalFirstBuyItem().getCount() == 7,
                "The maximum book price should still apply to listed books");
        }
        helper.assertTrue(levels.equals(Set.of(1, 2, 3, 4, 5)),
            "Listed books should reach a raised maximum level (got " + levels + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void librarianBooksKeepsTradeLevelsWithinMaximum(TestContext helper) {
        list("mending");
        helper.assertTrue(level(book(helper, LEVEL_THREE, 1), Enchantments.MENDING) == 1,
            "A trade for level III books must not sell Mending III");
        list("soul_speed");
        for (long roll = 1; roll <= 20; roll++)
            helper.assertTrue(level(book(helper, LEVEL_THREE, roll), Enchantments.SOUL_SPEED) == 3,
                "A trade for level III books should keep its level when the enchantment has it");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void librarianBooksSkipsTradesWithNothingToSell(TestContext helper) {
        list("not_real");
        helper.assertTrue(book(helper, ANY_LEVEL, 1) == null,
            "With no real enchantment on the list there is no book to offer");
        list("mending");
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "true", "disable_enchantments", "mending"));
        helper.assertTrue(book(helper, ANY_LEVEL, 1) == null,
            "With every listed enchantment disabled there is no book to offer");
        helper.complete();
    }

    /** a vanilla book trade, whose class isn't public in this version */
    private static TradeOffers.Factory factory(int minLevel, int maxLevel) {
        try {
            Constructor<?> constructor = Class.forName("net.minecraft.village.TradeOffers$EnchantBookFactory")
                .getDeclaredConstructor(int.class, int.class, int.class, Enchantment[].class);
            constructor.setAccessible(true);
            Enchantment[] usual = Registries.ENCHANTMENT.stream().filter(Enchantment::isAvailableForEnchantedBookOffer)
                .toArray(Enchantment[]::new);
            return (TradeOffers.Factory) constructor.newInstance(1, minLevel, maxLevel, usual);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("EnchantBookFactory reflection failed", e);
        }
    }

    private static void list(String ids) {
        ETTestHelper.setConfig(
            Map.of("librarian_books_enabled", "true", "librarian_books", ids, "disable_enchantments_enabled", "false"));
    }

    /** the book for a roll, with seeds spread out so the first picks vary */
    private static TradeOffer book(TestContext helper, TradeOffers.Factory factory, long roll) {
        Entity buyer = helper.createMockPlayer(GameMode.SURVIVAL);
        return factory.create(buyer, Random.create(roll * 0x9E3779B97F4A7C15L));
    }

    private static Set<Enchantment> sold(TestContext helper) {
        Set<Enchantment> sold = new HashSet<>();
        for (long roll = 1; roll <= 300; roll++)
            enchantments(book(helper, ANY_LEVEL, roll)).getEnchantments().forEach(entry -> sold.add(entry.value()));
        return sold;
    }

    private static List<String> offers(TestContext helper) {
        return LongStream.rangeClosed(1, 200).mapToObj(roll -> book(helper, ANY_LEVEL, roll))
            .map(offer -> offer.getOriginalFirstBuyItem().getCount() + " " + enchantments(offer)).toList();
    }

    private static ItemEnchantmentsComponent enchantments(TradeOffer offer) {
        return EnchantmentHelper.getEnchantments(offer.getSellItem());
    }

    private static int level(TradeOffer offer, Enchantment enchantment) {
        return enchantments(offer).getLevel(enchantment);
    }
}
