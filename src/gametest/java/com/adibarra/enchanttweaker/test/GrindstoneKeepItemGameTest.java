package com.adibarra.enchanttweaker.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

public class GrindstoneKeepItemGameTest implements ETGameTest {

    @GameTest
    public void grindstoneDisenchantKeepItem(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        sword.set(DataComponents.REPAIR_COST, 7);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        ETTestHelper.assertFalse(helper, result.isEmpty(), "Grindstone should produce output book before takeout");

        ETTestHelper.pickupResult(helper, handler, player);

        ETTestHelper.assertTrue(helper, handler.getSlot(0).getItem().isEmpty(),
            "Input slot 0 should be emptied after takeout");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).getItem().isEmpty(),
            "Input slot 1 should be emptied after takeout");

        ItemStack returned = ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD);
        ETTestHelper.assertFalse(helper, returned.isEmpty(),
            "keep_item=true should return the disenchanted sword to the player");
        ETTestHelper.assertTrue(helper,
            EnchantmentHelper.getEnchantmentsForCrafting(returned).getLevel(Enchants.SHARPNESS) == 0,
            "Returned sword should have Sharpness stripped (got "
                + EnchantmentHelper.getEnchantmentsForCrafting(returned).getLevel(Enchants.SHARPNESS) + ")");
        ETTestHelper.assertTrue(helper, returned.get(DataComponents.REPAIR_COST) == null,
            "Returned clean item should not retain prior-work cost");
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantConsumeItem(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "false");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        ETTestHelper.assertFalse(helper, result.isEmpty(), "Grindstone should produce output book before takeout");

        ETTestHelper.pickupResult(helper, handler, player);

        ETTestHelper.assertTrue(helper, handler.getSlot(0).getItem().isEmpty(),
            "Input slot 0 should be emptied after takeout");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).getItem().isEmpty(),
            "Input slot 1 should be emptied after takeout");

        ETTestHelper.assertTrue(helper, ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD).isEmpty(),
            "keep_item=false should consume the input item (no sword returned to player)");
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantSplitBookKeepBranch(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        enchantedBook.enchant(Enchants.SHARPNESS, 3);
        enchantedBook.enchant(Enchants.UNBREAKING, 2);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, enchantedBook, book);
        ItemStack result = ETTestHelper.resultStack(handler);

        ETTestHelper.assertFalse(helper, result.isEmpty(), "Split should produce an output book");
        ETTestHelper.assertTrue(helper, result.is(Items.ENCHANTED_BOOK), "Output should be an enchanted book");
        ETTestHelper.assertTrue(helper, ETTestHelper.enchantCount(result) == 1,
            "Split output book should carry exactly 1 enchantment (got " + ETTestHelper.enchantCount(result) + ")");
        int outSharp = EnchantmentHelper.getEnchantmentsForCrafting(result).getLevel(Enchants.SHARPNESS);
        int outUnbreak = EnchantmentHelper.getEnchantmentsForCrafting(result).getLevel(Enchants.UNBREAKING);
        boolean extractedSharp = outSharp == 3 && outUnbreak == 0;
        boolean extractedUnbreak = outSharp == 0 && outUnbreak == 2;
        ETTestHelper.assertTrue(helper, extractedSharp || extractedUnbreak,
            "Output book must be exactly one of the source enchants at full level (Sharp=" + outSharp + ", Unbreak="
                + outUnbreak + ")");

        ETTestHelper.pickupResult(helper, handler, player);

        ETTestHelper.assertTrue(helper, handler.getSlot(0).getItem().isEmpty(),
            "Input slot 0 should be emptied after takeout");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).getItem().isEmpty(),
            "Input slot 1 should be emptied after takeout");

        ItemStack kept = ETTestHelper.findInInventory(player, Items.ENCHANTED_BOOK);
        ETTestHelper.assertFalse(helper, kept.isEmpty(), "keep_item=true should return the leftover enchanted book");
        ETTestHelper.assertTrue(helper, ETTestHelper.enchantCount(kept) == 1,
            "Leftover book should keep exactly 1 enchantment (got " + ETTestHelper.enchantCount(kept) + ")");
        int keptSharp = EnchantmentHelper.getEnchantmentsForCrafting(kept).getLevel(Enchants.SHARPNESS);
        int keptUnbreak = EnchantmentHelper.getEnchantmentsForCrafting(kept).getLevel(Enchants.UNBREAKING);
        if (extractedSharp) {
            ETTestHelper.assertTrue(helper, keptSharp == 0 && keptUnbreak == 2,
                "Extracted Sharpness => leftover keeps Unbreaking 2 only (Sharp=" + keptSharp + ", Unbreak="
                    + keptUnbreak + ")");
        } else {
            ETTestHelper.assertTrue(helper, keptSharp == 3 && keptUnbreak == 0,
                "Extracted Unbreaking => leftover keeps Sharpness 3 only (Sharp=" + keptSharp + ", Unbreak="
                    + keptUnbreak + ")");
        }
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantKeepBranchRemainingEmpty(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        enchantedBook.enchant(Enchants.SHARPNESS, 5);
        enchantedBook.set(DataComponents.REPAIR_COST, 7);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, enchantedBook, book);
        ItemStack result = ETTestHelper.resultStack(handler);
        ETTestHelper.assertFalse(helper, result.isEmpty(), "Single-enchant book split should produce output");

        ETTestHelper.pickupResult(helper, handler, player);

        ETTestHelper.assertTrue(helper, handler.getSlot(0).getItem().isEmpty(),
            "Input slot 0 should be emptied after takeout");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).getItem().isEmpty(),
            "Input slot 1 should be emptied after takeout");

        ItemStack returnedPlain = ETTestHelper.findInInventory(player, Items.BOOK);
        ETTestHelper.assertFalse(helper, returnedPlain.isEmpty(),
            "keep_item=true with nothing remaining should return a plain Items.BOOK");
        ETTestHelper.assertTrue(helper, ETTestHelper.enchantCount(returnedPlain) == 0,
            "Returned plain book should carry no enchantments (got " + ETTestHelper.enchantCount(returnedPlain) + ")");
        ETTestHelper.assertTrue(helper, returnedPlain.get(DataComponents.STORED_ENCHANTMENTS) == null,
            "Returned plain book should not retain stored enchantments");
        ETTestHelper.assertTrue(helper, returnedPlain.get(DataComponents.REPAIR_COST) == null,
            "Returned plain book should not retain prior-work cost");
        ETTestHelper.assertTrue(helper, returnedPlain.get(DataComponents.ENCHANTMENTS) == null,
            "Returned plain book should use the canonical empty component set");
        ETTestHelper.assertTrue(helper, ETTestHelper.findInInventory(player, Items.ENCHANTED_BOOK).isEmpty(),
            "No enchanted book should be returned when the source book is fully drained");
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantKeepBranchPreservesCurse(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        sword.enchant(Enchants.VANISHING_CURSE, 1);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        ETTestHelper.assertFalse(helper, result.isEmpty(), "Grindstone should produce output book before takeout");
        ETTestHelper.assertTrue(helper,
            EnchantmentHelper.getEnchantmentsForCrafting(result).getLevel(Enchants.VANISHING_CURSE) == 0,
            "Output book must not carry the curse");

        ETTestHelper.pickupResult(helper, handler, player);

        ItemStack returned = ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD);
        ETTestHelper.assertFalse(helper, returned.isEmpty(), "keep_item=true should return the disenchanted sword");
        ItemEnchantments kept = EnchantmentHelper.getEnchantmentsForCrafting(returned);
        ETTestHelper.assertTrue(helper, kept.getLevel(Enchants.SHARPNESS) == 0,
            "Returned sword should have Sharpness stripped (got " + kept.getLevel(Enchants.SHARPNESS) + ")");
        ETTestHelper.assertTrue(helper, kept.getLevel(Enchants.VANISHING_CURSE) == 1,
            "Returned sword should still carry Vanishing Curse (got " + kept.getLevel(Enchants.VANISHING_CURSE) + ")");
        helper.succeed();
    }

    @GameTest
    public void splittingBookTakesTooltipOrderAndKeepsCurses(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_keep_item", "true",
            "grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ItemStack source = new ItemStack(Items.ENCHANTED_BOOK);
        source.enchant(Enchants.MENDING, 1);
        source.enchant(Enchants.SHARPNESS, 3);
        source.enchant(Enchants.VANISHING_CURSE, 1);
        source.enchant(Enchants.UNBREAKING, 2);
        source.enchant(Enchants.BINDING_CURSE, 1);
        ItemEnchantments original = EnchantmentHelper.getEnchantmentsForCrafting(source);
        ItemEnchantments.Mutable split = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);

        for (int left = 5; left > 0; left--) {
            ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
            GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());
            Component top = enchantmentLines(helper, source).get(0);
            ETTestHelper.placeAndUpdate(handler, source, new ItemStack(Items.BOOK));
            ETTestHelper.pickupResult(helper, handler, player);
            ItemStack moved = handler.getCarried();
            ETTestHelper.assertTrue(helper, ETTestHelper.enchantCount(moved) == 1,
                "Each split must move exactly one enchantment");
            ETTestHelper.assertTrue(helper, enchantmentLines(helper, moved).get(0).equals(top),
                "Each split must move the enchantment at the top of the tooltip, " + top.getString());
            EnchantmentHelper.getEnchantmentsForCrafting(moved).entrySet()
                .forEach(entry -> split.upgrade(entry.getKey(), entry.getIntValue()));
            source = ETTestHelper.findInInventory(player, left > 1 ? Items.ENCHANTED_BOOK : Items.BOOK);
            ETTestHelper.assertTrue(helper, !source.isEmpty() && ETTestHelper.enchantCount(source) == left - 1,
                "The original book must keep every enchantment that was not moved, curses included");
        }
        ETTestHelper.assertTrue(helper, split.toImmutable().equals(original),
            "Splitting must put every enchantment and both curses on their own books for free");
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantInsertFullDropsItem(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
        }

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        ETTestHelper.assertFalse(helper, result.isEmpty(), "Grindstone should produce output book before takeout");

        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);

        ServerLevel world = helper.getLevel();
        AABB search = player.getBoundingBox().inflate(8.0);
        world.getEntitiesOfClass(ItemEntity.class, search, e -> e.getItem().is(Items.DIAMOND_SWORD))
            .forEach(ItemEntity::discard);

        ETTestHelper.pickupResult(helper, handler, player);

        List<ItemEntity> dropped = world.getEntitiesOfClass(ItemEntity.class, search,
            e -> e.getItem().is(Items.DIAMOND_SWORD));
        ETTestHelper.assertFalse(helper, dropped.isEmpty(),
            "Full inventory should force the stripped sword to drop as an ItemEntity");
        ETTestHelper.assertTrue(helper, handler.getSlot(0).getItem().isEmpty(),
            "Input slot 0 should be emptied after takeout");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).getItem().isEmpty(),
            "Input slot 1 should be emptied after takeout");
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantMultiEnchantItemExtractsAll(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        sword.enchant(Enchants.LOOTING, 2);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        ETTestHelper.assertFalse(helper, result.isEmpty(), "Multi-enchant item should produce an output book");
        ETTestHelper.assertTrue(helper, result.is(Items.ENCHANTED_BOOK), "Output should be an enchanted book");
        ItemEnchantments out = EnchantmentHelper.getEnchantmentsForCrafting(result);
        ETTestHelper.assertTrue(helper, out.getLevel(Enchants.SHARPNESS) == 3,
            "Output book should carry Sharpness 3 (got " + out.getLevel(Enchants.SHARPNESS) + ")");
        ETTestHelper.assertTrue(helper, out.getLevel(Enchants.LOOTING) == 2,
            "Output book should carry Looting 2 (got " + out.getLevel(Enchants.LOOTING) + ")");
        ETTestHelper.assertTrue(helper, ETTestHelper.enchantCount(result) == 2,
            "Extract-all should place BOTH enchants on one book (got " + ETTestHelper.enchantCount(result) + ")");

        ETTestHelper.pickupResult(helper, handler, player);

        ItemStack returned = ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD);
        ETTestHelper.assertFalse(helper, returned.isEmpty(), "keep_item=true should return the stripped sword");
        ItemEnchantments kept = EnchantmentHelper.getEnchantmentsForCrafting(returned);
        ETTestHelper.assertTrue(helper, kept.getLevel(Enchants.SHARPNESS) == 0 && kept.getLevel(Enchants.LOOTING) == 0,
            "Returned sword should have BOTH non-curse enchants stripped (Sharp=" + kept.getLevel(Enchants.SHARPNESS)
                + ", Loot=" + kept.getLevel(Enchants.LOOTING) + ")");
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantConsumesOneBook(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_keep_item", "false"));
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        ETTestHelper.placeAndUpdate(handler, ItemStack.EMPTY, sword);
        handler.setCarried(new ItemStack(Items.BOOK, 3));
        handler.clicked(GrindstoneMenu.INPUT_SLOT, 0, ContainerInput.PICKUP, player);
        ETTestHelper.assertTrue(helper,
            handler.getSlot(GrindstoneMenu.INPUT_SLOT).getItem().getCount() == 1
                && handler.getCarried().getCount() == 2,
            "Placing a book stack through the input slot must admit only one book");
        handler.clicked(GrindstoneMenu.RESULT_SLOT + 1, 0, ContainerInput.PICKUP, player);
        ETTestHelper.pickupResult(helper, handler, player);
        ETTestHelper.assertTrue(helper,
            player.getInventory().countItem(Items.BOOK) == 2
                && handler.getSlot(GrindstoneMenu.INPUT_SLOT).getItem().isEmpty(),
            "Taking one extraction must consume only the admitted book, leaving both unused books intact");
        ETTestHelper.assertTrue(helper,
            handler.getSlot(GrindstoneMenu.ADDITIONAL_SLOT).getItem().isEmpty()
                && player.getInventory().countItem(Items.DIAMOND_SWORD) == 0,
            "The non-retaining extraction must consume its source sword exactly once");
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantSuppressesXpOnTakeout(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);

        ServerLevel world = helper.getLevel();
        BlockPos absPos = helper.absolutePos(new BlockPos(1, 2, 1));
        ContainerLevelAccess ctx = ContainerLevelAccess.create(world, absPos);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory(), ctx);

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, book, sword);
        ItemStack result = ETTestHelper.resultStack(handler);
        ETTestHelper.assertFalse(helper, result.isEmpty(), "Disenchant should produce an output book before takeout");

        AABB search = new AABB(absPos).inflate(8.0);
        world.getEntitiesOfClass(ExperienceOrb.class, search, e -> true).forEach(ExperienceOrb::discard);

        ETTestHelper.pickupResult(helper, handler, player);

        List<ExperienceOrb> orbs = world.getEntitiesOfClass(ExperienceOrb.class, search, e -> true);
        ETTestHelper.assertTrue(helper, orbs.isEmpty(),
            "Disenchant takeout must NOT spawn XP orbs (mixin suppresses vanilla grind XP); got " + orbs.size());
        ETTestHelper.assertTrue(helper, handler.getSlot(0).getItem().isEmpty(),
            "Input slot 0 should be emptied after takeout");
        ETTestHelper.assertTrue(helper, handler.getSlot(1).getItem().isEmpty(),
            "Input slot 1 should be emptied after takeout");
        helper.succeed();
    }

    @GameTest
    public void grindstoneDisenchantSplitThreeEnchantLeavesTwo(GameTestHelper helper) {
        ETTestHelper.setFeature("grindstone_disenchant", true);
        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());

        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        enchantedBook.enchant(Enchants.SHARPNESS, 3);
        enchantedBook.enchant(Enchants.UNBREAKING, 2);
        enchantedBook.enchant(Enchants.EFFICIENCY, 4);
        ItemStack book = new ItemStack(Items.BOOK);

        ETTestHelper.placeAndUpdate(handler, enchantedBook, book);
        ItemStack result = ETTestHelper.resultStack(handler);
        ETTestHelper.assertFalse(helper, result.isEmpty(), "3-enchant split should produce an output book");
        ETTestHelper.assertTrue(helper, ETTestHelper.enchantCount(result) == 1,
            "Split output book should carry exactly 1 enchant (got " + ETTestHelper.enchantCount(result) + ")");

        ItemEnchantments out = EnchantmentHelper.getEnchantmentsForCrafting(result);
        int outSharp = out.getLevel(Enchants.SHARPNESS);
        int outUnbreak = out.getLevel(Enchants.UNBREAKING);
        int outEff = out.getLevel(Enchants.EFFICIENCY);

        ETTestHelper.pickupResult(helper, handler, player);

        ItemStack kept = ETTestHelper.findInInventory(player, Items.ENCHANTED_BOOK);
        ETTestHelper.assertFalse(helper, kept.isEmpty(), "Leftover enchanted book should be returned");
        ETTestHelper.assertTrue(helper, ETTestHelper.enchantCount(kept) == 2,
            "Leftover book should keep exactly 2 enchants (got " + ETTestHelper.enchantCount(kept) + ")");
        ItemEnchantments keptE = EnchantmentHelper.getEnchantmentsForCrafting(kept);

        ETTestHelper.assertTrue(helper, outSharp + keptE.getLevel(Enchants.SHARPNESS) == 3,
            "Sharpness must total 3 across output+kept");
        ETTestHelper.assertTrue(helper, outUnbreak + keptE.getLevel(Enchants.UNBREAKING) == 2,
            "Unbreaking must total 2 across output+kept");
        ETTestHelper.assertTrue(helper, outEff + keptE.getLevel(Enchants.EFFICIENCY) == 4,
            "Efficiency must total 4 across output+kept");
        int extractedCount = (outSharp > 0 ? 1 : 0) + (outUnbreak > 0 ? 1 : 0) + (outEff > 0 ? 1 : 0);
        ETTestHelper.assertTrue(helper, extractedCount == 1,
            "Exactly one enchant should have been extracted onto the output book (got " + extractedCount + ")");
        helper.succeed();
    }

    /** the enchantment lines the game shows for a book, top to bottom */
    private static List<Component> enchantmentLines(GameTestHelper helper, ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        EnchantmentHelper.getEnchantmentsForCrafting(stack).addToTooltip(Item.TooltipContext.of(helper.getLevel()),
            lines::add, TooltipFlag.NORMAL, stack);
        return lines;
    }
}
