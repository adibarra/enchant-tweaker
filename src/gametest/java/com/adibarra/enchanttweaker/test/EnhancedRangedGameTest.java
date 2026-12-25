package com.adibarra.enchanttweaker.test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.GameMode;
import net.minecraft.world.World;

import com.adibarra.utils.ADUtils;

public class EnhancedRangedGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMultishotEnabled(TestContext helper) {
        ETTestHelper.setFeature("more_multishot", true);
        ETTestHelper.setConfigValue("more_multishot_per_level", "2");
        ETTestHelper.setEnchantCap("multishot", 2);
        int projectiles = multishotProjectiles(helper, 2);
        helper.assertTrue(projectiles == 5,
            "Multishot II should load 5 projectiles with more_multishot enabled (got " + projectiles + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMultishotDisabled(TestContext helper) {
        ETTestHelper.setFeature("more_multishot", false);
        ETTestHelper.setEnchantCap("multishot", 2);
        int projectiles = multishotProjectiles(helper, 2);
        helper.assertTrue(projectiles == 5,
            "Multishot II should load the vanilla 5 projectiles when more_multishot disabled (got " + projectiles
                + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMultishotPracticalCap(TestContext helper) {
        ETTestHelper.setFeature("more_multishot", true);
        ETTestHelper.setConfigValue("more_multishot_per_level", "300");
        int projectiles = multishotProjectiles(helper, 1);
        helper.assertTrue(projectiles == 256,
            "MoreMultishot should cap practical projectile counts (got " + projectiles + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFlameEnabled(TestContext helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        ETTestHelper.setEnchantCap("flame", 2);
        int fireTicks = flameArrowFireTicks(helper, 2);
        helper.assertTrue(fireTicks == 140,
            "Flame II should burn target exactly 140 ticks (got " + fireTicks + " ticks)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFlameDisabled(TestContext helper) {
        ETTestHelper.setFeature("more_flame", false);
        ETTestHelper.setEnchantCap("flame", 2);
        int fireTicks = flameArrowFireTicks(helper, 2);
        helper.assertTrue(fireTicks == 100,
            "Flame II with more_flame disabled should burn target 100 ticks (got " + fireTicks + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFlamePlayerShotKeepsWeaponLevel(TestContext helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        ETTestHelper.setEnchantCap("flame", 3);
        ServerWorld world = helper.getWorld();
        ServerPlayerEntity shooter = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchants.FLAME, 3);
        try {
            Method createArrow = RangedWeaponItem.class.getDeclaredMethod("createArrowEntity", World.class,
                LivingEntity.class, ItemStack.class, ItemStack.class, boolean.class);
            createArrow.setAccessible(true);
            ProjectileEntity projectile = (ProjectileEntity) createArrow.invoke(bow.getItem(), world, shooter, bow,
                new ItemStack(Items.ARROW), false);
            helper.assertTrue(projectile instanceof ArrowEntity, "bow projectile should be an ArrowEntity");

            ArrowEntity arrow = (ArrowEntity) projectile;
            arrow.setOnFireFor(10);
            world.spawnEntity(arrow);
            ZombieEntity target = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(2, 2, 0));
            ETTestHelper.hitEntity(arrow, target);
            helper.assertTrue(target.getFireTicks() == 180,
                "player-fired Flame III arrow should burn for 180 ticks after weapon state is unavailable (got "
                    + target.getFireTicks() + ")");
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFlameLevelSurvivesNbtRoundTrip(TestContext helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        ServerWorld world = helper.getWorld();
        BlockPos pos = helper.getAbsolutePos(new BlockPos(0, 3, 0));
        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchants.FLAME, 7);
        ArrowEntity original = new ArrowEntity(world, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(Items.ARROW),
            bow);
        original.setOnFireFor(10);
        NbtCompound nbt = new NbtCompound();
        original.writeNbt(nbt);

        ArrowEntity restored = new ArrowEntity(EntityType.ARROW, world);
        restored.readNbt(nbt);
        restored.setOnFireFor(10);
        ZombieEntity target = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(2, 2, 0));
        ETTestHelper.hitEntity(restored, target);
        helper.assertTrue(target.getFireTicks() == 340,
            "a reloaded Flame VII arrow should burn for 17 seconds (got " + target.getFireTicks() + " ticks)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreInfinityEnabled(TestContext helper) {
        ETTestHelper.setFeature("more_infinity", true);
        ETTestHelper.setConfigValue("more_infinity_pct", "0.03");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("infinity", 34);
        ZombieEntity shooter = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchants.INFINITY, 34);
        ItemStack arrow = new ItemStack(Items.ARROW);
        ItemStack proj = ETTestHelper.getProjectile(bow, arrow, shooter);
        helper.assertTrue(proj.contains(DataComponentTypes.INTANGIBLE_PROJECTILE),
            "Level-34 Infinity should always give intangible projectile (threshold=0)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreInfinityDisabled(TestContext helper) {
        ETTestHelper.setFeature("more_infinity", false);
        ZombieEntity shooter = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchants.INFINITY, 1);
        ItemStack arrow = new ItemStack(Items.ARROW);
        ItemStack proj = ETTestHelper.getProjectile(bow, arrow, shooter);
        helper.assertTrue(proj.contains(DataComponentTypes.INTANGIBLE_PROJECTILE),
            "Vanilla Infinity I should give intangible projectile when more_infinity disabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void randomChanceThresholdBoundaries(TestContext helper) {
        helper.assertFalse(ADUtils.bindingKeepsItem(1, Double.MAX_VALUE, 0.5f),
            "Binding I must remain unchanged even for the largest finite step");
        helper.assertTrue(ADUtils.bindingKeepsItem(5, 0.125, 0.5f),
            "Binding roll exactly at the keep threshold should keep the item");
        helper.assertFalse(ADUtils.bindingKeepsItem(5, 0.125, Math.nextDown(0.5f)),
            "Binding roll immediately below the keep threshold should drop the item");
        helper.assertTrue(ADUtils.infinityPreservesArrow(2, 0.25, 0.5f),
            "Infinity roll exactly at the preserve threshold should preserve the arrow");
        helper.assertFalse(ADUtils.infinityPreservesArrow(2, 0.25, Math.nextDown(0.5f)),
            "Infinity roll immediately below the preserve threshold should consume the arrow");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreChannelingEnabled(TestContext helper) {
        ETTestHelper.setFeature("more_channeling", true);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("channeling", 2);
        ServerWorld world = helper.getWorld();
        float[] originalRainGradients = ETTestHelper.snapshotRainGradient(world);
        world.setWeather(0, 100000, true, false);
        ETTestHelper.forceRainGradient(world, 1.0f);
        try {
            helper.assertTrue(channelingSummonsLightning(helper, 2),
                "MoreChanneling II should summon lightning in rain (no lightning spawned)");
        } finally {
            world.setWeather(100000, 0, false, false);
            ETTestHelper.restoreRainGradient(world, originalRainGradients);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreChannelingDisabled(TestContext helper) {
        ETTestHelper.setFeature("more_channeling", false);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("channeling", 2);
        ServerWorld world = helper.getWorld();
        world.setWeather(0, 100000, true, false);
        try {
            helper.assertFalse(channelingSummonsLightning(helper, 2),
                "Channeling II in rain (no thunder) without mixin should NOT summon lightning");
        } finally {
            world.setWeather(100000, 0, false, false);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreChannelingLevel1RainNoLightning(TestContext helper) {
        ETTestHelper.setFeature("more_channeling", true);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("channeling", 1);
        ServerWorld world = helper.getWorld();
        float[] originalRainGradients = ETTestHelper.snapshotRainGradient(world);
        world.setWeather(0, 100000, true, false);
        ETTestHelper.forceRainGradient(world, 1.0f);
        try {
            helper.assertFalse(channelingSummonsLightning(helper, 1),
                "Channeling I in rain should NOT summon lightning even with more_channeling enabled");
        } finally {
            world.setWeather(100000, 0, false, false);
            ETTestHelper.restoreRainGradient(world, originalRainGradients);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMultishotLevel1Vanilla(TestContext helper) {
        ETTestHelper.setFeature("more_multishot", true);
        ETTestHelper.setConfigValue("more_multishot_per_level", "2");
        int projectiles = multishotProjectiles(helper, 1);
        helper.assertTrue(projectiles == 3,
            "Multishot I with more_multishot should still load 3 projectiles (got " + projectiles + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMultishotLevel3(TestContext helper) {
        ETTestHelper.setFeature("more_multishot", true);
        ETTestHelper.setConfigValue("more_multishot_per_level", "2");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("multishot", 3);
        int projectiles = multishotProjectiles(helper, 3);
        helper.assertTrue(projectiles == 7, "Multishot III should load 7 projectiles (got " + projectiles + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFlameLevel1Vanilla(TestContext helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        int fireTicks = flameArrowFireTicks(helper, 1);
        helper.assertTrue(fireTicks == 100,
            "Flame I with more_flame enabled should still burn 100 ticks (got " + fireTicks + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreInfinityLevel1Consumes(TestContext helper) {
        ETTestHelper.setFeature("more_infinity", true);
        ETTestHelper.setConfigValue("more_infinity_pct", "0.0");
        ZombieEntity shooter = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchants.INFINITY, 1);
        ItemStack projectile = ETTestHelper.getProjectile(bow, new ItemStack(Items.ARROW), shooter);
        helper.assertFalse(projectile.contains(DataComponentTypes.INTANGIBLE_PROJECTILE),
            "MoreInfinity level 1 with zero free-shot rate must consume the arrow");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreInfinityCustomRateZero(TestContext helper) {
        ETTestHelper.setFeature("more_infinity", true);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("infinity", 34);
        ETTestHelper.setConfigValue("more_infinity_pct", "0.0");
        ServerWorld world = helper.getWorld();
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchants.INFINITY, 34);
        player.getInventory().setStack(0, bow);
        player.getInventory().insertStack(new ItemStack(Items.ARROW, 64));
        int before = player.getInventory().count(Items.ARROW);
        final int shots = 5;
        for (int i = 0; i < shots; i++) {
            bow.getItem().use(world, player, Hand.MAIN_HAND);
            bow.getItem().onStoppedUsing(bow, world, player, 0);
        }
        int after = player.getInventory().count(Items.ARROW);
        helper.assertTrue(after == before - shots, "more_infinity_pct=0.0 must consume one arrow per shot: expected "
            + (before - shots) + " (got " + after + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMultishotCustomPerLevel(TestContext helper) {
        ETTestHelper.setFeature("more_multishot", true);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("multishot", 2);
        ETTestHelper.setConfigValue("more_multishot_per_level", "3");
        int projectiles = multishotProjectiles(helper, 2);
        helper.assertTrue(projectiles == 7,
            "Multishot II with per_level=3 should load 7 projectiles (got " + projectiles + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFlameCustomPerLevel(TestContext helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("flame", 2);
        ETTestHelper.setConfigValue("more_flame_per_level", "5");
        int fireTicks = flameArrowFireTicks(helper, 2);
        helper.assertTrue(fireTicks == 200, "Flame II with per_level=5 should burn 200 ticks (got " + fireTicks + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFlameLevel0Vanilla(TestContext helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        int fireTicks = flameArrowFireTicks(helper, 0);
        helper.assertTrue(fireTicks == 100,
            "Non-Flame fire arrow (flameLevel 0) should burn vanilla 100 ticks (got " + fireTicks + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFlameNegativePerLevelVanilla(TestContext helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "-3");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("flame", 2);
        int fireTicks = flameArrowFireTicks(helper, 2);
        helper.assertTrue(fireTicks == 100,
            "Flame II with negative per_level should clamp to vanilla 100 ticks (got " + fireTicks + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMultishotNegativePerLevel(TestContext helper) {
        ETTestHelper.setFeature("more_multishot", true);
        ETTestHelper.setConfigValue("more_multishot_per_level", "-2");
        ETTestHelper.setEnchantCap("multishot", 2);
        int projectiles = multishotProjectiles(helper, 2);
        helper.assertTrue(projectiles == 1,
            "Multishot II with negative per_level should load exactly 1 projectile (got " + projectiles + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreChannelingClearWeatherNoLightning(TestContext helper) {
        ETTestHelper.setFeature("more_channeling", true);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("channeling", 2);
        ServerWorld world = helper.getWorld();
        float[] originalRainGradients = ETTestHelper.snapshotRainGradient(world);
        world.setWeather(100000, 0, false, false);
        ETTestHelper.forceRainGradient(world, 0.0f);
        try {
            helper.assertFalse(channelingSummonsLightning(helper, 2),
                "MoreChanneling II in CLEAR weather must NOT summon lightning (isRaining false-branch)");
        } finally {
            world.setWeather(100000, 0, false, false);
            ETTestHelper.restoreRainGradient(world, originalRainGradients);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFlameEndToEndRealShot(TestContext helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        ETTestHelper.setEnchantCap("flame", 2);
        ServerWorld world = helper.getWorld();
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack flameBow = new ItemStack(Items.BOW);
        flameBow.addEnchantment(Enchants.FLAME, 2);
        player.getInventory().setStack(0, flameBow);
        player.getInventory().insertStack(new ItemStack(Items.ARROW, 8));
        Box search = player.getBoundingBox().expand(64.0);
        helper.assertTrue(EnchantmentHelper.getEquipmentLevel(Enchants.FLAME, player) == 2,
            "Player should read Flame II from the mainhand bow");
        int before = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size();
        flameBow.getItem().use(world, player, Hand.MAIN_HAND);
        flameBow.getItem().onStoppedUsing(flameBow, world, player, 0);
        List<PersistentProjectileEntity> arrows = world.getEntitiesByClass(PersistentProjectileEntity.class, search,
            e -> true);
        helper.assertTrue(arrows.size() == before + 1,
            "Flame bow should fire exactly one arrow (before=" + before + ", after=" + arrows.size() + ")");
        PersistentProjectileEntity arrow = arrows.get(arrows.size() - 1);
        helper.assertTrue(arrow.isOnFire(), "Arrow from a Flame bow should spawn on fire");
        helper.assertTrue(arrow.getOwner() != null && arrow.getOwner().getUuid().equals(player.getUuid()),
            "Fired arrow's owner should be the shooting player");

        ZombieEntity target = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(3, 2, 1));
        ETTestHelper.hitEntity(arrow, target);
        helper.assertTrue(target.getFireTicks() == 140,
            "Flame II shot should burn the target 7s = 140 ticks (got " + target.getFireTicks() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreInfinityCreativeNoConsume(TestContext helper) {
        ETTestHelper.setFeature("more_infinity", true);
        ETTestHelper.setConfigValue("more_infinity_pct", "0.03");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("infinity", 5);
        ServerWorld world = helper.getWorld();
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        Box search = player.getBoundingBox().expand(64.0);
        ItemStack plainBow = new ItemStack(Items.BOW);
        player.getInventory().setStack(0, plainBow);
        player.getInventory().insertStack(new ItemStack(Items.ARROW, 64));
        int arrowsInvBefore = player.getInventory().count(Items.ARROW);
        int entBefore = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size();
        plainBow.getItem().use(world, player, Hand.MAIN_HAND);
        plainBow.getItem().onStoppedUsing(plainBow, world, player, 0);
        int entAfter = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size();
        helper.assertTrue(entAfter == entBefore + 1,
            "Creative shot should spawn one arrow (before=" + entBefore + ", after=" + entAfter + ")");
        helper.assertTrue(player.getInventory().count(Items.ARROW) == arrowsInvBefore,
            "Creative shot must not consume inventory arrows (before=" + arrowsInvBefore + ", after="
                + player.getInventory().count(Items.ARROW) + ")");

        ItemStack infBow = new ItemStack(Items.BOW);
        infBow.addEnchantment(Enchants.INFINITY, 5);
        player.getInventory().setStack(0, infBow);
        int base = player.getInventory().count(Items.ARROW);
        for (int i = 0; i < 20; i++) {
            infBow.getItem().use(world, player, Hand.MAIN_HAND);
            infBow.getItem().onStoppedUsing(infBow, world, player, 0);
            helper.assertTrue(player.getInventory().count(Items.ARROW) == base,
                "Creative Infinity shots must never consume arrows (iteration " + i + ", got "
                    + player.getInventory().count(Items.ARROW) + ")");
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreChannelingThunderstormLightning(TestContext helper) {
        ETTestHelper.setFeature("more_channeling", true);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("channeling", 1);
        ServerWorld world = helper.getWorld();
        float[] originalRainGradients = ETTestHelper.snapshotRainGradient(world);
        world.setWeather(0, 100000, true, true);
        forceThunderGradient(world, 1.0f);
        try {
            helper.assertTrue(channelingSummonsLightning(helper, 1),
                "Channeling I in a real thunderstorm should summon lightning (orig short-circuit)");
        } finally {
            world.setWeather(100000, 0, false, false);
            forceThunderGradient(world, 0.0f);
            ETTestHelper.restoreRainGradient(world, originalRainGradients);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFlameUncappedLevel3(TestContext helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("flame", 3);
        int fireTicks = flameArrowFireTicks(helper, 3);
        helper.assertTrue(fireTicks == 180, "Flame III should burn 9s = 180 ticks (got " + fireTicks + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreInfinityRealPathFreeConsume(TestContext helper) {
        ETTestHelper.setFeature("more_infinity", true);
        ServerWorld world = helper.getWorld();
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchants.INFINITY, 1);
        player.getInventory().setStack(0, bow);
        player.getInventory().insertStack(new ItemStack(Items.ARROW, 64));
        Box search = player.getBoundingBox().expand(64.0);
        ETTestHelper.setConfigValue("more_infinity_pct", "1.0");
        int freeBefore = player.getInventory().count(Items.ARROW);
        int entBefore = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size();
        bow.getItem().use(world, player, Hand.MAIN_HAND);
        bow.getItem().onStoppedUsing(bow, world, player, 0);
        int entAfter = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size();
        helper.assertTrue(entAfter == entBefore + 1,
            "FREE shot should spawn one arrow (before=" + entBefore + ", after=" + entAfter + ")");
        helper.assertTrue(player.getInventory().count(Items.ARROW) == freeBefore,
            "FREE shot (pct=1.0) must not consume an arrow (before=" + freeBefore + ", after="
                + player.getInventory().count(Items.ARROW) + ")");

        ETTestHelper.setConfigValue("more_infinity_pct", "0.0");
        int consumeBefore = player.getInventory().count(Items.ARROW);
        int entBefore2 = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size();
        bow.getItem().use(world, player, Hand.MAIN_HAND);
        bow.getItem().onStoppedUsing(bow, world, player, 0);
        int entAfter2 = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size();
        helper.assertTrue(entAfter2 == entBefore2 + 1,
            "CONSUME shot should spawn one arrow (before=" + entBefore2 + ", after=" + entAfter2 + ")");
        helper.assertTrue(player.getInventory().count(Items.ARROW) == consumeBefore - 1,
            "CONSUME shot (pct=0.0) must consume exactly one arrow (before=" + consumeBefore + ", after="
                + player.getInventory().count(Items.ARROW) + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMultishotRealFireEntities(TestContext helper) {
        ETTestHelper.setFeature("more_multishot", true);
        ETTestHelper.setConfigValue("more_multishot_per_level", "2");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("multishot", 2);
        ServerWorld world = helper.getWorld();
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.addEnchantment(Enchants.MULTISHOT, 2);
        player.getInventory().setStack(0, crossbow);
        player.getInventory().insertStack(new ItemStack(Items.ARROW, 64));
        Box search = player.getBoundingBox().expand(64.0);
        int before = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size();
        crossbow.getItem().use(world, player, Hand.MAIN_HAND);
        crossbow.getItem().onStoppedUsing(crossbow, world, player, 0);
        crossbow.getItem().use(world, player, Hand.MAIN_HAND);
        int spawned = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size() - before;
        helper.assertTrue(spawned == 5,
            "Multishot II (per_level=2) should fire 5 arrow entities (got " + spawned + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMultishotRealFireDisabled(TestContext helper) {
        ETTestHelper.setFeature("more_multishot", false);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("multishot", 2);
        ServerWorld world = helper.getWorld();
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.addEnchantment(Enchants.MULTISHOT, 2);
        player.getInventory().setStack(0, crossbow);
        player.getInventory().insertStack(new ItemStack(Items.ARROW, 64));
        Box search = player.getBoundingBox().expand(64.0);
        int before = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size();
        crossbow.getItem().use(world, player, Hand.MAIN_HAND);
        crossbow.getItem().onStoppedUsing(crossbow, world, player, 0);
        crossbow.getItem().use(world, player, Hand.MAIN_HAND);
        int spawned = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size() - before;
        helper.assertTrue(spawned == 5,
            "Vanilla Multishot II should fire 5 arrow entities when more_multishot disabled (got " + spawned + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFlameHugePerLevelClamped(TestContext helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "200000000");
        ETTestHelper.setEnchantCap("flame", 2);
        int fireTicks = flameArrowFireTicks(helper, 2);
        helper.assertTrue(fireTicks == Integer.MAX_VALUE,
            "Huge more_flame_per_level should clamp to the largest safe tick count (got " + fireTicks + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFlameArrowNotOnFire(TestContext helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        ETTestHelper.setEnchantCap("flame", 2);
        ServerWorld world = helper.getWorld();
        ZombieEntity shooter = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack flameBow = new ItemStack(Items.BOW);
        flameBow.addEnchantment(Enchants.FLAME, 2);
        shooter.equipStack(EquipmentSlot.MAINHAND, flameBow);
        BlockPos spawnPos = helper.getAbsolutePos(new BlockPos(0, 3, 0));
        ArrowEntity arrow = new ArrowEntity(world, (double) spawnPos.getX(), (double) spawnPos.getY(),
            (double) spawnPos.getZ(), new ItemStack(Items.ARROW), flameBow);
        arrow.setOwner(shooter);
        world.spawnEntity(arrow);
        arrow.extinguish();
        ZombieEntity target = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(2, 2, 0));
        int fireTicksBefore = target.getFireTicks();
        ETTestHelper.hitEntity(arrow, target);
        helper.assertTrue(target.getFireTicks() == fireTicksBefore && target.getFireTicks() <= 0,
            "A non-burning arrow must not set the target on fire regardless of Flame level (before " + fireTicksBefore
                + ", after " + target.getFireTicks() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFlameNullOwner(TestContext helper) {
        ETTestHelper.setFeature("more_flame", true);
        ETTestHelper.setConfigValue("more_flame_per_level", "2");
        ServerWorld world = helper.getWorld();
        BlockPos spawnPos = helper.getAbsolutePos(new BlockPos(0, 3, 0));
        ArrowEntity arrow = new ArrowEntity(world, (double) spawnPos.getX(), (double) spawnPos.getY(),
            (double) spawnPos.getZ(), new ItemStack(Items.ARROW), null);
        arrow.setOnFireFor(10);
        world.spawnEntity(arrow);
        ZombieEntity target = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(2, 2, 0));
        ETTestHelper.hitEntity(arrow, target);
        helper.assertTrue(target.getFireTicks() == 100,
            "An on-fire arrow with a null owner (flameLevel 0) should burn vanilla 100 ticks (got "
                + target.getFireTicks() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreInfinityNonArrowProjectileConsumed(TestContext helper) {
        ETTestHelper.setFeature("more_infinity", true);
        ETTestHelper.setConfigValue("more_infinity_pct", "1.0");
        ZombieEntity shooter = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchants.INFINITY, 1);
        ItemStack plain = ETTestHelper.getProjectile(bow, new ItemStack(Items.ARROW), shooter);
        helper.assertTrue(plain.contains(DataComponentTypes.INTANGIBLE_PROJECTILE),
            "Plain arrow at pct=1.0 should be free (intangible) - the contrast case");
        ItemStack spectral = ETTestHelper.getProjectile(bow, new ItemStack(Items.SPECTRAL_ARROW), shooter);
        helper.assertFalse(spectral.contains(DataComponentTypes.INTANGIBLE_PROJECTILE),
            "Spectral arrow must never be armed free by MoreInfinity (vanilla Items.ARROW gate)");
        ItemStack tipped = ETTestHelper.getProjectile(bow, new ItemStack(Items.TIPPED_ARROW), shooter);
        helper.assertFalse(tipped.contains(DataComponentTypes.INTANGIBLE_PROJECTILE),
            "Tipped arrow must never be armed free by MoreInfinity (vanilla Items.ARROW gate)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreInfinityNegativePctAlwaysConsumes(TestContext helper) {
        ETTestHelper.setFeature("more_infinity", true);
        ETTestHelper.setConfigValue("more_infinity_pct", "-1.0");
        ZombieEntity shooter = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchants.INFINITY, 1);
        for (int i = 0; i < 20; i++) {
            ItemStack proj = ETTestHelper.getProjectile(bow, new ItemStack(Items.ARROW), shooter);
            helper.assertFalse(proj.contains(DataComponentTypes.INTANGIBLE_PROJECTILE),
                "Negative more_infinity_pct must always consume the arrow (iteration " + i + ")");
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreMultishotCapmodHighLevel(TestContext helper) {
        ETTestHelper.setFeature("more_multishot", true);
        ETTestHelper.setConfigValue("more_multishot_per_level", "2");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("multishot", 10);
        int projectiles = multishotProjectiles(helper, 10);
        helper.assertTrue(projectiles == 21,
            "Multishot 10 (capmod) with per_level=2 should load 21 projectiles (got " + projectiles + ")");
        helper.complete();
    }

    /**
     * loads a multishot crossbow from a creative player's arrows and counts the
     * charged projectiles
     */
    private static int multishotProjectiles(TestContext helper, int level) {
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.addEnchantment(Enchants.MULTISHOT, level);
        player.getInventory().insertStack(new ItemStack(Items.ARROW, 64));
        return ETTestHelper.loadProjectiles(player, crossbow).size();
    }

    /**
     * hits a zombie with a burning arrow shot by a zombie holding a bow with the
     * flame level, and gets the target's fire ticks
     */
    private static int flameArrowFireTicks(TestContext helper, int flameLevel) {
        ServerWorld world = helper.getWorld();
        ZombieEntity shooter = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack bow = new ItemStack(Items.BOW);
        if (flameLevel > 0)
            bow.addEnchantment(Enchants.FLAME, flameLevel);
        shooter.equipStack(EquipmentSlot.MAINHAND, bow);
        BlockPos spawnPos = helper.getAbsolutePos(new BlockPos(0, 3, 0));
        ArrowEntity arrow = new ArrowEntity(world, spawnPos.getX(), spawnPos.getY(), spawnPos.getZ(),
            new ItemStack(Items.ARROW), bow);
        arrow.setOwner(shooter);
        arrow.setOnFireFor(10);
        world.spawnEntity(arrow);
        ZombieEntity target = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(2, 2, 0));
        ETTestHelper.hitEntity(arrow, target);
        return target.getFireTicks();
    }

    /**
     * hits a zombie high in the sky with a channeling trident, reports whether
     * lightning struck, and removes every entity it created
     */
    private static boolean channelingSummonsLightning(TestContext helper, int level) {
        ServerWorld world = helper.getWorld();
        BlockPos absBase = helper.getAbsolutePos(new BlockPos(0, 0, 0));
        double skyY = world.getTopYInclusive() - 19.0;
        ZombieEntity target = EntityType.ZOMBIE.create(world, SpawnReason.COMMAND);
        target.setPos(absBase.getX() + 0.5, skyY, absBase.getZ() + 0.5);
        world.spawnEntity(target);
        ZombieEntity owner = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(2, 2, 0));
        ItemStack tridentStack = new ItemStack(Items.TRIDENT);
        tridentStack.addEnchantment(Enchants.CHANNELING, level);
        TridentEntity trident = new TridentEntity(world, owner, tridentStack);
        trident.setPos(absBase.getX() + 0.5, skyY + 2.0, absBase.getZ() + 0.5);
        world.spawnEntity(trident);
        Box searchBox = new Box(absBase.getX() - 10, skyY - 10, absBase.getZ() - 10, absBase.getX() + 10, skyY + 20,
            absBase.getZ() + 10);
        try {
            ETTestHelper.hitEntity(trident, target);
            return !world.getEntitiesByType(EntityType.LIGHTNING_BOLT, searchBox, e -> true).isEmpty();
        } finally {
            target.discard();
            trident.discard();
            world.getEntitiesByType(EntityType.LIGHTNING_BOLT, searchBox, e -> true).forEach(Entity::discard);
        }
    }

    private static void forceThunderGradient(ServerWorld world, float gradient) {
        try {
            for (String name : new String[]{"thunderGradient", "thunderGradientPrev", "rainGradient",
                    "rainGradientPrev"}) {
                Field f = World.class.getDeclaredField(name);
                f.setAccessible(true);
                f.setFloat(world, gradient);
            }
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("forceThunderGradient reflection failed", e);
        }
    }
}
