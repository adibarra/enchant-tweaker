package com.adibarra.enchanttweaker.test;

import java.util.Map;

import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GrindstoneScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.GameMode;

public class GrindstoneDisenchantGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disabledExtractionPreservesVanillaGrindingAndExperience(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "false"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory(),
            ScreenHandlerContext.create(helper.getWorld(), pos));
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 3);
        ETTestHelper.placeAndUpdate(handler, sword, ItemStack.EMPTY);
        Box search = new Box(pos).expand(8);
        int orbCount = helper.getWorld().getEntitiesByClass(ExperienceOrbEntity.class, search, orb -> true).size();

        handler.onSlotClick(GrindstoneScreenHandler.OUTPUT_ID, 0, SlotActionType.PICKUP, player);
        helper.assertTrue(
            handler.getCursorStack().isOf(Items.DIAMOND_SWORD)
                && EnchantmentHelper.getEnchantments(handler.getCursorStack()).isEmpty(),
            "Disabled book extraction must still deliver the vanilla disenchanted item");
        helper.assertTrue(handler.getSlot(0).getStack().isEmpty() && handler.getSlot(1).getStack().isEmpty()
            && player.getInventory().isEmpty(), "Vanilla grinding must consume its input without duplicating it");
        helper.assertTrue(
            helper.getWorld().getEntitiesByClass(ExperienceOrbEntity.class, search, orb -> true).size() > orbCount,
            "Disabled book extraction must not suppress vanilla grinding experience");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantToBook(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 3);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);

        helper.assertFalse(result.isEmpty(), "Grindstone should produce output");
        helper.assertTrue(result.isOf(Items.ENCHANTED_BOOK), "Output should be an enchanted book");
        ItemEnchantmentsComponent enchants = EnchantmentHelper.getEnchantments(result);
        helper.assertTrue(enchants.getLevel(Enchantments.SHARPNESS) == 3,
            "Output book should have Sharpness 3 (got " + enchants.getLevel(Enchantments.SHARPNESS) + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantCursesStay(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 3);
        sword.addEnchantment(Enchantments.VANISHING_CURSE, 1);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);

        helper.assertFalse(result.isEmpty(), "Grindstone should produce output");
        ItemEnchantmentsComponent enchants = EnchantmentHelper.getEnchantments(result);
        helper.assertTrue(enchants.getLevel(Enchantments.SHARPNESS) == 3, "Output book should have Sharpness 3");
        helper.assertTrue(enchants.getLevel(Enchantments.VANISHING_CURSE) == 0,
            "Output book should NOT have Vanishing Curse");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantSplitBook(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        enchantedBook.addEnchantment(Enchantments.SHARPNESS, 3);
        enchantedBook.addEnchantment(Enchantments.UNBREAKING, 2);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, enchantedBook, book);
        ItemStack result = ETTestHelper.resultStack(handler);

        helper.assertFalse(result.isEmpty(), "Grindstone should produce output for book split");
        helper.assertTrue(result.isOf(Items.ENCHANTED_BOOK), "Output should be an enchanted book");
        helper.assertTrue(ETTestHelper.enchantCount(result) == 1,
            "Split book should have exactly 1 enchantment (got " + ETTestHelper.enchantCount(result) + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantSingleEnchantBook(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        enchantedBook.addEnchantment(Enchantments.SHARPNESS, 5);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, enchantedBook, book);
        ItemStack result = ETTestHelper.resultStack(handler);

        helper.assertFalse(result.isEmpty(), "Single-enchant book should still produce output");
        ItemEnchantmentsComponent enchants = EnchantmentHelper.getEnchantments(result);
        helper.assertTrue(enchants.getLevel(Enchantments.SHARPNESS) == 5, "Output should have Sharpness 5");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantDisabled(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", false);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 3);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);

        helper.assertTrue(result.isEmpty(), "Grindstone disenchant disabled should not produce enchanted book output");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantCursesOnly(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.VANISHING_CURSE, 1);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);

        helper.assertTrue(result.isEmpty(), "Curse-only item should not produce enchanted book output");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantNotADisenchantSetup(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack plainSword = new ItemStack(Items.DIAMOND_SWORD);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, plainSword);
        helper.assertTrue(ETTestHelper.resultStack(handler).isEmpty(),
            "Plain book + unenchanted item is not a disenchant setup: result must be empty");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneInputAcceptsPlainBookWhenEnabled(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack book = new ItemStack(Items.BOOK);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        ItemStack dirt = new ItemStack(Items.DIRT);

        helper.assertTrue(handler.getSlot(0).canInsert(book),
            "Input slot 0 should accept a plain book when grindstone_disenchant is on");
        helper.assertTrue(handler.getSlot(1).canInsert(book),
            "Input slot 1 should accept a plain book when grindstone_disenchant is on");
        helper.assertTrue(handler.getSlot(0).getMaxItemCount(book) == 1,
            "Input slot 0 should limit plain books to one");
        helper.assertTrue(handler.getSlot(1).getMaxItemCount(book) == 1,
            "Input slot 1 should limit plain books to one");

        helper.assertTrue(handler.getSlot(0).canInsert(sword), "Input slot 0 should still accept a damageable item");
        helper.assertTrue(handler.getSlot(1).canInsert(sword),
            "Input slot 1 ($3) should still accept a damageable item");

        helper.assertFalse(handler.getSlot(0).canInsert(dirt),
            "Input slot 0 should still reject a non-book, non-damageable item");
        helper.assertFalse(handler.getSlot(1).canInsert(dirt),
            "Input slot 1 ($3) should still reject a non-book, non-damageable item");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneInputRejectsPlainBookWhenDisabled(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", false);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack book = new ItemStack(Items.BOOK);
        helper.assertFalse(handler.getSlot(0).canInsert(book),
            "Input slot 0 should reject a plain book when grindstone_disenchant is off");
        helper.assertFalse(handler.getSlot(1).canInsert(book),
            "Input slot 1 should reject a plain book when grindstone_disenchant is off");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantSingleItemNoBookIsVanillaGrind(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 3);

        ETTestHelper.placeAndUpdate(handler, sword, ItemStack.EMPTY);
        ItemStack result = ETTestHelper.resultStack(handler);

        helper.assertFalse(result.isEmpty(), "Vanilla single-item grind should still produce output");
        helper.assertFalse(result.isOf(Items.ENCHANTED_BOOK),
            "No book present => vanilla grind, NOT disenchant-to-book (result must not be an enchanted book)");
        helper.assertTrue(result.isOf(Items.DIAMOND_SWORD), "Ground result should still be the sword item");
        helper.assertTrue(EnchantmentHelper.getEnchantments(result).getLevel(Enchantments.SHARPNESS) == 0,
            "Vanilla grind should strip Sharpness off the ground sword (got "
                + EnchantmentHelper.getEnchantments(result).getLevel(Enchantments.SHARPNESS) + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantBookStackDoesNotEngage(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack swordStack = new ItemStack(Items.DIAMOND_SWORD);
        swordStack.addEnchantment(Enchantments.SHARPNESS, 3);
        ItemStack bookStack = new ItemStack(Items.BOOK, 2);

        ItemStack validSword = new ItemStack(Items.DIAMOND_SWORD);
        validSword.addEnchantment(Enchantments.SHARPNESS, 3);
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK, 1), validSword);
        helper.assertFalse(ETTestHelper.resultStack(handler).isEmpty(),
            "A single book should engage disenchant before the invalid transition");

        ETTestHelper.placeAndUpdate(handler, bookStack, swordStack);
        helper.assertTrue(ETTestHelper.resultStack(handler).isEmpty(),
            "A multi-count book stack must clear a previous disenchant output");

        ItemStack swordSingle = new ItemStack(Items.DIAMOND_SWORD);
        swordSingle.addEnchantment(Enchantments.SHARPNESS, 3);
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK, 1), swordSingle);
        helper.assertFalse(ETTestHelper.resultStack(handler).isEmpty(),
            "A single book should still engage disenchant after the invalid transition");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disenchantCostChargesPerMovedEnchantment(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_cost", "3",
            "grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.experienceLevel = 10;
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 3);
        sword.addEnchantment(Enchantments.UNBREAKING, 2);
        sword.addEnchantment(Enchantments.VANISHING_CURSE, 1);
        ETTestHelper.placeAndUpdate(handler, sword, new ItemStack(Items.BOOK));

        handler.onSlotClick(GrindstoneScreenHandler.OUTPUT_ID, 0, SlotActionType.PICKUP, player);
        handler.onSlotClick(GrindstoneScreenHandler.OUTPUT_ID, 0, SlotActionType.QUICK_MOVE, player);
        helper.assertTrue(
            handler.getCursorStack().isEmpty() && player.getInventory().isEmpty() && player.experienceLevel == 10,
            "Two enchantments at 3 levels and one curse at 5 must refuse a player with 10 levels");

        player.experienceLevel = 12;
        ETTestHelper.pickupResult(helper, handler, player);
        helper.assertTrue(player.experienceLevel == 1,
            "The disenchant and curse costs must add up to 11 levels (left " + player.experienceLevel + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void splittingBookCostsOneEnchantment(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_cost", "3"));
        for (GameMode mode : new GameMode[]{GameMode.SURVIVAL, GameMode.CREATIVE}) {
            ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, mode);
            player.experienceLevel = 4;
            GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());
            ItemStack source = new ItemStack(Items.ENCHANTED_BOOK);
            source.addEnchantment(Enchantments.SHARPNESS, 3);
            source.addEnchantment(Enchantments.UNBREAKING, 2);
            ETTestHelper.placeAndUpdate(handler, source, new ItemStack(Items.BOOK));
            ETTestHelper.pickupResult(helper, handler, player);
            int expected = mode == GameMode.CREATIVE ? 4 : 1;
            helper.assertTrue(player.experienceLevel == expected,
                mode + " must be left with " + expected + " levels (got " + player.experienceLevel + ")");
        }
        helper.complete();
    }
}
