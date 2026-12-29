package com.adibarra.enchanttweaker.test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.LongStream;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.TradeCost;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.functions.SetEnchantmentsFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

public class LibrarianBooksGameTest implements ETGameTest {

    @GameTest
    public void librarianBooksOnlySellsListedBooks(GameTestHelper helper) {
        list("mending, minecraft:soul_speed,swift_sneak , wind_burst,not_real");
        ETTestHelper.assertTrue(helper,
            sold(helper)
                .equals(Set.of(Enchants.MENDING, Enchants.SOUL_SPEED, Enchants.SWIFT_SNEAK, Enchants.of("wind_burst"))),
            "Librarians should sell every listed book, including treasure ones, and no others (got " + sold(helper)
                + ")");
        helper.succeed();
    }

    @GameTest
    public void librarianBooksKeepsUsualBooksWhenOffOrEmpty(GameTestHelper helper) {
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
        helper.succeed();
    }

    @GameTest
    public void librarianBooksNeverSellsDisabledEnchantments(GameTestHelper helper) {
        list("mending,soul_speed,enchanttweaker:tagged");
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "true", "disable_enchantments", "mending"));
        ETTestHelper.assertTrue(helper, sold(helper).equals(Set.of(Enchants.SOUL_SPEED)),
            "Books disabled by the config or a datapack must not be sold even when listed (got " + sold(helper) + ")");
        helper.succeed();
    }

    @GameTest
    public void librarianBooksKeepsLevelsAndTreasurePrices(GameTestHelper helper) {
        list("soul_speed");
        ETTestHelper.setConfig(Map.of("book_price_enabled", "false", "capmod_enabled", "false"));
        Set<Integer> levels = new HashSet<>();
        for (long seed = 1; seed <= 200; seed++) {
            MerchantOffer offer = book(helper, seed);
            int level = level(offer, Enchants.SOUL_SPEED);
            int price = offer.getBaseCostA().getCount();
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
        for (long seed = 1; seed <= 200; seed++) {
            MerchantOffer offer = book(helper, seed);
            levels.add(level(offer, Enchants.SOUL_SPEED));
            ETTestHelper.assertTrue(helper, offer.getBaseCostA().getCount() == 7,
                "The maximum book price should still apply to listed books");
        }
        ETTestHelper.assertTrue(helper, levels.equals(Set.of(1, 2, 3, 4, 5)),
            "Listed books should reach a raised maximum level (got " + levels + ")");
        helper.succeed();
    }

    @GameTest
    public void librarianBooksReplacesFixedBooks(GameTestHelper helper) {
        VillagerTrade fixed = new VillagerTrade(new TradeCost(Items.EMERALD, 20),
            new ItemStackTemplate(Items.ENCHANTED_BOOK), 12, 1, 0.2f, Optional.empty(),
            List.of(new SetEnchantmentsFunction.Builder().withEnchantment(Enchants.EFFICIENCY, ConstantValue.exactly(3))
                .build()));
        list("efficiency");
        ETTestHelper.assertTrue(helper, level(librarianOffer(helper, fixed, 1), Enchants.EFFICIENCY) == 3,
            "A fixed book that is on the list should be left alone");
        list("mending");
        for (long seed = 1; seed <= 50; seed++)
            ETTestHelper.assertTrue(helper, level(librarianOffer(helper, fixed, seed), Enchants.MENDING) == 1,
                "A fixed book that isn't on the list should be replaced by one that is");
        list("not_real");
        ETTestHelper.assertTrue(helper, librarianOffer(helper, fixed, 1) == null,
            "With no real enchantment on the list there is no book to offer");
        helper.succeed();
    }

    @GameTest
    public void librarianBooksOnlyChangesLibrarianBooks(GameTestHelper helper) {
        list("mending");
        VillagerTrade book = random(Items.ENCHANTED_BOOK);
        VillagerTrade pickaxe = random(Items.IRON_PICKAXE);
        var trader = EntityType.WANDERING_TRADER.create(helper.getLevel(), EntitySpawnReason.LOAD);
        for (long seed = 1; seed <= 20; seed++) {
            ETTestHelper.assertTrue(helper, level(librarianOffer(helper, book, seed), Enchants.MENDING) == 1,
                "A librarian's Sharpness book should become a listed one");
            ETTestHelper.assertTrue(helper,
                level(ETTestHelper.offer(helper, book, trader, seed), Enchants.SHARPNESS) > 0,
                "Other traders' books must not change");
            ETTestHelper.assertTrue(helper, level(librarianOffer(helper, pickaxe, seed), Enchants.SHARPNESS) > 0,
                "Enchanted gear must not change");
        }
        helper.succeed();
    }

    private static void list(String ids) {
        ETTestHelper.setConfig(
            Map.of("librarian_books_enabled", "true", "librarian_books", ids, "disable_enchantments_enabled", "false"));
    }

    /** the book for a roll, with seeds spread out so the first picks vary */
    private static MerchantOffer book(GameTestHelper helper, long roll) {
        return ETTestHelper.librarianBook(helper, roll * 0x9E3779B97F4A7C15L);
    }

    private static Set<Holder<Enchantment>> sold(GameTestHelper helper) {
        Set<Holder<Enchantment>> sold = new HashSet<>();
        for (long seed = 1; seed <= 300; seed++)
            sold.addAll(enchantments(book(helper, seed)).keySet());
        return sold;
    }

    private static List<String> offers(GameTestHelper helper) {
        return LongStream.rangeClosed(1, 200).mapToObj(seed -> book(helper, seed))
            .map(offer -> offer.getBaseCostA().getCount() + " " + enchantments(offer)).toList();
    }

    private static VillagerTrade random(Item item) {
        return new VillagerTrade(new TradeCost(Items.EMERALD, 20), new ItemStackTemplate(item), 12, 1, 0.2f,
            Optional.empty(), List.of(EnchantRandomlyFunction.randomEnchantment().withEnchantment(Enchants.SHARPNESS)
                .allowingIncompatibleEnchantments().build()));
    }

    private static MerchantOffer librarianOffer(GameTestHelper helper, VillagerTrade trade, long seed) {
        return ETTestHelper.offer(helper, trade, ETTestHelper.librarian(helper.getLevel()), seed);
    }

    private static ItemEnchantments enchantments(MerchantOffer offer) {
        return EnchantmentHelper.getEnchantmentsForCrafting(offer.getResult());
    }

    private static int level(MerchantOffer offer, Holder<Enchantment> enchantment) {
        return enchantments(offer).getLevel(enchantment);
    }
}
