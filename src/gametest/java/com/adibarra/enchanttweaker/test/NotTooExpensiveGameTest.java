package com.adibarra.enchanttweaker.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

public class NotTooExpensiveGameTest implements ETGameTest {

    @GameTest
    public void notTooExpensiveEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("not_too_expensive", true);
        ETTestHelper.setConfigValue("nte_max_cost", String.valueOf(Integer.MAX_VALUE));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(100);
        sword.set(DataComponents.REPAIR_COST, 50);
        AnvilMenu handler = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        handler.createResult();
        ETTestHelper.assertFalse(helper, handler.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(),
            "NotTooExpensive should allow repair beyond the 40-level cap (result was empty)");
        helper.succeed();
    }

    @GameTest
    public void notTooExpensiveDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("not_too_expensive", false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(100);
        sword.set(DataComponents.REPAIR_COST, 50);
        AnvilMenu handler = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        handler.createResult();
        ETTestHelper.assertTrue(helper, handler.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(),
            "Vanilla 40-level cap should block repair when not_too_expensive is disabled");
        helper.succeed();
    }

    @GameTest
    public void notTooExpensiveCustomMaxCost(GameTestHelper helper) {
        ETTestHelper.setFeature("not_too_expensive", true);
        ETTestHelper.setConfigValue("nte_max_cost", "50");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(100);
        sword.set(DataComponents.REPAIR_COST, 60);
        AnvilMenu handler = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        handler.createResult();
        ETTestHelper.assertTrue(helper, handler.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(),
            "Custom nte_max_cost=50 should block repair with cost > 50");
        helper.succeed();
    }

    @GameTest
    public void notTooExpensiveInclusiveBoundary(GameTestHelper helper) {
        ETTestHelper.setFeature("not_too_expensive", true);
        ETTestHelper.setConfigValue("nte_max_cost", String.valueOf(Integer.MAX_VALUE));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        int cost;
        {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.setDamageValue(200);
            sword.set(DataComponents.REPAIR_COST, 20);
            AnvilMenu h = new AnvilMenu(0, player.getInventory());
            ETTestHelper.setAnvilInputs(h, sword, new ItemStack(Items.DIAMOND));
            h.createResult();
            cost = h.getCost();
        }
        ETTestHelper.assertTrue(helper, cost > 0, "Baseline cost should be positive (got " + cost + ")");

        ETTestHelper.setConfigValue("nte_max_cost", String.valueOf(cost));
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(200);
        sword.set(DataComponents.REPAIR_COST, 20);
        AnvilMenu h = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(h, sword, new ItemStack(Items.DIAMOND));
        h.createResult();
        ETTestHelper.assertTrue(helper, h.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(),
            "cost==cap should block (>= is inclusive): cost=" + cost);

        ETTestHelper.setConfigValue("nte_max_cost", String.valueOf(cost + 1));
        ItemStack sword2 = new ItemStack(Items.DIAMOND_SWORD);
        sword2.setDamageValue(200);
        sword2.set(DataComponents.REPAIR_COST, 20);
        AnvilMenu h2 = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(h2, sword2, new ItemStack(Items.DIAMOND));
        h2.createResult();
        ETTestHelper.assertFalse(helper, h2.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(),
            "cost < cap (cap=cost+1) should allow: cost=" + cost);
        helper.succeed();
    }
}
