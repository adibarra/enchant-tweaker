package com.adibarra.enchanttweaker.test;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class AnvilRepairGameTest implements ETGameTest {

    @GameTest
    public void anvilRepairDamagedToChipped(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        BlockState damaged = Blocks.DAMAGED_ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, Direction.NORTH);
        helper.setBlock(anvilPos, damaged);
        BlockPos absPos = helper.absolutePos(anvilPos);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 9));
        ETTestHelper.assertTrue(helper, player.isShiftKeyDown(),
            "repair player must be sneaking for the positive path");
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);
        InteractionResult result = player.gameMode.useItemOn(player, world, player.getMainHandItem(),
            InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, result == InteractionResult.SUCCESS,
            "Repair interaction should return SUCCESS (got " + result + ")");
        BlockState after = world.getBlockState(absPos);
        ETTestHelper.assertTrue(helper, after.is(Blocks.CHIPPED_ANVIL),
            "Damaged anvil should become chipped after repair (got " + after + ")");
        ETTestHelper.assertTrue(helper, after.getValue(AnvilBlock.FACING) == Direction.NORTH,
            "Facing direction should be preserved after repair");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 0,
            "Should consume 9 iron ingots (got " + player.getMainHandItem().getCount() + " remaining)");
        helper.succeed();
    }

    @GameTest
    public void anvilRepairChippedToPristine(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        BlockState chipped = Blocks.CHIPPED_ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, Direction.EAST);
        helper.setBlock(anvilPos, chipped);
        BlockPos absPos = helper.absolutePos(anvilPos);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_BLOCK, 1));
        ETTestHelper.assertTrue(helper, player.isShiftKeyDown(),
            "repair player must be sneaking for the positive path");
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);
        InteractionResult result = player.gameMode.useItemOn(player, world, player.getMainHandItem(),
            InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, result == InteractionResult.SUCCESS,
            "Repair interaction should return SUCCESS (got " + result + ")");
        BlockState after = world.getBlockState(absPos);
        ETTestHelper.assertTrue(helper, after.is(Blocks.ANVIL),
            "Chipped anvil should become pristine after repair (got " + after + ")");
        ETTestHelper.assertTrue(helper, after.getValue(AnvilBlock.FACING) == Direction.EAST,
            "Facing direction should be preserved after repair");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().isEmpty(), "Should consume 1 iron block");
        ETTestHelper.assertFalse(helper, world.getBlockState(absPos.above()).is(Blocks.IRON_BLOCK),
            "Iron block should not be placed when repairing");
        helper.succeed();
    }

    @GameTest
    public void anvilRepairPristineNoop(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.ANVIL.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 9));
        ETTestHelper.assertTrue(helper, player.isShiftKeyDown(),
            "repair player must be sneaking for the positive path");
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);
        player.gameMode.useItemOn(player, world, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.ANVIL),
            "Pristine anvil should remain unchanged");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 9,
            "No iron should be consumed on pristine anvil");
        helper.succeed();
    }

    @GameTest
    public void anvilRepairDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", false);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.DAMAGED_ANVIL.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 9));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);
        player.gameMode.useItemOn(player, world, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.DAMAGED_ANVIL),
            "Damaged anvil should remain unchanged when feature is disabled");
        helper.succeed();
    }

    @GameTest
    public void anvilRepairNotSneaking(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.DAMAGED_ANVIL.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(false);
        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 9));
        ETTestHelper.assertFalse(helper, player.isShiftKeyDown(), "negative-path player must not be sneaking");
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);
        player.gameMode.useItemOn(player, world, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.DAMAGED_ANVIL),
            "Anvil should remain damaged when player is not sneaking");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 9,
            "No iron should be consumed when not sneaking (got " + player.getMainHandItem().getCount() + ")");
        helper.succeed();
    }

    @GameTest
    public void anvilRepairSpectatorGate(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.DAMAGED_ANVIL.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        Player player = helper.makeMockPlayer(GameType.SPECTATOR);
        player.setShiftKeyDown(true);
        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 9));
        ETTestHelper.assertTrue(helper, player.isSpectator(),
            "createMockPlayer(SPECTATOR) should report isSpectator()==true (validates the mock)");
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);
        InteractionResult result = UseBlockCallback.EVENT.invoker().interact(player, world, InteractionHand.MAIN_HAND,
            hit);
        ETTestHelper.assertTrue(helper, result == InteractionResult.PASS,
            "Spectator interaction must PASS (repair gated off) (got " + result + ")");
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.DAMAGED_ANVIL),
            "Spectator must not repair the anvil (should remain damaged)");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 9,
            "No iron should be consumed by a spectator (got " + player.getMainHandItem().getCount() + ")");
        helper.succeed();
    }

    @GameTest
    public void anvilRepairCreativeKeepsIron(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.DAMAGED_ANVIL.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        player.setShiftKeyDown(true);
        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 9));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);
        InteractionResult result = player.gameMode.useItemOn(player, world, player.getMainHandItem(),
            InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, result == InteractionResult.SUCCESS,
            "Creative repair interaction should return SUCCESS (got " + result + ")");
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.CHIPPED_ANVIL),
            "Damaged anvil should become chipped after creative repair");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 9,
            "Creative repair should NOT consume iron (got " + player.getMainHandItem().getCount() + ")");
        helper.succeed();
    }

    @GameTest
    public void anvilRepairIngotNonMultipleCost(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "8");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.DAMAGED_ANVIL.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 8));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);
        InteractionResult result = player.gameMode.useItemOn(player, world, player.getMainHandItem(),
            InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, result == InteractionResult.SUCCESS,
            "Ingot repair at cost 8 should return SUCCESS (got " + result + ")");
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.CHIPPED_ANVIL),
            "8 ingots at cost 8 should repair the damaged anvil to chipped");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 0,
            "Should consume all 8 ingots (got " + player.getMainHandItem().getCount() + " remaining)");
        helper.succeed();
    }

    @GameTest
    public void anvilRepairOffHandGate(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.DAMAGED_ANVIL.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.IRON_INGOT, 9));

        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);
        player.gameMode.useItemOn(player, world, player.getOffhandItem(), InteractionHand.OFF_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.DAMAGED_ANVIL),
            "Off-hand interaction must not repair the anvil");
        ETTestHelper.assertTrue(helper, player.getOffhandItem().getCount() == 9,
            "No iron should be consumed on an off-hand interaction (got " + player.getOffhandItem().getCount() + ")");
        helper.succeed();
    }

    @GameTest
    public void anvilRepairWrongItem(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.DAMAGED_ANVIL.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.DIAMOND, 5));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);
        player.gameMode.useItemOn(player, world, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.DAMAGED_ANVIL),
            "Anvil should remain damaged when holding the wrong item");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 5,
            "Wrong item should not be consumed (got " + player.getMainHandItem().getCount() + ")");
        helper.succeed();
    }

    @GameTest
    public void anvilRepairCostZeroDisablesBoth(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "0");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.DAMAGED_ANVIL.defaultBlockState());
        helper.setBlock(anvilPos.above(), Blocks.STONE.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);

        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 9));
        player.gameMode.useItemOn(player, world, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.DAMAGED_ANVIL),
            "Ingot repair should be disabled when anvil_repair_ingot_cost=0");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 9,
            "No ingots should be consumed when repair is disabled (got " + player.getMainHandItem().getCount() + ")");

        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_BLOCK, 2));
        player.gameMode.useItemOn(player, world, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.DAMAGED_ANVIL),
            "Block repair should be disabled when anvil_repair_ingot_cost=0");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 2,
            "No iron blocks should be consumed when repair is disabled (got " + player.getMainHandItem().getCount()
                + ")");
        helper.succeed();
    }

    @GameTest
    public void anvilRepairInsufficientIron(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.DAMAGED_ANVIL.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 5));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);
        player.gameMode.useItemOn(player, world, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.DAMAGED_ANVIL),
            "Anvil should remain damaged with insufficient iron (5 < cost 9)");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 5,
            "Partial iron amount should not be consumed (got " + player.getMainHandItem().getCount() + ")");
        helper.succeed();
    }

    @GameTest
    public void anvilRepairIngotExcessConsumesExact(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.DAMAGED_ANVIL.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 18));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);
        player.gameMode.useItemOn(player, world, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.CHIPPED_ANVIL),
            "Damaged anvil should become chipped after repair");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 9,
            "Should consume exactly 9 ingots and leave 9 (got " + player.getMainHandItem().getCount() + ")");
        helper.succeed();
    }

    @GameTest
    public void anvilRepairBlockMultipleConsumesExact(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "18");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        BlockState damaged = Blocks.DAMAGED_ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, Direction.SOUTH);
        helper.setBlock(anvilPos, damaged);
        BlockPos absPos = helper.absolutePos(anvilPos);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_BLOCK, 3));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);
        InteractionResult result = player.gameMode.useItemOn(player, world, player.getMainHandItem(),
            InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, result == InteractionResult.SUCCESS,
            "Repair interaction should return SUCCESS (got " + result + ")");
        BlockState after = world.getBlockState(absPos);
        ETTestHelper.assertTrue(helper, after.is(Blocks.CHIPPED_ANVIL),
            "Damaged anvil should become chipped after block repair (got " + after + ")");
        ETTestHelper.assertTrue(helper, after.getValue(AnvilBlock.FACING) == Direction.SOUTH,
            "Facing direction should be preserved after repair");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 1,
            "cost 18 should consume exactly 2 iron blocks and leave 1 (got " + player.getMainHandItem().getCount()
                + ")");
        ETTestHelper.assertFalse(helper, world.getBlockState(absPos.above()).is(Blocks.IRON_BLOCK),
            "Iron block should not be placed when repairing");
        helper.succeed();
    }

    @GameTest
    public void anvilRepairBlockCostNotMultipleNoop(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "8");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.DAMAGED_ANVIL.defaultBlockState());
        helper.setBlock(anvilPos.above(), Blocks.STONE.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_BLOCK, 3));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);
        player.gameMode.useItemOn(player, world, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.DAMAGED_ANVIL),
            "Iron block must not repair when the cost (8) is not a multiple of 9");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 3,
            "No iron blocks should be consumed for a non-multiple cost (got " + player.getMainHandItem().getCount()
                + ")");
        helper.succeed();
    }

    @GameTest
    public void anvilRepairBlockInsufficientNoop(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "18");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.DAMAGED_ANVIL.defaultBlockState());
        helper.setBlock(anvilPos.above(), Blocks.STONE.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_BLOCK, 1));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);
        player.gameMode.useItemOn(player, world, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.DAMAGED_ANVIL),
            "Anvil should remain damaged with fewer blocks than required (1 < 2)");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 1,
            "Insufficient iron blocks should not be consumed (got " + player.getMainHandItem().getCount() + ")");
        helper.succeed();
    }

    @GameTest
    public void anvilRepairNegativeCostDisables(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "-5");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.DAMAGED_ANVIL.defaultBlockState());
        helper.setBlock(anvilPos.above(), Blocks.STONE.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);

        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 9));
        player.gameMode.useItemOn(player, world, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.DAMAGED_ANVIL),
            "Negative cost should disable ingot repair");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 9,
            "No ingots should be consumed with a negative cost (got " + player.getMainHandItem().getCount() + ")");

        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_BLOCK, 2));
        player.gameMode.useItemOn(player, world, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.DAMAGED_ANVIL),
            "Negative cost should disable block repair");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 2,
            "No iron blocks should be consumed with a negative cost (got " + player.getMainHandItem().getCount() + ")");
        helper.succeed();
    }

    @GameTest
    public void anvilRepairHugeCostUnaffordable(GameTestHelper helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", String.valueOf(Integer.MAX_VALUE));
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.DAMAGED_ANVIL.defaultBlockState());
        helper.setBlock(anvilPos.above(), Blocks.STONE.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);

        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 64));
        player.gameMode.useItemOn(player, world, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.DAMAGED_ANVIL),
            "A max-int cost must be unaffordable with ingots");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 64,
            "No ingots consumed at an unaffordable cost (got " + player.getMainHandItem().getCount() + ")");

        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_BLOCK, 64));
        player.gameMode.useItemOn(player, world, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.DAMAGED_ANVIL),
            "A max-int cost (not a multiple of 9) must be unaffordable with blocks");
        ETTestHelper.assertTrue(helper, player.getMainHandItem().getCount() == 64,
            "No iron blocks consumed at an unaffordable cost (got " + player.getMainHandItem().getCount() + ")");
        helper.succeed();
    }
}
