package com.adibarra.enchanttweaker.test;

import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

public class TweakGameTest implements ETGameTest {
    @GameTest
    public void betterMendingPreservesInventoryTierPriority(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("better_mending", "true", "more_mending", "false"));
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        ItemStack offhand = new ItemStack(Items.DIAMOND_SWORD);
        ItemStack armor = new ItemStack(Items.DIAMOND_BOOTS);
        ItemStack hotbar = new ItemStack(Items.DIAMOND_PICKAXE);
        ItemStack inventory = new ItemStack(Items.DIAMOND_AXE);
        List<ItemStack> tiers = List.of(offhand, armor, hotbar, inventory);
        for (ItemStack item : tiers) {
            item.enchant(Enchants.MENDING, 1);
            item.setDamageValue(2);
        }
        player.getInventory().setItem(40, offhand);
        player.getInventory().setItem(36, armor);
        player.getInventory().setItem(1, hotbar);
        player.getInventory().setItem(20, inventory);
        ExperienceOrb orb = ETTestHelper.experienceOrb(helper, 1);
        for (int tier = 0; tier < tiers.size(); tier++) {
            int leftover = ETTestHelper.repairPlayerGears(orb, player, 1);
            ETTestHelper.assertTrue(helper, leftover == 0,
                "Repairing two durability must consume exactly one experience point");
            for (int item = 0; item < tiers.size(); item++) {
                ETTestHelper.assertTrue(helper, tiers.get(item).getDamageValue() == (item <= tier ? 0 : 2),
                    "Only the first damaged matching inventory tier may receive each repair");
            }
        }
        helper.succeed();
    }

    @GameTest
    public void axesNotToolsEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("axes_not_tools", true);
        ServerLevel world = helper.getLevel();
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        Zombie target = EntityType.ZOMBIE.create(world, EntitySpawnReason.COMMAND);
        Zombie attacker = EntityType.ZOMBIE.create(world, EntitySpawnReason.COMMAND);
        axe.postHurtEnemy(target, attacker);
        ETTestHelper.assertTrue(helper, axe.getDamageValue() == 1,
            "Axe should take 1 durability with axes_not_tools enabled (got " + axe.getDamageValue() + ")");
        helper.succeed();
    }

    @GameTest
    public void axesNotToolsDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("axes_not_tools", false);
        ServerLevel world = helper.getLevel();
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        Zombie target = EntityType.ZOMBIE.create(world, EntitySpawnReason.COMMAND);
        Zombie attacker = EntityType.ZOMBIE.create(world, EntitySpawnReason.COMMAND);
        axe.postHurtEnemy(target, attacker);
        ETTestHelper.assertTrue(helper, axe.getDamageValue() == 2,
            "Axe should take 2 durability with axes_not_tools disabled (got " + axe.getDamageValue() + ")");
        helper.succeed();
    }

    @GameTest
    public void noThornsBacklashEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("no_thorns_backlash", true);
        Zombie user = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        Zombie attacker = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 0));
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.enchant(Enchants.THORNS, 7);
        user.setItemSlot(EquipmentSlot.CHEST, chest);
        float attackerHealth = attacker.getHealth();
        EnchantmentHelper.doPostAttackEffects(helper.getLevel(), user,
            helper.getLevel().damageSources().mobAttack(attacker));
        ETTestHelper.assertTrue(helper, attacker.getHealth() < attackerHealth,
            "NoThornsBacklash must still let Thorns hurt the attacker");
        ETTestHelper.assertTrue(helper, user.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() == 0,
            "NoThornsBacklash must stop Thorns from wearing down the armor");
        helper.succeed();
    }

    @GameTest
    public void noThornsBacklashDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("no_thorns_backlash", false);
        Zombie user = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        Zombie attacker = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 0));
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.enchant(Enchants.THORNS, 7);
        user.setItemSlot(EquipmentSlot.CHEST, chest);
        int armorDamage = 0;
        for (int attempt = 0; attempt < 100 && armorDamage == 0; attempt++) {
            EnchantmentHelper.doPostAttackEffects(helper.getLevel(), user,
                helper.getLevel().damageSources().mobAttack(attacker));
            armorDamage = user.getItemBySlot(EquipmentSlot.CHEST).getDamageValue();
        }
        ETTestHelper.assertTrue(helper, armorDamage > 0, "Vanilla Thorns should damage armor when backlash is enabled");
        helper.succeed();
    }

    @GameTest
    public void loyalVoidTridentsEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("loyal_void_tridents", true);
        ThrownTrident trident = spawnThrownTrident(helper, 1, helper.getLevel().getMinY() - 5.0);
        try {
            trident.tick();
            ETTestHelper.assertTrue(helper, ETTestHelper.tridentDealtDamage(trident),
                "dealtDamage should be true below world bottom when loyal_void_tridents enabled");
        } finally {
            trident.discard();
        }
        helper.succeed();
    }

    @GameTest
    public void loyalVoidTridentsDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("loyal_void_tridents", false);
        ThrownTrident trident = spawnThrownTrident(helper, 1, helper.getLevel().getMinY() - 5.0);
        try {
            trident.tick();
            ETTestHelper.assertFalse(helper, ETTestHelper.tridentDealtDamage(trident),
                "dealtDamage should stay false when loyal_void_tridents disabled");
        } finally {
            trident.discard();
        }
        helper.succeed();
    }

    @GameTest
    public void noSoulSpeedBacklashEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("no_soul_speed_backlash", true);
        helper.setBlock(new BlockPos(0, 1, 0), Blocks.SOUL_SAND.defaultBlockState());
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack boots = new ItemStack(Items.GOLDEN_BOOTS);
        boots.enchant(Enchants.SOUL_SPEED, 1);
        zombie.setItemSlot(EquipmentSlot.FEET, boots);
        walkOnSoulSand(helper.getLevel(), zombie);
        ETTestHelper.assertTrue(helper, zombie.getItemBySlot(EquipmentSlot.FEET).getDamageValue() == 0,
            "Soul Speed boots should not take damage when no_soul_speed_backlash enabled (got "
                + zombie.getItemBySlot(EquipmentSlot.FEET).getDamageValue() + ")");
        helper.succeed();
    }

    @GameTest
    public void noSoulSpeedBacklashDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("no_soul_speed_backlash", false);
        helper.setBlock(new BlockPos(0, 1, 0), Blocks.SOUL_SAND.defaultBlockState());
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack boots = new ItemStack(Items.GOLDEN_BOOTS);
        boots.enchant(Enchants.SOUL_SPEED, 1);
        zombie.setItemSlot(EquipmentSlot.FEET, boots);
        walkOnSoulSand(helper.getLevel(), zombie);
        ETTestHelper.assertTrue(helper, boots.getDamageValue() > 0,
            "Vanilla Soul Speed should wear down boots on soul sand");
        helper.succeed();
    }

    /** repeats the 4% wear chance of soul speed often enough to always hit it */
    private static void walkOnSoulSand(ServerLevel world, LivingEntity entity) {
        entity.setOnGround(true);
        for (int i = 0; i < 500 && entity.getItemBySlot(EquipmentSlot.FEET).getDamageValue() == 0; i++)
            EnchantmentHelper.runLocationChangedEffects(world, entity);
    }

    @GameTest
    public void betterMendingEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("better_mending", true);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        ItemStack mendingSword = new ItemStack(Items.DIAMOND_SWORD);
        mendingSword.enchant(Enchants.MENDING, 1);
        mendingSword.setDamageValue(100);
        player.getInventory().setItem(20, mendingSword);

        ExperienceOrb orb = ETTestHelper.experienceOrb(helper, 50);
        ETTestHelper.repairPlayerGears(orb, player, 50);

        ETTestHelper.assertTrue(helper, player.getInventory().getItem(20).getDamageValue() < 100,
            "BetterMending should repair inventory item (not just equipped items)");
        helper.succeed();
    }

    @GameTest
    public void betterMendingDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("better_mending", false);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        ItemStack mendingSword = new ItemStack(Items.DIAMOND_SWORD);
        mendingSword.enchant(Enchants.MENDING, 1);
        mendingSword.setDamageValue(100);
        player.getInventory().setItem(20, mendingSword);

        ExperienceOrb orb = ETTestHelper.experienceOrb(helper, 50);
        ETTestHelper.repairPlayerGears(orb, player, 50);
        ETTestHelper.assertTrue(helper, player.getInventory().getItem(20).getDamageValue() == 100,
            "Vanilla mending should NOT repair non-equipped inventory item when better_mending disabled");
        helper.succeed();
    }

    @GameTest
    public void betterMendingMainHandPriority(GameTestHelper helper) {
        ETTestHelper.setFeature("better_mending", true);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        ItemStack mainhandSword = new ItemStack(Items.DIAMOND_SWORD);
        mainhandSword.enchant(Enchants.MENDING, 1);
        mainhandSword.setDamageValue(100);
        player.getInventory().setItem(0, mainhandSword);
        ItemStack inventorySword = new ItemStack(Items.DIAMOND_SWORD);
        inventorySword.enchant(Enchants.MENDING, 1);
        inventorySword.setDamageValue(100);
        player.getInventory().setItem(20, inventorySword);

        ExperienceOrb orb = ETTestHelper.experienceOrb(helper, 5);
        ETTestHelper.repairPlayerGears(orb, player, 5);

        ETTestHelper.assertTrue(helper, player.getInventory().getItem(0).getDamageValue() < 100,
            "BetterMending should prioritize mainhand over inventory");
        ETTestHelper.assertTrue(helper, player.getInventory().getItem(20).getDamageValue() == 100,
            "BetterMending should NOT repair inventory item when mainhand needs repair");
        helper.succeed();
    }

    @GameTest
    public void bowInfinityFixEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("bow_infinity_fix", true);
        ServerLevel world = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchants.INFINITY, 1);
        player.getInventory().setItem(0, bow);
        InteractionResult result = bow.getItem().use(world, player, InteractionHand.MAIN_HAND);
        ETTestHelper.assertTrue(helper, result.consumesAction(),
            "BowInfinityFix should allow Infinity bow to fire without arrows");
        helper.succeed();
    }

    @GameTest
    public void bowInfinityFixDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("bow_infinity_fix", false);
        ServerLevel world = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchants.INFINITY, 1);
        player.getInventory().setItem(0, bow);
        InteractionResult result = bow.getItem().use(world, player, InteractionHand.MAIN_HAND);
        ETTestHelper.assertTrue(helper, result.consumesAction() == false,
            "Vanilla bow with Infinity should NOT fire without arrows when bow_infinity_fix disabled");
        helper.succeed();
    }

    @GameTest
    public void bowInfinityFixNoInfinity(GameTestHelper helper) {
        ETTestHelper.setFeature("bow_infinity_fix", true);
        ServerLevel world = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack bow = new ItemStack(Items.BOW);
        player.getInventory().setItem(0, bow);
        InteractionResult result = bow.getItem().use(world, player, InteractionHand.MAIN_HAND);
        ETTestHelper.assertTrue(helper, result.consumesAction() == false,
            "Bow without Infinity should NOT fire without arrows even with bow_infinity_fix enabled");
        helper.succeed();
    }

    @GameTest
    public void bowInfinityFixSuppressedByMoreInfinity(GameTestHelper helper) {
        ETTestHelper.setFeature("bow_infinity_fix", true);
        ETTestHelper.setFeature("more_infinity", true);
        ServerLevel world = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchants.INFINITY, 1);
        player.getInventory().setItem(0, bow);
        InteractionResult result = bow.getItem().use(world, player, InteractionHand.MAIN_HAND);
        ETTestHelper.assertFalse(helper, result.consumesAction(),
            "BowInfinityFix should be suppressed when more_infinity is enabled");
        helper.succeed();
    }

    @GameTest
    public void bowInfinityFixFiresArrow(GameTestHelper helper) {
        ETTestHelper.setFeature("bow_infinity_fix", true);
        ETTestHelper.setFeature("more_infinity", false);
        ServerLevel world = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchants.INFINITY, 1);
        player.getInventory().setItem(0, bow);
        AABB search = player.getBoundingBox().inflate(64.0);
        int arrowsBefore = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size();
        bow.getItem().use(world, player, InteractionHand.MAIN_HAND);
        bow.getItem().releaseUsing(bow, world, player, 0);

        int arrowsAfter = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size();
        ETTestHelper.assertTrue(helper, arrowsAfter == arrowsBefore + 1,
            "Infinity bow with no arrows should spawn exactly one arrow on release (before=" + arrowsBefore + ", after="
                + arrowsAfter + ")");
        ETTestHelper.assertTrue(helper, player.getInventory().countItem(Items.ARROW) == 0,
            "Firing an Infinity bow with no arrows must not add or consume inventory arrows (got "
                + player.getInventory().countItem(Items.ARROW) + ")");
        ETTestHelper.assertTrue(helper, bow.getDamageValue() == 1,
            "Bow should take 1 durability after firing (confirms shootAll ran; got " + bow.getDamageValue() + ")");
        helper.succeed();
    }

    @GameTest
    public void bowInfinityFixDisabledDoesNotFire(GameTestHelper helper) {
        ETTestHelper.setFeature("bow_infinity_fix", false);
        ETTestHelper.setFeature("more_infinity", false);
        ServerLevel world = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchants.INFINITY, 1);
        player.getInventory().setItem(0, bow);
        AABB search = player.getBoundingBox().inflate(64.0);
        int arrowsBefore = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size();
        bow.getItem().use(world, player, InteractionHand.MAIN_HAND);
        bow.getItem().releaseUsing(bow, world, player, 0);
        int arrowsAfter = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size();
        ETTestHelper.assertTrue(helper, arrowsAfter == arrowsBefore,
            "Infinity bow with feature disabled must NOT fire without arrows (before=" + arrowsBefore + ", after="
                + arrowsAfter + ")");
        helper.succeed();
    }

    @GameTest
    public void loyalVoidTridentsNoLoyalty(GameTestHelper helper) {
        ETTestHelper.setFeature("loyal_void_tridents", true);
        ThrownTrident trident = spawnThrownTrident(helper, 0, helper.getLevel().getMinY() - 5.0);
        try {
            trident.tick();
            ETTestHelper.assertFalse(helper, ETTestHelper.tridentDealtDamage(trident),
                "Trident WITHOUT Loyalty should NOT have dealtDamage set in void");
        } finally {
            trident.discard();
        }
        helper.succeed();
    }

    @GameTest
    public void loyalVoidTridentsOwnerlessFallsIntoVoid(GameTestHelper helper) {
        ThrownTrident trident = null;
        try {
            ETTestHelper.setFeature("loyal_void_tridents", true);
            ServerLevel world = helper.getLevel();
            ItemStack tridentStack = new ItemStack(Items.TRIDENT);
            tridentStack.enchant(Enchants.LOYALTY, 1);
            BlockPos abs = helper.absolutePos(new BlockPos(0, 0, 0));
            double startY = world.getMinY() - 5.0;
            trident = new ThrownTrident(world, abs.getX(), startY, abs.getZ(), tridentStack);
            trident.setDeltaMovement(0, -2.0, 0);
            world.addFreshEntity(trident);
            trident.tick();
            ETTestHelper.assertTrue(helper, trident.getY() < startY, "Ownerless trident should keep falling");
            helper.succeed();
        } finally {
            if (trident != null)
                trident.discard();
        }
    }

    @GameTest
    public void loyalVoidTridentsStopsDescending(GameTestHelper helper) {
        ETTestHelper.setFeature("loyal_void_tridents", true);
        double startY = helper.getLevel().getMinY() - 5.0;
        ThrownTrident trident = spawnThrownTrident(helper, 3, startY);
        try {
            trident.setDeltaMovement(0, -2.0, 0);
            for (int i = 0; i < 5; i++)
                trident.tick();
            ETTestHelper.assertTrue(helper, trident.getY() > startY,
                "Loyal trident should start returning upward after being rescued from void (Y=" + trident.getY()
                    + ", started at " + startY + ")");
        } finally {
            trident.discard();
        }
        helper.succeed();
    }

    @GameTest
    public void axesNotToolsMultipleHits(GameTestHelper helper) {
        ETTestHelper.setFeature("axes_not_tools", true);
        ServerLevel world = helper.getLevel();
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        Zombie target = EntityType.ZOMBIE.create(world, EntitySpawnReason.COMMAND);
        Zombie attacker = EntityType.ZOMBIE.create(world, EntitySpawnReason.COMMAND);
        axe.postHurtEnemy(target, attacker);
        axe.postHurtEnemy(target, attacker);
        axe.postHurtEnemy(target, attacker);
        ETTestHelper.assertTrue(helper, axe.getDamageValue() == 3,
            "3 axe hits with axes_not_tools should cause 3 durability damage (got " + axe.getDamageValue() + ")");
        helper.succeed();
    }

    private static final float PB_REDUCED = 3.6f;

    @GameTest
    public void protectionBypassMagicEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("protection_bypass_enabled", true);
        ETTestHelper.setConfigValue("protection_bypass_types", "magic,indirect_magic");
        float delta = protectedZombieDamageDelta(helper, helper.getLevel().damageSources().magic(), 10.0f);
        ETTestHelper.assertTrue(helper, Math.abs(delta - 10.0f) < 0.05f,
            "Magic damage should bypass protection entirely via a real hit (health delta " + delta
                + ", expected 10.0)");
        helper.succeed();
    }

    @GameTest
    public void protectionBypassWitherEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("protection_bypass_enabled", true);
        ETTestHelper.setConfigValue("protection_bypass_types", "wither");
        float delta = protectedZombieDamageDelta(helper, helper.getLevel().damageSources().wither(), 10.0f);
        ETTestHelper.assertTrue(helper, Math.abs(delta - 10.0f) < 0.05f,
            "Wither damage should bypass protection entirely via a real hit (health delta " + delta
                + ", expected 10.0)");
        helper.succeed();
    }

    @GameTest
    public void protectionBypassDisabledStillReduces(GameTestHelper helper) {
        ETTestHelper.setFeature("protection_bypass_enabled", false);
        ETTestHelper.setConfigValue("protection_bypass_types", "magic,indirect_magic");
        float delta = protectedZombieDamageDelta(helper, helper.getLevel().damageSources().magic(), 10.0f);
        ETTestHelper.assertTrue(helper, Math.abs(delta - PB_REDUCED) < 0.05f,
            "Magic damage with bypass disabled should be reduced by protection (health delta " + delta + ", expected ~"
                + PB_REDUCED + ")");
        helper.succeed();
    }

    @GameTest
    public void protectionBypassGenericNotAffected(GameTestHelper helper) {
        ETTestHelper.setFeature("protection_bypass_enabled", true);
        ETTestHelper.setConfigValue("protection_bypass_types", "magic,indirect_magic,wither,dragon_breath");
        float delta = protectedZombieDamageDelta(helper, helper.getLevel().damageSources().generic(), 10.0f);
        ETTestHelper.assertTrue(helper, Math.abs(delta - PB_REDUCED) < 0.05f,
            "Generic damage should still be reduced by protection (health delta " + delta + ", expected ~" + PB_REDUCED
                + ")");
        helper.succeed();
    }

    @GameTest
    public void protectionBypassModdedColonBranch(GameTestHelper helper) {
        ETTestHelper.setFeature("protection_bypass_enabled", true);
        ETTestHelper.setConfigValue("protection_bypass_types", "minecraft:magic");
        float bypassed = protectedZombieDamageDelta(helper, helper.getLevel().damageSources().magic(), 10.0f);
        ETTestHelper.assertTrue(helper, Math.abs(bypassed - 10.0f) < 0.05f,
            "'minecraft:magic' should resolve and bypass protection (health delta " + bypassed + ", expected 10.0)");

        ETTestHelper.setConfigValue("protection_bypass_types", "nonexistent:foo");
        float reduced = protectedZombieDamageDelta(helper, helper.getLevel().damageSources().magic(), 10.0f);
        ETTestHelper.assertTrue(helper, Math.abs(reduced - PB_REDUCED) < 0.05f,
            "Unknown namespaced id should not crash and should not bypass (health delta " + reduced + ", expected ~"
                + PB_REDUCED + ")");
        helper.succeed();
    }

    @GameTest
    public void protectionBypassDragonBreath(GameTestHelper helper) {
        ETTestHelper.setFeature("protection_bypass_enabled", true);
        ETTestHelper.setConfigValue("protection_bypass_types", "magic,dragon_breath");
        float delta = protectedZombieDamageDelta(helper, helper.getLevel().damageSources().dragonBreath(), 10.0f);
        ETTestHelper.assertTrue(helper, Math.abs(delta - 10.0f) < 0.05f,
            "Dragon breath should bypass protection when listed (health delta " + delta + ", expected 10.0)");
        helper.succeed();
    }

    @GameTest
    public void protectionBypassWhitespaceTokens(GameTestHelper helper) {
        ETTestHelper.setFeature("protection_bypass_enabled", true);
        ETTestHelper.setConfigValue("protection_bypass_types", "magic , bad id! , wither ,");
        float magic = protectedZombieDamageDelta(helper, helper.getLevel().damageSources().magic(), 10.0f);
        ETTestHelper.assertTrue(helper, Math.abs(magic - 10.0f) < 0.05f,
            "Whitespace-padded 'magic' should bypass (health delta " + magic + ", expected 10.0)");
        float wither = protectedZombieDamageDelta(helper, helper.getLevel().damageSources().wither(), 10.0f);
        ETTestHelper.assertTrue(helper, Math.abs(wither - 10.0f) < 0.05f,
            "Whitespace-padded 'wither' should bypass (health delta " + wither + ", expected 10.0)");
        helper.succeed();
    }

    @GameTest
    public void protectionBypassPrecedesMoreProtection(GameTestHelper helper) {
        ETTestHelper.setFeature("more_protection", true);
        ETTestHelper.setConfigValue("more_protection_base", "0.96");
        ETTestHelper.setFeature("protection_bypass_enabled", true);
        ETTestHelper.setConfigValue("protection_bypass_types", "magic");
        float bypassed = protectedZombieDamageDelta(helper, helper.getLevel().damageSources().magic(), 10.0f);
        ETTestHelper.assertTrue(helper, Math.abs(bypassed - 10.0f) < 0.05f,
            "configured damage must bypass MoreProtection as well as vanilla Protection");

        float protectedDamage = protectedZombieDamageDelta(helper, helper.getLevel().damageSources().generic(), 10.0f);
        float expected = (float) (10.0 * Math.pow(0.96, 16));
        ETTestHelper.assertTrue(helper, Math.abs(protectedDamage - expected) < 0.05f,
            "unlisted damage should retain MoreProtection scaling (got " + protectedDamage + ", expected ~" + expected
                + ")");
        helper.succeed();
    }

    @GameTest
    public void loyalVoidTridentsAboveBottomNotRescued(GameTestHelper helper) {
        ETTestHelper.setFeature("loyal_void_tridents", true);
        double startY = helper.getLevel().getMinY() + 10.0;
        ThrownTrident trident = spawnThrownTrident(helper, 1, startY);
        try {
            trident.setDeltaMovement(0, -1.0, 0);
            trident.tick();
            ETTestHelper.assertFalse(helper, ETTestHelper.tridentDealtDamage(trident),
                "A trident above the world bottom should NOT be rescued (dealtDamage stays false)");
            ETTestHelper.assertTrue(helper, trident.getY() < startY,
                "A trident above the world bottom should keep falling (Y=" + trident.getY() + ", started " + startY
                    + ")");
        } finally {
            trident.discard();
        }
        helper.succeed();
    }

    @GameTest
    public void loyalVoidTridentsDisabledLostToVoid(GameTestHelper helper) {
        ETTestHelper.setFeature("loyal_void_tridents", false);
        ThrownTrident trident = spawnThrownTrident(helper, 1, helper.getLevel().getMinY() - 65.0);
        try {
            trident.tick();
            ETTestHelper.assertTrue(helper, trident.isRemoved(),
                "A loyalty trident below the void-kill plane should be discarded when the feature is off");
        } finally {
            trident.discard();
        }
        helper.succeed();
    }

    @GameTest
    public void loyalVoidTridentsEnabledSurvivesVoid(GameTestHelper helper) {
        ETTestHelper.setFeature("loyal_void_tridents", true);
        double startY = helper.getLevel().getMinY() - 1.0;
        ThrownTrident trident = spawnThrownTrident(helper, 3, startY);
        try {
            trident.setDeltaMovement(0, -2.0, 0);
            for (int i = 0; i < 10 && trident.getY() <= startY; i++)
                trident.tick();
            ETTestHelper.assertFalse(helper, trident.isRemoved(),
                "A rescued loyalty trident must NOT be discarded to the void");
            ETTestHelper.assertTrue(helper, trident.getY() > startY,
                "A rescued loyalty trident should climb back toward its owner (Y=" + trident.getY() + ", started "
                    + startY + ")");
        } finally {
            trident.discard();
        }
        helper.succeed();
    }

    @GameTest
    public void loyalVoidTridentsExactBoundary(GameTestHelper helper) {
        ETTestHelper.setFeature("loyal_void_tridents", true);
        ThrownTrident trident = spawnThrownTrident(helper, 1, helper.getLevel().getMinY());
        try {
            trident.tick();
            ETTestHelper.assertTrue(helper, ETTestHelper.tridentDealtDamage(trident),
                "Y == bottomY should trigger the rescue (dealtDamage true)");
        } finally {
            trident.discard();
        }
        helper.succeed();
    }

    @GameTest
    public void bowInfinityFixShortDrawBail(GameTestHelper helper) {
        ETTestHelper.setFeature("bow_infinity_fix", true);
        ETTestHelper.setFeature("more_infinity", false);
        ServerLevel world = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchants.INFINITY, 1);
        player.getInventory().setItem(0, bow);
        AABB search = player.getBoundingBox().inflate(64.0);
        int arrowsBefore = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size();
        bow.getItem().use(world, player, InteractionHand.MAIN_HAND);
        bow.getItem().releaseUsing(bow, world, player, bow.getUseDuration(player));
        int arrowsAfter = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size();
        ETTestHelper.assertTrue(helper, arrowsAfter == arrowsBefore,
            "A barely-drawn Infinity bow must NOT fire (before=" + arrowsBefore + ", after=" + arrowsAfter + ")");
        ETTestHelper.assertTrue(helper, bow.getDamageValue() == 0,
            "A barely-drawn bow should take no durability damage (got " + bow.getDamageValue() + ")");
        helper.succeed();
    }

    @GameTest
    public void betterMendingLeftoverXpNoOverRepair(GameTestHelper helper) {
        ETTestHelper.setFeature("better_mending", true);
        ETTestHelper.setFeature("more_mending", false);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        ItemStack mainhand = new ItemStack(Items.DIAMOND_SWORD);
        mainhand.enchant(Enchants.MENDING, 1);
        mainhand.setDamageValue(4);
        player.getInventory().setItem(0, mainhand);
        ItemStack inv = new ItemStack(Items.DIAMOND_SWORD);
        inv.enchant(Enchants.MENDING, 1);
        inv.setDamageValue(100);
        player.getInventory().setItem(20, inv);

        ExperienceOrb orb = ETTestHelper.experienceOrb(helper, 5);
        ETTestHelper.repairPlayerGears(orb, player, 5);
        ETTestHelper.assertTrue(helper, player.getInventory().getItem(0).getDamageValue() == 0,
            "Mainhand item should be fully repaired first (got " + player.getInventory().getItem(0).getDamageValue()
                + ")");
        ETTestHelper.assertTrue(helper, player.getInventory().getItem(20).getDamageValue() == 94,
            "Recursive repair must use the leftover XP (3 -> 6 durability, damage 94), NOT the orb's "
                + "full budget (would over-repair to 90) (got " + player.getInventory().getItem(20).getDamageValue()
                + ")");
        helper.succeed();
    }

    @GameTest
    public void bowInfinityFixNoInfinityDoesNotFireArrow(GameTestHelper helper) {
        ETTestHelper.setFeature("bow_infinity_fix", true);
        ETTestHelper.setFeature("more_infinity", false);
        ServerLevel world = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack bow = new ItemStack(Items.BOW);
        player.getInventory().setItem(0, bow);
        AABB search = player.getBoundingBox().inflate(64.0);
        int arrowsBefore = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size();
        bow.getItem().use(world, player, InteractionHand.MAIN_HAND);
        bow.getItem().releaseUsing(bow, world, player, 0);
        int arrowsAfter = world.getEntitiesOfClass(AbstractArrow.class, search, e -> true).size();
        ETTestHelper.assertTrue(helper, arrowsAfter == arrowsBefore,
            "A non-Infinity bow with no arrows must NOT fire even with the feature on (before=" + arrowsBefore
                + ", after=" + arrowsAfter + ")");
        ETTestHelper.assertTrue(helper, bow.getDamageValue() == 0,
            "A non-Infinity bow that fired nothing should take no durability (got " + bow.getDamageValue() + ")");
        helper.succeed();
    }

    /**
     * spawns a trident thrown by a zombie, at the test origin's x and z and the
     * given height
     */
    private static ThrownTrident spawnThrownTrident(GameTestHelper helper, int loyalty, double y) {
        ServerLevel world = helper.getLevel();
        ItemStack stack = new ItemStack(Items.TRIDENT);
        if (loyalty > 0)
            stack.enchant(Enchants.LOYALTY, loyalty);
        Zombie owner = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ThrownTrident trident = new ThrownTrident(world, owner, stack);
        BlockPos abs = helper.absolutePos(new BlockPos(0, 0, 0));
        trident.setPosRaw(abs.getX(), y, abs.getZ());
        world.addFreshEntity(trident);
        return trident;
    }

    /**
     * spawns a fully healed zombie with protection four armor
     */
    private static Zombie spawnProtectedZombie(GameTestHelper helper) {
        Zombie entity = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ETTestHelper.equipArmorSet(entity, Enchants.PROTECTION, 4);
        entity.setHealth(entity.getMaxHealth());
        return entity;
    }

    private static float protectedZombieDamageDelta(GameTestHelper helper, DamageSource source, float amount) {
        Zombie zombie = spawnProtectedZombie(helper);
        float before = zombie.getHealth();
        zombie.hurtServer(helper.getLevel(), source, amount);
        return before - zombie.getHealth();
    }
}
