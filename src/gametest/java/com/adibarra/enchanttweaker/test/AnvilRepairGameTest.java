package com.adibarra.enchanttweaker.test;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.block.AnvilBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

public class AnvilRepairGameTest implements ETGameTest {

    @GameTest
    public void anvilRepairDamagedToChipped(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        BlockState damaged = Blocks.DAMAGED_ANVIL.getDefaultState().with(AnvilBlock.FACING, Direction.NORTH);
        helper.setBlockState(anvilPos, damaged);
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.setSneaking(true);
        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 9));
        ETTestHelper.assertTrue(helper, player.isSneaking(), "repair player must be sneaking for the positive path");
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);
        ActionResult result = player.interactionManager.interactBlock(player, world, player.getMainHandStack(),
            Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, result == ActionResult.SUCCESS,
            "Repair interaction should return SUCCESS (got " + result + ")");
        BlockState after = world.getBlockState(absPos);
        ETTestHelper.assertTrue(helper, after.isOf(Blocks.CHIPPED_ANVIL),
            "Damaged anvil should become chipped after repair (got " + after + ")");
        ETTestHelper.assertTrue(helper, after.get(AnvilBlock.FACING) == Direction.NORTH,
            "Facing direction should be preserved after repair");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 0,
            "Should consume 9 iron ingots (got " + player.getMainHandStack().getCount() + " remaining)");
        helper.complete();
    }

    @GameTest
    public void anvilRepairChippedToPristine(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        BlockState chipped = Blocks.CHIPPED_ANVIL.getDefaultState().with(AnvilBlock.FACING, Direction.EAST);
        helper.setBlockState(anvilPos, chipped);
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.setSneaking(true);
        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_BLOCK, 1));
        ETTestHelper.assertTrue(helper, player.isSneaking(), "repair player must be sneaking for the positive path");
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);
        ActionResult result = player.interactionManager.interactBlock(player, world, player.getMainHandStack(),
            Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, result == ActionResult.SUCCESS,
            "Repair interaction should return SUCCESS (got " + result + ")");
        BlockState after = world.getBlockState(absPos);
        ETTestHelper.assertTrue(helper, after.isOf(Blocks.ANVIL),
            "Chipped anvil should become pristine after repair (got " + after + ")");
        ETTestHelper.assertTrue(helper, after.get(AnvilBlock.FACING) == Direction.EAST,
            "Facing direction should be preserved after repair");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().isEmpty(), "Should consume 1 iron block");
        ETTestHelper.assertFalse(helper, world.getBlockState(absPos.up()).isOf(Blocks.IRON_BLOCK),
            "Iron block should not be placed when repairing");
        helper.complete();
    }

    @GameTest
    public void anvilRepairPristineNoop(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.ANVIL.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.setSneaking(true);
        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 9));
        ETTestHelper.assertTrue(helper, player.isSneaking(), "repair player must be sneaking for the positive path");
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);
        player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.ANVIL),
            "Pristine anvil should remain unchanged");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 9,
            "No iron should be consumed on pristine anvil");
        helper.complete();
    }

    @GameTest
    public void anvilRepairDisabled(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", false);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.DAMAGED_ANVIL.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.setSneaking(true);
        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 9));
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);
        player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.DAMAGED_ANVIL),
            "Damaged anvil should remain unchanged when feature is disabled");
        helper.complete();
    }

    @GameTest
    public void anvilRepairNotSneaking(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.DAMAGED_ANVIL.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.setSneaking(false);
        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 9));
        ETTestHelper.assertFalse(helper, player.isSneaking(), "negative-path player must not be sneaking");
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);
        player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.DAMAGED_ANVIL),
            "Anvil should remain damaged when player is not sneaking");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 9,
            "No iron should be consumed when not sneaking (got " + player.getMainHandStack().getCount() + ")");
        helper.complete();
    }

    @GameTest
    public void anvilRepairSpectatorGate(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.DAMAGED_ANVIL.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        PlayerEntity player = helper.createMockPlayer(GameMode.SPECTATOR);
        player.setSneaking(true);
        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 9));
        ETTestHelper.assertTrue(helper, player.isSpectator(),
            "createMockPlayer(SPECTATOR) should report isSpectator()==true (validates the mock)");
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);
        ActionResult result = UseBlockCallback.EVENT.invoker().interact(player, world, Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, result == ActionResult.PASS,
            "Spectator interaction must PASS (repair gated off) (got " + result + ")");
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.DAMAGED_ANVIL),
            "Spectator must not repair the anvil (should remain damaged)");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 9,
            "No iron should be consumed by a spectator (got " + player.getMainHandStack().getCount() + ")");
        helper.complete();
    }

    @GameTest
    public void anvilRepairCreativeKeepsIron(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.DAMAGED_ANVIL.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        player.setSneaking(true);
        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 9));
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);
        ActionResult result = player.interactionManager.interactBlock(player, world, player.getMainHandStack(),
            Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, result == ActionResult.SUCCESS,
            "Creative repair interaction should return SUCCESS (got " + result + ")");
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.CHIPPED_ANVIL),
            "Damaged anvil should become chipped after creative repair");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 9,
            "Creative repair should NOT consume iron (got " + player.getMainHandStack().getCount() + ")");
        helper.complete();
    }

    @GameTest
    public void anvilRepairIngotNonMultipleCost(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "8");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.DAMAGED_ANVIL.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.setSneaking(true);
        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 8));
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);
        ActionResult result = player.interactionManager.interactBlock(player, world, player.getMainHandStack(),
            Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, result == ActionResult.SUCCESS,
            "Ingot repair at cost 8 should return SUCCESS (got " + result + ")");
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.CHIPPED_ANVIL),
            "8 ingots at cost 8 should repair the damaged anvil to chipped");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 0,
            "Should consume all 8 ingots (got " + player.getMainHandStack().getCount() + " remaining)");
        helper.complete();
    }

    @GameTest
    public void anvilRepairOffHandGate(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.DAMAGED_ANVIL.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.setSneaking(true);
        player.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.IRON_INGOT, 9));

        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);
        player.interactionManager.interactBlock(player, world, player.getOffHandStack(), Hand.OFF_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.DAMAGED_ANVIL),
            "Off-hand interaction must not repair the anvil");
        ETTestHelper.assertTrue(helper, player.getOffHandStack().getCount() == 9,
            "No iron should be consumed on an off-hand interaction (got " + player.getOffHandStack().getCount() + ")");
        helper.complete();
    }

    @GameTest
    public void anvilRepairWrongItem(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.DAMAGED_ANVIL.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.setSneaking(true);
        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.DIAMOND, 5));
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);
        player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.DAMAGED_ANVIL),
            "Anvil should remain damaged when holding the wrong item");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 5,
            "Wrong item should not be consumed (got " + player.getMainHandStack().getCount() + ")");
        helper.complete();
    }

    @GameTest
    public void anvilRepairCostZeroDisablesBoth(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "0");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.DAMAGED_ANVIL.getDefaultState());
        helper.setBlockState(anvilPos.up(), Blocks.STONE.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.setSneaking(true);
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);

        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 9));
        player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.DAMAGED_ANVIL),
            "Ingot repair should be disabled when anvil_repair_ingot_cost=0");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 9,
            "No ingots should be consumed when repair is disabled (got " + player.getMainHandStack().getCount() + ")");

        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_BLOCK, 2));
        player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.DAMAGED_ANVIL),
            "Block repair should be disabled when anvil_repair_ingot_cost=0");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 2,
            "No iron blocks should be consumed when repair is disabled (got " + player.getMainHandStack().getCount()
                + ")");
        helper.complete();
    }

    @GameTest
    public void anvilRepairInsufficientIron(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.DAMAGED_ANVIL.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.setSneaking(true);
        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 5));
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);
        player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.DAMAGED_ANVIL),
            "Anvil should remain damaged with insufficient iron (5 < cost 9)");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 5,
            "Partial iron amount should not be consumed (got " + player.getMainHandStack().getCount() + ")");
        helper.complete();
    }

    @GameTest
    public void anvilRepairIngotExcessConsumesExact(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "9");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.DAMAGED_ANVIL.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.setSneaking(true);
        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 18));
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);
        player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.CHIPPED_ANVIL),
            "Damaged anvil should become chipped after repair");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 9,
            "Should consume exactly 9 ingots and leave 9 (got " + player.getMainHandStack().getCount() + ")");
        helper.complete();
    }

    @GameTest
    public void anvilRepairBlockMultipleConsumesExact(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "18");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        BlockState damaged = Blocks.DAMAGED_ANVIL.getDefaultState().with(AnvilBlock.FACING, Direction.SOUTH);
        helper.setBlockState(anvilPos, damaged);
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.setSneaking(true);
        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_BLOCK, 3));
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);
        ActionResult result = player.interactionManager.interactBlock(player, world, player.getMainHandStack(),
            Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, result == ActionResult.SUCCESS,
            "Repair interaction should return SUCCESS (got " + result + ")");
        BlockState after = world.getBlockState(absPos);
        ETTestHelper.assertTrue(helper, after.isOf(Blocks.CHIPPED_ANVIL),
            "Damaged anvil should become chipped after block repair (got " + after + ")");
        ETTestHelper.assertTrue(helper, after.get(AnvilBlock.FACING) == Direction.SOUTH,
            "Facing direction should be preserved after repair");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 1,
            "cost 18 should consume exactly 2 iron blocks and leave 1 (got " + player.getMainHandStack().getCount()
                + ")");
        ETTestHelper.assertFalse(helper, world.getBlockState(absPos.up()).isOf(Blocks.IRON_BLOCK),
            "Iron block should not be placed when repairing");
        helper.complete();
    }

    @GameTest
    public void anvilRepairBlockCostNotMultipleNoop(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "8");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.DAMAGED_ANVIL.getDefaultState());
        helper.setBlockState(anvilPos.up(), Blocks.STONE.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.setSneaking(true);
        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_BLOCK, 3));
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);
        player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.DAMAGED_ANVIL),
            "Iron block must not repair when the cost (8) is not a multiple of 9");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 3,
            "No iron blocks should be consumed for a non-multiple cost (got " + player.getMainHandStack().getCount()
                + ")");
        helper.complete();
    }

    @GameTest
    public void anvilRepairBlockInsufficientNoop(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "18");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.DAMAGED_ANVIL.getDefaultState());
        helper.setBlockState(anvilPos.up(), Blocks.STONE.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.setSneaking(true);
        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_BLOCK, 1));
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);
        player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.DAMAGED_ANVIL),
            "Anvil should remain damaged with fewer blocks than required (1 < 2)");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 1,
            "Insufficient iron blocks should not be consumed (got " + player.getMainHandStack().getCount() + ")");
        helper.complete();
    }

    @GameTest
    public void anvilRepairNegativeCostDisables(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", "-5");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.DAMAGED_ANVIL.getDefaultState());
        helper.setBlockState(anvilPos.up(), Blocks.STONE.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.setSneaking(true);
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);

        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 9));
        player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.DAMAGED_ANVIL),
            "Negative cost should disable ingot repair");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 9,
            "No ingots should be consumed with a negative cost (got " + player.getMainHandStack().getCount() + ")");

        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_BLOCK, 2));
        player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.DAMAGED_ANVIL),
            "Negative cost should disable block repair");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 2,
            "No iron blocks should be consumed with a negative cost (got " + player.getMainHandStack().getCount()
                + ")");
        helper.complete();
    }

    @GameTest
    public void anvilRepairHugeCostUnaffordable(TestContext helper) {
        ETTestHelper.setFeature("anvil_repair", true);
        ETTestHelper.setConfigValue("anvil_repair_ingot_cost", String.valueOf(Integer.MAX_VALUE));
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.DAMAGED_ANVIL.getDefaultState());
        helper.setBlockState(anvilPos.up(), Blocks.STONE.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.setSneaking(true);
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false);

        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_INGOT, 64));
        player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.DAMAGED_ANVIL),
            "A max-int cost must be unaffordable with ingots");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 64,
            "No ingots consumed at an unaffordable cost (got " + player.getMainHandStack().getCount() + ")");

        player.getInventory().setStack(player.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_BLOCK, 64));
        player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.DAMAGED_ANVIL),
            "A max-int cost (not a multiple of 9) must be unaffordable with blocks");
        ETTestHelper.assertTrue(helper, player.getMainHandStack().getCount() == 64,
            "No iron blocks consumed at an unaffordable cost (got " + player.getMainHandStack().getCount() + ")");
        helper.complete();
    }
}
