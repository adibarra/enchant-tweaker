package com.adibarra.enchanttweaker.test;

import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GrindstoneScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.GameMode;

public class GrindstoneDisenchantGameTest implements ETGameTest {

    @GameTest
    public void disabledExtractionPreservesVanillaGrindingAndExperience(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "false"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory(),
            ScreenHandlerContext.create(helper.getWorld(), pos));
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        ETTestHelper.placeAndUpdate(handler, sword, ItemStack.EMPTY);
        Box search = new Box(pos).expand(8);
        int orbCount = helper.getWorld().getEntitiesByClass(ExperienceOrbEntity.class, search, orb -> true).size();

        handler.onSlotClick(GrindstoneScreenHandler.OUTPUT_ID, 0, SlotActionType.PICKUP, player);
        ETTestHelper.assertTrue(helper,
            handler.getCursorStack().isOf(Items.DIAMOND_SWORD)
                && EnchantmentHelper.getEnchantments(handler.getCursorStack()).isEmpty(),
            "Disabled book extraction must still deliver the vanilla disenchanted item");
        ETTestHelper
            .assertTrue(helper,
                handler.getSlot(0).getStack().isEmpty() && handler.getSlot(1).getStack().isEmpty()
                    && player.getInventory().isEmpty(),
                "Vanilla grinding must consume its input without duplicating it");
        ETTestHelper.assertTrue(helper,
            helper.getWorld().getEntitiesByClass(ExperienceOrbEntity.class, search, orb -> true).size() > orbCount,
            "Disabled book extraction must not suppress vanilla grinding experience");
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantToBook(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);

        ETTestHelper.assertFalse(helper, result.isEmpty(), "Grindstone should produce output");
        ETTestHelper.assertTrue(helper, result.isOf(Items.ENCHANTED_BOOK), "Output should be an enchanted book");
        ItemEnchantmentsComponent enchants = EnchantmentHelper.getEnchantments(result);
        ETTestHelper.assertTrue(helper, enchants.getLevel(Enchants.SHARPNESS) == 3,
            "Output book should have Sharpness 3 (got " + enchants.getLevel(Enchants.SHARPNESS) + ")");
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantCursesStay(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        sword.addEnchantment(Enchants.VANISHING_CURSE, 1);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);

        ETTestHelper.assertFalse(helper, result.isEmpty(), "Grindstone should produce output");
        ItemEnchantmentsComponent enchants = EnchantmentHelper.getEnchantments(result);
        ETTestHelper.assertTrue(helper, enchants.getLevel(Enchants.SHARPNESS) == 3,
            "Output book should have Sharpness 3");
        ETTestHelper.assertTrue(helper, enchants.getLevel(Enchants.VANISHING_CURSE) == 0,
            "Output book should NOT have Vanishing Curse");
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantSplitBook(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        enchantedBook.addEnchantment(Enchants.SHARPNESS, 3);
        enchantedBook.addEnchantment(Enchants.UNBREAKING, 2);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, enchantedBook, book);
        ItemStack result = ETTestHelper.resultStack(handler);

        ETTestHelper.assertFalse(helper, result.isEmpty(), "Grindstone should produce output for book split");
        ETTestHelper.assertTrue(helper, result.isOf(Items.ENCHANTED_BOOK), "Output should be an enchanted book");
        ETTestHelper.assertTrue(helper, ETTestHelper.enchantCount(result) == 1,
            "Split book should have exactly 1 enchantment (got " + ETTestHelper.enchantCount(result) + ")");
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantSingleEnchantBook(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        enchantedBook.addEnchantment(Enchants.SHARPNESS, 5);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, enchantedBook, book);
        ItemStack result = ETTestHelper.resultStack(handler);

        ETTestHelper.assertFalse(helper, result.isEmpty(), "Single-enchant book should still produce output");
        ItemEnchantmentsComponent enchants = EnchantmentHelper.getEnchantments(result);
        ETTestHelper.assertTrue(helper, enchants.getLevel(Enchants.SHARPNESS) == 5, "Output should have Sharpness 5");
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantDisabled(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", false);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);

        ETTestHelper.assertTrue(helper, result.isEmpty(),
            "Grindstone disenchant disabled should not produce enchanted book output");
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantCursesOnly(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.VANISHING_CURSE, 1);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);

        ETTestHelper.assertTrue(helper, result.isEmpty(), "Curse-only item should not produce enchanted book output");
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantNotADisenchantSetup(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack plainSword = new ItemStack(Items.DIAMOND_SWORD);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, plainSword);
        ETTestHelper.assertTrue(helper, ETTestHelper.resultStack(handler).isEmpty(),
            "Plain book + unenchanted item is not a disenchant setup: result must be empty");
        helper.complete();
    }

    @GameTest
    public void grindstoneInputAcceptsPlainBookWhenEnabled(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack book = new ItemStack(Items.BOOK);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        ItemStack dirt = new ItemStack(Items.DIRT);

        ETTestHelper.assertTrue(helper, handler.getSlot(0).canInsert(book),
            "Input slot 0 should accept a plain book when grindstone_disenchant is on");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).canInsert(book),
            "Input slot 1 should accept a plain book when grindstone_disenchant is on");
        ETTestHelper.assertTrue(helper, handler.getSlot(0).getMaxItemCount(book) == 1,
            "Input slot 0 should limit plain books to one");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).getMaxItemCount(book) == 1,
            "Input slot 1 should limit plain books to one");

        ETTestHelper.assertTrue(helper, handler.getSlot(0).canInsert(sword),
            "Input slot 0 should still accept a damageable item");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).canInsert(sword),
            "Input slot 1 ($3) should still accept a damageable item");

        ETTestHelper.assertFalse(helper, handler.getSlot(0).canInsert(dirt),
            "Input slot 0 should still reject a non-book, non-damageable item");
        ETTestHelper.assertFalse(helper, handler.getSlot(1).canInsert(dirt),
            "Input slot 1 ($3) should still reject a non-book, non-damageable item");
        helper.complete();
    }

    @GameTest
    public void grindstoneInputRejectsPlainBookWhenDisabled(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", false);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack book = new ItemStack(Items.BOOK);
        ETTestHelper.assertFalse(helper, handler.getSlot(0).canInsert(book),
            "Input slot 0 should reject a plain book when grindstone_disenchant is off");
        ETTestHelper.assertFalse(helper, handler.getSlot(1).canInsert(book),
            "Input slot 1 should reject a plain book when grindstone_disenchant is off");
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantSingleItemNoBookIsVanillaGrind(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);

        ETTestHelper.placeAndUpdate(handler, sword, ItemStack.EMPTY);
        ItemStack result = ETTestHelper.resultStack(handler);

        ETTestHelper.assertFalse(helper, result.isEmpty(), "Vanilla single-item grind should still produce output");
        ETTestHelper.assertFalse(helper, result.isOf(Items.ENCHANTED_BOOK),
            "No book present => vanilla grind, NOT disenchant-to-book (result must not be an enchanted book)");
        ETTestHelper.assertTrue(helper, result.isOf(Items.DIAMOND_SWORD),
            "Ground result should still be the sword item");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getEnchantments(result).getLevel(Enchants.SHARPNESS) == 0,
            "Vanilla grind should strip Sharpness off the ground sword (got "
                + EnchantmentHelper.getEnchantments(result).getLevel(Enchants.SHARPNESS) + ")");
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantBookStackDoesNotEngage(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack swordStack = new ItemStack(Items.DIAMOND_SWORD);
        swordStack.addEnchantment(Enchants.SHARPNESS, 3);
        ItemStack bookStack = new ItemStack(Items.BOOK, 2);

        ItemStack validSword = new ItemStack(Items.DIAMOND_SWORD);
        validSword.addEnchantment(Enchants.SHARPNESS, 3);
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK, 1), validSword);
        ETTestHelper.assertFalse(helper, ETTestHelper.resultStack(handler).isEmpty(),
            "A single book should engage disenchant before the invalid transition");

        ETTestHelper.placeAndUpdate(handler, bookStack, swordStack);
        ETTestHelper.assertTrue(helper, ETTestHelper.resultStack(handler).isEmpty(),
            "A multi-count book stack must clear a previous disenchant output");

        ItemStack swordSingle = new ItemStack(Items.DIAMOND_SWORD);
        swordSingle.addEnchantment(Enchants.SHARPNESS, 3);
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK, 1), swordSingle);
        ETTestHelper.assertFalse(helper, ETTestHelper.resultStack(handler).isEmpty(),
            "A single book should still engage disenchant after the invalid transition");
        helper.complete();
    }

    @GameTest
    public void disenchantCostChargesPerMovedEnchantment(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_cost", "3",
            "grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.experienceLevel = 10;
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        sword.addEnchantment(Enchants.UNBREAKING, 2);
        sword.addEnchantment(Enchants.VANISHING_CURSE, 1);
        ETTestHelper.placeAndUpdate(handler, sword, new ItemStack(Items.BOOK));

        handler.onSlotClick(GrindstoneScreenHandler.OUTPUT_ID, 0, SlotActionType.PICKUP, player);
        handler.onSlotClick(GrindstoneScreenHandler.OUTPUT_ID, 0, SlotActionType.QUICK_MOVE, player);
        ETTestHelper.assertTrue(helper,
            handler.getCursorStack().isEmpty() && player.getInventory().isEmpty() && player.experienceLevel == 10,
            "Two enchantments at 3 levels and one curse at 5 must refuse a player with 10 levels");

        player.experienceLevel = 12;
        ETTestHelper.pickupResult(helper, handler, player);
        ETTestHelper.assertTrue(helper, player.experienceLevel == 1,
            "The disenchant and curse costs must add up to 11 levels (left " + player.experienceLevel + ")");
        helper.complete();
    }

    @GameTest
    public void splittingBookCostsOneEnchantment(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_cost", "3"));
        for (GameMode mode : new GameMode[]{GameMode.SURVIVAL, GameMode.CREATIVE}) {
            ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, mode);
            player.experienceLevel = 4;
            GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());
            ItemStack source = new ItemStack(Items.ENCHANTED_BOOK);
            source.addEnchantment(Enchants.SHARPNESS, 3);
            source.addEnchantment(Enchants.UNBREAKING, 2);
            ETTestHelper.placeAndUpdate(handler, source, new ItemStack(Items.BOOK));
            ETTestHelper.pickupResult(helper, handler, player);
            int expected = mode == GameMode.CREATIVE ? 4 : 1;
            ETTestHelper.assertTrue(helper, player.experienceLevel == expected,
                mode + " must be left with " + expected + " levels (got " + player.experienceLevel + ")");
        }
        helper.complete();
    }
}
