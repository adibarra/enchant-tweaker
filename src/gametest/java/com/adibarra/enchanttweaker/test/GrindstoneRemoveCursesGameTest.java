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

public class GrindstoneRemoveCursesGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disabledRemovalKeepsCursesAndCharges(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_remove_curses", "false", "grindstone_curse_cost", "5"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.experienceLevel = 10;
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());
        ETTestHelper.placeAndUpdate(handler, cursedSword(), ItemStack.EMPTY);

        ItemEnchantmentsComponent result = EnchantmentHelper.getEnchantments(ETTestHelper.resultStack(handler));
        helper.assertTrue(
            result.getLevel(Enchantments.BINDING_CURSE) == 1 && result.getLevel(Enchantments.VANISHING_CURSE) == 1
                && result.getLevel(Enchantments.SHARPNESS) == 0,
            "With curse removal off the grindstone must keep both curses and strip only Sharpness");
        ETTestHelper.pickupResult(helper, handler, player);
        helper.assertTrue(player.experienceLevel == 10, "Vanilla grinding must not charge levels");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void removalChargesCostPerCurseAndSkipsExperience(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.experienceLevel = 12;
        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory(),
            ScreenHandlerContext.create(helper.getWorld(), pos));
        ETTestHelper.placeAndUpdate(handler, cursedSword(), ItemStack.EMPTY);
        helper.assertTrue(
            ETTestHelper.resultStack(handler).isOf(Items.DIAMOND_SWORD)
                && EnchantmentHelper.getEnchantments(ETTestHelper.resultStack(handler)).isEmpty(),
            "Curse removal must strip both curses along with Sharpness");
        Box search = new Box(pos).expand(8);
        int orbCount = helper.getWorld().getEntitiesByClass(ExperienceOrbEntity.class, search, orb -> true).size();

        ETTestHelper.pickupResult(helper, handler, player);
        helper.assertTrue(player.experienceLevel == 2,
            "Removing two curses at 5 levels each must cost 10 levels (left " + player.experienceLevel + ")");
        helper.assertTrue(handler.getSlot(0).getStack().isEmpty(), "Taking the result must consume the input");
        helper.assertTrue(
            helper.getWorld().getEntitiesByClass(ExperienceOrbEntity.class, search, orb -> true).size() == orbCount,
            "A paid curse removal must not also drop grindstone XP");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void removalRejectsPlayerWithoutEnoughLevels(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.experienceLevel = 9;
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());
        ItemStack sword = cursedSword();
        ItemStack original = sword.copy();
        ETTestHelper.placeAndUpdate(handler, sword, ItemStack.EMPTY);

        handler.onSlotClick(GrindstoneScreenHandler.OUTPUT_ID, 0, SlotActionType.PICKUP, player);
        handler.onSlotClick(GrindstoneScreenHandler.OUTPUT_ID, 0, SlotActionType.QUICK_MOVE, player);
        helper.assertTrue(handler.getCursorStack().isEmpty() && player.getInventory().isEmpty(),
            "Neither a click nor a quick move may take the result with 9 of 10 levels");
        helper.assertTrue(
            ItemStack.areEqual(original, handler.getSlot(0).getStack()) && !ETTestHelper.resultStack(handler).isEmpty()
                && player.experienceLevel == 9,
            "A refused removal must keep the input, the preview and the player's levels");

        player.experienceLevel = 10;
        ETTestHelper.pickupResult(helper, handler, player);
        helper.assertTrue(player.experienceLevel == 0, "Exactly enough levels must allow the removal");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void creativeRemovalIsFree(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        player.experienceLevel = 3;
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());
        ETTestHelper.placeAndUpdate(handler, cursedSword(), ItemStack.EMPTY);

        ETTestHelper.pickupResult(helper, handler, player);
        helper.assertTrue(EnchantmentHelper.getEnchantments(handler.getCursorStack()).isEmpty(),
            "Creative players must get the curse-free item");
        helper.assertTrue(player.experienceLevel == 3, "Creative players must not pay for curse removal");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void quickMoveChargesSameCost(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.experienceLevel = 12;
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());
        ETTestHelper.placeAndUpdate(handler, cursedSword(), ItemStack.EMPTY);

        handler.onSlotClick(GrindstoneScreenHandler.OUTPUT_ID, 0, SlotActionType.QUICK_MOVE, player);
        ItemStack moved = ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD);
        helper.assertTrue(
            player.getInventory().count(Items.DIAMOND_SWORD) == 1 && EnchantmentHelper.getEnchantments(moved).isEmpty(),
            "Quick move must deliver one curse-free sword");
        helper.assertTrue(player.experienceLevel == 2,
            "Quick move must charge the same 10 levels as a click (left " + player.experienceLevel + ")");
        helper.assertTrue(handler.getSlot(0).getStack().isEmpty(), "Quick move must consume the input once");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void cursedBookBecomesPlainBook(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.experienceLevel = 5;
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());
        ETTestHelper.placeAndUpdate(handler, ETTestHelper.enchantedBook(Enchantments.VANISHING_CURSE, 1),
            ItemStack.EMPTY);

        helper.assertTrue(ETTestHelper.resultStack(handler).isOf(Items.BOOK),
            "A book holding only a curse must grind into a plain book");
        ETTestHelper.pickupResult(helper, handler, player);
        helper.assertTrue(player.experienceLevel == 0, "Removing one curse must cost 5 levels");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disenchantToBookRemovesCursesFromKeptItem(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_keep_item", "true",
            "grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.experienceLevel = 11;
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK), cursedSword());

        ItemEnchantmentsComponent book = EnchantmentHelper.getEnchantments(ETTestHelper.resultStack(handler));
        helper.assertTrue(
            book.getLevel(Enchantments.SHARPNESS) == 3
                && ETTestHelper.enchantCount(ETTestHelper.resultStack(handler)) == 1,
            "The book must carry only Sharpness 3");
        ETTestHelper.pickupResult(helper, handler, player);
        ItemStack kept = ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD);
        helper.assertTrue(!kept.isEmpty() && EnchantmentHelper.getEnchantments(kept).isEmpty(),
            "The kept sword must come back without its curses");
        helper.assertTrue(player.experienceLevel == 1,
            "Removing two curses while disenchanting must cost 10 levels (left " + player.experienceLevel + ")");
        helper.assertTrue(handler.getSlot(0).getStack().isEmpty() && handler.getSlot(1).getStack().isEmpty(),
            "Disenchanting must consume both inputs once");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disenchantWithoutKeptItemChargesNothing(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_keep_item", "false",
            "grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.experienceLevel = 4;
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK), cursedSword());

        ETTestHelper.pickupResult(helper, handler, player);
        helper.assertTrue(player.experienceLevel == 4 && player.getInventory().count(Items.DIAMOND_SWORD) == 0,
            "When the source is used up its curses are not removed, so nothing is charged");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void costChangeRejectsStalePreview(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.experienceLevel = 20;
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());
        ETTestHelper.placeAndUpdate(handler, cursedSword(), ItemStack.EMPTY);

        ETTestHelper.setConfigValue("grindstone_curse_cost", "8");
        handler.onSlotClick(GrindstoneScreenHandler.OUTPUT_ID, 0, SlotActionType.PICKUP, player);
        helper.assertTrue(handler.getCursorStack().isEmpty() && player.experienceLevel == 20,
            "A cost change must reject the open preview without charging");
        ETTestHelper.pickupResult(helper, handler, player);
        helper.assertTrue(player.experienceLevel == 4,
            "The next take must charge the new cost of 8 per curse (left " + player.experienceLevel + ")");
        helper.complete();
    }

    /** builds a sword with Sharpness 3, Curse of Binding and Curse of Vanishing */
    private static ItemStack cursedSword() {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 3);
        sword.addEnchantment(Enchantments.BINDING_CURSE, 1);
        sword.addEnchantment(Enchantments.VANISHING_CURSE, 1);
        return sword;
    }
}
