package com.adibarra.enchanttweaker.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

import com.adibarra.enchanttweaker.ETConfigSchema;

public class PriorWorkGameTest implements ETGameTest {

    @GameTest
    public void priorWorkFreeEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("prior_work_free", true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack swordNoPenalty = new ItemStack(Items.DIAMOND_SWORD);
        swordNoPenalty.setDamageValue(50);
        ItemStack swordWithPenalty = swordNoPenalty.copy();
        swordWithPenalty.set(DataComponents.REPAIR_COST, 4);
        AnvilMenu base = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(base, swordNoPenalty, new ItemStack(Items.DIAMOND));
        base.createResult();
        int baseCost = base.getCost();
        AnvilMenu handler = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, swordWithPenalty, new ItemStack(Items.DIAMOND));
        handler.createResult();
        int penaltyCost = handler.getCost();
        ETTestHelper.assertTrue(helper, penaltyCost == baseCost,
            "Prior work cost should be removed when enabled (base=" + baseCost + " got=" + penaltyCost + ")");
        helper.succeed();
    }

    @GameTest
    public void priorWorkFreeDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("prior_work_free", false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack swordNoPenalty = new ItemStack(Items.DIAMOND_SWORD);
        swordNoPenalty.setDamageValue(50);
        ItemStack swordWithPenalty = swordNoPenalty.copy();
        swordWithPenalty.set(DataComponents.REPAIR_COST, 4);
        AnvilMenu base = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(base, swordNoPenalty, new ItemStack(Items.DIAMOND));
        base.createResult();
        int baseCost = base.getCost();
        AnvilMenu handler = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, swordWithPenalty, new ItemStack(Items.DIAMOND));
        handler.createResult();
        int penaltyCost = handler.getCost();
        ETTestHelper.assertTrue(helper, penaltyCost > baseCost,
            "Prior work cost should be included when disabled (base=" + baseCost + " got=" + penaltyCost + ")");
        helper.succeed();
    }

    @GameTest
    public void priorWorkCheaperEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "1.0");
        int result = ETTestHelper.getNextAnvilCost(4);
        ETTestHelper.assertTrue(helper, result == 5,
            "getNextCost(4) with multiplier 1.0 should be 5 (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void priorWorkCheaperDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("prior_work_cheaper", false);
        int result = ETTestHelper.getNextAnvilCost(4);
        ETTestHelper.assertTrue(helper, result == 9,
            "getNextCost(4) should be vanilla 9 when disabled (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void priorWorkCheaperZeroMultiplier(GameTestHelper helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "0.0");
        int result = ETTestHelper.getNextAnvilCost(4);
        ETTestHelper.assertTrue(helper, result == 1,
            "getNextCost(4) with multiplier 0.0 should be 1 (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void priorWorkCheaperHighMultiplier(GameTestHelper helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "3.0");
        int result = ETTestHelper.getNextAnvilCost(4);
        ETTestHelper.assertTrue(helper, result == 13,
            "getNextCost(4) with multiplier 3.0 should be 13 (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void priorWorkCheaperNegativeMultiplier(GameTestHelper helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "-1.0");
        int result = ETTestHelper.getNextAnvilCost(4);
        ETTestHelper.assertTrue(helper, result == 1,
            "getNextCost(4) with multiplier -1.0 should clamp to 1 (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void priorWorkCheaperOutputRepairCostEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "1.0");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(200);
        sword.set(DataComponents.REPAIR_COST, 4);
        ItemStack out = ETTestHelper.anvilOutput(helper, sword, new ItemStack(Items.DIAMOND));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Repair output should be present");
        int rc = out.getOrDefault(DataComponents.REPAIR_COST, -1);
        ETTestHelper.assertTrue(helper, rc == 5, "Output REPAIR_COST should be round(1.0*4+1)=5 (got " + rc + ")");
        helper.succeed();
    }

    @GameTest
    public void priorWorkCheaperOutputRepairCostDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("prior_work_cheaper", false);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(200);
        sword.set(DataComponents.REPAIR_COST, 4);
        ItemStack out = ETTestHelper.anvilOutput(helper, sword, new ItemStack(Items.DIAMOND));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Repair output should be present");
        int rc = out.getOrDefault(DataComponents.REPAIR_COST, -1);
        ETTestHelper.assertTrue(helper, rc == 9,
            "Vanilla output REPAIR_COST should be getNextCost(4)=9 (got " + rc + ")");
        helper.succeed();
    }

    @GameTest
    public void priorWorkCheaperOutputRepairCostNonNegative(GameTestHelper helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "600000000");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(200);
        sword.set(DataComponents.REPAIR_COST, 4);
        ItemStack out = ETTestHelper.anvilOutput(helper, sword, new ItemStack(Items.DIAMOND));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Repair output should be present");
        int rc = out.getOrDefault(DataComponents.REPAIR_COST, -1);
        ETTestHelper.assertTrue(helper, rc >= 0, "Stamped REPAIR_COST must never be negative (got " + rc + ")");
        ETTestHelper.assertTrue(helper, rc == Integer.MAX_VALUE,
            "A huge multiplier should clamp REPAIR_COST to Integer.MAX_VALUE (got " + rc + ")");
        helper.succeed();
    }

    @GameTest
    public void priorWorkCheaperNonNumericMultiplier(GameTestHelper helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", ETConfigSchema.defaultOf("pw_cost_multiplier"));
        int configuredDefault = ETTestHelper.getNextAnvilCost(4);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "abc");
        ETTestHelper.assertTrue(helper, ETTestHelper.getNextAnvilCost(4) == configuredDefault,
            "malformed input must use the same behavior as the documented default");
        helper.succeed();
    }

    @GameTest
    public void priorWorkFreeCombineBothSlots(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ETTestHelper.setFeature("prior_work_free", false);
        int fullCost;
        {
            ItemStack a = new ItemStack(Items.DIAMOND_SWORD);
            a.setDamageValue(500);
            a.set(DataComponents.REPAIR_COST, 4);
            ItemStack b = new ItemStack(Items.DIAMOND_SWORD);
            b.set(DataComponents.REPAIR_COST, 8);
            AnvilMenu h = new AnvilMenu(0, player.getInventory());
            ETTestHelper.setAnvilInputs(h, a, b);
            h.createResult();
            fullCost = h.getCost();
        }
        ETTestHelper.setFeature("prior_work_free", true);
        ETTestHelper.assertTrue(helper, fullCost > 12,
            "Baseline combine cost should exceed the 12-level prior-work penalty (got " + fullCost + ")");
        ItemStack a = new ItemStack(Items.DIAMOND_SWORD);
        a.setDamageValue(500);
        a.set(DataComponents.REPAIR_COST, 4);
        ItemStack b = new ItemStack(Items.DIAMOND_SWORD);
        b.set(DataComponents.REPAIR_COST, 8);
        AnvilMenu h = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(h, a, b);
        h.createResult();
        ETTestHelper.assertTrue(helper, h.getCost() == fullCost - 12,
            "PriorWorkFree should subtract BOTH slots' REPAIR_COST (4+8=12): expected " + (fullCost - 12) + " got "
                + h.getCost());
        helper.succeed();
    }

    @GameTest
    public void priorWorkFreeRestoresHighPenaltyOutput(GameTestHelper helper) {
        ETTestHelper.setFeature("prior_work_free", true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack first = new ItemStack(Items.DIAMOND_SWORD);
        first.setDamageValue(500);
        first.set(DataComponents.REPAIR_COST, 31);
        ItemStack second = new ItemStack(Items.DIAMOND_SWORD);
        second.setDamageValue(500);
        second.set(DataComponents.REPAIR_COST, 31);
        AnvilMenu handler = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, first, second);
        handler.createResult();

        ETTestHelper.assertFalse(helper, handler.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(),
            "Removing the prior-work penalty before vanilla's threshold must keep a valid output");
        ETTestHelper.assertTrue(helper, handler.getCost() < 40,
            "The repaired operation should no longer be too expensive (got " + handler.getCost() + ")");
        helper.succeed();
    }

    @GameTest
    public void priorWorkFreeRenameFallThrough(GameTestHelper helper) {
        ETTestHelper.setFeature("cheap_names", false);
        ETTestHelper.setFeature("prior_work_free", true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponents.REPAIR_COST, 4);
        AnvilMenu h = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(h, sword, ItemStack.EMPTY);
        ETTestHelper.setAnvilNewName(h, "X");
        h.createResult();
        ETTestHelper.assertFalse(helper, h.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(),
            "PriorWorkFree rename must produce an output");
        ETTestHelper.assertTrue(helper, h.getCost() == 1,
            "Pure rename with prior_work_free (cheap_names off) should be 5-4=1 (got " + h.getCost() + ")");

        ETTestHelper.setFeature("prior_work_free", false);
        ItemStack sword2 = new ItemStack(Items.DIAMOND_SWORD);
        sword2.set(DataComponents.REPAIR_COST, 4);
        AnvilMenu h2 = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(h2, sword2, ItemStack.EMPTY);
        ETTestHelper.setAnvilNewName(h2, "X");
        h2.createResult();
        ETTestHelper.assertFalse(helper, h2.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(),
            "Vanilla rename must produce an output");
        ETTestHelper.assertTrue(helper, h2.getCost() == 5,
            "With prior_work_free off the penalty stays: 4+1=5 (got " + h2.getCost() + ")");
        helper.succeed();
    }

    @GameTest
    public void priorWorkCheaperFractionalRounding(GameTestHelper helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "0.5");
        ItemStack sword3 = new ItemStack(Items.DIAMOND_SWORD);
        sword3.setDamageValue(200);
        sword3.set(DataComponents.REPAIR_COST, 3);
        ItemStack out3 = ETTestHelper.anvilOutput(helper, sword3, new ItemStack(Items.DIAMOND));
        ETTestHelper.assertFalse(helper, out3.isEmpty(), "Fractional rounding repair should produce an output");
        int rc3 = out3.getOrDefault(DataComponents.REPAIR_COST, -1);
        ETTestHelper.assertTrue(helper, rc3 == 3,
            "round(0.5*3+1)=round(2.5) must be 3 (half-up), not 2 (got " + rc3 + ")");

        ItemStack sword1 = new ItemStack(Items.DIAMOND_SWORD);
        sword1.setDamageValue(200);
        sword1.set(DataComponents.REPAIR_COST, 1);
        ItemStack out1 = ETTestHelper.anvilOutput(helper, sword1, new ItemStack(Items.DIAMOND));
        ETTestHelper.assertFalse(helper, out1.isEmpty(), "Second fractional rounding repair should produce an output");
        int rc1 = out1.getOrDefault(DataComponents.REPAIR_COST, -1);
        ETTestHelper.assertTrue(helper, rc1 == 2, "round(0.5*1+1)=round(1.5) must be 2 (got " + rc1 + ")");
        helper.succeed();
    }

    @GameTest
    public void priorWorkFreeCheapNamesCombineStillReduced(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ETTestHelper.setFeature("cheap_names", true);
        ETTestHelper.setFeature("prior_work_free", false);
        int fullCost;
        {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.setDamageValue(500);
            sword.set(DataComponents.REPAIR_COST, 8);
            AnvilMenu h = new AnvilMenu(0, player.getInventory());
            ETTestHelper.setAnvilInputs(h, sword, new ItemStack(Items.DIAMOND));
            h.createResult();
            fullCost = h.getCost();
        }
        ETTestHelper.setFeature("prior_work_free", true);
        ETTestHelper.assertTrue(helper, fullCost > 8,
            "Baseline combine cost should exceed the 8-level prior-work penalty (got " + fullCost + ")");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(500);
        sword.set(DataComponents.REPAIR_COST, 8);
        AnvilMenu h = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(h, sword, new ItemStack(Items.DIAMOND));
        h.createResult();
        ETTestHelper.assertTrue(helper, h.getCost() == fullCost - 8,
            "On a combine, PriorWorkFree must still subtract the penalty even with cheap_names on: expected "
                + (fullCost - 8) + " got " + h.getCost());
        helper.succeed();
    }

    @GameTest
    public void priorWorkCheaperAndFreeCompose(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ETTestHelper.setFeature("prior_work_free", false);
        ETTestHelper.setFeature("prior_work_cheaper", false);
        int baseCost;
        {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.setDamageValue(200);
            AnvilMenu h = new AnvilMenu(0, player.getInventory());
            ETTestHelper.setAnvilInputs(h, sword, new ItemStack(Items.DIAMOND));
            h.createResult();
            baseCost = h.getCost();
        }
        ETTestHelper.setFeature("prior_work_free", true);
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "1.0");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(200);
        sword.set(DataComponents.REPAIR_COST, 4);
        AnvilMenu h = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(h, sword, new ItemStack(Items.DIAMOND));
        h.createResult();
        ETTestHelper.assertTrue(helper, h.getCost() == baseCost,
            "PriorWorkFree should remove the prior-work penalty (base=" + baseCost + " got=" + h.getCost() + ")");
        ETTestHelper.assertFalse(helper, h.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(),
            "PriorWorkCheaper repair should produce an output");
        int rc = h.getSlot(AnvilMenu.RESULT_SLOT).getItem().getOrDefault(DataComponents.REPAIR_COST, -1);
        ETTestHelper.assertTrue(helper, rc == 5,
            "PriorWorkCheaper should stamp REPAIR_COST=round(1.0*4+1)=5 (got " + rc + ")");
        helper.succeed();
    }
}
