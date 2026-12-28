package com.adibarra.enchanttweaker.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.test.TestContext;
import net.minecraft.world.GameMode;

import com.adibarra.enchanttweaker.ETConfigSchema;

public class PriorWorkGameTest implements ETGameTest {

    @GameTest
    public void priorWorkFreeEnabled(TestContext helper) {
        ETTestHelper.setFeature("prior_work_free", true);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack swordNoPenalty = new ItemStack(Items.DIAMOND_SWORD);
        swordNoPenalty.setDamage(50);
        ItemStack swordWithPenalty = swordNoPenalty.copy();
        swordWithPenalty.set(DataComponentTypes.REPAIR_COST, 4);
        AnvilScreenHandler base = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(base, swordNoPenalty, new ItemStack(Items.DIAMOND));
        base.updateResult();
        int baseCost = base.getLevelCost();
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, swordWithPenalty, new ItemStack(Items.DIAMOND));
        handler.updateResult();
        int penaltyCost = handler.getLevelCost();
        ETTestHelper.assertTrue(helper, penaltyCost == baseCost,
            "Prior work cost should be removed when enabled (base=" + baseCost + " got=" + penaltyCost + ")");
        helper.complete();
    }

    @GameTest
    public void priorWorkFreeDisabled(TestContext helper) {
        ETTestHelper.setFeature("prior_work_free", false);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack swordNoPenalty = new ItemStack(Items.DIAMOND_SWORD);
        swordNoPenalty.setDamage(50);
        ItemStack swordWithPenalty = swordNoPenalty.copy();
        swordWithPenalty.set(DataComponentTypes.REPAIR_COST, 4);
        AnvilScreenHandler base = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(base, swordNoPenalty, new ItemStack(Items.DIAMOND));
        base.updateResult();
        int baseCost = base.getLevelCost();
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, swordWithPenalty, new ItemStack(Items.DIAMOND));
        handler.updateResult();
        int penaltyCost = handler.getLevelCost();
        ETTestHelper.assertTrue(helper, penaltyCost > baseCost,
            "Prior work cost should be included when disabled (base=" + baseCost + " got=" + penaltyCost + ")");
        helper.complete();
    }

    @GameTest
    public void priorWorkCheaperEnabled(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "1.0");
        int result = ETTestHelper.getNextAnvilCost(4);
        ETTestHelper.assertTrue(helper, result == 5,
            "getNextCost(4) with multiplier 1.0 should be 5 (got " + result + ")");
        helper.complete();
    }

    @GameTest
    public void priorWorkCheaperDisabled(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", false);
        int result = ETTestHelper.getNextAnvilCost(4);
        ETTestHelper.assertTrue(helper, result == 9,
            "getNextCost(4) should be vanilla 9 when disabled (got " + result + ")");
        helper.complete();
    }

    @GameTest
    public void priorWorkCheaperZeroMultiplier(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "0.0");
        int result = ETTestHelper.getNextAnvilCost(4);
        ETTestHelper.assertTrue(helper, result == 1,
            "getNextCost(4) with multiplier 0.0 should be 1 (got " + result + ")");
        helper.complete();
    }

    @GameTest
    public void priorWorkCheaperHighMultiplier(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "3.0");
        int result = ETTestHelper.getNextAnvilCost(4);
        ETTestHelper.assertTrue(helper, result == 13,
            "getNextCost(4) with multiplier 3.0 should be 13 (got " + result + ")");
        helper.complete();
    }

    @GameTest
    public void priorWorkCheaperNegativeMultiplier(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "-1.0");
        int result = ETTestHelper.getNextAnvilCost(4);
        ETTestHelper.assertTrue(helper, result == 1,
            "getNextCost(4) with multiplier -1.0 should clamp to 1 (got " + result + ")");
        helper.complete();
    }

    @GameTest
    public void priorWorkCheaperOutputRepairCostEnabled(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "1.0");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(200);
        sword.set(DataComponentTypes.REPAIR_COST, 4);
        ItemStack out = ETTestHelper.anvilOutput(helper, sword, new ItemStack(Items.DIAMOND));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Repair output should be present");
        int rc = out.getOrDefault(DataComponentTypes.REPAIR_COST, -1);
        ETTestHelper.assertTrue(helper, rc == 5, "Output REPAIR_COST should be round(1.0*4+1)=5 (got " + rc + ")");
        helper.complete();
    }

    @GameTest
    public void priorWorkCheaperOutputRepairCostDisabled(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", false);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(200);
        sword.set(DataComponentTypes.REPAIR_COST, 4);
        ItemStack out = ETTestHelper.anvilOutput(helper, sword, new ItemStack(Items.DIAMOND));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Repair output should be present");
        int rc = out.getOrDefault(DataComponentTypes.REPAIR_COST, -1);
        ETTestHelper.assertTrue(helper, rc == 9,
            "Vanilla output REPAIR_COST should be getNextCost(4)=9 (got " + rc + ")");
        helper.complete();
    }

    @GameTest
    public void priorWorkCheaperOutputRepairCostNonNegative(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "600000000");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(200);
        sword.set(DataComponentTypes.REPAIR_COST, 4);
        ItemStack out = ETTestHelper.anvilOutput(helper, sword, new ItemStack(Items.DIAMOND));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Repair output should be present");
        int rc = out.getOrDefault(DataComponentTypes.REPAIR_COST, -1);
        ETTestHelper.assertTrue(helper, rc >= 0, "Stamped REPAIR_COST must never be negative (got " + rc + ")");
        ETTestHelper.assertTrue(helper, rc == Integer.MAX_VALUE,
            "A huge multiplier should clamp REPAIR_COST to Integer.MAX_VALUE (got " + rc + ")");
        helper.complete();
    }

    @GameTest
    public void priorWorkCheaperNonNumericMultiplier(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", ETConfigSchema.defaultOf("pw_cost_multiplier"));
        int configuredDefault = ETTestHelper.getNextAnvilCost(4);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "abc");
        ETTestHelper.assertTrue(helper, ETTestHelper.getNextAnvilCost(4) == configuredDefault,
            "malformed input must use the same behavior as the documented default");
        helper.complete();
    }

    @GameTest
    public void priorWorkFreeCombineBothSlots(TestContext helper) {
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ETTestHelper.setFeature("prior_work_free", false);
        int fullCost;
        {
            ItemStack a = new ItemStack(Items.DIAMOND_SWORD);
            a.setDamage(500);
            a.set(DataComponentTypes.REPAIR_COST, 4);
            ItemStack b = new ItemStack(Items.DIAMOND_SWORD);
            b.set(DataComponentTypes.REPAIR_COST, 8);
            AnvilScreenHandler h = new AnvilScreenHandler(0, player.getInventory());
            ETTestHelper.setAnvilInputs(h, a, b);
            h.updateResult();
            fullCost = h.getLevelCost();
        }
        ETTestHelper.setFeature("prior_work_free", true);
        ETTestHelper.assertTrue(helper, fullCost > 12,
            "Baseline combine cost should exceed the 12-level prior-work penalty (got " + fullCost + ")");
        ItemStack a = new ItemStack(Items.DIAMOND_SWORD);
        a.setDamage(500);
        a.set(DataComponentTypes.REPAIR_COST, 4);
        ItemStack b = new ItemStack(Items.DIAMOND_SWORD);
        b.set(DataComponentTypes.REPAIR_COST, 8);
        AnvilScreenHandler h = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(h, a, b);
        h.updateResult();
        ETTestHelper.assertTrue(helper, h.getLevelCost() == fullCost - 12,
            "PriorWorkFree should subtract BOTH slots' REPAIR_COST (4+8=12): expected " + (fullCost - 12) + " got "
                + h.getLevelCost());
        helper.complete();
    }

    @GameTest
    public void priorWorkFreeRestoresHighPenaltyOutput(TestContext helper) {
        ETTestHelper.setFeature("prior_work_free", true);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack first = new ItemStack(Items.DIAMOND_SWORD);
        first.setDamage(500);
        first.set(DataComponentTypes.REPAIR_COST, 31);
        ItemStack second = new ItemStack(Items.DIAMOND_SWORD);
        second.setDamage(500);
        second.set(DataComponentTypes.REPAIR_COST, 31);
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, first, second);
        handler.updateResult();

        ETTestHelper.assertFalse(helper, handler.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "Removing the prior-work penalty before vanilla's threshold must keep a valid output");
        ETTestHelper.assertTrue(helper, handler.getLevelCost() < 40,
            "The repaired operation should no longer be too expensive (got " + handler.getLevelCost() + ")");
        helper.complete();
    }

    @GameTest
    public void priorWorkFreeRenameFallThrough(TestContext helper) {
        ETTestHelper.setFeature("cheap_names", false);
        ETTestHelper.setFeature("prior_work_free", true);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponentTypes.REPAIR_COST, 4);
        AnvilScreenHandler h = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(h, sword, ItemStack.EMPTY);
        ETTestHelper.setAnvilNewName(h, "X");
        h.updateResult();
        ETTestHelper.assertFalse(helper, h.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "PriorWorkFree rename must produce an output");
        ETTestHelper.assertTrue(helper, h.getLevelCost() == 1,
            "Pure rename with prior_work_free (cheap_names off) should be 5-4=1 (got " + h.getLevelCost() + ")");

        ETTestHelper.setFeature("prior_work_free", false);
        ItemStack sword2 = new ItemStack(Items.DIAMOND_SWORD);
        sword2.set(DataComponentTypes.REPAIR_COST, 4);
        AnvilScreenHandler h2 = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(h2, sword2, ItemStack.EMPTY);
        ETTestHelper.setAnvilNewName(h2, "X");
        h2.updateResult();
        ETTestHelper.assertFalse(helper, h2.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "Vanilla rename must produce an output");
        ETTestHelper.assertTrue(helper, h2.getLevelCost() == 5,
            "With prior_work_free off the penalty stays: 4+1=5 (got " + h2.getLevelCost() + ")");
        helper.complete();
    }

    @GameTest
    public void priorWorkCheaperFractionalRounding(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "0.5");
        ItemStack sword3 = new ItemStack(Items.DIAMOND_SWORD);
        sword3.setDamage(200);
        sword3.set(DataComponentTypes.REPAIR_COST, 3);
        ItemStack out3 = ETTestHelper.anvilOutput(helper, sword3, new ItemStack(Items.DIAMOND));
        ETTestHelper.assertFalse(helper, out3.isEmpty(), "Fractional rounding repair should produce an output");
        int rc3 = out3.getOrDefault(DataComponentTypes.REPAIR_COST, -1);
        ETTestHelper.assertTrue(helper, rc3 == 3,
            "round(0.5*3+1)=round(2.5) must be 3 (half-up), not 2 (got " + rc3 + ")");

        ItemStack sword1 = new ItemStack(Items.DIAMOND_SWORD);
        sword1.setDamage(200);
        sword1.set(DataComponentTypes.REPAIR_COST, 1);
        ItemStack out1 = ETTestHelper.anvilOutput(helper, sword1, new ItemStack(Items.DIAMOND));
        ETTestHelper.assertFalse(helper, out1.isEmpty(), "Second fractional rounding repair should produce an output");
        int rc1 = out1.getOrDefault(DataComponentTypes.REPAIR_COST, -1);
        ETTestHelper.assertTrue(helper, rc1 == 2, "round(0.5*1+1)=round(1.5) must be 2 (got " + rc1 + ")");
        helper.complete();
    }

    @GameTest
    public void priorWorkFreeCheapNamesCombineStillReduced(TestContext helper) {
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ETTestHelper.setFeature("cheap_names", true);
        ETTestHelper.setFeature("prior_work_free", false);
        int fullCost;
        {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.setDamage(500);
            sword.set(DataComponentTypes.REPAIR_COST, 8);
            AnvilScreenHandler h = new AnvilScreenHandler(0, player.getInventory());
            ETTestHelper.setAnvilInputs(h, sword, new ItemStack(Items.DIAMOND));
            h.updateResult();
            fullCost = h.getLevelCost();
        }
        ETTestHelper.setFeature("prior_work_free", true);
        ETTestHelper.assertTrue(helper, fullCost > 8,
            "Baseline combine cost should exceed the 8-level prior-work penalty (got " + fullCost + ")");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(500);
        sword.set(DataComponentTypes.REPAIR_COST, 8);
        AnvilScreenHandler h = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(h, sword, new ItemStack(Items.DIAMOND));
        h.updateResult();
        ETTestHelper.assertTrue(helper, h.getLevelCost() == fullCost - 8,
            "On a combine, PriorWorkFree must still subtract the penalty even with cheap_names on: expected "
                + (fullCost - 8) + " got " + h.getLevelCost());
        helper.complete();
    }

    @GameTest
    public void priorWorkCheaperAndFreeCompose(TestContext helper) {
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ETTestHelper.setFeature("prior_work_free", false);
        ETTestHelper.setFeature("prior_work_cheaper", false);
        int baseCost;
        {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.setDamage(200);
            AnvilScreenHandler h = new AnvilScreenHandler(0, player.getInventory());
            ETTestHelper.setAnvilInputs(h, sword, new ItemStack(Items.DIAMOND));
            h.updateResult();
            baseCost = h.getLevelCost();
        }
        ETTestHelper.setFeature("prior_work_free", true);
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "1.0");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(200);
        sword.set(DataComponentTypes.REPAIR_COST, 4);
        AnvilScreenHandler h = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(h, sword, new ItemStack(Items.DIAMOND));
        h.updateResult();
        ETTestHelper.assertTrue(helper, h.getLevelCost() == baseCost,
            "PriorWorkFree should remove the prior-work penalty (base=" + baseCost + " got=" + h.getLevelCost() + ")");
        ETTestHelper.assertFalse(helper, h.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "PriorWorkCheaper repair should produce an output");
        int rc = h.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().getOrDefault(DataComponentTypes.REPAIR_COST, -1);
        ETTestHelper.assertTrue(helper, rc == 5,
            "PriorWorkCheaper should stamp REPAIR_COST=round(1.0*4+1)=5 (got " + rc + ")");
        helper.complete();
    }
}
