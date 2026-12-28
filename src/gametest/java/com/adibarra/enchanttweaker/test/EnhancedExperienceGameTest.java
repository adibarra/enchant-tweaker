package com.adibarra.enchanttweaker.test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.GameMode;

import com.adibarra.enchanttweaker.MendingCost;

public class EnhancedExperienceGameTest implements ETGameTest {

    /** the experience a repair costs with a mending level, 50% in vanilla */
    private static int mendingCost(int level, int repaired) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.MENDING, level);
        return MendingCost.of(sword, repaired, repaired / 2);
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMendingEnabled(TestContext helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setConfigValue("more_mending_step", "0.05");
        ETTestHelper.setConfigValue("more_mending_floor", "0.1");

        int levelOneCost = mendingCost(1, 100);
        helper.assertTrue(levelOneCost == 55,
            "MoreMending level 1 should reduce the repair cost to 55 (got " + levelOneCost + ")");

        int integerBoundaryCost = mendingCost(6, 10);
        helper.assertTrue(integerBoundaryCost == 3,
            "MoreMending level 6 should preserve the exact integer boundary (got " + integerBoundaryCost + ")");

        int floorCost = mendingCost(10, 100);
        helper.assertTrue(floorCost == 10,
            "MoreMending level 10 should clamp the repair cost to the configured floor of 10 (got " + floorCost + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMendingDisabled(TestContext helper) {
        ETTestHelper.setFeature("more_mending", false);
        int cost = mendingCost(1, 100);
        helper.assertTrue(cost == 50, "the vanilla cost of 100 durability should return 50 (got " + cost + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMendingHighLevel(TestContext helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setConfigValue("more_mending_step", "0.05");
        ETTestHelper.setConfigValue("more_mending_floor", "0.1");
        ETTestHelper.setFeature("better_mending", false);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("mending", 10);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        ItemStack mendingSword = new ItemStack(Items.DIAMOND_SWORD);
        mendingSword.addEnchantment(Enchants.MENDING, 10);
        mendingSword.setDamage(200);
        player.getInventory().setStack(0, mendingSword);
        ExperienceOrbEntity orb = ETTestHelper.experienceOrb(helper, 100);
        int remaining = ETTestHelper.repairPlayerGears(orb, player, 100);
        helper.assertTrue(remaining == 80,
            "MoreMending level 10 should leave exactly 80 XP (remaining=" + remaining + "; vanilla would be 0)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMendingBetterMendingCombined(TestContext helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setFeature("better_mending", true);
        ETTestHelper.setConfigValue("more_mending_step", "0.05");
        ETTestHelper.setConfigValue("more_mending_floor", "0.1");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("mending", 5);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        ItemStack mendingSword = new ItemStack(Items.DIAMOND_SWORD);
        mendingSword.addEnchantment(Enchants.MENDING, 5);
        mendingSword.setDamage(40);
        player.getInventory().setStack(0, mendingSword);
        ExperienceOrbEntity orb = ETTestHelper.experienceOrb(helper, 100);
        int remaining = ETTestHelper.repairPlayerGears(orb, player, 100);
        helper.assertTrue(remaining == 86,
            "Combined MoreMending+BetterMending should use the item's actual Mending level (remaining=" + remaining
                + ", expected 86; the old level-0 bug would give 76)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMendingFloorClampNoCrash(TestContext helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setConfigValue("more_mending_step", "0.05");
        ETTestHelper.setConfigValue("more_mending_floor", "0.9");
        int cost = mendingCost(1, 100);
        helper.assertTrue(cost == 60,
            "MoreMending with floor=0.9 (>0.6) should clamp the floor to 0.6 and return 60 without crashing (got "
                + cost + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMendingCustomStepAndFloor(TestContext helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setConfigValue("more_mending_step", "0.1");
        ETTestHelper.setConfigValue("more_mending_floor", "0.05");
        int cost = mendingCost(1, 100);
        helper.assertTrue(cost == 50, "MoreMending with step 0.1 should cost 50 at level 1 (got " + cost + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreLootingEnabled(TestContext helper) {
        ETTestHelper.setFeature("more_looting", true);
        ETTestHelper.setConfigValue("more_looting_multiplier", "0.5");
        int base = 10;
        int total = lootingXp(helper, 3, base);
        helper.assertTrue(total == 25, "MoreLooting (Looting III, x0.5) should boost 10 XP to 25 (got " + total + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreLootingDisabled(TestContext helper) {
        ETTestHelper.setFeature("more_looting", false);
        int base = 10;
        int total = lootingXp(helper, 3, base);
        helper.assertTrue(total == base,
            "MoreLooting disabled should not boost XP: expected " + base + " (got " + total + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreLootingCustomMultiplier(TestContext helper) {
        ETTestHelper.setFeature("more_looting", true);
        ETTestHelper.setConfigValue("more_looting_multiplier", "1.0");
        int base = 10;
        int total = lootingXp(helper, 2, base);
        helper.assertTrue(total == 30,
            "MoreLooting with multiplier=1.0 and Looting II should give 30 XP (got " + total + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreLootingNegativeMultiplier(TestContext helper) {
        ETTestHelper.setFeature("more_looting", true);
        ETTestHelper.setConfigValue("more_looting_multiplier", "-1.0");
        int base = 10;
        int total = lootingXp(helper, 3, base);
        helper.assertTrue(total == base,
            "Negative more_looting_multiplier should clamp to 0 -> XP unchanged at " + base + " (got " + total + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMendingLevelScalingRealPath(TestContext helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setFeature("better_mending", false);
        ETTestHelper.setConfigValue("more_mending_step", "0.05");
        ETTestHelper.setConfigValue("more_mending_floor", "0.1");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("mending", 3);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        int[] levels = {1, 2, 3};
        int[] expected = {45, 50, 55};
        for (int idx = 0; idx < levels.length; idx++) {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.addEnchantment(Enchants.MENDING, levels[idx]);
            sword.setDamage(100);
            player.getInventory().setStack(0, sword);
            ExperienceOrbEntity orb = ETTestHelper.experienceOrb(helper, 100);
            int remaining = ETTestHelper.repairPlayerGears(orb, player, 100);
            helper.assertTrue(remaining == expected[idx],
                "MoreMending level " + levels[idx] + " should leave " + expected[idx] + " XP (got " + remaining + ")");
            helper.assertTrue(sword.getDamage() == 0, "MoreMending level " + levels[idx]
                + " should fully repair the sword (damage=" + sword.getDamage() + ")");
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMendingNegativeFloorFreeRepair(TestContext helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setFeature("better_mending", false);
        ETTestHelper.setConfigValue("more_mending_step", "0.05");
        ETTestHelper.setConfigValue("more_mending_floor", "-0.5");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("mending", 12);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.MENDING, 12);
        sword.setDamage(100);
        player.getInventory().setStack(0, sword);
        ExperienceOrbEntity orb = ETTestHelper.experienceOrb(helper, 100);
        int remaining = ETTestHelper.repairPlayerGears(orb, player, 100);
        helper.assertTrue(remaining == 100,
            "Negative floor clamps to 0 -> factor 0 -> free repair, all 100 XP kept (got " + remaining + ")");
        helper.assertTrue(sword.getDamage() == 0,
            "Free repair should fully mend the sword (damage=" + sword.getDamage() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMendingZeroStepNoScaling(TestContext helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setFeature("better_mending", false);
        ETTestHelper.setConfigValue("more_mending_step", "0.0");
        ETTestHelper.setConfigValue("more_mending_floor", "0.1");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("mending", 5);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.MENDING, 5);
        sword.setDamage(100);
        player.getInventory().setStack(0, sword);
        ExperienceOrbEntity orb = ETTestHelper.experienceOrb(helper, 100);
        int remaining = ETTestHelper.repairPlayerGears(orb, player, 100);
        helper.assertTrue(remaining == 40,
            "step=0 pins factor at 0.6 -> cost 60 -> remaining 40 (got " + remaining + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMendingMultiItemRecursion(TestContext helper) {
        ETTestHelper.setFeature("more_mending", true);
        ETTestHelper.setFeature("better_mending", false);
        ETTestHelper.setConfigValue("more_mending_step", "0.05");
        ETTestHelper.setConfigValue("more_mending_floor", "0.1");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("mending", 5);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.addEnchantment(Enchants.MENDING, 1);
        helmet.setDamage(20);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.MENDING, 5);
        sword.setDamage(40);
        player.getInventory().armor.set(3, helmet);
        player.getInventory().setStack(0, sword);
        ExperienceOrbEntity orb = ETTestHelper.experienceOrb(helper, 1000);
        int remaining = ETTestHelper.repairPlayerGears(orb, player, 1000);
        helper.assertTrue(remaining == 975,
            "Per-item capture: cost 11 (L1 helmet) + 14 (L5 sword) -> remaining 975 (got " + remaining + ")");
        helper.assertTrue(helmet.getDamage() == 0 && sword.getDamage() == 0,
            "Both Mending items should be fully repaired (helmet=" + helmet.getDamage() + ", sword=" + sword.getDamage()
                + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreLootingZeroLevelGuard(TestContext helper) {
        ETTestHelper.setFeature("more_looting", true);
        ETTestHelper.setConfigValue("more_looting_multiplier", "0.5");
        int base = 10;
        int total = lootingXp(helper, 0, base);
        helper.assertTrue(total == base,
            "lootingLevel<=0 guard should leave XP unchanged at " + base + " (got " + total + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreLootingCapmodLevel5(TestContext helper) {
        ETTestHelper.setFeature("more_looting", true);
        ETTestHelper.setConfigValue("more_looting_multiplier", "0.5");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("looting", 5);
        int base = 10;
        int total = lootingXp(helper, 5, base);
        helper.assertTrue(total == 35, "Looting 5 (capmod) with multiplier 0.5 should give 35 XP (got " + total + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreLootingTruncation(TestContext helper) {
        ETTestHelper.setFeature("more_looting", true);
        ETTestHelper.setConfigValue("more_looting_multiplier", "0.5");
        int base = 3;
        int total = lootingXp(helper, 1, base);
        helper.assertTrue(total == 4,
            "Looting 1 x0.5 on 3 XP should truncate the boosted total to 4 (got " + total + ")");
        helper.complete();
    }

    /**
     * has a player holding a sword at the looting level kill a zombie worth the
     * base experience, and sums the experience the zombie drops
     */
    private static int lootingXp(TestContext helper, int lootingLevel, int baseXp) {
        ServerWorld world = helper.getWorld();
        ServerPlayerEntity killer = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        if (lootingLevel > 0)
            sword.addEnchantment(Enchants.LOOTING, lootingLevel);
        killer.equipStack(EquipmentSlot.MAINHAND, sword);
        ZombieEntity zombie = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        try {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                zombie.equipStack(slot, ItemStack.EMPTY);
            }
            zombie.setBaby(false);
            Field attackingPlayerField = LivingEntity.class.getDeclaredField("attackingPlayer");
            attackingPlayerField.setAccessible(true);
            attackingPlayerField.set(zombie, killer);
            Field playerHitTimerField = LivingEntity.class.getDeclaredField("playerHitTimer");
            playerHitTimerField.setAccessible(true);
            playerHitTimerField.setInt(zombie, 100);
            Field xpField = net.minecraft.entity.mob.MobEntity.class.getDeclaredField("experiencePoints");
            xpField.setAccessible(true);
            xpField.setInt(zombie, baseXp);

            Box searchBox = zombie.getBoundingBox().expand(3.0);
            world.getEntitiesByClass(ExperienceOrbEntity.class, searchBox, e -> true).forEach(e -> e.discard());

            Method dropXp = LivingEntity.class.getDeclaredMethod("dropExperience", ServerWorld.class, Entity.class);
            dropXp.setAccessible(true);
            dropXp.invoke(zombie, world, killer);

            Field pickingCount = ExperienceOrbEntity.class.getDeclaredField("pickingCount");
            pickingCount.setAccessible(true);
            int total = 0;
            for (ExperienceOrbEntity orb : world.getEntitiesByClass(ExperienceOrbEntity.class, searchBox, e -> true))
                total += orb.getExperienceAmount() * pickingCount.getInt(orb);
            return total;
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
