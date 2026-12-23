package com.adibarra.enchanttweaker.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;

public class CheapNamesGameTest implements ETGameTest {

    @GameTest
    public void cheapNamesEmptyOperationStaysEmpty(TestContext helper) {
        ETTestHelper.setFeature("cheap_names", true);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponentTypes.REPAIR_COST, 10);
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, ItemStack.EMPTY);
        handler.updateResult();
        ETTestHelper.assertTrue(helper, handler.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "CheapNames must not create a result when no rename or second input was supplied");
        ETTestHelper.assertTrue(helper, handler.getLevelCost() == 0,
            "CheapNames must not rewrite the vanilla cost of an empty operation (got " + handler.getLevelCost() + ")");
        helper.complete();
    }

    @GameTest
    public void cheapNamesWithMaterial(TestContext helper) {
        ETTestHelper.setFeature("cheap_names", true);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(100);
        sword.set(DataComponentTypes.REPAIR_COST, 10);
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        ETTestHelper.setAnvilNewName(handler, "Test Sword");
        handler.updateResult();
        ETTestHelper.assertFalse(helper, handler.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "CheapNames repair-and-rename must produce an output");
        ETTestHelper.assertTrue(helper, handler.getLevelCost() > 1,
            "CheapNames should NOT force cost to 1 when slot 1 has material (got " + handler.getLevelCost() + ")");
        helper.complete();
    }

    @GameTest
    public void cheapNamesPriorWorkFreeRenameStaysOne(TestContext helper) {
        ETTestHelper.setFeature("cheap_names", true);
        ETTestHelper.setFeature("prior_work_free", true);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponentTypes.REPAIR_COST, 4);
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, ItemStack.EMPTY);
        ETTestHelper.setAnvilNewName(handler, "Renamed Sword");
        handler.updateResult();
        ETTestHelper.assertFalse(helper, handler.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "CheapNames and PriorWorkFree rename must produce an output");
        ETTestHelper.assertTrue(helper, handler.getLevelCost() == 1,
            "Pure rename with cheap_names + prior_work_free both enabled should cost exactly 1 (got "
                + handler.getLevelCost() + ")");
        helper.complete();
    }

    @GameTest
    public void cheapNamesRealTakeOutput(TestContext helper) {
        ETTestHelper.setFeature("cheap_names", true);
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.ANVIL.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        player.addExperienceLevels(5);
        ScreenHandlerContext ctx = ScreenHandlerContext.create(world, absPos);
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory(), ctx);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponentTypes.REPAIR_COST, 10);
        ETTestHelper.setAnvilInputs(handler, sword, ItemStack.EMPTY);
        boolean changed = handler.setNewItemName("Foo");
        handler.updateResult();
        ETTestHelper.assertTrue(helper, changed, "setNewItemName should report a change");
        ETTestHelper.assertTrue(helper, handler.getLevelCost() == 1,
            "CheapNames pure rename should cost 1 (got " + handler.getLevelCost() + ")");
        ItemStack out = handler.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack();
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Renamed output should be present");
        Text name = out.get(DataComponentTypes.CUSTOM_NAME);
        ETTestHelper.assertTrue(helper, name != null && name.getString().equals("Foo"),
            "Output should be renamed to Foo (got " + (name == null ? "null" : name.getString()) + ")");
        handler.onSlotClick(AnvilScreenHandler.OUTPUT_ID, 0, SlotActionType.PICKUP, player);
        ETTestHelper.assertTrue(helper,
            handler.getCursorStack().isOf(Items.DIAMOND_SWORD)
                && "Foo".equals(handler.getCursorStack().getName().getString()) && player.getInventory().isEmpty(),
            "A 5-level player must receive exactly one renamed sword on the cursor");
        ETTestHelper.assertTrue(helper, player.experienceLevel == 4,
            "Taking a 1-level rename should leave the player at level 4 (got " + player.experienceLevel + ")");
        ETTestHelper.assertTrue(helper, handler.getSlot(AnvilScreenHandler.INPUT_1_ID).getStack().isEmpty(),
            "Input slot 0 should be empty after taking the renamed item");
        helper.complete();
    }

    @GameTest
    public void cheapNamesVanillaCannotTake(TestContext helper) {
        ETTestHelper.setFeature("cheap_names", false);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        player.addExperienceLevels(5);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponentTypes.REPAIR_COST, 10);
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, ItemStack.EMPTY);
        ETTestHelper.setAnvilNewName(handler, "Foo");
        handler.updateResult();
        ETTestHelper.assertTrue(helper, handler.getLevelCost() == 11,
            "Vanilla rename with REPAIR_COST=10 should cost 11 (got " + handler.getLevelCost() + ")");
        handler.onSlotClick(AnvilScreenHandler.OUTPUT_ID, 0, SlotActionType.PICKUP, player);
        ETTestHelper.assertTrue(helper, handler.getCursorStack().isEmpty() && player.getInventory().isEmpty(),
            "An unaffordable ordinary pickup must not deliver the renamed sword");
        ETTestHelper.assertTrue(helper, handler.quickMove(player, AnvilScreenHandler.OUTPUT_ID).isEmpty(),
            "An unaffordable direct quick move must not bypass experience admission");
        ETTestHelper.assertTrue(helper,
            ItemStack.areEqual(sword, handler.getSlot(AnvilScreenHandler.INPUT_1_ID).getStack())
                && player.experienceLevel == 5,
            "Rejected transfers must preserve the input sword and all five experience levels");
        helper.complete();
    }

    @GameTest
    public void cheapNamesClearNameRemovesCustomName(TestContext helper) {
        ETTestHelper.setFeature("cheap_names", true);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Old"));
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, ItemStack.EMPTY);
        ETTestHelper.setAnvilNewName(handler, "");
        handler.updateResult();
        ETTestHelper.assertTrue(helper, handler.getLevelCost() == 1,
            "CheapNames should force a clear-name to cost 1 (got " + handler.getLevelCost() + ")");
        ItemStack out = handler.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack();
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Clearing a name must still produce an output");
        ETTestHelper.assertFalse(helper, out.contains(DataComponentTypes.CUSTOM_NAME),
            "Clearing the name should leave the output without a CUSTOM_NAME");
        helper.complete();
    }
}
