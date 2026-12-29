package com.adibarra.enchanttweaker.test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

import com.adibarra.enchanttweaker.MendingCost;

public class EnhancedExperienceGameTest implements ETGameTest {

    /** the experience a repair costs with a mending level, 50% in vanilla */
    private static int mendingCost(int level, int repaired) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.MENDING, level);
        return MendingCost.of(sword, repaired, repaired / 2);
    }

    @GameTest
    public void moreMendingEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setConfigValue("more_mending_step", "0.05");
        ETTestHelper.setConfigValue("more_mending_floor", "0.1");

        int levelOneCost = mendingCost(1, 100);
        ETTestHelper.assertTrue(helper, levelOneCost == 55,
            "MoreMending level 1 should reduce the repair cost to 55 (got " + levelOneCost + ")");

        int integerBoundaryCost = mendingCost(6, 10);
        ETTestHelper.assertTrue(helper, integerBoundaryCost == 3,
            "MoreMending level 6 should preserve the exact integer boundary (got " + integerBoundaryCost + ")");

        int floorCost = mendingCost(10, 100);
        ETTestHelper.assertTrue(helper, floorCost == 10,
            "MoreMending level 10 should clamp the repair cost to the configured floor of 10 (got " + floorCost + ")");
        helper.succeed();
    }

    @GameTest
    public void moreMendingDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_mending", false);
        int cost = mendingCost(1, 100);
        ETTestHelper.assertTrue(helper, cost == 50,
            "the vanilla cost of 100 durability should return 50 (got " + cost + ")");
        helper.succeed();
    }

    @GameTest
    public void moreMendingHighLevel(GameTestHelper helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setConfigValue("more_mending_step", "0.05");
        ETTestHelper.setConfigValue("more_mending_floor", "0.1");
        ETTestHelper.setFeature("better_mending", false);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("mending", 10);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        ItemStack mendingSword = new ItemStack(Items.DIAMOND_SWORD);
        mendingSword.enchant(Enchants.MENDING, 10);
        mendingSword.setDamageValue(200);
        player.getInventory().setItem(0, mendingSword);
        ExperienceOrb orb = ETTestHelper.experienceOrb(helper, 100);
        int remaining = ETTestHelper.repairPlayerGears(orb, player, 100);
        ETTestHelper.assertTrue(helper, remaining == 80,
            "MoreMending level 10 should leave exactly 80 XP (remaining=" + remaining + "; vanilla would be 0)");
        helper.succeed();
    }

    @GameTest
    public void moreMendingBetterMendingCombined(GameTestHelper helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setFeature("better_mending", true);
        ETTestHelper.setConfigValue("more_mending_step", "0.05");
        ETTestHelper.setConfigValue("more_mending_floor", "0.1");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("mending", 5);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        ItemStack mendingSword = new ItemStack(Items.DIAMOND_SWORD);
        mendingSword.enchant(Enchants.MENDING, 5);
        mendingSword.setDamageValue(40);
        player.getInventory().setItem(0, mendingSword);
        ExperienceOrb orb = ETTestHelper.experienceOrb(helper, 100);
        int remaining = ETTestHelper.repairPlayerGears(orb, player, 100);
        ETTestHelper.assertTrue(helper, remaining == 86,
            "Combined MoreMending+BetterMending should use the item's actual Mending level (remaining=" + remaining
                + ", expected 86; the old level-0 bug would give 76)");
        helper.succeed();
    }

    @GameTest
    public void moreMendingFloorClampNoCrash(GameTestHelper helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setConfigValue("more_mending_step", "0.05");
        ETTestHelper.setConfigValue("more_mending_floor", "0.9");
        int cost = mendingCost(1, 100);
        ETTestHelper.assertTrue(helper, cost == 60,
            "MoreMending with floor=0.9 (>0.6) should clamp the floor to 0.6 and return 60 without crashing (got "
                + cost + ")");
        helper.succeed();
    }

    @GameTest
    public void moreMendingCustomStepAndFloor(GameTestHelper helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setConfigValue("more_mending_step", "0.1");
        ETTestHelper.setConfigValue("more_mending_floor", "0.05");
        int cost = mendingCost(1, 100);
        ETTestHelper.assertTrue(helper, cost == 50,
            "MoreMending with step 0.1 should cost 50 at level 1 (got " + cost + ")");
        helper.succeed();
    }

    @GameTest
    public void moreLootingEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_looting", true);
        ETTestHelper.setConfigValue("more_looting_multiplier", "0.5");
        int base = 10;
        int total = lootingXp(helper, 3, base);
        ETTestHelper.assertTrue(helper, total == 25,
            "MoreLooting (Looting III, x0.5) should boost 10 XP to 25 (got " + total + ")");
        helper.succeed();
    }

    @GameTest
    public void moreLootingDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_looting", false);
        int base = 10;
        int total = lootingXp(helper, 3, base);
        ETTestHelper.assertTrue(helper, total == base,
            "MoreLooting disabled should not boost XP: expected " + base + " (got " + total + ")");
        helper.succeed();
    }

    @GameTest
    public void moreLootingCustomMultiplier(GameTestHelper helper) {
        ETTestHelper.setFeature("more_looting", true);
        ETTestHelper.setConfigValue("more_looting_multiplier", "1.0");
        int base = 10;
        int total = lootingXp(helper, 2, base);
        ETTestHelper.assertTrue(helper, total == 30,
            "MoreLooting with multiplier=1.0 and Looting II should give 30 XP (got " + total + ")");
        helper.succeed();
    }

    @GameTest
    public void moreLootingNegativeMultiplier(GameTestHelper helper) {
        ETTestHelper.setFeature("more_looting", true);
        ETTestHelper.setConfigValue("more_looting_multiplier", "-1.0");
        int base = 10;
        int total = lootingXp(helper, 3, base);
        ETTestHelper.assertTrue(helper, total == base,
            "Negative more_looting_multiplier should clamp to 0 -> XP unchanged at " + base + " (got " + total + ")");
        helper.succeed();
    }

    @GameTest
    public void moreMendingLevelScalingRealPath(GameTestHelper helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setFeature("better_mending", false);
        ETTestHelper.setConfigValue("more_mending_step", "0.05");
        ETTestHelper.setConfigValue("more_mending_floor", "0.1");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("mending", 3);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        int[] levels = {1, 2, 3};
        int[] expected = {45, 50, 55};
        for (int idx = 0; idx < levels.length; idx++) {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.enchant(Enchants.MENDING, levels[idx]);
            sword.setDamageValue(100);
            player.getInventory().setItem(0, sword);
            ExperienceOrb orb = ETTestHelper.experienceOrb(helper, 100);
            int remaining = ETTestHelper.repairPlayerGears(orb, player, 100);
            ETTestHelper.assertTrue(helper, remaining == expected[idx],
                "MoreMending level " + levels[idx] + " should leave " + expected[idx] + " XP (got " + remaining + ")");
            ETTestHelper.assertTrue(helper, sword.getDamageValue() == 0, "MoreMending level " + levels[idx]
                + " should fully repair the sword (damage=" + sword.getDamageValue() + ")");
        }
        helper.succeed();
    }

    @GameTest
    public void moreMendingNegativeFloorFreeRepair(GameTestHelper helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setFeature("better_mending", false);
        ETTestHelper.setConfigValue("more_mending_step", "0.05");
        ETTestHelper.setConfigValue("more_mending_floor", "-0.5");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("mending", 12);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.MENDING, 12);
        sword.setDamageValue(100);
        player.getInventory().setItem(0, sword);
        ExperienceOrb orb = ETTestHelper.experienceOrb(helper, 100);
        int remaining = ETTestHelper.repairPlayerGears(orb, player, 100);
        ETTestHelper.assertTrue(helper, remaining == 100,
            "Negative floor clamps to 0 -> factor 0 -> free repair, all 100 XP kept (got " + remaining + ")");
        ETTestHelper.assertTrue(helper, sword.getDamageValue() == 0,
            "Free repair should fully mend the sword (damage=" + sword.getDamageValue() + ")");
        helper.succeed();
    }

    @GameTest
    public void moreMendingZeroStepNoScaling(GameTestHelper helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setFeature("better_mending", false);
        ETTestHelper.setConfigValue("more_mending_step", "0.0");
        ETTestHelper.setConfigValue("more_mending_floor", "0.1");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("mending", 5);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.MENDING, 5);
        sword.setDamageValue(100);
        player.getInventory().setItem(0, sword);
        ExperienceOrb orb = ETTestHelper.experienceOrb(helper, 100);
        int remaining = ETTestHelper.repairPlayerGears(orb, player, 100);
        ETTestHelper.assertTrue(helper, remaining == 40,
            "step=0 pins factor at 0.6 -> cost 60 -> remaining 40 (got " + remaining + ")");
        helper.succeed();
    }

    @GameTest
    public void moreMendingMultiItemRecursion(GameTestHelper helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setFeature("better_mending", false);
        ETTestHelper.setConfigValue("more_mending_step", "0.05");
        ETTestHelper.setConfigValue("more_mending_floor", "0.1");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("mending", 5);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.enchant(Enchants.MENDING, 1);
        helmet.setDamageValue(20);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.MENDING, 5);
        sword.setDamageValue(40);
        player.getInventory().setItem(39, helmet);
        player.getInventory().setItem(0, sword);
        ExperienceOrb orb = ETTestHelper.experienceOrb(helper, 1000);
        int remaining = ETTestHelper.repairPlayerGears(orb, player, 1000);
        ETTestHelper.assertTrue(helper, remaining == 975,
            "Per-item capture: cost 11 (L1 helmet) + 14 (L5 sword) -> remaining 975 (got " + remaining + ")");
        ETTestHelper.assertTrue(helper, helmet.getDamageValue() == 0 && sword.getDamageValue() == 0,
            "Both Mending items should be fully repaired (helmet=" + helmet.getDamageValue() + ", sword="
                + sword.getDamageValue() + ")");
        helper.succeed();
    }

    @GameTest
    public void moreLootingZeroLevelGuard(GameTestHelper helper) {
        ETTestHelper.setFeature("more_looting", true);
        ETTestHelper.setConfigValue("more_looting_multiplier", "0.5");
        int base = 10;
        int total = lootingXp(helper, 0, base);
        ETTestHelper.assertTrue(helper, total == base,
            "lootingLevel<=0 guard should leave XP unchanged at " + base + " (got " + total + ")");
        helper.succeed();
    }

    @GameTest
    public void moreLootingCapmodLevel5(GameTestHelper helper) {
        ETTestHelper.setFeature("more_looting", true);
        ETTestHelper.setConfigValue("more_looting_multiplier", "0.5");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("looting", 5);
        int base = 10;
        int total = lootingXp(helper, 5, base);
        ETTestHelper.assertTrue(helper, total == 35,
            "Looting 5 (capmod) with multiplier 0.5 should give 35 XP (got " + total + ")");
        helper.succeed();
    }

    @GameTest
    public void moreLootingTruncation(GameTestHelper helper) {
        ETTestHelper.setFeature("more_looting", true);
        ETTestHelper.setConfigValue("more_looting_multiplier", "0.5");
        int base = 3;
        int total = lootingXp(helper, 1, base);
        ETTestHelper.assertTrue(helper, total == 4,
            "Looting 1 x0.5 on 3 XP should truncate the boosted total to 4 (got " + total + ")");
        helper.succeed();
    }

    /**
     * has a player holding a sword at the looting level kill a zombie worth the
     * base experience, and sums the experience the zombie drops
     */
    private static int lootingXp(GameTestHelper helper, int lootingLevel, int baseXp) {
        ServerLevel world = helper.getLevel();
        ServerPlayer killer = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        if (lootingLevel > 0)
            sword.enchant(Enchants.LOOTING, lootingLevel);
        killer.setItemSlot(EquipmentSlot.MAINHAND, sword);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        try {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                zombie.setItemSlot(slot, ItemStack.EMPTY);
            }
            zombie.setBaby(false);
            zombie.setLastHurtByPlayer(killer, 100);
            Field xpField = net.minecraft.world.entity.Mob.class.getDeclaredField("xpReward");
            xpField.setAccessible(true);
            xpField.setInt(zombie, baseXp);

            AABB searchBox = zombie.getBoundingBox().inflate(3.0);
            world.getEntitiesOfClass(ExperienceOrb.class, searchBox, e -> true).forEach(e -> e.discard());

            Method dropXp = LivingEntity.class.getDeclaredMethod("dropExperience", ServerLevel.class, Entity.class);
            dropXp.setAccessible(true);
            dropXp.invoke(zombie, world, killer);

            Field pickingCount = ExperienceOrb.class.getDeclaredField("count");
            pickingCount.setAccessible(true);
            int total = 0;
            for (ExperienceOrb orb : world.getEntitiesOfClass(ExperienceOrb.class, searchBox, e -> true))
                total += orb.getValue() * pickingCount.getInt(orb);
            return total;
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
