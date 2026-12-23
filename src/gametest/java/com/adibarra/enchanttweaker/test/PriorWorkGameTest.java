package com.adibarra.enchanttweaker.test;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.world.GameMode;

import com.adibarra.enchanttweaker.ETConfigSchema;

public class PriorWorkGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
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
        helper.assertTrue(penaltyCost == baseCost,
            "Prior work cost should be removed when enabled (base=" + baseCost + " got=" + penaltyCost + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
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
        helper.assertTrue(penaltyCost > baseCost,
            "Prior work cost should be included when disabled (base=" + baseCost + " got=" + penaltyCost + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void priorWorkCheaperEnabled(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "1.0");
        int result = ETTestHelper.getNextAnvilCost(4);
        helper.assertTrue(result == 5, "getNextCost(4) with multiplier 1.0 should be 5 (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void priorWorkCheaperDisabled(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", false);
        int result = ETTestHelper.getNextAnvilCost(4);
        helper.assertTrue(result == 9, "getNextCost(4) should be vanilla 9 when disabled (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void priorWorkCheaperZeroMultiplier(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "0.0");
        int result = ETTestHelper.getNextAnvilCost(4);
        helper.assertTrue(result == 1, "getNextCost(4) with multiplier 0.0 should be 1 (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void priorWorkCheaperHighMultiplier(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "3.0");
        int result = ETTestHelper.getNextAnvilCost(4);
        helper.assertTrue(result == 13, "getNextCost(4) with multiplier 3.0 should be 13 (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void priorWorkCheaperNegativeMultiplier(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "-1.0");
        int result = ETTestHelper.getNextAnvilCost(4);
        helper.assertTrue(result == 1, "getNextCost(4) with multiplier -1.0 should clamp to 1 (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void priorWorkCheaperOutputRepairCostEnabled(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "1.0");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(200);
        sword.set(DataComponentTypes.REPAIR_COST, 4);
        ItemStack out = ETTestHelper.anvilOutput(helper, sword, new ItemStack(Items.DIAMOND));
        helper.assertFalse(out.isEmpty(), "Repair output should be present");
        int rc = out.getOrDefault(DataComponentTypes.REPAIR_COST, -1);
        helper.assertTrue(rc == 5, "Output REPAIR_COST should be round(1.0*4+1)=5 (got " + rc + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void priorWorkCheaperOutputRepairCostDisabled(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", false);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(200);
        sword.set(DataComponentTypes.REPAIR_COST, 4);
        ItemStack out = ETTestHelper.anvilOutput(helper, sword, new ItemStack(Items.DIAMOND));
        helper.assertFalse(out.isEmpty(), "Repair output should be present");
        int rc = out.getOrDefault(DataComponentTypes.REPAIR_COST, -1);
        helper.assertTrue(rc == 9, "Vanilla output REPAIR_COST should be getNextCost(4)=9 (got " + rc + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void priorWorkCheaperOutputRepairCostNonNegative(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "600000000");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(200);
        sword.set(DataComponentTypes.REPAIR_COST, 4);
        ItemStack out = ETTestHelper.anvilOutput(helper, sword, new ItemStack(Items.DIAMOND));
        helper.assertFalse(out.isEmpty(), "Repair output should be present");
        int rc = out.getOrDefault(DataComponentTypes.REPAIR_COST, -1);
        helper.assertTrue(rc >= 0, "Stamped REPAIR_COST must never be negative (got " + rc + ")");
        helper.assertTrue(rc == Integer.MAX_VALUE,
            "A huge multiplier should clamp REPAIR_COST to Integer.MAX_VALUE (got " + rc + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void priorWorkCheaperNonNumericMultiplier(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", ETConfigSchema.defaultOf("pw_cost_multiplier"));
        int configuredDefault = ETTestHelper.getNextAnvilCost(4);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "abc");
        helper.assertTrue(ETTestHelper.getNextAnvilCost(4) == configuredDefault,
            "malformed input must use the same behavior as the documented default");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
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
        helper.assertTrue(fullCost > 12,
            "Baseline combine cost should exceed the 12-level prior-work penalty (got " + fullCost + ")");
        ItemStack a = new ItemStack(Items.DIAMOND_SWORD);
        a.setDamage(500);
        a.set(DataComponentTypes.REPAIR_COST, 4);
        ItemStack b = new ItemStack(Items.DIAMOND_SWORD);
        b.set(DataComponentTypes.REPAIR_COST, 8);
        AnvilScreenHandler h = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(h, a, b);
        h.updateResult();
        helper.assertTrue(h.getLevelCost() == fullCost - 12,
            "PriorWorkFree should subtract BOTH slots' REPAIR_COST (4+8=12): expected " + (fullCost - 12) + " got "
                + h.getLevelCost());
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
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

        helper.assertFalse(handler.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "Removing the prior-work penalty before vanilla's threshold must keep a valid output");
        helper.assertTrue(handler.getLevelCost() < 40,
            "The repaired operation should no longer be too expensive (got " + handler.getLevelCost() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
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
        helper.assertFalse(h.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "PriorWorkFree rename must produce an output");
        helper.assertTrue(h.getLevelCost() == 1,
            "Pure rename with prior_work_free (cheap_names off) should be 5-4=1 (got " + h.getLevelCost() + ")");

        ETTestHelper.setFeature("prior_work_free", false);
        ItemStack sword2 = new ItemStack(Items.DIAMOND_SWORD);
        sword2.set(DataComponentTypes.REPAIR_COST, 4);
        AnvilScreenHandler h2 = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(h2, sword2, ItemStack.EMPTY);
        ETTestHelper.setAnvilNewName(h2, "X");
        h2.updateResult();
        helper.assertFalse(h2.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "Vanilla rename must produce an output");
        helper.assertTrue(h2.getLevelCost() == 5,
            "With prior_work_free off the penalty stays: 4+1=5 (got " + h2.getLevelCost() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void priorWorkCheaperFractionalRounding(TestContext helper) {
        ETTestHelper.setFeature("prior_work_cheaper", true);
        ETTestHelper.setConfigValue("pw_cost_multiplier", "0.5");
        ItemStack sword3 = new ItemStack(Items.DIAMOND_SWORD);
        sword3.setDamage(200);
        sword3.set(DataComponentTypes.REPAIR_COST, 3);
        ItemStack out3 = ETTestHelper.anvilOutput(helper, sword3, new ItemStack(Items.DIAMOND));
        helper.assertFalse(out3.isEmpty(), "Fractional rounding repair should produce an output");
        int rc3 = out3.getOrDefault(DataComponentTypes.REPAIR_COST, -1);
        helper.assertTrue(rc3 == 3, "round(0.5*3+1)=round(2.5) must be 3 (half-up), not 2 (got " + rc3 + ")");

        ItemStack sword1 = new ItemStack(Items.DIAMOND_SWORD);
        sword1.setDamage(200);
        sword1.set(DataComponentTypes.REPAIR_COST, 1);
        ItemStack out1 = ETTestHelper.anvilOutput(helper, sword1, new ItemStack(Items.DIAMOND));
        helper.assertFalse(out1.isEmpty(), "Second fractional rounding repair should produce an output");
        int rc1 = out1.getOrDefault(DataComponentTypes.REPAIR_COST, -1);
        helper.assertTrue(rc1 == 2, "round(0.5*1+1)=round(1.5) must be 2 (got " + rc1 + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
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
        helper.assertTrue(fullCost > 8,
            "Baseline combine cost should exceed the 8-level prior-work penalty (got " + fullCost + ")");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(500);
        sword.set(DataComponentTypes.REPAIR_COST, 8);
        AnvilScreenHandler h = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(h, sword, new ItemStack(Items.DIAMOND));
        h.updateResult();
        helper.assertTrue(h.getLevelCost() == fullCost - 8,
            "On a combine, PriorWorkFree must still subtract the penalty even with cheap_names on: expected "
                + (fullCost - 8) + " got " + h.getLevelCost());
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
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
        helper.assertTrue(h.getLevelCost() == baseCost,
            "PriorWorkFree should remove the prior-work penalty (base=" + baseCost + " got=" + h.getLevelCost() + ")");
        helper.assertFalse(h.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "PriorWorkCheaper repair should produce an output");
        int rc = h.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().getOrDefault(DataComponentTypes.REPAIR_COST, -1);
        helper.assertTrue(rc == 5, "PriorWorkCheaper should stamp REPAIR_COST=round(1.0*4+1)=5 (got " + rc + ")");
        helper.complete();
    }
}
