package com.adibarra.enchanttweaker.test;

import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

public class GrindstoneDisenchantGameTest implements ETGameTest {

    @GameTest
    public void disabledExtractionPreservesVanillaGrindingAndExperience(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "false"));
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory(),
            ContainerLevelAccess.create(helper.getLevel(), pos));
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        ETTestHelper.placeAndUpdate(handler, sword, ItemStack.EMPTY);
        AABB search = new AABB(pos).inflate(8);
        int orbCount = helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, search, orb -> true).size();

        handler.clicked(GrindstoneMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
        ETTestHelper.assertTrue(helper,
            handler.getCarried().is(Items.DIAMOND_SWORD)
                && EnchantmentHelper.getEnchantmentsForCrafting(handler.getCarried()).isEmpty(),
            "Disabled book extraction must still deliver the vanilla disenchanted item");
        ETTestHelper.assertTrue(helper, handler.getSlot(0).getItem().isEmpty() && handler.getSlot(1).getItem().isEmpty()
            && player.getInventory().isEmpty(), "Vanilla grinding must consume its input without duplicating it");
        ETTestHelper.assertTrue(helper,
            helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, search, orb -> true).size() > orbCount,
            "Disabled book extraction must not suppress vanilla grinding experience");
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantToBook(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);

        ETTestHelper.assertFalse(helper, result.isEmpty(), "Grindstone should produce output");
        ETTestHelper.assertTrue(helper, result.is(Items.ENCHANTED_BOOK), "Output should be an enchanted book");
        ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(result);
        ETTestHelper.assertTrue(helper, enchants.getLevel(Enchants.SHARPNESS) == 3,
            "Output book should have Sharpness 3 (got " + enchants.getLevel(Enchants.SHARPNESS) + ")");
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantCursesStay(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        sword.enchant(Enchants.VANISHING_CURSE, 1);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);

        ETTestHelper.assertFalse(helper, result.isEmpty(), "Grindstone should produce output");
        ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(result);
        ETTestHelper.assertTrue(helper, enchants.getLevel(Enchants.SHARPNESS) == 3,
            "Output book should have Sharpness 3");
        ETTestHelper.assertTrue(helper, enchants.getLevel(Enchants.VANISHING_CURSE) == 0,
            "Output book should NOT have Vanishing Curse");
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantSplitBook(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        enchantedBook.enchant(Enchants.SHARPNESS, 3);
        enchantedBook.enchant(Enchants.UNBREAKING, 2);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, enchantedBook, book);
        ItemStack result = ETTestHelper.resultStack(handler);

        ETTestHelper.assertFalse(helper, result.isEmpty(), "Grindstone should produce output for book split");
        ETTestHelper.assertTrue(helper, result.is(Items.ENCHANTED_BOOK), "Output should be an enchanted book");
        ETTestHelper.assertTrue(helper, ETTestHelper.enchantCount(result) == 1,
            "Split book should have exactly 1 enchantment (got " + ETTestHelper.enchantCount(result) + ")");
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantSingleEnchantBook(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        enchantedBook.enchant(Enchants.SHARPNESS, 5);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, enchantedBook, book);
        ItemStack result = ETTestHelper.resultStack(handler);

        ETTestHelper.assertFalse(helper, result.isEmpty(), "Single-enchant book should still produce output");
        ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(result);
        ETTestHelper.assertTrue(helper, enchants.getLevel(Enchants.SHARPNESS) == 5, "Output should have Sharpness 5");
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", false);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);

        ETTestHelper.assertTrue(helper, result.isEmpty(),
            "Grindstone disenchant disabled should not produce enchanted book output");
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantCursesOnly(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.VANISHING_CURSE, 1);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);

        ETTestHelper.assertTrue(helper, result.isEmpty(), "Curse-only item should not produce enchanted book output");
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantNotADisenchantSetup(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack plainSword = new ItemStack(Items.DIAMOND_SWORD);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, plainSword);
        ETTestHelper.assertTrue(helper, ETTestHelper.resultStack(handler).isEmpty(),
            "Plain book + unenchanted item is not a disenchant setup: result must be empty");
        helper.succeed();
    }

    @GameTest
    public void grindstoneInputAcceptsPlainBookWhenEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack book = new ItemStack(Items.BOOK);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        ItemStack dirt = new ItemStack(Items.DIRT);

        ETTestHelper.assertTrue(helper, handler.getSlot(0).mayPlace(book),
            "Input slot 0 should accept a plain book when grindstone_disenchant is on");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).mayPlace(book),
            "Input slot 1 should accept a plain book when grindstone_disenchant is on");
        ETTestHelper.assertTrue(helper, handler.getSlot(0).getMaxStackSize(book) == 1,
            "Input slot 0 should limit plain books to one");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).getMaxStackSize(book) == 1,
            "Input slot 1 should limit plain books to one");

        ETTestHelper.assertTrue(helper, handler.getSlot(0).mayPlace(sword),
            "Input slot 0 should still accept a damageable item");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).mayPlace(sword),
            "Input slot 1 ($3) should still accept a damageable item");

        ETTestHelper.assertFalse(helper, handler.getSlot(0).mayPlace(dirt),
            "Input slot 0 should still reject a non-book, non-damageable item");
        ETTestHelper.assertFalse(helper, handler.getSlot(1).mayPlace(dirt),
            "Input slot 1 ($3) should still reject a non-book, non-damageable item");
        helper.succeed();
    }

    @GameTest
    public void grindstoneInputRejectsPlainBookWhenDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", false);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack book = new ItemStack(Items.BOOK);
        ETTestHelper.assertFalse(helper, handler.getSlot(0).mayPlace(book),
            "Input slot 0 should reject a plain book when grindstone_disenchant is off");
        ETTestHelper.assertFalse(helper, handler.getSlot(1).mayPlace(book),
            "Input slot 1 should reject a plain book when grindstone_disenchant is off");
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantSingleItemNoBookIsVanillaGrind(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);

        ETTestHelper.placeAndUpdate(handler, sword, ItemStack.EMPTY);
        ItemStack result = ETTestHelper.resultStack(handler);

        ETTestHelper.assertFalse(helper, result.isEmpty(), "Vanilla single-item grind should still produce output");
        ETTestHelper.assertFalse(helper, result.is(Items.ENCHANTED_BOOK),
            "No book present => vanilla grind, NOT disenchant-to-book (result must not be an enchanted book)");
        ETTestHelper.assertTrue(helper, result.is(Items.DIAMOND_SWORD), "Ground result should still be the sword item");
        ETTestHelper.assertTrue(helper,
            EnchantmentHelper.getEnchantmentsForCrafting(result).getLevel(Enchants.SHARPNESS) == 0,
            "Vanilla grind should strip Sharpness off the ground sword (got "
                + EnchantmentHelper.getEnchantmentsForCrafting(result).getLevel(Enchants.SHARPNESS) + ")");
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantBookStackDoesNotEngage(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack swordStack = new ItemStack(Items.DIAMOND_SWORD);
        swordStack.enchant(Enchants.SHARPNESS, 3);
        ItemStack bookStack = new ItemStack(Items.BOOK, 2);

        ItemStack validSword = new ItemStack(Items.DIAMOND_SWORD);
        validSword.enchant(Enchants.SHARPNESS, 3);
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK, 1), validSword);
        ETTestHelper.assertFalse(helper, ETTestHelper.resultStack(handler).isEmpty(),
            "A single book should engage disenchant before the invalid transition");

        ETTestHelper.placeAndUpdate(handler, bookStack, swordStack);
        ETTestHelper.assertTrue(helper, ETTestHelper.resultStack(handler).isEmpty(),
            "A multi-count book stack must clear a previous disenchant output");

        ItemStack swordSingle = new ItemStack(Items.DIAMOND_SWORD);
        swordSingle.enchant(Enchants.SHARPNESS, 3);
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK, 1), swordSingle);
        ETTestHelper.assertFalse(helper, ETTestHelper.resultStack(handler).isEmpty(),
            "A single book should still engage disenchant after the invalid transition");
        helper.succeed();
    }

    @GameTest
    public void disenchantCostChargesPerMovedEnchantment(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_cost", "3",
            "grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.experienceLevel = 10;
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        sword.enchant(Enchants.UNBREAKING, 2);
        sword.enchant(Enchants.VANISHING_CURSE, 1);
        ETTestHelper.placeAndUpdate(handler, sword, new ItemStack(Items.BOOK));

        handler.clicked(GrindstoneMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
        handler.clicked(GrindstoneMenu.RESULT_SLOT, 0, ContainerInput.QUICK_MOVE, player);
        ETTestHelper.assertTrue(helper,
            handler.getCarried().isEmpty() && player.getInventory().isEmpty() && player.experienceLevel == 10,
            "Two enchantments at 3 levels and one curse at 5 must refuse a player with 10 levels");

        player.experienceLevel = 12;
        ETTestHelper.pickupResult(helper, handler, player);
        ETTestHelper.assertTrue(helper, player.experienceLevel == 1,
            "The disenchant and curse costs must add up to 11 levels (left " + player.experienceLevel + ")");
        helper.succeed();
    }

    @GameTest
    public void splittingBookCostsOneEnchantment(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_cost", "3"));
        for (GameType mode : new GameType[]{GameType.SURVIVAL, GameType.CREATIVE}) {
            ServerPlayer player = ETTestHelper.createServerPlayer(helper, mode);
            player.experienceLevel = 4;
            GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());
            ItemStack source = new ItemStack(Items.ENCHANTED_BOOK);
            source.enchant(Enchants.SHARPNESS, 3);
            source.enchant(Enchants.UNBREAKING, 2);
            ETTestHelper.placeAndUpdate(handler, source, new ItemStack(Items.BOOK));
            ETTestHelper.pickupResult(helper, handler, player);
            int expected = mode == GameType.CREATIVE ? 4 : 1;
            ETTestHelper.assertTrue(helper, player.experienceLevel == expected,
                mode + " must be left with " + expected + " levels (got " + player.experienceLevel + ")");
        }
        helper.succeed();
    }
}
