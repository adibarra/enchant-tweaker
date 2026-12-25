package com.adibarra.enchanttweaker.test;

import java.util.List;
import java.util.Map;

import net.minecraft.block.Blocks;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.GameMode;

public class TweakGameTest implements ETGameTest {
    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void betterMendingPreservesInventoryTierPriority(TestContext helper) {
        ETTestHelper.setConfig(Map.of("better_mending", "true", "more_mending", "false"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        ItemStack offhand = new ItemStack(Items.DIAMOND_SWORD);
        ItemStack armor = new ItemStack(Items.DIAMOND_BOOTS);
        ItemStack hotbar = new ItemStack(Items.DIAMOND_PICKAXE);
        ItemStack inventory = new ItemStack(Items.DIAMOND_AXE);
        List<ItemStack> tiers = List.of(offhand, armor, hotbar, inventory);
        for (ItemStack item : tiers) {
            item.addEnchantment(Enchants.MENDING, 1);
            item.setDamage(2);
        }
        player.getInventory().offHand.set(0, offhand);
        player.getInventory().armor.set(0, armor);
        player.getInventory().main.set(1, hotbar);
        player.getInventory().main.set(20, inventory);
        ExperienceOrbEntity orb = ETTestHelper.experienceOrb(helper, 1);
        for (int tier = 0; tier < tiers.size(); tier++) {
            int leftover = ETTestHelper.repairPlayerGears(orb, player, 1);
            helper.assertTrue(leftover == 0, "Repairing two durability must consume exactly one experience point");
            for (int item = 0; item < tiers.size(); item++) {
                helper.assertTrue(tiers.get(item).getDamage() == (item <= tier ? 0 : 2),
                    "Only the first damaged matching inventory tier may receive each repair");
            }
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void axesNotToolsEnabled(TestContext helper) {
        ETTestHelper.setFeature("axes_not_tools", true);
        ServerWorld world = helper.getWorld();
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        ZombieEntity target = EntityType.ZOMBIE.create(world, SpawnReason.COMMAND);
        ZombieEntity attacker = EntityType.ZOMBIE.create(world, SpawnReason.COMMAND);
        axe.getItem().postDamageEntity(axe, target, attacker);
        helper.assertTrue(axe.getDamage() == 1,
            "Axe should take 1 durability with axes_not_tools enabled (got " + axe.getDamage() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void axesNotToolsDisabled(TestContext helper) {
        ETTestHelper.setFeature("axes_not_tools", false);
        ServerWorld world = helper.getWorld();
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        ZombieEntity target = EntityType.ZOMBIE.create(world, SpawnReason.COMMAND);
        ZombieEntity attacker = EntityType.ZOMBIE.create(world, SpawnReason.COMMAND);
        axe.getItem().postDamageEntity(axe, target, attacker);
        helper.assertTrue(axe.getDamage() == 2,
            "Axe should take 2 durability with axes_not_tools disabled (got " + axe.getDamage() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void noThornsBacklashEnabled(TestContext helper) {
        ETTestHelper.setFeature("no_thorns_backlash", true);
        ZombieEntity user = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ZombieEntity attacker = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(1, 2, 0));
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.addEnchantment(Enchants.THORNS, 7);
        user.equipStack(EquipmentSlot.CHEST, chest);
        float attackerHealth = attacker.getHealth();
        EnchantmentHelper.onTargetDamaged(helper.getWorld(), user,
            helper.getWorld().getDamageSources().mobAttack(attacker));
        helper.assertTrue(attacker.getHealth() < attackerHealth,
            "NoThornsBacklash must still let Thorns hurt the attacker");
        helper.assertTrue(user.getEquippedStack(EquipmentSlot.CHEST).getDamage() == 0,
            "NoThornsBacklash must stop Thorns from wearing down the armor");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void noThornsBacklashDisabled(TestContext helper) {
        ETTestHelper.setFeature("no_thorns_backlash", false);
        ZombieEntity user = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ZombieEntity attacker = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(1, 2, 0));
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.addEnchantment(Enchants.THORNS, 7);
        user.equipStack(EquipmentSlot.CHEST, chest);
        int armorDamage = 0;
        for (int attempt = 0; attempt < 100 && armorDamage == 0; attempt++) {
            EnchantmentHelper.onTargetDamaged(helper.getWorld(), user,
                helper.getWorld().getDamageSources().mobAttack(attacker));
            armorDamage = user.getEquippedStack(EquipmentSlot.CHEST).getDamage();
        }
        helper.assertTrue(armorDamage > 0, "Vanilla Thorns should damage armor when backlash is enabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void loyalVoidTridentsEnabled(TestContext helper) {
        ETTestHelper.setFeature("loyal_void_tridents", true);
        TridentEntity trident = spawnThrownTrident(helper, 1, helper.getWorld().getBottomY() - 5.0);
        try {
            trident.tick();
            helper.assertTrue(ETTestHelper.tridentDealtDamage(trident),
                "dealtDamage should be true below world bottom when loyal_void_tridents enabled");
        } finally {
            trident.discard();
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void loyalVoidTridentsDisabled(TestContext helper) {
        ETTestHelper.setFeature("loyal_void_tridents", false);
        TridentEntity trident = spawnThrownTrident(helper, 1, helper.getWorld().getBottomY() - 5.0);
        try {
            trident.tick();
            helper.assertFalse(ETTestHelper.tridentDealtDamage(trident),
                "dealtDamage should stay false when loyal_void_tridents disabled");
        } finally {
            trident.discard();
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void noSoulSpeedBacklashEnabled(TestContext helper) {
        ETTestHelper.setFeature("no_soul_speed_backlash", true);
        helper.setBlockState(new BlockPos(0, 1, 0), Blocks.SOUL_SAND.getDefaultState());
        ZombieEntity zombie = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack boots = new ItemStack(Items.GOLDEN_BOOTS);
        boots.addEnchantment(Enchants.SOUL_SPEED, 1);
        zombie.equipStack(EquipmentSlot.FEET, boots);
        walkOnSoulSand(helper.getWorld(), zombie);
        helper.assertTrue(zombie.getEquippedStack(EquipmentSlot.FEET).getDamage() == 0,
            "Soul Speed boots should not take damage when no_soul_speed_backlash enabled (got "
                + zombie.getEquippedStack(EquipmentSlot.FEET).getDamage() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void noSoulSpeedBacklashDisabled(TestContext helper) {
        ETTestHelper.setFeature("no_soul_speed_backlash", false);
        helper.setBlockState(new BlockPos(0, 1, 0), Blocks.SOUL_SAND.getDefaultState());
        ZombieEntity zombie = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack boots = new ItemStack(Items.GOLDEN_BOOTS);
        boots.addEnchantment(Enchants.SOUL_SPEED, 1);
        zombie.equipStack(EquipmentSlot.FEET, boots);
        walkOnSoulSand(helper.getWorld(), zombie);
        helper.assertTrue(boots.getDamage() > 0, "Vanilla Soul Speed should wear down boots on soul sand");
        helper.complete();
    }

    /** repeats the 4% wear chance of soul speed often enough to always hit it */
    private static void walkOnSoulSand(ServerWorld world, LivingEntity entity) {
        entity.setOnGround(true);
        for (int i = 0; i < 500 && entity.getEquippedStack(EquipmentSlot.FEET).getDamage() == 0; i++)
            EnchantmentHelper.applyLocationBasedEffects(world, entity);
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void betterMendingEnabled(TestContext helper) {
        ETTestHelper.setFeature("better_mending", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        ItemStack mendingSword = new ItemStack(Items.DIAMOND_SWORD);
        mendingSword.addEnchantment(Enchants.MENDING, 1);
        mendingSword.setDamage(100);
        player.getInventory().setStack(20, mendingSword);

        ExperienceOrbEntity orb = ETTestHelper.experienceOrb(helper, 50);
        ETTestHelper.repairPlayerGears(orb, player, 50);

        helper.assertTrue(player.getInventory().getStack(20).getDamage() < 100,
            "BetterMending should repair inventory item (not just equipped items)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void betterMendingDisabled(TestContext helper) {
        ETTestHelper.setFeature("better_mending", false);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        ItemStack mendingSword = new ItemStack(Items.DIAMOND_SWORD);
        mendingSword.addEnchantment(Enchants.MENDING, 1);
        mendingSword.setDamage(100);
        player.getInventory().setStack(20, mendingSword);

        ExperienceOrbEntity orb = ETTestHelper.experienceOrb(helper, 50);
        ETTestHelper.repairPlayerGears(orb, player, 50);
        helper.assertTrue(player.getInventory().getStack(20).getDamage() == 100,
            "Vanilla mending should NOT repair non-equipped inventory item when better_mending disabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void betterMendingMainHandPriority(TestContext helper) {
        ETTestHelper.setFeature("better_mending", true);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        ItemStack mainhandSword = new ItemStack(Items.DIAMOND_SWORD);
        mainhandSword.addEnchantment(Enchants.MENDING, 1);
        mainhandSword.setDamage(100);
        player.getInventory().setStack(0, mainhandSword);
        ItemStack inventorySword = new ItemStack(Items.DIAMOND_SWORD);
        inventorySword.addEnchantment(Enchants.MENDING, 1);
        inventorySword.setDamage(100);
        player.getInventory().setStack(20, inventorySword);

        ExperienceOrbEntity orb = ETTestHelper.experienceOrb(helper, 5);
        ETTestHelper.repairPlayerGears(orb, player, 5);

        helper.assertTrue(player.getInventory().getStack(0).getDamage() < 100,
            "BetterMending should prioritize mainhand over inventory");
        helper.assertTrue(player.getInventory().getStack(20).getDamage() == 100,
            "BetterMending should NOT repair inventory item when mainhand needs repair");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bowInfinityFixEnabled(TestContext helper) {
        ETTestHelper.setFeature("bow_infinity_fix", true);
        ServerWorld world = helper.getWorld();
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchants.INFINITY, 1);
        player.getInventory().setStack(0, bow);
        ActionResult result = bow.getItem().use(world, player, Hand.MAIN_HAND);
        helper.assertTrue(result.isAccepted(), "BowInfinityFix should allow Infinity bow to fire without arrows");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bowInfinityFixDisabled(TestContext helper) {
        ETTestHelper.setFeature("bow_infinity_fix", false);
        ServerWorld world = helper.getWorld();
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchants.INFINITY, 1);
        player.getInventory().setStack(0, bow);
        ActionResult result = bow.getItem().use(world, player, Hand.MAIN_HAND);
        helper.assertTrue(result.isAccepted() == false,
            "Vanilla bow with Infinity should NOT fire without arrows when bow_infinity_fix disabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bowInfinityFixNoInfinity(TestContext helper) {
        ETTestHelper.setFeature("bow_infinity_fix", true);
        ServerWorld world = helper.getWorld();
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack bow = new ItemStack(Items.BOW);
        player.getInventory().setStack(0, bow);
        ActionResult result = bow.getItem().use(world, player, Hand.MAIN_HAND);
        helper.assertTrue(result.isAccepted() == false,
            "Bow without Infinity should NOT fire without arrows even with bow_infinity_fix enabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bowInfinityFixSuppressedByMoreInfinity(TestContext helper) {
        ETTestHelper.setFeature("bow_infinity_fix", true);
        ETTestHelper.setFeature("more_infinity", true);
        ServerWorld world = helper.getWorld();
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchants.INFINITY, 1);
        player.getInventory().setStack(0, bow);
        ActionResult result = bow.getItem().use(world, player, Hand.MAIN_HAND);
        helper.assertFalse(result.isAccepted(), "BowInfinityFix should be suppressed when more_infinity is enabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bowInfinityFixFiresArrow(TestContext helper) {
        ETTestHelper.setFeature("bow_infinity_fix", true);
        ETTestHelper.setFeature("more_infinity", false);
        ServerWorld world = helper.getWorld();
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchants.INFINITY, 1);
        player.getInventory().setStack(0, bow);
        Box search = player.getBoundingBox().expand(64.0);
        int arrowsBefore = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size();
        bow.getItem().use(world, player, Hand.MAIN_HAND);
        bow.getItem().onStoppedUsing(bow, world, player, 0);

        int arrowsAfter = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size();
        helper.assertTrue(arrowsAfter == arrowsBefore + 1,
            "Infinity bow with no arrows should spawn exactly one arrow on release (before=" + arrowsBefore + ", after="
                + arrowsAfter + ")");
        helper.assertTrue(player.getInventory().count(Items.ARROW) == 0,
            "Firing an Infinity bow with no arrows must not add or consume inventory arrows (got "
                + player.getInventory().count(Items.ARROW) + ")");
        helper.assertTrue(bow.getDamage() == 1,
            "Bow should take 1 durability after firing (confirms shootAll ran; got " + bow.getDamage() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bowInfinityFixDisabledDoesNotFire(TestContext helper) {
        ETTestHelper.setFeature("bow_infinity_fix", false);
        ETTestHelper.setFeature("more_infinity", false);
        ServerWorld world = helper.getWorld();
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchants.INFINITY, 1);
        player.getInventory().setStack(0, bow);
        Box search = player.getBoundingBox().expand(64.0);
        int arrowsBefore = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size();
        bow.getItem().use(world, player, Hand.MAIN_HAND);
        bow.getItem().onStoppedUsing(bow, world, player, 0);
        int arrowsAfter = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size();
        helper.assertTrue(arrowsAfter == arrowsBefore,
            "Infinity bow with feature disabled must NOT fire without arrows (before=" + arrowsBefore + ", after="
                + arrowsAfter + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void loyalVoidTridentsNoLoyalty(TestContext helper) {
        ETTestHelper.setFeature("loyal_void_tridents", true);
        TridentEntity trident = spawnThrownTrident(helper, 0, helper.getWorld().getBottomY() - 5.0);
        try {
            trident.tick();
            helper.assertFalse(ETTestHelper.tridentDealtDamage(trident),
                "Trident WITHOUT Loyalty should NOT have dealtDamage set in void");
        } finally {
            trident.discard();
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void loyalVoidTridentsOwnerlessFallsIntoVoid(TestContext helper) {
        TridentEntity trident = null;
        try {
            ETTestHelper.setFeature("loyal_void_tridents", true);
            ServerWorld world = helper.getWorld();
            ItemStack tridentStack = new ItemStack(Items.TRIDENT);
            tridentStack.addEnchantment(Enchants.LOYALTY, 1);
            BlockPos abs = helper.getAbsolutePos(new BlockPos(0, 0, 0));
            double startY = world.getBottomY() - 5.0;
            trident = new TridentEntity(world, abs.getX(), startY, abs.getZ(), tridentStack);
            trident.setVelocity(0, -2.0, 0);
            world.spawnEntity(trident);
            trident.tick();
            helper.assertTrue(trident.getY() < startY, "Ownerless trident should keep falling");
            helper.complete();
        } finally {
            if (trident != null)
                trident.discard();
        }
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void loyalVoidTridentsStopsDescending(TestContext helper) {
        ETTestHelper.setFeature("loyal_void_tridents", true);
        double startY = helper.getWorld().getBottomY() - 5.0;
        TridentEntity trident = spawnThrownTrident(helper, 3, startY);
        try {
            trident.setVelocity(0, -2.0, 0);
            for (int i = 0; i < 5; i++)
                trident.tick();
            helper.assertTrue(trident.getY() > startY,
                "Loyal trident should start returning upward after being rescued from void (Y=" + trident.getY()
                    + ", started at " + startY + ")");
        } finally {
            trident.discard();
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void axesNotToolsMultipleHits(TestContext helper) {
        ETTestHelper.setFeature("axes_not_tools", true);
        ServerWorld world = helper.getWorld();
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        ZombieEntity target = EntityType.ZOMBIE.create(world, SpawnReason.COMMAND);
        ZombieEntity attacker = EntityType.ZOMBIE.create(world, SpawnReason.COMMAND);
        axe.getItem().postDamageEntity(axe, target, attacker);
        axe.getItem().postDamageEntity(axe, target, attacker);
        axe.getItem().postDamageEntity(axe, target, attacker);
        helper.assertTrue(axe.getDamage() == 3,
            "3 axe hits with axes_not_tools should cause 3 durability damage (got " + axe.getDamage() + ")");
        helper.complete();
    }

    private static final float PB_REDUCED = 3.6f;

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void protectionBypassMagicEnabled(TestContext helper) {
        ETTestHelper.setFeature("protection_bypass_enabled", true);
        ETTestHelper.setConfigValue("protection_bypass_types", "magic,indirect_magic");
        float delta = protectedZombieDamageDelta(helper, helper.getWorld().getDamageSources().magic(), 10.0f);
        helper.assertTrue(Math.abs(delta - 10.0f) < 0.05f,
            "Magic damage should bypass protection entirely via a real hit (health delta " + delta
                + ", expected 10.0)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void protectionBypassWitherEnabled(TestContext helper) {
        ETTestHelper.setFeature("protection_bypass_enabled", true);
        ETTestHelper.setConfigValue("protection_bypass_types", "wither");
        float delta = protectedZombieDamageDelta(helper, helper.getWorld().getDamageSources().wither(), 10.0f);
        helper.assertTrue(Math.abs(delta - 10.0f) < 0.05f,
            "Wither damage should bypass protection entirely via a real hit (health delta " + delta
                + ", expected 10.0)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void protectionBypassDisabledStillReduces(TestContext helper) {
        ETTestHelper.setFeature("protection_bypass_enabled", false);
        ETTestHelper.setConfigValue("protection_bypass_types", "magic,indirect_magic");
        float delta = protectedZombieDamageDelta(helper, helper.getWorld().getDamageSources().magic(), 10.0f);
        helper.assertTrue(Math.abs(delta - PB_REDUCED) < 0.05f,
            "Magic damage with bypass disabled should be reduced by protection (health delta " + delta + ", expected ~"
                + PB_REDUCED + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void protectionBypassGenericNotAffected(TestContext helper) {
        ETTestHelper.setFeature("protection_bypass_enabled", true);
        ETTestHelper.setConfigValue("protection_bypass_types", "magic,indirect_magic,wither,dragon_breath");
        float delta = protectedZombieDamageDelta(helper, helper.getWorld().getDamageSources().generic(), 10.0f);
        helper.assertTrue(Math.abs(delta - PB_REDUCED) < 0.05f,
            "Generic damage should still be reduced by protection (health delta " + delta + ", expected ~" + PB_REDUCED
                + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void protectionBypassModdedColonBranch(TestContext helper) {
        ETTestHelper.setFeature("protection_bypass_enabled", true);
        ETTestHelper.setConfigValue("protection_bypass_types", "minecraft:magic");
        float bypassed = protectedZombieDamageDelta(helper, helper.getWorld().getDamageSources().magic(), 10.0f);
        helper.assertTrue(Math.abs(bypassed - 10.0f) < 0.05f,
            "'minecraft:magic' should resolve and bypass protection (health delta " + bypassed + ", expected 10.0)");

        ETTestHelper.setConfigValue("protection_bypass_types", "nonexistent:foo");
        float reduced = protectedZombieDamageDelta(helper, helper.getWorld().getDamageSources().magic(), 10.0f);
        helper.assertTrue(Math.abs(reduced - PB_REDUCED) < 0.05f,
            "Unknown namespaced id should not crash and should not bypass (health delta " + reduced + ", expected ~"
                + PB_REDUCED + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void protectionBypassDragonBreath(TestContext helper) {
        ETTestHelper.setFeature("protection_bypass_enabled", true);
        ETTestHelper.setConfigValue("protection_bypass_types", "magic,dragon_breath");
        float delta = protectedZombieDamageDelta(helper, helper.getWorld().getDamageSources().dragonBreath(), 10.0f);
        helper.assertTrue(Math.abs(delta - 10.0f) < 0.05f,
            "Dragon breath should bypass protection when listed (health delta " + delta + ", expected 10.0)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void protectionBypassWhitespaceTokens(TestContext helper) {
        ETTestHelper.setFeature("protection_bypass_enabled", true);
        ETTestHelper.setConfigValue("protection_bypass_types", "magic , bad id! , wither ,");
        float magic = protectedZombieDamageDelta(helper, helper.getWorld().getDamageSources().magic(), 10.0f);
        helper.assertTrue(Math.abs(magic - 10.0f) < 0.05f,
            "Whitespace-padded 'magic' should bypass (health delta " + magic + ", expected 10.0)");
        float wither = protectedZombieDamageDelta(helper, helper.getWorld().getDamageSources().wither(), 10.0f);
        helper.assertTrue(Math.abs(wither - 10.0f) < 0.05f,
            "Whitespace-padded 'wither' should bypass (health delta " + wither + ", expected 10.0)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void protectionBypassPrecedesMoreProtection(TestContext helper) {
        ETTestHelper.setFeature("more_protection", true);
        ETTestHelper.setConfigValue("more_protection_base", "0.96");
        ETTestHelper.setFeature("protection_bypass_enabled", true);
        ETTestHelper.setConfigValue("protection_bypass_types", "magic");
        float bypassed = protectedZombieDamageDelta(helper, helper.getWorld().getDamageSources().magic(), 10.0f);
        helper.assertTrue(Math.abs(bypassed - 10.0f) < 0.05f,
            "configured damage must bypass MoreProtection as well as vanilla Protection");

        float protectedDamage = protectedZombieDamageDelta(helper, helper.getWorld().getDamageSources().generic(),
            10.0f);
        float expected = (float) (10.0 * Math.pow(0.96, 16));
        helper.assertTrue(Math.abs(protectedDamage - expected) < 0.05f,
            "unlisted damage should retain MoreProtection scaling (got " + protectedDamage + ", expected ~" + expected
                + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void loyalVoidTridentsAboveBottomNotRescued(TestContext helper) {
        ETTestHelper.setFeature("loyal_void_tridents", true);
        double startY = helper.getWorld().getBottomY() + 10.0;
        TridentEntity trident = spawnThrownTrident(helper, 1, startY);
        try {
            trident.setVelocity(0, -1.0, 0);
            trident.tick();
            helper.assertFalse(ETTestHelper.tridentDealtDamage(trident),
                "A trident above the world bottom should NOT be rescued (dealtDamage stays false)");
            helper.assertTrue(trident.getY() < startY, "A trident above the world bottom should keep falling (Y="
                + trident.getY() + ", started " + startY + ")");
        } finally {
            trident.discard();
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void loyalVoidTridentsDisabledLostToVoid(TestContext helper) {
        ETTestHelper.setFeature("loyal_void_tridents", false);
        TridentEntity trident = spawnThrownTrident(helper, 1, helper.getWorld().getBottomY() - 65.0);
        try {
            trident.tick();
            helper.assertTrue(trident.isRemoved(),
                "A loyalty trident below the void-kill plane should be discarded when the feature is off");
        } finally {
            trident.discard();
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void loyalVoidTridentsEnabledSurvivesVoid(TestContext helper) {
        ETTestHelper.setFeature("loyal_void_tridents", true);
        double startY = helper.getWorld().getBottomY() - 1.0;
        TridentEntity trident = spawnThrownTrident(helper, 3, startY);
        try {
            trident.setVelocity(0, -2.0, 0);
            for (int i = 0; i < 10 && trident.getY() <= startY; i++)
                trident.tick();
            helper.assertFalse(trident.isRemoved(), "A rescued loyalty trident must NOT be discarded to the void");
            helper.assertTrue(trident.getY() > startY,
                "A rescued loyalty trident should climb back toward its owner (Y=" + trident.getY() + ", started "
                    + startY + ")");
        } finally {
            trident.discard();
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void loyalVoidTridentsExactBoundary(TestContext helper) {
        ETTestHelper.setFeature("loyal_void_tridents", true);
        TridentEntity trident = spawnThrownTrident(helper, 1, helper.getWorld().getBottomY());
        try {
            trident.tick();
            helper.assertTrue(ETTestHelper.tridentDealtDamage(trident),
                "Y == bottomY should trigger the rescue (dealtDamage true)");
        } finally {
            trident.discard();
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bowInfinityFixShortDrawBail(TestContext helper) {
        ETTestHelper.setFeature("bow_infinity_fix", true);
        ETTestHelper.setFeature("more_infinity", false);
        ServerWorld world = helper.getWorld();
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchants.INFINITY, 1);
        player.getInventory().setStack(0, bow);
        Box search = player.getBoundingBox().expand(64.0);
        int arrowsBefore = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size();
        bow.getItem().use(world, player, Hand.MAIN_HAND);
        bow.getItem().onStoppedUsing(bow, world, player, bow.getMaxUseTime(player));
        int arrowsAfter = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size();
        helper.assertTrue(arrowsAfter == arrowsBefore,
            "A barely-drawn Infinity bow must NOT fire (before=" + arrowsBefore + ", after=" + arrowsAfter + ")");
        helper.assertTrue(bow.getDamage() == 0,
            "A barely-drawn bow should take no durability damage (got " + bow.getDamage() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void betterMendingLeftoverXpNoOverRepair(TestContext helper) {
        ETTestHelper.setFeature("better_mending", true);
        ETTestHelper.setFeature("more_mending", false);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        ItemStack mainhand = new ItemStack(Items.DIAMOND_SWORD);
        mainhand.addEnchantment(Enchants.MENDING, 1);
        mainhand.setDamage(4);
        player.getInventory().setStack(0, mainhand);
        ItemStack inv = new ItemStack(Items.DIAMOND_SWORD);
        inv.addEnchantment(Enchants.MENDING, 1);
        inv.setDamage(100);
        player.getInventory().setStack(20, inv);

        ExperienceOrbEntity orb = ETTestHelper.experienceOrb(helper, 5);
        ETTestHelper.repairPlayerGears(orb, player, 5);
        helper.assertTrue(player.getInventory().getStack(0).getDamage() == 0,
            "Mainhand item should be fully repaired first (got " + player.getInventory().getStack(0).getDamage() + ")");
        helper.assertTrue(player.getInventory().getStack(20).getDamage() == 94,
            "Recursive repair must use the leftover XP (3 -> 6 durability, damage 94), NOT the orb's "
                + "full budget (would over-repair to 90) (got " + player.getInventory().getStack(20).getDamage() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bowInfinityFixNoInfinityDoesNotFireArrow(TestContext helper) {
        ETTestHelper.setFeature("bow_infinity_fix", true);
        ETTestHelper.setFeature("more_infinity", false);
        ServerWorld world = helper.getWorld();
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack bow = new ItemStack(Items.BOW);
        player.getInventory().setStack(0, bow);
        Box search = player.getBoundingBox().expand(64.0);
        int arrowsBefore = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size();
        bow.getItem().use(world, player, Hand.MAIN_HAND);
        bow.getItem().onStoppedUsing(bow, world, player, 0);
        int arrowsAfter = world.getEntitiesByClass(PersistentProjectileEntity.class, search, e -> true).size();
        helper.assertTrue(arrowsAfter == arrowsBefore,
            "A non-Infinity bow with no arrows must NOT fire even with the feature on (before=" + arrowsBefore
                + ", after=" + arrowsAfter + ")");
        helper.assertTrue(bow.getDamage() == 0,
            "A non-Infinity bow that fired nothing should take no durability (got " + bow.getDamage() + ")");
        helper.complete();
    }

    /**
     * spawns a trident thrown by a zombie, at the test origin's x and z and the
     * given height
     */
    private static TridentEntity spawnThrownTrident(TestContext helper, int loyalty, double y) {
        ServerWorld world = helper.getWorld();
        ItemStack stack = new ItemStack(Items.TRIDENT);
        if (loyalty > 0)
            stack.addEnchantment(Enchants.LOYALTY, loyalty);
        ZombieEntity owner = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        TridentEntity trident = new TridentEntity(world, owner, stack);
        BlockPos abs = helper.getAbsolutePos(new BlockPos(0, 0, 0));
        trident.setPos(abs.getX(), y, abs.getZ());
        world.spawnEntity(trident);
        return trident;
    }

    /**
     * spawns a fully healed zombie with protection four armor
     */
    private static ZombieEntity spawnProtectedZombie(TestContext helper) {
        ZombieEntity entity = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ETTestHelper.equipArmorSet(entity, Enchants.PROTECTION, 4);
        entity.setHealth(entity.getMaxHealth());
        return entity;
    }

    private static float protectedZombieDamageDelta(TestContext helper, DamageSource source, float amount) {
        ZombieEntity zombie = spawnProtectedZombie(helper);
        float before = zombie.getHealth();
        zombie.damage(helper.getWorld(), source, amount);
        return before - zombie.getHealth();
    }
}
