package com.adibarra.enchanttweaker.test;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.world.GameMode;

public class NotTooExpensiveGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void notTooExpensiveEnabled(TestContext helper) {
        ETTestHelper.setFeature("not_too_expensive", true);
        ETTestHelper.setConfigValue("nte_max_cost", String.valueOf(Integer.MAX_VALUE));
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(100);
        sword.set(DataComponentTypes.REPAIR_COST, 50);
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        handler.updateResult();
        helper.assertFalse(handler.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "NotTooExpensive should allow repair beyond the 40-level cap (result was empty)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void notTooExpensiveDisabled(TestContext helper) {
        ETTestHelper.setFeature("not_too_expensive", false);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(100);
        sword.set(DataComponentTypes.REPAIR_COST, 50);
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        handler.updateResult();
        helper.assertTrue(handler.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "Vanilla 40-level cap should block repair when not_too_expensive is disabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void notTooExpensiveCustomMaxCost(TestContext helper) {
        ETTestHelper.setFeature("not_too_expensive", true);
        ETTestHelper.setConfigValue("nte_max_cost", "50");
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(100);
        sword.set(DataComponentTypes.REPAIR_COST, 60);
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        handler.updateResult();
        helper.assertTrue(handler.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "Custom nte_max_cost=50 should block repair with cost > 50");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void notTooExpensiveInclusiveBoundary(TestContext helper) {
        ETTestHelper.setFeature("not_too_expensive", true);
        ETTestHelper.setConfigValue("nte_max_cost", String.valueOf(Integer.MAX_VALUE));
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        int cost;
        {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.setDamage(200);
            sword.set(DataComponentTypes.REPAIR_COST, 20);
            AnvilScreenHandler h = new AnvilScreenHandler(0, player.getInventory());
            ETTestHelper.setAnvilInputs(h, sword, new ItemStack(Items.DIAMOND));
            h.updateResult();
            cost = h.getLevelCost();
        }
        helper.assertTrue(cost > 0, "Baseline cost should be positive (got " + cost + ")");

        ETTestHelper.setConfigValue("nte_max_cost", String.valueOf(cost));
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(200);
        sword.set(DataComponentTypes.REPAIR_COST, 20);
        AnvilScreenHandler h = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(h, sword, new ItemStack(Items.DIAMOND));
        h.updateResult();
        helper.assertTrue(h.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "cost==cap should block (>= is inclusive): cost=" + cost);

        ETTestHelper.setConfigValue("nte_max_cost", String.valueOf(cost + 1));
        ItemStack sword2 = new ItemStack(Items.DIAMOND_SWORD);
        sword2.setDamage(200);
        sword2.set(DataComponentTypes.REPAIR_COST, 20);
        AnvilScreenHandler h2 = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(h2, sword2, new ItemStack(Items.DIAMOND));
        h2.updateResult();
        helper.assertFalse(h2.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "cost < cap (cap=cost+1) should allow: cost=" + cost);
        helper.complete();
    }
}
