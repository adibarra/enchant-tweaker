package com.adibarra.enchanttweaker.test;

import java.util.List;
import java.util.Map;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GrindstoneScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.GameMode;

public class GrindstoneKeepItemGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantKeepItem(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 3);
        sword.set(DataComponentTypes.REPAIR_COST, 7);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        helper.assertFalse(result.isEmpty(), "Grindstone should produce output book before takeout");

        ETTestHelper.pickupResult(helper, handler, player);

        helper.assertTrue(handler.getSlot(0).getStack().isEmpty(), "Input slot 0 should be emptied after takeout");
        helper.assertTrue(handler.getSlot(1).getStack().isEmpty(), "Input slot 1 should be emptied after takeout");

        ItemStack returned = ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD);
        helper.assertFalse(returned.isEmpty(), "keep_item=true should return the disenchanted sword to the player");
        helper.assertTrue(EnchantmentHelper.getEnchantments(returned).getLevel(Enchantments.SHARPNESS) == 0,
            "Returned sword should have Sharpness stripped (got "
                + EnchantmentHelper.getEnchantments(returned).getLevel(Enchantments.SHARPNESS) + ")");
        helper.assertTrue(returned.get(DataComponentTypes.REPAIR_COST) == null,
            "Returned clean item should not retain prior-work cost");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantConsumeItem(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "false");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 3);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        helper.assertFalse(result.isEmpty(), "Grindstone should produce output book before takeout");

        ETTestHelper.pickupResult(helper, handler, player);

        helper.assertTrue(handler.getSlot(0).getStack().isEmpty(), "Input slot 0 should be emptied after takeout");
        helper.assertTrue(handler.getSlot(1).getStack().isEmpty(), "Input slot 1 should be emptied after takeout");

        helper.assertTrue(ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD).isEmpty(),
            "keep_item=false should consume the input item (no sword returned to player)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantSplitBookKeepBranch(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        enchantedBook.addEnchantment(Enchantments.SHARPNESS, 3);
        enchantedBook.addEnchantment(Enchantments.UNBREAKING, 2);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, enchantedBook, book);
        ItemStack result = ETTestHelper.resultStack(handler);

        helper.assertFalse(result.isEmpty(), "Split should produce an output book");
        helper.assertTrue(result.isOf(Items.ENCHANTED_BOOK), "Output should be an enchanted book");
        helper.assertTrue(ETTestHelper.enchantCount(result) == 1,
            "Split output book should carry exactly 1 enchantment (got " + ETTestHelper.enchantCount(result) + ")");
        int outSharp = EnchantmentHelper.getEnchantments(result).getLevel(Enchantments.SHARPNESS);
        int outUnbreak = EnchantmentHelper.getEnchantments(result).getLevel(Enchantments.UNBREAKING);
        boolean extractedSharp = outSharp == 3 && outUnbreak == 0;
        boolean extractedUnbreak = outSharp == 0 && outUnbreak == 2;
        helper.assertTrue(extractedSharp || extractedUnbreak,
            "Output book must be exactly one of the source enchants at full level (Sharp=" + outSharp + ", Unbreak="
                + outUnbreak + ")");

        ETTestHelper.pickupResult(helper, handler, player);

        helper.assertTrue(handler.getSlot(0).getStack().isEmpty(), "Input slot 0 should be emptied after takeout");
        helper.assertTrue(handler.getSlot(1).getStack().isEmpty(), "Input slot 1 should be emptied after takeout");

        ItemStack kept = ETTestHelper.findInInventory(player, Items.ENCHANTED_BOOK);
        helper.assertFalse(kept.isEmpty(), "keep_item=true should return the leftover enchanted book");
        helper.assertTrue(ETTestHelper.enchantCount(kept) == 1,
            "Leftover book should keep exactly 1 enchantment (got " + ETTestHelper.enchantCount(kept) + ")");
        int keptSharp = EnchantmentHelper.getEnchantments(kept).getLevel(Enchantments.SHARPNESS);
        int keptUnbreak = EnchantmentHelper.getEnchantments(kept).getLevel(Enchantments.UNBREAKING);
        if (extractedSharp) {
            helper.assertTrue(keptSharp == 0 && keptUnbreak == 2,
                "Extracted Sharpness => leftover keeps Unbreaking 2 only (Sharp=" + keptSharp + ", Unbreak="
                    + keptUnbreak + ")");
        } else {
            helper.assertTrue(keptSharp == 3 && keptUnbreak == 0,
                "Extracted Unbreaking => leftover keeps Sharpness 3 only (Sharp=" + keptSharp + ", Unbreak="
                    + keptUnbreak + ")");
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantKeepBranchRemainingEmpty(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        enchantedBook.addEnchantment(Enchantments.SHARPNESS, 5);
        enchantedBook.set(DataComponentTypes.REPAIR_COST, 7);
        enchantedBook.set(DataComponentTypes.STORED_ENCHANTMENTS,
            enchantedBook.getOrDefault(DataComponentTypes.STORED_ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT)
                .withShowInTooltip(false));
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, enchantedBook, book);
        ItemStack result = ETTestHelper.resultStack(handler);
        helper.assertFalse(result.isEmpty(), "Single-enchant book split should produce output");

        ETTestHelper.pickupResult(helper, handler, player);

        helper.assertTrue(handler.getSlot(0).getStack().isEmpty(), "Input slot 0 should be emptied after takeout");
        helper.assertTrue(handler.getSlot(1).getStack().isEmpty(), "Input slot 1 should be emptied after takeout");

        ItemStack returnedPlain = ETTestHelper.findInInventory(player, Items.BOOK);
        helper.assertFalse(returnedPlain.isEmpty(),
            "keep_item=true with nothing remaining should return a plain Items.BOOK");
        helper.assertTrue(ETTestHelper.enchantCount(returnedPlain) == 0,
            "Returned plain book should carry no enchantments (got " + ETTestHelper.enchantCount(returnedPlain) + ")");
        helper.assertTrue(returnedPlain.get(DataComponentTypes.STORED_ENCHANTMENTS) == null,
            "Returned plain book should not retain stored enchantments");
        helper.assertTrue(returnedPlain.get(DataComponentTypes.REPAIR_COST) == null,
            "Returned plain book should not retain prior-work cost");
        helper.assertTrue(returnedPlain.get(DataComponentTypes.ENCHANTMENTS) == null,
            "Returned plain book should use the canonical empty component set");
        helper.assertTrue(ETTestHelper.findInInventory(player, Items.ENCHANTED_BOOK).isEmpty(),
            "No enchanted book should be returned when the source book is fully drained");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantKeepBranchPreservesCurse(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 3);
        sword.addEnchantment(Enchantments.VANISHING_CURSE, 1);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        helper.assertFalse(result.isEmpty(), "Grindstone should produce output book before takeout");
        helper.assertTrue(EnchantmentHelper.getEnchantments(result).getLevel(Enchantments.VANISHING_CURSE) == 0,
            "Output book must not carry the curse");

        ETTestHelper.pickupResult(helper, handler, player);

        ItemStack returned = ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD);
        helper.assertFalse(returned.isEmpty(), "keep_item=true should return the disenchanted sword");
        ItemEnchantmentsComponent kept = EnchantmentHelper.getEnchantments(returned);
        helper.assertTrue(kept.getLevel(Enchantments.SHARPNESS) == 0,
            "Returned sword should have Sharpness stripped (got " + kept.getLevel(Enchantments.SHARPNESS) + ")");
        helper.assertTrue(kept.getLevel(Enchantments.VANISHING_CURSE) == 1,
            "Returned sword should still carry Vanishing Curse (got " + kept.getLevel(Enchantments.VANISHING_CURSE)
                + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantSplitBookWithCurse(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        enchantedBook.addEnchantment(Enchantments.SHARPNESS, 3);
        enchantedBook.addEnchantment(Enchantments.UNBREAKING, 2);
        enchantedBook.addEnchantment(Enchantments.VANISHING_CURSE, 1);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, enchantedBook, book);
        ItemStack result = ETTestHelper.resultStack(handler);

        helper.assertFalse(result.isEmpty(), "Split-with-curse should produce an output book");
        helper.assertTrue(ETTestHelper.enchantCount(result) == 1,
            "Output book should carry exactly 1 (non-curse) enchant (got " + ETTestHelper.enchantCount(result) + ")");
        ItemEnchantmentsComponent out = EnchantmentHelper.getEnchantments(result);
        helper.assertTrue(out.getLevel(Enchantments.VANISHING_CURSE) == 0, "Output book must not carry the curse");
        int outSharp = out.getLevel(Enchantments.SHARPNESS);
        int outUnbreak = out.getLevel(Enchantments.UNBREAKING);
        boolean extractedSharp = outSharp == 3 && outUnbreak == 0;
        boolean extractedUnbreak = outSharp == 0 && outUnbreak == 2;
        helper.assertTrue(extractedSharp || extractedUnbreak,
            "Output book must be exactly one source enchant at full level (Sharp=" + outSharp + ", Unbreak="
                + outUnbreak + ")");

        ETTestHelper.pickupResult(helper, handler, player);

        ItemStack kept = ETTestHelper.findInInventory(player, Items.ENCHANTED_BOOK);
        helper.assertFalse(kept.isEmpty(), "Leftover enchanted book should be returned to the player");
        ItemEnchantmentsComponent keptE = EnchantmentHelper.getEnchantments(kept);
        helper.assertTrue(keptE.getLevel(Enchantments.VANISHING_CURSE) == 1,
            "Leftover book must retain the curse (got " + keptE.getLevel(Enchantments.VANISHING_CURSE) + ")");
        helper.assertTrue(ETTestHelper.enchantCount(kept) == 2,
            "Leftover book should keep the other enchant + the curse = 2 (got " + ETTestHelper.enchantCount(kept)
                + ")");
        if (extractedSharp) {
            helper.assertTrue(
                keptE.getLevel(Enchantments.UNBREAKING) == 2 && keptE.getLevel(Enchantments.SHARPNESS) == 0,
                "Extracted Sharpness => leftover keeps Unbreaking 2 + curse");
        } else {
            helper.assertTrue(
                keptE.getLevel(Enchantments.SHARPNESS) == 3 && keptE.getLevel(Enchantments.UNBREAKING) == 0,
                "Extracted Unbreaking => leftover keeps Sharpness 3 + curse");
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantInsertFullDropsItem(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        for (int i = 0; i < 36; i++) {
            player.getInventory().setStack(i, new ItemStack(Items.STONE, 64));
        }

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 3);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        helper.assertFalse(result.isEmpty(), "Grindstone should produce output book before takeout");

        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);

        ServerWorld world = helper.getWorld();
        Box search = player.getBoundingBox().expand(8.0);
        world.getEntitiesByClass(ItemEntity.class, search, e -> e.getStack().isOf(Items.DIAMOND_SWORD))
            .forEach(ItemEntity::discard);

        ETTestHelper.pickupResult(helper, handler, player);

        List<ItemEntity> dropped = world.getEntitiesByClass(ItemEntity.class, search,
            e -> e.getStack().isOf(Items.DIAMOND_SWORD));
        helper.assertFalse(dropped.isEmpty(),
            "Full inventory should force the stripped sword to drop as an ItemEntity");
        helper.assertTrue(handler.getSlot(0).getStack().isEmpty(), "Input slot 0 should be emptied after takeout");
        helper.assertTrue(handler.getSlot(1).getStack().isEmpty(), "Input slot 1 should be emptied after takeout");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantMultiEnchantItemExtractsAll(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 3);
        sword.addEnchantment(Enchantments.LOOTING, 2);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        helper.assertFalse(result.isEmpty(), "Multi-enchant item should produce an output book");
        helper.assertTrue(result.isOf(Items.ENCHANTED_BOOK), "Output should be an enchanted book");
        ItemEnchantmentsComponent out = EnchantmentHelper.getEnchantments(result);
        helper.assertTrue(out.getLevel(Enchantments.SHARPNESS) == 3,
            "Output book should carry Sharpness 3 (got " + out.getLevel(Enchantments.SHARPNESS) + ")");
        helper.assertTrue(out.getLevel(Enchantments.LOOTING) == 2,
            "Output book should carry Looting 2 (got " + out.getLevel(Enchantments.LOOTING) + ")");
        helper.assertTrue(ETTestHelper.enchantCount(result) == 2,
            "Extract-all should place BOTH enchants on one book (got " + ETTestHelper.enchantCount(result) + ")");

        ETTestHelper.pickupResult(helper, handler, player);

        ItemStack returned = ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD);
        helper.assertFalse(returned.isEmpty(), "keep_item=true should return the stripped sword");
        ItemEnchantmentsComponent kept = EnchantmentHelper.getEnchantments(returned);
        helper.assertTrue(kept.getLevel(Enchantments.SHARPNESS) == 0 && kept.getLevel(Enchantments.LOOTING) == 0,
            "Returned sword should have BOTH non-curse enchants stripped (Sharp="
                + kept.getLevel(Enchantments.SHARPNESS) + ", Loot=" + kept.getLevel(Enchantments.LOOTING) + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantConsumesOneBook(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_keep_item", "false"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 3);
        ETTestHelper.placeAndUpdate(handler, ItemStack.EMPTY, sword);
        handler.setCursorStack(new ItemStack(Items.BOOK, 3));
        handler.onSlotClick(GrindstoneScreenHandler.INPUT_1_ID, 0, SlotActionType.PICKUP, player);
        helper.assertTrue(
            handler.getSlot(GrindstoneScreenHandler.INPUT_1_ID).getStack().getCount() == 1
                && handler.getCursorStack().getCount() == 2,
            "Placing a book stack through the input slot must admit only one book");
        handler.onSlotClick(GrindstoneScreenHandler.OUTPUT_ID + 1, 0, SlotActionType.PICKUP, player);
        ETTestHelper.pickupResult(helper, handler, player);
        helper.assertTrue(
            player.getInventory().count(Items.BOOK) == 2
                && handler.getSlot(GrindstoneScreenHandler.INPUT_1_ID).getStack().isEmpty(),
            "Taking one extraction must consume only the admitted book, leaving both unused books intact");
        helper.assertTrue(
            handler.getSlot(GrindstoneScreenHandler.INPUT_2_ID).getStack().isEmpty()
                && player.getInventory().count(Items.DIAMOND_SWORD) == 0,
            "The non-retaining extraction must consume its source sword exactly once");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantSuppressesXpOnTakeout(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);

        ServerWorld world = helper.getWorld();
        BlockPos absPos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        ScreenHandlerContext ctx = ScreenHandlerContext.create(world, absPos);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory(), ctx);

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 3);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        helper.assertFalse(result.isEmpty(), "Disenchant should produce an output book before takeout");

        Box search = new Box(absPos).expand(8.0);
        world.getEntitiesByClass(ExperienceOrbEntity.class, search, e -> true).forEach(ExperienceOrbEntity::discard);

        ETTestHelper.pickupResult(helper, handler, player);

        List<ExperienceOrbEntity> orbs = world.getEntitiesByClass(ExperienceOrbEntity.class, search, e -> true);
        helper.assertTrue(orbs.isEmpty(),
            "Disenchant takeout must NOT spawn XP orbs (mixin suppresses vanilla grind XP); got " + orbs.size());
        helper.assertTrue(handler.getSlot(0).getStack().isEmpty(), "Input slot 0 should be emptied after takeout");
        helper.assertTrue(handler.getSlot(1).getStack().isEmpty(), "Input slot 1 should be emptied after takeout");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void grindstoneDisenchantSplitThreeEnchantLeavesTwo(TestContext helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());

        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        enchantedBook.addEnchantment(Enchantments.SHARPNESS, 3);
        enchantedBook.addEnchantment(Enchantments.UNBREAKING, 2);
        enchantedBook.addEnchantment(Enchantments.EFFICIENCY, 4);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, enchantedBook, book);
        ItemStack result = ETTestHelper.resultStack(handler);
        helper.assertFalse(result.isEmpty(), "3-enchant split should produce an output book");
        helper.assertTrue(ETTestHelper.enchantCount(result) == 1,
            "Split output book should carry exactly 1 enchant (got " + ETTestHelper.enchantCount(result) + ")");

        ItemEnchantmentsComponent out = EnchantmentHelper.getEnchantments(result);
        int outSharp = out.getLevel(Enchantments.SHARPNESS);
        int outUnbreak = out.getLevel(Enchantments.UNBREAKING);
        int outEff = out.getLevel(Enchantments.EFFICIENCY);

        ETTestHelper.pickupResult(helper, handler, player);

        ItemStack kept = ETTestHelper.findInInventory(player, Items.ENCHANTED_BOOK);
        helper.assertFalse(kept.isEmpty(), "Leftover enchanted book should be returned");
        helper.assertTrue(ETTestHelper.enchantCount(kept) == 2,
            "Leftover book should keep exactly 2 enchants (got " + ETTestHelper.enchantCount(kept) + ")");
        ItemEnchantmentsComponent keptE = EnchantmentHelper.getEnchantments(kept);

        helper.assertTrue(outSharp + keptE.getLevel(Enchantments.SHARPNESS) == 3,
            "Sharpness must total 3 across output+kept");
        helper.assertTrue(outUnbreak + keptE.getLevel(Enchantments.UNBREAKING) == 2,
            "Unbreaking must total 2 across output+kept");
        helper.assertTrue(outEff + keptE.getLevel(Enchantments.EFFICIENCY) == 4,
            "Efficiency must total 4 across output+kept");
        int extractedCount = (outSharp > 0 ? 1 : 0) + (outUnbreak > 0 ? 1 : 0) + (outEff > 0 ? 1 : 0);
        helper.assertTrue(extractedCount == 1,
            "Exactly one enchant should have been extracted onto the output book (got " + extractedCount + ")");
        helper.complete();
    }
}
