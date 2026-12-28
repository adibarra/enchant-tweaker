package com.adibarra.enchanttweaker.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.screen.GrindstoneScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.GameMode;

public class GrindstoneKeepItemGameTest implements ETGameTest {

    @GameTest
    public void grindstoneDisenchantKeepItem(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        sword.set(DataComponentTypes.REPAIR_COST, 7);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        ETTestHelper.assertFalse(helper, result.isEmpty(), "Grindstone should produce output book before takeout");

        ETTestHelper.pickupResult(helper, handler, player);

        ETTestHelper.assertTrue(helper, handler.getSlot(0).getStack().isEmpty(),
            "Input slot 0 should be emptied after takeout");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).getStack().isEmpty(),
            "Input slot 1 should be emptied after takeout");

        ItemStack returned = ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD);
        ETTestHelper.assertFalse(helper, returned.isEmpty(),
            "keep_item=true should return the disenchanted sword to the player");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getEnchantments(returned).getLevel(Enchants.SHARPNESS) == 0,
            "Returned sword should have Sharpness stripped (got "
                + EnchantmentHelper.getEnchantments(returned).getLevel(Enchants.SHARPNESS) + ")");
        ETTestHelper.assertTrue(helper, returned.get(DataComponentTypes.REPAIR_COST) == null,
            "Returned clean item should not retain prior-work cost");
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantConsumeItem(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "false");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        ETTestHelper.assertFalse(helper, result.isEmpty(), "Grindstone should produce output book before takeout");

        ETTestHelper.pickupResult(helper, handler, player);

        ETTestHelper.assertTrue(helper, handler.getSlot(0).getStack().isEmpty(),
            "Input slot 0 should be emptied after takeout");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).getStack().isEmpty(),
            "Input slot 1 should be emptied after takeout");

        ETTestHelper.assertTrue(helper, ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD).isEmpty(),
            "keep_item=false should consume the input item (no sword returned to player)");
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantSplitBookKeepBranch(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        enchantedBook.addEnchantment(Enchants.SHARPNESS, 3);
        enchantedBook.addEnchantment(Enchants.UNBREAKING, 2);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, enchantedBook, book);
        ItemStack result = ETTestHelper.resultStack(handler);

        ETTestHelper.assertFalse(helper, result.isEmpty(), "Split should produce an output book");
        ETTestHelper.assertTrue(helper, result.isOf(Items.ENCHANTED_BOOK), "Output should be an enchanted book");
        ETTestHelper.assertTrue(helper, ETTestHelper.enchantCount(result) == 1,
            "Split output book should carry exactly 1 enchantment (got " + ETTestHelper.enchantCount(result) + ")");
        int outSharp = EnchantmentHelper.getEnchantments(result).getLevel(Enchants.SHARPNESS);
        int outUnbreak = EnchantmentHelper.getEnchantments(result).getLevel(Enchants.UNBREAKING);
        boolean extractedSharp = outSharp == 3 && outUnbreak == 0;
        boolean extractedUnbreak = outSharp == 0 && outUnbreak == 2;
        ETTestHelper.assertTrue(helper, extractedSharp || extractedUnbreak,
            "Output book must be exactly one of the source enchants at full level (Sharp=" + outSharp + ", Unbreak="
                + outUnbreak + ")");

        ETTestHelper.pickupResult(helper, handler, player);

        ETTestHelper.assertTrue(helper, handler.getSlot(0).getStack().isEmpty(),
            "Input slot 0 should be emptied after takeout");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).getStack().isEmpty(),
            "Input slot 1 should be emptied after takeout");

        ItemStack kept = ETTestHelper.findInInventory(player, Items.ENCHANTED_BOOK);
        ETTestHelper.assertFalse(helper, kept.isEmpty(), "keep_item=true should return the leftover enchanted book");
        ETTestHelper.assertTrue(helper, ETTestHelper.enchantCount(kept) == 1,
            "Leftover book should keep exactly 1 enchantment (got " + ETTestHelper.enchantCount(kept) + ")");
        int keptSharp = EnchantmentHelper.getEnchantments(kept).getLevel(Enchants.SHARPNESS);
        int keptUnbreak = EnchantmentHelper.getEnchantments(kept).getLevel(Enchants.UNBREAKING);
        if (extractedSharp) {
            ETTestHelper.assertTrue(helper, keptSharp == 0 && keptUnbreak == 2,
                "Extracted Sharpness => leftover keeps Unbreaking 2 only (Sharp=" + keptSharp + ", Unbreak="
                    + keptUnbreak + ")");
        } else {
            ETTestHelper.assertTrue(helper, keptSharp == 3 && keptUnbreak == 0,
                "Extracted Unbreaking => leftover keeps Sharpness 3 only (Sharp=" + keptSharp + ", Unbreak="
                    + keptUnbreak + ")");
        }
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantKeepBranchRemainingEmpty(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        enchantedBook.addEnchantment(Enchants.SHARPNESS, 5);
        enchantedBook.set(DataComponentTypes.REPAIR_COST, 7);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, enchantedBook, book);
        ItemStack result = ETTestHelper.resultStack(handler);
        ETTestHelper.assertFalse(helper, result.isEmpty(), "Single-enchant book split should produce output");

        ETTestHelper.pickupResult(helper, handler, player);

        ETTestHelper.assertTrue(helper, handler.getSlot(0).getStack().isEmpty(),
            "Input slot 0 should be emptied after takeout");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).getStack().isEmpty(),
            "Input slot 1 should be emptied after takeout");

        ItemStack returnedPlain = ETTestHelper.findInInventory(player, Items.BOOK);
        ETTestHelper.assertFalse(helper, returnedPlain.isEmpty(),
            "keep_item=true with nothing remaining should return a plain Items.BOOK");
        ETTestHelper.assertTrue(helper, ETTestHelper.enchantCount(returnedPlain) == 0,
            "Returned plain book should carry no enchantments (got " + ETTestHelper.enchantCount(returnedPlain) + ")");
        ETTestHelper.assertTrue(helper, returnedPlain.get(DataComponentTypes.STORED_ENCHANTMENTS) == null,
            "Returned plain book should not retain stored enchantments");
        ETTestHelper.assertTrue(helper, returnedPlain.get(DataComponentTypes.REPAIR_COST) == null,
            "Returned plain book should not retain prior-work cost");
        ETTestHelper.assertTrue(helper, returnedPlain.get(DataComponentTypes.ENCHANTMENTS) == null,
            "Returned plain book should use the canonical empty component set");
        ETTestHelper.assertTrue(helper, ETTestHelper.findInInventory(player, Items.ENCHANTED_BOOK).isEmpty(),
            "No enchanted book should be returned when the source book is fully drained");
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantKeepBranchPreservesCurse(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        sword.addEnchantment(Enchants.VANISHING_CURSE, 1);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        ETTestHelper.assertFalse(helper, result.isEmpty(), "Grindstone should produce output book before takeout");
        ETTestHelper.assertTrue(helper,
            EnchantmentHelper.getEnchantments(result).getLevel(Enchants.VANISHING_CURSE) == 0,
            "Output book must not carry the curse");

        ETTestHelper.pickupResult(helper, handler, player);

        ItemStack returned = ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD);
        ETTestHelper.assertFalse(helper, returned.isEmpty(), "keep_item=true should return the disenchanted sword");
        ItemEnchantmentsComponent kept = EnchantmentHelper.getEnchantments(returned);
        ETTestHelper.assertTrue(helper, kept.getLevel(Enchants.SHARPNESS) == 0,
            "Returned sword should have Sharpness stripped (got " + kept.getLevel(Enchants.SHARPNESS) + ")");
        ETTestHelper.assertTrue(helper, kept.getLevel(Enchants.VANISHING_CURSE) == 1,
            "Returned sword should still carry Vanishing Curse (got " + kept.getLevel(Enchants.VANISHING_CURSE) + ")");
        helper.complete();
    }

    @GameTest
    public void splittingBookTakesTooltipOrderAndKeepsCurses(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_keep_item", "true",
            "grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ItemStack source = new ItemStack(Items.ENCHANTED_BOOK);
        source.addEnchantment(Enchants.MENDING, 1);
        source.addEnchantment(Enchants.SHARPNESS, 3);
        source.addEnchantment(Enchants.VANISHING_CURSE, 1);
        source.addEnchantment(Enchants.UNBREAKING, 2);
        source.addEnchantment(Enchants.BINDING_CURSE, 1);
        ItemEnchantmentsComponent original = EnchantmentHelper.getEnchantments(source);
        ItemEnchantmentsComponent.Builder split = new ItemEnchantmentsComponent.Builder(
            ItemEnchantmentsComponent.DEFAULT);

        for (int left = 5; left > 0; left--) {
            ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
            GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());
            Text top = enchantmentLines(helper, source).get(0);
            ETTestHelper.placeAndUpdate(handler, source, new ItemStack(Items.BOOK));
            ETTestHelper.pickupResult(helper, handler, player);
            ItemStack moved = handler.getCursorStack();
            ETTestHelper.assertTrue(helper, ETTestHelper.enchantCount(moved) == 1,
                "Each split must move exactly one enchantment");
            ETTestHelper.assertTrue(helper, enchantmentLines(helper, moved).get(0).equals(top),
                "Each split must move the enchantment at the top of the tooltip, " + top.getString());
            EnchantmentHelper.getEnchantments(moved).getEnchantmentEntries()
                .forEach(entry -> split.add(entry.getKey(), entry.getIntValue()));
            source = ETTestHelper.findInInventory(player, left > 1 ? Items.ENCHANTED_BOOK : Items.BOOK);
            ETTestHelper.assertTrue(helper, !source.isEmpty() && ETTestHelper.enchantCount(source) == left - 1,
                "The original book must keep every enchantment that was not moved, curses included");
        }
        ETTestHelper.assertTrue(helper, split.build().equals(original),
            "Splitting must put every enchantment and both curses on their own books for free");
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantInsertFullDropsItem(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        for (int i = 0; i < 36; i++) {
            player.getInventory().setStack(i, new ItemStack(Items.STONE, 64));
        }

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        ETTestHelper.assertFalse(helper, result.isEmpty(), "Grindstone should produce output book before takeout");

        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);

        ServerWorld world = helper.getWorld();
        Box search = player.getBoundingBox().expand(8.0);
        world.getEntitiesByClass(ItemEntity.class, search, e -> e.getStack().isOf(Items.DIAMOND_SWORD))
            .forEach(ItemEntity::discard);

        ETTestHelper.pickupResult(helper, handler, player);

        List<ItemEntity> dropped = world.getEntitiesByClass(ItemEntity.class, search,
            e -> e.getStack().isOf(Items.DIAMOND_SWORD));
        ETTestHelper.assertFalse(helper, dropped.isEmpty(),
            "Full inventory should force the stripped sword to drop as an ItemEntity");
        ETTestHelper.assertTrue(helper, handler.getSlot(0).getStack().isEmpty(),
            "Input slot 0 should be emptied after takeout");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).getStack().isEmpty(),
            "Input slot 1 should be emptied after takeout");
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantMultiEnchantItemExtractsAll(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        sword.addEnchantment(Enchants.LOOTING, 2);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        ETTestHelper.assertFalse(helper, result.isEmpty(), "Multi-enchant item should produce an output book");
        ETTestHelper.assertTrue(helper, result.isOf(Items.ENCHANTED_BOOK), "Output should be an enchanted book");
        ItemEnchantmentsComponent out = EnchantmentHelper.getEnchantments(result);
        ETTestHelper.assertTrue(helper, out.getLevel(Enchants.SHARPNESS) == 3,
            "Output book should carry Sharpness 3 (got " + out.getLevel(Enchants.SHARPNESS) + ")");
        ETTestHelper.assertTrue(helper, out.getLevel(Enchants.LOOTING) == 2,
            "Output book should carry Looting 2 (got " + out.getLevel(Enchants.LOOTING) + ")");
        ETTestHelper.assertTrue(helper, ETTestHelper.enchantCount(result) == 2,
            "Extract-all should place BOTH enchants on one book (got " + ETTestHelper.enchantCount(result) + ")");

        ETTestHelper.pickupResult(helper, handler, player);

        ItemStack returned = ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD);
        ETTestHelper.assertFalse(helper, returned.isEmpty(), "keep_item=true should return the stripped sword");
        ItemEnchantmentsComponent kept = EnchantmentHelper.getEnchantments(returned);
        ETTestHelper.assertTrue(helper, kept.getLevel(Enchants.SHARPNESS) == 0 && kept.getLevel(Enchants.LOOTING) == 0,
            "Returned sword should have BOTH non-curse enchants stripped (Sharp=" + kept.getLevel(Enchants.SHARPNESS)
                + ", Loot=" + kept.getLevel(Enchants.LOOTING) + ")");
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantConsumesOneBook(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_keep_item", "false"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        ETTestHelper.placeAndUpdate(handler, ItemStack.EMPTY, sword);
        handler.setCursorStack(new ItemStack(Items.BOOK, 3));
        handler.onSlotClick(GrindstoneScreenHandler.INPUT_1_ID, 0, SlotActionType.PICKUP, player);
        ETTestHelper.assertTrue(helper,
            handler.getSlot(GrindstoneScreenHandler.INPUT_1_ID).getStack().getCount() == 1
                && handler.getCursorStack().getCount() == 2,
            "Placing a book stack through the input slot must admit only one book");
        handler.onSlotClick(GrindstoneScreenHandler.OUTPUT_ID + 1, 0, SlotActionType.PICKUP, player);
        ETTestHelper.pickupResult(helper, handler, player);
        ETTestHelper.assertTrue(helper,
            player.getInventory().count(Items.BOOK) == 2
                && handler.getSlot(GrindstoneScreenHandler.INPUT_1_ID).getStack().isEmpty(),
            "Taking one extraction must consume only the admitted book, leaving both unused books intact");
        ETTestHelper.assertTrue(helper,
            handler.getSlot(GrindstoneScreenHandler.INPUT_2_ID).getStack().isEmpty()
                && player.getInventory().count(Items.DIAMOND_SWORD) == 0,
            "The non-retaining extraction must consume its source sword exactly once");
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantSuppressesXpOnTakeout(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);

        ServerWorld world = helper.getWorld();
        BlockPos absPos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        ScreenHandlerContext ctx = ScreenHandlerContext.create(world, absPos);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory(), ctx);

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        ETTestHelper.assertFalse(helper, result.isEmpty(), "Disenchant should produce an output book before takeout");

        Box search = new Box(absPos).expand(8.0);
        world.getEntitiesByClass(ExperienceOrbEntity.class, search, e -> true).forEach(ExperienceOrbEntity::discard);

        ETTestHelper.pickupResult(helper, handler, player);

        List<ExperienceOrbEntity> orbs = world.getEntitiesByClass(ExperienceOrbEntity.class, search, e -> true);
        ETTestHelper.assertTrue(helper, orbs.isEmpty(),
            "Disenchant takeout must NOT spawn XP orbs (mixin suppresses vanilla grind XP); got " + orbs.size());
        ETTestHelper.assertTrue(helper, handler.getSlot(0).getStack().isEmpty(),
            "Input slot 0 should be emptied after takeout");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).getStack().isEmpty(),
            "Input slot 1 should be emptied after takeout");
        helper.complete();
    }

    @GameTest
    public void grindstoneDisenchantSplitThreeEnchantLeavesTwo(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        enchantedBook.addEnchantment(Enchants.SHARPNESS, 3);
        enchantedBook.addEnchantment(Enchants.UNBREAKING, 2);
        enchantedBook.addEnchantment(Enchants.EFFICIENCY, 4);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, enchantedBook, book);
        ItemStack result = ETTestHelper.resultStack(handler);
        ETTestHelper.assertFalse(helper, result.isEmpty(), "3-enchant split should produce an output book");
        ETTestHelper.assertTrue(helper, ETTestHelper.enchantCount(result) == 1,
            "Split output book should carry exactly 1 enchant (got " + ETTestHelper.enchantCount(result) + ")");

        ItemEnchantmentsComponent out = EnchantmentHelper.getEnchantments(result);
        int outSharp = out.getLevel(Enchants.SHARPNESS);
        int outUnbreak = out.getLevel(Enchants.UNBREAKING);
        int outEff = out.getLevel(Enchants.EFFICIENCY);

        ETTestHelper.pickupResult(helper, handler, player);

        ItemStack kept = ETTestHelper.findInInventory(player, Items.ENCHANTED_BOOK);
        ETTestHelper.assertFalse(helper, kept.isEmpty(), "Leftover enchanted book should be returned");
        ETTestHelper.assertTrue(helper, ETTestHelper.enchantCount(kept) == 2,
            "Leftover book should keep exactly 2 enchants (got " + ETTestHelper.enchantCount(kept) + ")");
        ItemEnchantmentsComponent keptE = EnchantmentHelper.getEnchantments(kept);

        ETTestHelper.assertTrue(helper, outSharp + keptE.getLevel(Enchants.SHARPNESS) == 3,
            "Sharpness must total 3 across output+kept");
        ETTestHelper.assertTrue(helper, outUnbreak + keptE.getLevel(Enchants.UNBREAKING) == 2,
            "Unbreaking must total 2 across output+kept");
        ETTestHelper.assertTrue(helper, outEff + keptE.getLevel(Enchants.EFFICIENCY) == 4,
            "Efficiency must total 4 across output+kept");
        int extractedCount = (outSharp > 0 ? 1 : 0) + (outUnbreak > 0 ? 1 : 0) + (outEff > 0 ? 1 : 0);
        ETTestHelper.assertTrue(helper, extractedCount == 1,
            "Exactly one enchant should have been extracted onto the output book (got " + extractedCount + ")");
        helper.complete();
    }

    /** the enchantment lines the game shows for a book, top to bottom */
    private static List<Text> enchantmentLines(TestContext helper, ItemStack stack) {
        List<Text> lines = new ArrayList<>();
        EnchantmentHelper.getEnchantments(stack).appendTooltip(Item.TooltipContext.create(helper.getWorld()),
            lines::add, TooltipType.BASIC, stack);
        return lines;
    }
}
