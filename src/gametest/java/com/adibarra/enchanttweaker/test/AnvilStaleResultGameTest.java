package com.adibarra.enchanttweaker.test;

import java.util.Map;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.world.GameMode;

import com.adibarra.enchanttweaker.ETConfig;

public class AnvilStaleResultGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void anvilStalePickupPreservesInputsAndExperience(TestContext helper) {
        ETTestHelper.setConfig(Map.of("cheap_names", "true", "prior_work_free", "false", "prior_work_cheaper", "false",
            "not_too_expensive", "false"));
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        player.experienceLevel = 1;
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponentTypes.REPAIR_COST, 10);
        ItemStack original = sword.copy();
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, ItemStack.EMPTY);
        handler.setNewItemName("Updated Sword");
        helper.assertTrue(handler.getLevelCost() == 1, "The initial rename should be affordable");

        ETTestHelper.setFeature("cheap_names", false);
        handler.onSlotClick(AnvilScreenHandler.OUTPUT_ID, 0, SlotActionType.PICKUP, player);
        helper.assertTrue(handler.getCursorStack().isEmpty(), "A stale pickup must not grant the old output");
        helper.assertTrue(ItemStack.areEqual(original, handler.getSlot(AnvilScreenHandler.INPUT_1_ID).getStack()),
            "Rejecting the stale operation must preserve the entire input stack");
        helper.assertTrue(player.experienceLevel == 1, "Rejecting the stale operation must not charge experience");
        helper.assertTrue(handler.getLevelCost() == 11, "The refreshed preview must use the current rename cost");

        player.experienceLevel = 20;
        handler.onSlotClick(AnvilScreenHandler.OUTPUT_ID, 0, SlotActionType.PICKUP, player);
        helper.assertTrue(
            handler.getCursorStack().isOf(Items.DIAMOND_SWORD)
                && "Updated Sword".equals(handler.getCursorStack().getName().getString()),
            "A fresh affordable pickup should deliver exactly the requested renamed sword");
        helper.assertTrue(handler.getSlot(AnvilScreenHandler.INPUT_1_ID).getStack().isEmpty(),
            "The accepted rename should consume its input once");
        helper.assertTrue(player.experienceLevel == 9, "The accepted rename should charge the new eleven-level cost");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void anvilStaleTooExpensiveQuickMovePreservesInputsAndExperience(TestContext helper) {
        ETTestHelper.setConfig(Map.of("not_too_expensive", "true", "nte_max_cost", Integer.toString(Integer.MAX_VALUE),
            "prior_work_free", "false", "prior_work_cheaper", "false", "cheap_names", "false"));
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        player.experienceLevel = 100;
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(100);
        sword.set(DataComponentTypes.REPAIR_COST, 50);
        ItemStack original = sword.copy();
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND, 3));
        handler.updateResult();
        int cost = handler.getLevelCost();
        helper.assertFalse(handler.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "The enabled feature should prepare the high-cost repair");

        ETTestHelper.setFeature("not_too_expensive", false);
        helper.assertTrue(handler.quickMove(player, AnvilScreenHandler.OUTPUT_ID).isEmpty(),
            "Disabling the feature must reject the still-stale output before a quick transfer");
        helper.assertTrue(handler.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "The rejected stale quick move must refresh and clear the now-too-expensive result");
        helper.assertTrue(
            ItemStack.areEqual(original, handler.getSlot(AnvilScreenHandler.INPUT_1_ID).getStack())
                && handler.getSlot(AnvilScreenHandler.INPUT_2_ID).getStack().getCount() == 3,
            "Preview invalidation must leave both repair inputs untouched");
        helper.assertTrue(player.experienceLevel == 100 && player.getInventory().isEmpty(),
            "The rejected quick move must neither grant items nor charge experience");

        ETTestHelper.setFeature("not_too_expensive", true);
        handler.updateResult();
        ItemStack taken = handler.quickMove(player, AnvilScreenHandler.OUTPUT_ID);
        helper.assertTrue(taken.isOf(Items.DIAMOND_SWORD) && taken.getDamage() == 0,
            "Re-enabling and refreshing should restore the repair without reinserting inputs");
        helper.assertTrue(
            player.getInventory().count(Items.DIAMOND_SWORD) == 1
                && handler.getSlot(AnvilScreenHandler.INPUT_1_ID).getStack().isEmpty()
                && handler.getSlot(AnvilScreenHandler.INPUT_2_ID).getStack().getCount() == 2,
            "The accepted quick move must deliver one sword and consume exactly one repair material");
        helper.assertTrue(player.experienceLevel == 100 - cost,
            "The accepted quick move must charge exactly the refreshed operation's experience cost");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void anvilCosmeticPublicationDuringPickupCommitsInputsAndExperience(TestContext helper) {
        cosmeticPublicationDuringTransfer(helper, SlotActionType.PICKUP);
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void anvilCosmeticPublicationDuringQuickMoveCommitsInputsAndExperience(TestContext helper) {
        cosmeticPublicationDuringTransfer(helper, SlotActionType.QUICK_MOVE);
    }

    private static void cosmeticPublicationDuringTransfer(TestContext helper, SlotActionType action) {
        ETTestHelper.setConfig(Map.of("mod_enabled", "true", "shiny_name", "false", "prior_work_free", "false",
            "prior_work_cheaper", "false", "not_too_expensive", "false"));
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        player.experienceLevel = 20;
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory()) {
            @Override
            public void setCursorStack(ItemStack stack) {
                super.setCursorStack(stack);
                if (!stack.isEmpty())
                    ETTestHelper.setFeature("shiny_name", true);
            }

            @Override
            protected boolean insertItem(ItemStack stack, int start, int end, boolean fromLast) {
                boolean transferred = super.insertItem(stack, start, end, fromLast);
                if (transferred)
                    ETTestHelper.setFeature("shiny_name", true);
                return transferred;
            }
        };
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(100);
        sword.set(DataComponentTypes.REPAIR_COST, 10);
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND, 3));
        handler.updateResult();
        ItemStack expected = handler.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().copy();
        helper.assertTrue(
            expected.isOf(Items.DIAMOND_SWORD) && expected.getDamage() == 0 && handler.getLevelCost() == 11,
            "The prepared repair must cost eleven levels and one diamond");
        long revision = ETConfig.revision();
        long gameplayRevision = ETConfig.gameplayRevision();

        handler.onSlotClick(AnvilScreenHandler.OUTPUT_ID, 0, action, player);

        helper.assertTrue(
            "true".equals(ETConfig.savedValues().get("shiny_name")) && ETConfig.revision() > revision
                && ETConfig.gameplayRevision() == gameplayRevision,
            "The transfer must publish a cosmetic change without changing gameplay rules");
        boolean quickMove = action == SlotActionType.QUICK_MOVE;
        ItemStack delivered = quickMove
            ? player.getInventory().main.stream().filter(stack -> stack.isOf(Items.DIAMOND_SWORD)).findFirst()
                .orElse(ItemStack.EMPTY)
            : handler.getCursorStack();
        helper.assertTrue(ItemStack.areEqual(expected, delivered),
            "The admitted operation must deliver the complete repaired sword to its actual destination");
        helper.assertTrue(
            player.getInventory().count(Items.DIAMOND_SWORD) == (quickMove ? 1 : 0)
                && (!quickMove || handler.getCursorStack().isEmpty()),
            "The transfer must deliver exactly one sword, not one to each destination");
        helper.assertTrue(
            handler.getSlot(AnvilScreenHandler.INPUT_1_ID).getStack().isEmpty()
                && handler.getSlot(AnvilScreenHandler.INPUT_2_ID).getStack().isOf(Items.DIAMOND)
                && handler.getSlot(AnvilScreenHandler.INPUT_2_ID).getStack().getCount() == 2
                && handler.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "A cosmetic publication after admission must not retain the source sword or consumed diamond");
        helper.assertTrue(player.experienceLevel == 9,
            "A transferred repair must still charge its eleven-level preview cost exactly once");
        helper.complete();
    }
}
