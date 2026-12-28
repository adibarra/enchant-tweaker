package com.adibarra.enchanttweaker.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;

public class SturdyAnvilsGameTest implements ETGameTest {

    @GameTest
    public void sturdyAnvilsNeverBreaks(TestContext helper) {
        ETTestHelper.setFeature("sturdy_anvils", true);
        ETTestHelper.setConfigValue("anvil_damage_chance", "0.0");
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.ANVIL.getDefaultState());
        ServerWorld world = helper.getWorld();
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        player.addExperienceLevels(10000);
        ScreenHandlerContext ctx = ScreenHandlerContext.create(world, absPos);
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory(), ctx);
        for (int i = 0; i < 10; i++) {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.setDamage(100);
            ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
            handler.updateResult();
            quickMoveRepair(helper, handler, player);
        }
        helper.expectBlock(Blocks.ANVIL, anvilPos);
        helper.complete();
    }

    @GameTest
    public void sturdyAnvilsDisabled(TestContext helper) {
        ETTestHelper.setFeature("sturdy_anvils", false);
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.ANVIL.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        player.addExperienceLevels(10000);
        ScreenHandlerContext ctx = ScreenHandlerContext.create(world, absPos);
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory(), ctx);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(100);
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        handler.updateResult();

        long damageSeed = 0L;
        while (damageSeed < 1_000_000L && net.minecraft.util.math.random.Random.create(damageSeed).nextFloat() >= 0.12F)
            damageSeed++;
        ETTestHelper.assertTrue(helper, damageSeed < 1_000_000L,
            "a deterministic seed should be available for the vanilla 12% damage branch");
        player.getRandom().setSeed(damageSeed);
        float sampledChance = player.getRandom().nextFloat();
        ETTestHelper.assertTrue(helper, sampledChance < 0.12F,
            "the selected deterministic seed must exercise the vanilla damage branch (sample=" + sampledChance + ")");
        player.getRandom().setSeed(damageSeed);
        quickMoveRepair(helper, handler, player);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.CHIPPED_ANVIL),
            "vanilla anvil use with a deterministic damage roll should produce a chipped anvil");
        helper.complete();
    }

    @GameTest
    public void sturdyAnvilsAlwaysBreaks(TestContext helper) {
        ETTestHelper.setFeature("sturdy_anvils", true);
        ETTestHelper.setConfigValue("anvil_damage_chance", "1.0");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.ANVIL.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        player.addExperienceLevels(10000);
        ScreenHandlerContext ctx = ScreenHandlerContext.create(world, absPos);
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory(), ctx);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(100);
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        handler.updateResult();
        quickMoveRepair(helper, handler, player);
        ETTestHelper.assertFalse(helper, world.getBlockState(absPos).isOf(Blocks.ANVIL),
            "Anvil with damage_chance=1.0 should degrade on first use");
        helper.complete();
    }

    @GameTest
    public void sturdyAnvilsDamagedDestroyed(TestContext helper) {
        ETTestHelper.setFeature("sturdy_anvils", true);
        ETTestHelper.setConfigValue("anvil_damage_chance", "1.0");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.DAMAGED_ANVIL.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        player.addExperienceLevels(10000);
        ScreenHandlerContext ctx = ScreenHandlerContext.create(world, absPos);
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory(), ctx);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(100);
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        handler.updateResult();
        quickMoveRepair(helper, handler, player);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isAir(),
            "A DAMAGED_ANVIL with damage_chance=1.0 should be destroyed (air) on use");
        helper.complete();
    }

    @GameTest
    public void sturdyAnvilsNegativeChanceClampsToZero(TestContext helper) {
        ETTestHelper.setFeature("sturdy_anvils", true);
        ETTestHelper.setConfigValue("anvil_damage_chance", "-5.0");
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.ANVIL.getDefaultState());
        ServerWorld world = helper.getWorld();
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        player.addExperienceLevels(10000);
        ScreenHandlerContext ctx = ScreenHandlerContext.create(world, absPos);
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory(), ctx);
        for (int i = 0; i < 10; i++) {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.setDamage(100);
            ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
            handler.updateResult();
            quickMoveRepair(helper, handler, player);
        }
        helper.expectBlock(Blocks.ANVIL, anvilPos);
        helper.complete();
    }

    @GameTest
    public void sturdyAnvilsAboveOneClampsToOne(TestContext helper) {
        ETTestHelper.setFeature("sturdy_anvils", true);
        ETTestHelper.setConfigValue("anvil_damage_chance", "5.0");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.ANVIL.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        player.addExperienceLevels(10000);
        ScreenHandlerContext ctx = ScreenHandlerContext.create(world, absPos);
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory(), ctx);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(100);
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        handler.updateResult();
        quickMoveRepair(helper, handler, player);
        ETTestHelper.assertFalse(helper, world.getBlockState(absPos).isOf(Blocks.ANVIL),
            "anvil_damage_chance=5.0 should clamp to 1.0 and degrade the anvil on first use");
        helper.complete();
    }

    @GameTest
    public void sturdyAnvilsCreativeNeverDamaged(TestContext helper) {
        ETTestHelper.setFeature("sturdy_anvils", true);
        ETTestHelper.setConfigValue("anvil_damage_chance", "1.0");
        ServerWorld world = helper.getWorld();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlockState(anvilPos, Blocks.ANVIL.getDefaultState());
        BlockPos absPos = helper.getAbsolutePos(anvilPos);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        player.addExperienceLevels(10000);
        player.getAbilities().creativeMode = true;
        ScreenHandlerContext ctx = ScreenHandlerContext.create(world, absPos);
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory(), ctx);
        ETTestHelper.assertTrue(helper, player.isInCreativeMode(),
            "abilities.creativeMode must make isInCreativeMode() true (validates the setup)");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamage(100);
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        handler.updateResult();
        quickMoveRepair(helper, handler, player);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isOf(Blocks.ANVIL),
            "A creative player must never damage the anvil, even at damage_chance=1.0");
        helper.complete();
    }

    private static void quickMoveRepair(TestContext helper, AnvilScreenHandler handler, PlayerEntity player) {
        ItemStack expected = handler.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().copy();
        int previousCount = player.getInventory().count(Items.DIAMOND_SWORD);
        int cost = handler.getLevelCost();
        int levels = player.experienceLevel;
        ItemStack transferred = handler.quickMove(player, AnvilScreenHandler.OUTPUT_ID);
        ETTestHelper.assertTrue(helper,
            !expected.isEmpty() && ItemStack.areEqual(expected, transferred)
                && player.getInventory().count(Items.DIAMOND_SWORD) == previousCount + expected.getCount(),
            "Taking an anvil repair must actually transfer its result into the player inventory");
        ETTestHelper.assertTrue(helper,
            handler.getSlot(AnvilScreenHandler.INPUT_1_ID).getStack().isEmpty()
                && handler.getSlot(AnvilScreenHandler.INPUT_2_ID).getStack().isEmpty()
                && handler.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack().isEmpty(),
            "Taking the repair must consume both inputs and clear the result");
        ETTestHelper.assertTrue(helper, player.experienceLevel == (player.isInCreativeMode() ? levels : levels - cost),
            "Taking the repair must charge its preview cost, except in creative mode");
    }
}
