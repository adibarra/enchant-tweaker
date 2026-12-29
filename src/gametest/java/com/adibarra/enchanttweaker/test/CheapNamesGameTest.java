package com.adibarra.enchanttweaker.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public class CheapNamesGameTest implements ETGameTest {

    @GameTest
    public void cheapNamesEmptyOperationStaysEmpty(GameTestHelper helper) {
        ETTestHelper.setFeature("cheap_names", true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponents.REPAIR_COST, 10);
        AnvilMenu handler = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, ItemStack.EMPTY);
        handler.createResult();
        ETTestHelper.assertTrue(helper, handler.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(),
            "CheapNames must not create a result when no rename or second input was supplied");
        ETTestHelper.assertTrue(helper, handler.getCost() == 0,
            "CheapNames must not rewrite the vanilla cost of an empty operation (got " + handler.getCost() + ")");
        helper.succeed();
    }

    @GameTest
    public void cheapNamesWithMaterial(GameTestHelper helper) {
        ETTestHelper.setFeature("cheap_names", true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(100);
        sword.set(DataComponents.REPAIR_COST, 10);
        AnvilMenu handler = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        ETTestHelper.setAnvilNewName(handler, "Test Sword");
        handler.createResult();
        ETTestHelper.assertFalse(helper, handler.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(),
            "CheapNames repair-and-rename must produce an output");
        ETTestHelper.assertTrue(helper, handler.getCost() > 1,
            "CheapNames should NOT force cost to 1 when slot 1 has material (got " + handler.getCost() + ")");
        helper.succeed();
    }

    @GameTest
    public void cheapNamesPriorWorkFreeRenameStaysOne(GameTestHelper helper) {
        ETTestHelper.setFeature("cheap_names", true);
        ETTestHelper.setFeature("prior_work_free", true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponents.REPAIR_COST, 4);
        AnvilMenu handler = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, ItemStack.EMPTY);
        ETTestHelper.setAnvilNewName(handler, "Renamed Sword");
        handler.createResult();
        ETTestHelper.assertFalse(helper, handler.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(),
            "CheapNames and PriorWorkFree rename must produce an output");
        ETTestHelper.assertTrue(helper, handler.getCost() == 1,
            "Pure rename with cheap_names + prior_work_free both enabled should cost exactly 1 (got "
                + handler.getCost() + ")");
        helper.succeed();
    }

    @GameTest
    public void cheapNamesRealTakeOutput(GameTestHelper helper) {
        ETTestHelper.setFeature("cheap_names", true);
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.ANVIL.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.giveExperienceLevels(5);
        ContainerLevelAccess ctx = ContainerLevelAccess.create(world, absPos);
        AnvilMenu handler = new AnvilMenu(0, player.getInventory(), ctx);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponents.REPAIR_COST, 10);
        ETTestHelper.setAnvilInputs(handler, sword, ItemStack.EMPTY);
        boolean changed = handler.setItemName("Foo");
        handler.createResult();
        ETTestHelper.assertTrue(helper, changed, "setNewItemName should report a change");
        ETTestHelper.assertTrue(helper, handler.getCost() == 1,
            "CheapNames pure rename should cost 1 (got " + handler.getCost() + ")");
        ItemStack out = handler.getSlot(AnvilMenu.RESULT_SLOT).getItem();
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Renamed output should be present");
        Component name = out.get(DataComponents.CUSTOM_NAME);
        ETTestHelper.assertTrue(helper, name != null && name.getString().equals("Foo"),
            "Output should be renamed to Foo (got " + (name == null ? "null" : name.getString()) + ")");
        handler.clicked(AnvilMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
        ETTestHelper.assertTrue(helper,
            handler.getCarried().is(Items.DIAMOND_SWORD)
                && "Foo".equals(handler.getCarried().getHoverName().getString()) && player.getInventory().isEmpty(),
            "A 5-level player must receive exactly one renamed sword on the cursor");
        ETTestHelper.assertTrue(helper, player.experienceLevel == 4,
            "Taking a 1-level rename should leave the player at level 4 (got " + player.experienceLevel + ")");
        ETTestHelper.assertTrue(helper, handler.getSlot(AnvilMenu.INPUT_SLOT).getItem().isEmpty(),
            "Input slot 0 should be empty after taking the renamed item");
        helper.succeed();
    }

    @GameTest
    public void cheapNamesVanillaCannotTake(GameTestHelper helper) {
        ETTestHelper.setFeature("cheap_names", false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.giveExperienceLevels(5);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponents.REPAIR_COST, 10);
        AnvilMenu handler = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, ItemStack.EMPTY);
        ETTestHelper.setAnvilNewName(handler, "Foo");
        handler.createResult();
        ETTestHelper.assertTrue(helper, handler.getCost() == 11,
            "Vanilla rename with REPAIR_COST=10 should cost 11 (got " + handler.getCost() + ")");
        handler.clicked(AnvilMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
        ETTestHelper.assertTrue(helper, handler.getCarried().isEmpty() && player.getInventory().isEmpty(),
            "An unaffordable ordinary pickup must not deliver the renamed sword");
        ETTestHelper.assertTrue(helper, handler.quickMoveStack(player, AnvilMenu.RESULT_SLOT).isEmpty(),
            "An unaffordable direct quick move must not bypass experience admission");
        ETTestHelper.assertTrue(helper,
            ItemStack.matches(sword, handler.getSlot(AnvilMenu.INPUT_SLOT).getItem()) && player.experienceLevel == 5,
            "Rejected transfers must preserve the input sword and all five experience levels");
        helper.succeed();
    }

    @GameTest
    public void cheapNamesClearNameRemovesCustomName(GameTestHelper helper) {
        ETTestHelper.setFeature("cheap_names", true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponents.CUSTOM_NAME, Component.literal("Old"));
        AnvilMenu handler = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, ItemStack.EMPTY);
        ETTestHelper.setAnvilNewName(handler, "");
        handler.createResult();
        ETTestHelper.assertTrue(helper, handler.getCost() == 1,
            "CheapNames should force a clear-name to cost 1 (got " + handler.getCost() + ")");
        ItemStack out = handler.getSlot(AnvilMenu.RESULT_SLOT).getItem();
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Clearing a name must still produce an output");
        ETTestHelper.assertFalse(helper, out.has(DataComponents.CUSTOM_NAME),
            "Clearing the name should leave the output without a CUSTOM_NAME");
        helper.succeed();
    }
}
