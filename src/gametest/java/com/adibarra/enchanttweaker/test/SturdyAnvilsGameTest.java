package com.adibarra.enchanttweaker.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public class SturdyAnvilsGameTest implements ETGameTest {

    @GameTest
    public void sturdyAnvilsNeverBreaks(GameTestHelper helper) {
        ETTestHelper.setFeature("sturdy_anvils", true);
        ETTestHelper.setConfigValue("anvil_damage_chance", "0.0");
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.ANVIL.defaultBlockState());
        ServerLevel world = helper.getLevel();
        BlockPos absPos = helper.absolutePos(anvilPos);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.giveExperienceLevels(10000);
        ContainerLevelAccess ctx = ContainerLevelAccess.create(world, absPos);
        AnvilMenu handler = new AnvilMenu(0, player.getInventory(), ctx);
        for (int i = 0; i < 10; i++) {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.setDamageValue(100);
            ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
            handler.createResult();
            quickMoveRepair(helper, handler, player);
        }
        helper.assertBlockPresent(Blocks.ANVIL, anvilPos);
        helper.succeed();
    }

    @GameTest
    public void sturdyAnvilsDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("sturdy_anvils", false);
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.ANVIL.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.giveExperienceLevels(10000);
        ContainerLevelAccess ctx = ContainerLevelAccess.create(world, absPos);
        AnvilMenu handler = new AnvilMenu(0, player.getInventory(), ctx);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(100);
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        handler.createResult();

        long damageSeed = 0L;
        while (damageSeed < 1_000_000L && net.minecraft.util.RandomSource.create(damageSeed).nextFloat() >= 0.12F)
            damageSeed++;
        ETTestHelper.assertTrue(helper, damageSeed < 1_000_000L,
            "a deterministic seed should be available for the vanilla 12% damage branch");
        player.getRandom().setSeed(damageSeed);
        float sampledChance = player.getRandom().nextFloat();
        ETTestHelper.assertTrue(helper, sampledChance < 0.12F,
            "the selected deterministic seed must exercise the vanilla damage branch (sample=" + sampledChance + ")");
        player.getRandom().setSeed(damageSeed);
        quickMoveRepair(helper, handler, player);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.CHIPPED_ANVIL),
            "vanilla anvil use with a deterministic damage roll should produce a chipped anvil");
        helper.succeed();
    }

    @GameTest
    public void sturdyAnvilsAlwaysBreaks(GameTestHelper helper) {
        ETTestHelper.setFeature("sturdy_anvils", true);
        ETTestHelper.setConfigValue("anvil_damage_chance", "1.0");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.ANVIL.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.giveExperienceLevels(10000);
        ContainerLevelAccess ctx = ContainerLevelAccess.create(world, absPos);
        AnvilMenu handler = new AnvilMenu(0, player.getInventory(), ctx);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(100);
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        handler.createResult();
        quickMoveRepair(helper, handler, player);
        ETTestHelper.assertFalse(helper, world.getBlockState(absPos).is(Blocks.ANVIL),
            "Anvil with damage_chance=1.0 should degrade on first use");
        helper.succeed();
    }

    @GameTest
    public void sturdyAnvilsDamagedDestroyed(GameTestHelper helper) {
        ETTestHelper.setFeature("sturdy_anvils", true);
        ETTestHelper.setConfigValue("anvil_damage_chance", "1.0");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.DAMAGED_ANVIL.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.giveExperienceLevels(10000);
        ContainerLevelAccess ctx = ContainerLevelAccess.create(world, absPos);
        AnvilMenu handler = new AnvilMenu(0, player.getInventory(), ctx);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(100);
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        handler.createResult();
        quickMoveRepair(helper, handler, player);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).isAir(),
            "A DAMAGED_ANVIL with damage_chance=1.0 should be destroyed (air) on use");
        helper.succeed();
    }

    @GameTest
    public void sturdyAnvilsNegativeChanceClampsToZero(GameTestHelper helper) {
        ETTestHelper.setFeature("sturdy_anvils", true);
        ETTestHelper.setConfigValue("anvil_damage_chance", "-5.0");
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.ANVIL.defaultBlockState());
        ServerLevel world = helper.getLevel();
        BlockPos absPos = helper.absolutePos(anvilPos);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.giveExperienceLevels(10000);
        ContainerLevelAccess ctx = ContainerLevelAccess.create(world, absPos);
        AnvilMenu handler = new AnvilMenu(0, player.getInventory(), ctx);
        for (int i = 0; i < 10; i++) {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.setDamageValue(100);
            ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
            handler.createResult();
            quickMoveRepair(helper, handler, player);
        }
        helper.assertBlockPresent(Blocks.ANVIL, anvilPos);
        helper.succeed();
    }

    @GameTest
    public void sturdyAnvilsAboveOneClampsToOne(GameTestHelper helper) {
        ETTestHelper.setFeature("sturdy_anvils", true);
        ETTestHelper.setConfigValue("anvil_damage_chance", "5.0");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.ANVIL.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.giveExperienceLevels(10000);
        ContainerLevelAccess ctx = ContainerLevelAccess.create(world, absPos);
        AnvilMenu handler = new AnvilMenu(0, player.getInventory(), ctx);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(100);
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        handler.createResult();
        quickMoveRepair(helper, handler, player);
        ETTestHelper.assertFalse(helper, world.getBlockState(absPos).is(Blocks.ANVIL),
            "anvil_damage_chance=5.0 should clamp to 1.0 and degrade the anvil on first use");
        helper.succeed();
    }

    @GameTest
    public void sturdyAnvilsCreativeNeverDamaged(GameTestHelper helper) {
        ETTestHelper.setFeature("sturdy_anvils", true);
        ETTestHelper.setConfigValue("anvil_damage_chance", "1.0");
        ServerLevel world = helper.getLevel();
        BlockPos anvilPos = new BlockPos(0, 2, 0);
        helper.setBlock(anvilPos, Blocks.ANVIL.defaultBlockState());
        BlockPos absPos = helper.absolutePos(anvilPos);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.giveExperienceLevels(10000);
        player.getAbilities().instabuild = true;
        ContainerLevelAccess ctx = ContainerLevelAccess.create(world, absPos);
        AnvilMenu handler = new AnvilMenu(0, player.getInventory(), ctx);
        ETTestHelper.assertTrue(helper, player.hasInfiniteMaterials(),
            "abilities.creativeMode must make isInCreativeMode() true (validates the setup)");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(100);
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND));
        handler.createResult();
        quickMoveRepair(helper, handler, player);
        ETTestHelper.assertTrue(helper, world.getBlockState(absPos).is(Blocks.ANVIL),
            "A creative player must never damage the anvil, even at damage_chance=1.0");
        helper.succeed();
    }

    private static void quickMoveRepair(GameTestHelper helper, AnvilMenu handler, Player player) {
        ItemStack expected = handler.getSlot(AnvilMenu.RESULT_SLOT).getItem().copy();
        int previousCount = player.getInventory().countItem(Items.DIAMOND_SWORD);
        int cost = handler.getCost();
        int levels = player.experienceLevel;
        ItemStack transferred = handler.quickMoveStack(player, AnvilMenu.RESULT_SLOT);
        ETTestHelper.assertTrue(helper,
            !expected.isEmpty() && ItemStack.matches(expected, transferred)
                && player.getInventory().countItem(Items.DIAMOND_SWORD) == previousCount + expected.getCount(),
            "Taking an anvil repair must actually transfer its result into the player inventory");
        ETTestHelper.assertTrue(helper,
            handler.getSlot(AnvilMenu.INPUT_SLOT).getItem().isEmpty()
                && handler.getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem().isEmpty()
                && handler.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(),
            "Taking the repair must consume both inputs and clear the result");
        ETTestHelper.assertTrue(helper,
            player.experienceLevel == (player.hasInfiniteMaterials() ? levels : levels - cost),
            "Taking the repair must charge its preview cost, except in creative mode");
    }
}
