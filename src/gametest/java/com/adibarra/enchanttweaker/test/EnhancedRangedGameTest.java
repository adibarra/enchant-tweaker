package com.adibarra.enchanttweaker.test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;

import com.adibarra.utils.ADUtils;

public class EnhancedRangedGameTest implements ETGameTest {

    @GameTest
    public void moreMultishotEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_multishot", true);
        ETTestHelper.setConfigValue("more_multishot_per_level", "2");
        ETTestHelper.setEnchantCap("multishot", 2);
        int projectiles = multishotProjectiles(helper, 2);
        ETTestHelper.assertTrue(helper, projectiles == 5,
            "Multishot II should load 5 projectiles with more_multishot enabled (got " + projectiles + ")");
        helper.succeed();
    }

    @GameTest
    public void moreMultishotDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_multishot", false);
        ETTestHelper.setEnchantCap("multishot", 2);
        int projectiles = multishotProjectiles(helper, 2);
        ETTestHelper.assertTrue(helper, projectiles == 5,
            "Multishot II should load the vanilla 5 projectiles when more_multishot disabled (got " + projectiles
                + ")");
        helper.succeed();
    }

    @GameTest
    public void moreMultishotPracticalCap(GameTestHelper helper) {
        ETTestHelper.setFeature("more_multishot", true);
        ETTestHelper.setConfigValue("more_multishot_per_level", "300");
        int projectiles = multishotProjectiles(helper, 1);
        ETTestHelper.assertTrue(helper, projectiles == 256,
            "MoreMultishot should cap practical projectile counts (got " + projectiles + ")");
        helper.succeed();
    }

    @GameTest
    public void moreFlameEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        ETTestHelper.setEnchantCap("flame", 2);
        int fireTicks = flameArrowFireTicks(helper, 2);
        ETTestHelper.assertTrue(helper, fireTicks == 140,
            "Flame II should burn target exactly 140 ticks (got " + fireTicks + " ticks)");
        helper.succeed();
    }

    @GameTest
    public void moreFlameDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_flame", false);
        ETTestHelper.setEnchantCap("flame", 2);
        int fireTicks = flameArrowFireTicks(helper, 2);
        ETTestHelper.assertTrue(helper, fireTicks == 100,
            "Flame II with more_flame disabled should burn target 100 ticks (got " + fireTicks + ")");
        helper.succeed();
    }

    @GameTest
    public void moreFlamePlayerShotKeepsWeaponLevel(GameTestHelper helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        ETTestHelper.setEnchantCap("flame", 3);
        ServerLevel world = helper.getLevel();
        ServerPlayer shooter = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchants.FLAME, 3);
        try {
            Method createArrow = ProjectileWeaponItem.class.getDeclaredMethod("createProjectile", Level.class,
                LivingEntity.class, ItemStack.class, ItemStack.class, boolean.class);
            createArrow.setAccessible(true);
            Projectile projectile = (Projectile) createArrow.invoke(bow.getItem(), world, shooter, bow,
                new ItemStack(Items.ARROW), false);
            ETTestHelper.assertTrue(helper, projectile instanceof Arrow, "bow projectile should be an ArrowEntity");

            Arrow arrow = (Arrow) projectile;
            arrow.igniteForSeconds(10);
            world.addFreshEntity(arrow);
            Zombie target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 0));
            ETTestHelper.hitEntity(arrow, target);
            ETTestHelper.assertTrue(helper, target.getRemainingFireTicks() == 180,
                "player-fired Flame III arrow should burn for 180 ticks after weapon state is unavailable (got "
                    + target.getRemainingFireTicks() + ")");
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
        helper.succeed();
    }

    @GameTest
    public void moreFlameLevelSurvivesNbtRoundTrip(GameTestHelper helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        ServerLevel world = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(0, 3, 0));
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchants.FLAME, 7);
        Arrow original = new Arrow(world, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(Items.ARROW), bow);
        original.igniteForSeconds(10);
        TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, world.registryAccess());
        original.saveWithoutId(saved);

        Arrow restored = new Arrow(EntityType.ARROW, world);
        restored.load(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), saved.buildResult()));
        restored.igniteForSeconds(10);
        Zombie target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 0));
        ETTestHelper.hitEntity(restored, target);
        ETTestHelper.assertTrue(helper, target.getRemainingFireTicks() == 340,
            "a reloaded Flame VII arrow should burn for 17 seconds (got " + target.getRemainingFireTicks() + " ticks)");
        helper.succeed();
    }

    @GameTest
    public void moreInfinityEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_infinity", true);
        ETTestHelper.setConfigValue("more_infinity_pct", "0.03");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("infinity", 34);
        Zombie shooter = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchants.INFINITY, 34);
        ItemStack arrow = new ItemStack(Items.ARROW);
        ItemStack proj = ETTestHelper.getProjectile(bow, arrow, shooter);
        ETTestHelper.assertTrue(helper, proj.has(DataComponents.INTANGIBLE_PROJECTILE),
            "Level-34 Infinity should always give intangible projectile (threshold=0)");
        helper.succeed();
    }

    @GameTest
    public void moreInfinityDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_infinity", false);
        Zombie shooter = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchants.INFINITY, 1);
        ItemStack arrow = new ItemStack(Items.ARROW);
        ItemStack proj = ETTestHelper.getProjectile(bow, arrow, shooter);
        ETTestHelper.assertTrue(helper, proj.has(DataComponents.INTANGIBLE_PROJECTILE),
            "Vanilla Infinity I should give intangible projectile when more_infinity disabled");
        helper.succeed();
    }

    @GameTest
    public void randomChanceThresholdBoundaries(GameTestHelper helper) {
        ETTestHelper.assertFalse(helper, ADUtils.bindingKeepsItem(1, Double.MAX_VALUE, 0.5f),
            "Binding I must remain unchanged even for the largest finite step");
        ETTestHelper.assertTrue(helper, ADUtils.bindingKeepsItem(5, 0.125, 0.5f),
            "Binding roll exactly at the keep threshold should keep the item");
        ETTestHelper.assertFalse(helper, ADUtils.bindingKeepsItem(5, 0.125, Math.nextDown(0.5f)),
            "Binding roll immediately below the keep threshold should drop the item");
        ETTestHelper.assertTrue(helper, ADUtils.infinityPreservesArrow(2, 0.25, 0.5f),
            "Infinity roll exactly at the preserve threshold should preserve the arrow");
        ETTestHelper.assertFalse(helper, ADUtils.infinityPreservesArrow(2, 0.25, Math.nextDown(0.5f)),
            "Infinity roll immediately below the preserve threshold should consume the arrow");
        helper.succeed();
    }

    @GameTest
    public void moreChannelingEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_channeling", true);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("channeling", 2);
        ServerLevel world = helper.getLevel();
        float[] originalRainGradients = ETTestHelper.snapshotRainGradient(world);
        world.getServer().setWeatherParameters(0, 100000, true, false);
        ETTestHelper.forceRainGradient(world, 1.0f);
        try {
            ETTestHelper.assertTrue(helper, channelingSummonsLightning(helper, 2),
                "MoreChanneling II should summon lightning in rain (no lightning spawned)");
        } finally {
            world.getServer().setWeatherParameters(100000, 0, false, false);
            ETTestHelper.restoreRainGradient(world, originalRainGradients);
        }
        helper.succeed();
    }

    @GameTest
    public void moreChannelingDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_channeling", false);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("channeling", 2);
        ServerLevel world = helper.getLevel();
        world.getServer().setWeatherParameters(0, 100000, true, false);
        try {
            ETTestHelper.assertFalse(helper, channelingSummonsLightning(helper, 2),
                "Channeling II in rain (no thunder) without mixin should NOT summon lightning");
        } finally {
            world.getServer().setWeatherParameters(100000, 0, false, false);
        }
        helper.succeed();
    }

    @GameTest
    public void moreChannelingLevel1RainNoLightning(GameTestHelper helper) {
        ETTestHelper.setFeature("more_channeling", true);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("channeling", 1);
        ServerLevel world = helper.getLevel();
        float[] originalRainGradients = ETTestHelper.snapshotRainGradient(world);
        world.getServer().setWeatherParameters(0, 100000, true, false);
        ETTestHelper.forceRainGradient(world, 1.0f);
        try {
            ETTestHelper.assertFalse(helper, channelingSummonsLightning(helper, 1),
                "Channeling I in rain should NOT summon lightning even with more_channeling enabled");
        } finally {
            world.getServer().setWeatherParameters(100000, 0, false, false);
            ETTestHelper.restoreRainGradient(world, originalRainGradients);
        }
        helper.succeed();
    }

    @GameTest
    public void moreMultishotLevel1Vanilla(GameTestHelper helper) {
        ETTestHelper.setFeature("more_multishot", true);
        ETTestHelper.setConfigValue("more_multishot_per_level", "2");
        int projectiles = multishotProjectiles(helper, 1);
        ETTestHelper.assertTrue(helper, projectiles == 3,
            "Multishot I with more_multishot should still load 3 projectiles (got " + projectiles + ")");
        helper.succeed();
    }

    @GameTest
    public void moreMultishotLevel3(GameTestHelper helper) {
        ETTestHelper.setFeature("more_multishot", true);
        ETTestHelper.setConfigValue("more_multishot_per_level", "2");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("multishot", 3);
        int projectiles = multishotProjectiles(helper, 3);
        ETTestHelper.assertTrue(helper, projectiles == 7,
            "Multishot III should load 7 projectiles (got " + projectiles + ")");
        helper.succeed();
    }

    @GameTest
    public void moreFlameLevel1Vanilla(GameTestHelper helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        int fireTicks = flameArrowFireTicks(helper, 1);
        ETTestHelper.assertTrue(helper, fireTicks == 100,
            "Flame I with more_flame enabled should still burn 100 ticks (got " + fireTicks + ")");
        helper.succeed();
    }

    @GameTest
    public void moreInfinityLevel1Consumes(GameTestHelper helper) {
        ETTestHelper.setFeature("more_infinity", true);
        ETTestHelper.setConfigValue("more_infinity_pct", "0.0");
        Zombie shooter = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchants.INFINITY, 1);
        ItemStack projectile = ETTestHelper.getProjectile(bow, new ItemStack(Items.ARROW), shooter);
        ETTestHelper.assertFalse(helper, projectile.has(DataComponents.INTANGIBLE_PROJECTILE),
            "MoreInfinity level 1 with zero free-shot rate must consume the arrow");
        helper.succeed();
    }

    @GameTest
    public void moreInfinityCustomRateZero(GameTestHelper helper) {
        ETTestHelper.setFeature("more_infinity", true);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("infinity", 34);
        ETTestHelper.setConfigValue("more_infinity_pct", "0.0");
        ServerLevel world = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchants.INFINITY, 34);
        player.getInventory().setItem(0, bow);
        player.getInventory().add(new ItemStack(Items.ARROW, 64));
        int before = player.getInventory().countItem(Items.ARROW);
        final int shots = 5;
        for (int i = 0; i < shots; i++) {
            bow.getItem().use(world, player, InteractionHand.MAIN_HAND);
            bow.getItem().releaseUsing(bow, world, player, 0);
        }
        int after = player.getInventory().countItem(Items.ARROW);
        ETTestHelper.assertTrue(helper, after == before - shots,
            "more_infinity_pct=0.0 must consume one arrow per shot: expected " + (before - shots) + " (got " + after
                + ")");
        helper.succeed();
    }

    @GameTest
    public void moreMultishotCustomPerLevel(GameTestHelper helper) {
        ETTestHelper.setFeature("more_multishot", true);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("multishot", 2);
        ETTestHelper.setConfigValue("more_multishot_per_level", "3");
        int projectiles = multishotProjectiles(helper, 2);
        ETTestHelper.assertTrue(helper, projectiles == 7,
            "Multishot II with per_level=3 should load 7 projectiles (got " + projectiles + ")");
        helper.succeed();
    }

    @GameTest
    public void moreFlameCustomPerLevel(GameTestHelper helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("flame", 2);
        ETTestHelper.setConfigValue("more_flame_per_level", "5");
        int fireTicks = flameArrowFireTicks(helper, 2);
        ETTestHelper.assertTrue(helper, fireTicks == 200,
            "Flame II with per_level=5 should burn 200 ticks (got " + fireTicks + ")");
        helper.succeed();
    }

    @GameTest
    public void moreFlameLevel0Vanilla(GameTestHelper helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        int fireTicks = flameArrowFireTicks(helper, 0);
        ETTestHelper.assertTrue(helper, fireTicks == 100,
            "Non-Flame fire arrow (flameLevel 0) should burn vanilla 100 ticks (got " + fireTicks + ")");
        helper.succeed();
    }

    @GameTest
    public void moreFlameNegativePerLevelVanilla(GameTestHelper helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "-3");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("flame", 2);
        int fireTicks = flameArrowFireTicks(helper, 2);
        ETTestHelper.assertTrue(helper, fireTicks == 100,
            "Flame II with negative per_level should clamp to vanilla 100 ticks (got " + fireTicks + ")");
        helper.succeed();
    }

    @GameTest
    public void moreMultishotNegativePerLevel(GameTestHelper helper) {
        ETTestHelper.setFeature("more_multishot", true);
        ETTestHelper.setConfigValue("more_multishot_per_level", "-2");
        ETTestHelper.setEnchantCap("multishot", 2);
        int projectiles = multishotProjectiles(helper, 2);
        ETTestHelper.assertTrue(helper, projectiles == 1,
            "Multishot II with negative per_level should load exactly 1 projectile (got " + projectiles + ")");
        helper.succeed();
    }

    @GameTest
    public void moreChannelingClearWeatherNoLightning(GameTestHelper helper) {
        ETTestHelper.setFeature("more_channeling", true);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("channeling", 2);
        ServerLevel world = helper.getLevel();
        float[] originalRainGradients = ETTestHelper.snapshotRainGradient(world);
        world.getServer().setWeatherParameters(100000, 0, false, false);
        ETTestHelper.forceRainGradient(world, 0.0f);
        try {
            ETTestHelper.assertFalse(helper, channelingSummonsLightning(helper, 2),
                "MoreChanneling II in CLEAR weather must NOT summon lightning (isRaining false-branch)");
        } finally {
            world.getServer().setWeatherParameters(100000, 0, false, false);
            ETTestHelper.restoreRainGradient(world, originalRainGradients);
        }
        helper.succeed();
    }

    @GameTest
    public void moreFlameEndToEndRealShot(GameTestHelper helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        ETTestHelper.setEnchantCap("flame", 2);
        ServerLevel world = helper.getLevel();
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack flameBow = new ItemStack(Items.BOW);
        flameBow.enchant(Enchants.FLAME, 2);
        player.getInventory().setItem(0, flameBow);
        player.getInventory().add(new ItemStack(Items.ARROW, 8));
        AABB search = player.getBoundingBox().inflate(64.0);
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getEnchantmentLevel(Enchants.FLAME, player) == 2,
            "Player should read Flame II from the mainhand bow");
        int before = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size();
        flameBow.getItem().use(world, player, InteractionHand.MAIN_HAND);
        flameBow.getItem().releaseUsing(flameBow, world, player, 0);
        List<AbstractArrow> arrows = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true);
        ETTestHelper.assertTrue(helper, arrows.size() == before + 1,
            "Flame bow should fire exactly one arrow (before=" + before + ", after=" + arrows.size() + ")");
        AbstractArrow arrow = arrows.get(arrows.size() - 1);
        ETTestHelper.assertTrue(helper, arrow.isOnFire(), "Arrow from a Flame bow should spawn on fire");
        ETTestHelper.assertTrue(helper, arrow.getOwner() != null && arrow.getOwner().getUUID().equals(player.getUUID()),
            "Fired arrow's owner should be the shooting player");

        Zombie target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 2, 1));
        ETTestHelper.hitEntity(arrow, target);
        ETTestHelper.assertTrue(helper, target.getRemainingFireTicks() == 140,
            "Flame II shot should burn the target 7s = 140 ticks (got " + target.getRemainingFireTicks() + ")");
        helper.succeed();
    }

    @GameTest
    public void moreInfinityCreativeNoConsume(GameTestHelper helper) {
        ETTestHelper.setFeature("more_infinity", true);
        ETTestHelper.setConfigValue("more_infinity_pct", "0.03");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("infinity", 5);
        ServerLevel world = helper.getLevel();
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        AABB search = player.getBoundingBox().inflate(64.0);
        ItemStack plainBow = new ItemStack(Items.BOW);
        player.getInventory().setItem(0, plainBow);
        player.getInventory().add(new ItemStack(Items.ARROW, 64));
        int arrowsInvBefore = player.getInventory().countItem(Items.ARROW);
        int entBefore = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size();
        plainBow.getItem().use(world, player, InteractionHand.MAIN_HAND);
        plainBow.getItem().releaseUsing(plainBow, world, player, 0);
        int entAfter = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size();
        ETTestHelper.assertTrue(helper, entAfter == entBefore + 1,
            "Creative shot should spawn one arrow (before=" + entBefore + ", after=" + entAfter + ")");
        ETTestHelper.assertTrue(helper, player.getInventory().countItem(Items.ARROW) == arrowsInvBefore,
            "Creative shot must not consume inventory arrows (before=" + arrowsInvBefore + ", after="
                + player.getInventory().countItem(Items.ARROW) + ")");

        ItemStack infBow = new ItemStack(Items.BOW);
        infBow.enchant(Enchants.INFINITY, 5);
        player.getInventory().setItem(0, infBow);
        int base = player.getInventory().countItem(Items.ARROW);
        for (int i = 0; i < 20; i++) {
            infBow.getItem().use(world, player, InteractionHand.MAIN_HAND);
            infBow.getItem().releaseUsing(infBow, world, player, 0);
            ETTestHelper.assertTrue(helper, player.getInventory().countItem(Items.ARROW) == base,
                "Creative Infinity shots must never consume arrows (iteration " + i + ", got "
                    + player.getInventory().countItem(Items.ARROW) + ")");
        }
        helper.succeed();
    }

    @GameTest
    public void moreChannelingThunderstormLightning(GameTestHelper helper) {
        ETTestHelper.setFeature("more_channeling", true);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("channeling", 1);
        ServerLevel world = helper.getLevel();
        float[] originalRainGradients = ETTestHelper.snapshotRainGradient(world);
        world.getServer().setWeatherParameters(0, 100000, true, true);
        forceThunderGradient(world, 1.0f);
        try {
            ETTestHelper.assertTrue(helper, channelingSummonsLightning(helper, 1),
                "Channeling I in a real thunderstorm should summon lightning (orig short-circuit)");
        } finally {
            world.getServer().setWeatherParameters(100000, 0, false, false);
            forceThunderGradient(world, 0.0f);
            ETTestHelper.restoreRainGradient(world, originalRainGradients);
        }
        helper.succeed();
    }

    @GameTest
    public void moreFlameUncappedLevel3(GameTestHelper helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("flame", 3);
        int fireTicks = flameArrowFireTicks(helper, 3);
        ETTestHelper.assertTrue(helper, fireTicks == 180,
            "Flame III should burn 9s = 180 ticks (got " + fireTicks + ")");
        helper.succeed();
    }

    @GameTest
    public void moreInfinityRealPathFreeConsume(GameTestHelper helper) {
        ETTestHelper.setFeature("more_infinity", true);
        ServerLevel world = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchants.INFINITY, 1);
        player.getInventory().setItem(0, bow);
        player.getInventory().add(new ItemStack(Items.ARROW, 64));
        AABB search = player.getBoundingBox().inflate(64.0);
        ETTestHelper.setConfigValue("more_infinity_pct", "1.0");
        int freeBefore = player.getInventory().countItem(Items.ARROW);
        int entBefore = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size();
        bow.getItem().use(world, player, InteractionHand.MAIN_HAND);
        bow.getItem().releaseUsing(bow, world, player, 0);
        int entAfter = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size();
        ETTestHelper.assertTrue(helper, entAfter == entBefore + 1,
            "FREE shot should spawn one arrow (before=" + entBefore + ", after=" + entAfter + ")");
        ETTestHelper.assertTrue(helper, player.getInventory().countItem(Items.ARROW) == freeBefore,
            "FREE shot (pct=1.0) must not consume an arrow (before=" + freeBefore + ", after="
                + player.getInventory().countItem(Items.ARROW) + ")");

        ETTestHelper.setConfigValue("more_infinity_pct", "0.0");
        int consumeBefore = player.getInventory().countItem(Items.ARROW);
        int entBefore2 = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size();
        bow.getItem().use(world, player, InteractionHand.MAIN_HAND);
        bow.getItem().releaseUsing(bow, world, player, 0);
        int entAfter2 = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size();
        ETTestHelper.assertTrue(helper, entAfter2 == entBefore2 + 1,
            "CONSUME shot should spawn one arrow (before=" + entBefore2 + ", after=" + entAfter2 + ")");
        ETTestHelper.assertTrue(helper, player.getInventory().countItem(Items.ARROW) == consumeBefore - 1,
            "CONSUME shot (pct=0.0) must consume exactly one arrow (before=" + consumeBefore + ", after="
                + player.getInventory().countItem(Items.ARROW) + ")");
        helper.succeed();
    }

    @GameTest
    public void moreMultishotRealFireEntities(GameTestHelper helper) {
        ETTestHelper.setFeature("more_multishot", true);
        ETTestHelper.setConfigValue("more_multishot_per_level", "2");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("multishot", 2);
        ServerLevel world = helper.getLevel();
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.enchant(Enchants.MULTISHOT, 2);
        player.getInventory().setItem(0, crossbow);
        player.getInventory().add(new ItemStack(Items.ARROW, 64));
        AABB search = player.getBoundingBox().inflate(64.0);
        int before = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size();
        crossbow.getItem().use(world, player, InteractionHand.MAIN_HAND);
        crossbow.getItem().onUseTick(world, player, crossbow, 0);
        crossbow.getItem().use(world, player, InteractionHand.MAIN_HAND);
        int spawned = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size() - before;
        ETTestHelper.assertTrue(helper, spawned == 5,
            "Multishot II (per_level=2) should fire 5 arrow entities (got " + spawned + ")");
        helper.succeed();
    }

    @GameTest
    public void moreMultishotRealFireDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_multishot", false);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("multishot", 2);
        ServerLevel world = helper.getLevel();
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.enchant(Enchants.MULTISHOT, 2);
        player.getInventory().setItem(0, crossbow);
        player.getInventory().add(new ItemStack(Items.ARROW, 64));
        AABB search = player.getBoundingBox().inflate(64.0);
        int before = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size();
        crossbow.getItem().use(world, player, InteractionHand.MAIN_HAND);
        crossbow.getItem().onUseTick(world, player, crossbow, 0);
        crossbow.getItem().use(world, player, InteractionHand.MAIN_HAND);
        int spawned = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size() - before;
        ETTestHelper.assertTrue(helper, spawned == 5,
            "Vanilla Multishot II should fire 5 arrow entities when more_multishot disabled (got " + spawned + ")");
        helper.succeed();
    }

    @GameTest
    public void moreFlameHugePerLevelClamped(GameTestHelper helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "200000000");
        ETTestHelper.setEnchantCap("flame", 2);
        int fireTicks = flameArrowFireTicks(helper, 2);
        ETTestHelper.assertTrue(helper, fireTicks == Integer.MAX_VALUE,
            "Huge more_flame_per_level should clamp to the largest safe tick count (got " + fireTicks + ")");
        helper.succeed();
    }

    @GameTest
    public void moreFlameArrowNotOnFire(GameTestHelper helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        ETTestHelper.setEnchantCap("flame", 2);
        ServerLevel world = helper.getLevel();
        Zombie shooter = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack flameBow = new ItemStack(Items.BOW);
        flameBow.enchant(Enchants.FLAME, 2);
        shooter.setItemSlot(EquipmentSlot.MAINHAND, flameBow);
        BlockPos spawnPos = helper.absolutePos(new BlockPos(0, 3, 0));
        Arrow arrow = new Arrow(world, (double) spawnPos.getX(), (double) spawnPos.getY(), (double) spawnPos.getZ(),
            new ItemStack(Items.ARROW), flameBow);
        arrow.setOwner(shooter);
        world.addFreshEntity(arrow);
        arrow.clearFire();
        Zombie target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 0));
        int fireTicksBefore = target.getRemainingFireTicks();
        ETTestHelper.hitEntity(arrow, target);
        ETTestHelper.assertTrue(helper,
            target.getRemainingFireTicks() == fireTicksBefore && target.getRemainingFireTicks() <= 0,
            "A non-burning arrow must not set the target on fire regardless of Flame level (before " + fireTicksBefore
                + ", after " + target.getRemainingFireTicks() + ")");
        helper.succeed();
    }

    @GameTest
    public void moreFlameNullOwner(GameTestHelper helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        ServerLevel world = helper.getLevel();
        BlockPos spawnPos = helper.absolutePos(new BlockPos(0, 3, 0));
        Arrow arrow = new Arrow(world, (double) spawnPos.getX(), (double) spawnPos.getY(), (double) spawnPos.getZ(),
            new ItemStack(Items.ARROW), null);
        arrow.igniteForSeconds(10);
        world.addFreshEntity(arrow);
        Zombie target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 0));
        ETTestHelper.hitEntity(arrow, target);
        ETTestHelper.assertTrue(helper, target.getRemainingFireTicks() == 100,
            "An on-fire arrow with a null owner (flameLevel 0) should burn vanilla 100 ticks (got "
                + target.getRemainingFireTicks() + ")");
        helper.succeed();
    }

    @GameTest
    public void moreInfinityNonArrowProjectileConsumed(GameTestHelper helper) {
        ETTestHelper.setFeature("more_infinity", true);
        ETTestHelper.setConfigValue("more_infinity_pct", "1.0");
        Zombie shooter = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchants.INFINITY, 1);
        ItemStack plain = ETTestHelper.getProjectile(bow, new ItemStack(Items.ARROW), shooter);
        ETTestHelper.assertTrue(helper, plain.has(DataComponents.INTANGIBLE_PROJECTILE),
            "Plain arrow at pct=1.0 should be free (intangible) - the contrast case");
        ItemStack spectral = ETTestHelper.getProjectile(bow, new ItemStack(Items.SPECTRAL_ARROW), shooter);
        ETTestHelper.assertFalse(helper, spectral.has(DataComponents.INTANGIBLE_PROJECTILE),
            "Spectral arrow must never be armed free by MoreInfinity (vanilla Items.ARROW gate)");
        ItemStack tipped = ETTestHelper.getProjectile(bow, new ItemStack(Items.TIPPED_ARROW), shooter);
        ETTestHelper.assertFalse(helper, tipped.has(DataComponents.INTANGIBLE_PROJECTILE),
            "Tipped arrow must never be armed free by MoreInfinity (vanilla Items.ARROW gate)");
        helper.succeed();
    }

    @GameTest
    public void moreInfinityNegativePctAlwaysConsumes(GameTestHelper helper) {
        ETTestHelper.setFeature("more_infinity", true);
        ETTestHelper.setConfigValue("more_infinity_pct", "-1.0");
        Zombie shooter = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchants.INFINITY, 1);
        for (int i = 0; i < 20; i++) {
            ItemStack proj = ETTestHelper.getProjectile(bow, new ItemStack(Items.ARROW), shooter);
            ETTestHelper.assertFalse(helper, proj.has(DataComponents.INTANGIBLE_PROJECTILE),
                "Negative more_infinity_pct must always consume the arrow (iteration " + i + ")");
        }
        helper.succeed();
    }

    @GameTest
    public void moreMultishotCapmodHighLevel(GameTestHelper helper) {
        ETTestHelper.setFeature("more_multishot", true);
        ETTestHelper.setConfigValue("more_multishot_per_level", "2");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("multishot", 10);
        int projectiles = multishotProjectiles(helper, 10);
        ETTestHelper.assertTrue(helper, projectiles == 21,
            "Multishot 10 (capmod) with per_level=2 should load 21 projectiles (got " + projectiles + ")");
        helper.succeed();
    }

    /**
     * loads a multishot crossbow from a creative player's arrows and counts the
     * charged projectiles
     */
    private static int multishotProjectiles(GameTestHelper helper, int level) {
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.enchant(Enchants.MULTISHOT, level);
        player.getInventory().add(new ItemStack(Items.ARROW, 64));
        return ETTestHelper.loadProjectiles(player, crossbow).size();
    }

    /**
     * hits a zombie with a burning arrow shot by a zombie holding a bow with the
     * flame level, and gets the target's fire ticks
     */
    private static int flameArrowFireTicks(GameTestHelper helper, int flameLevel) {
        ServerLevel world = helper.getLevel();
        Zombie shooter = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack bow = new ItemStack(Items.BOW);
        if (flameLevel > 0)
            bow.enchant(Enchants.FLAME, flameLevel);
        shooter.setItemSlot(EquipmentSlot.MAINHAND, bow);
        BlockPos spawnPos = helper.absolutePos(new BlockPos(0, 3, 0));
        Arrow arrow = new Arrow(world, spawnPos.getX(), spawnPos.getY(), spawnPos.getZ(), new ItemStack(Items.ARROW),
            bow);
        arrow.setOwner(shooter);
        arrow.igniteForSeconds(10);
        world.addFreshEntity(arrow);
        Zombie target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 0));
        ETTestHelper.hitEntity(arrow, target);
        return target.getRemainingFireTicks();
    }

    /**
     * hits a zombie high in the sky with a channeling trident, reports whether
     * lightning struck, and removes every entity it created
     */
    private static boolean channelingSummonsLightning(GameTestHelper helper, int level) {
        ServerLevel world = helper.getLevel();
        BlockPos absBase = helper.absolutePos(new BlockPos(0, 0, 0));
        double skyY = world.getMaxY() - 19.0;
        Zombie target = EntityType.ZOMBIE.create(world, EntitySpawnReason.COMMAND);
        target.setPosRaw(absBase.getX() + 0.5, skyY, absBase.getZ() + 0.5);
        world.addFreshEntity(target);
        Zombie owner = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 0));
        ItemStack tridentStack = new ItemStack(Items.TRIDENT);
        tridentStack.enchant(Enchants.CHANNELING, level);
        ThrownTrident trident = new ThrownTrident(world, owner, tridentStack);
        trident.setPosRaw(absBase.getX() + 0.5, skyY + 2.0, absBase.getZ() + 0.5);
        world.addFreshEntity(trident);
        AABB searchBox = new AABB(absBase.getX() - 10, skyY - 10, absBase.getZ() - 10, absBase.getX() + 10, skyY + 20,
            absBase.getZ() + 10);
        try {
            ETTestHelper.hitEntity(trident, target);
            return !world.getEntities(EntityType.LIGHTNING_BOLT, searchBox, e -> true).isEmpty();
        } finally {
            target.discard();
            trident.discard();
            world.getEntities(EntityType.LIGHTNING_BOLT, searchBox, e -> true).forEach(Entity::discard);
        }
    }

    private static void forceThunderGradient(ServerLevel world, float gradient) {
        try {
            for (String name : new String[]{"thunderLevel", "oThunderLevel", "rainLevel", "oRainLevel"}) {
                Field f = Level.class.getDeclaredField(name);
                f.setAccessible(true);
                f.setFloat(world, gradient);
            }
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("forceThunderGradient reflection failed", e);
        }
    }
}
