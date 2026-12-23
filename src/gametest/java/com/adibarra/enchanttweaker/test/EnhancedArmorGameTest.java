package com.adibarra.enchanttweaker.test;

import java.util.Map;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.DamageUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import net.minecraft.world.explosion.ExplosionBehavior;

public class EnhancedArmorGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreBindingNegativeStepDropsUnboundArmor(TestContext helper) {
        ETTestHelper.setFeature("more_binding", true);
        ETTestHelper.setConfigValue("more_binding_step", "-1.0");
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        player.getInventory().armor.set(3, new ItemStack(Items.DIAMOND_HELMET));
        player.getInventory().dropAll();
        helper.assertTrue(player.getInventory().armor.get(3).isEmpty(),
            "armor without Curse of Binding must always drop, even with a negative step");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreBindingDisabled(TestContext helper) {
        ETTestHelper.setFeature("more_binding", false);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("binding_curse", 10);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.addEnchantment(Enchants.BINDING_CURSE, 10);
        player.getInventory().armor.set(3, helmet);
        player.getInventory().dropAll();
        helper.assertTrue(player.getInventory().armor.get(3).isEmpty(),
            "Vanilla dropAll should always drop Binding Curse armor when more_binding disabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreProtectionEnabled(TestContext helper) {
        ETTestHelper.setFeature("more_protection", true);
        ETTestHelper.setConfigValue("more_protection_base", "0.96");
        ZombieEntity entity = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ETTestHelper.equipArmorSet(entity, Enchants.PROTECTION, 4);
        DamageSource source = helper.getWorld().getDamageSources().generic();
        float result = ETTestHelper.modifyAppliedDamage(entity, source, 20.0f);
        float expected = (float) (20.0 * Math.pow(0.96, 16));
        helper.assertTrue(Math.abs(result - expected) < 0.01f,
            "MoreProtection should give ~" + expected + " damage (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreProtectionDisabled(TestContext helper) {
        ZombieEntity entity = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ETTestHelper.equipArmorSet(entity, Enchants.PROTECTION, 4);
        DamageSource source = helper.getWorld().getDamageSources().generic();
        float result = ETTestHelper.modifyAppliedDamage(entity, source, 20.0f);
        float expected = DamageUtil.getInflictedDamage(20.0f, 16.0f);
        helper.assertTrue(Math.abs(result - expected) < 0.01f,
            "Vanilla protection should give ~" + expected + " damage (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFireProtectionEnabled(TestContext helper) {
        ETTestHelper.setFeature("more_fire_protection", true);
        ETTestHelper.setConfigValue("more_fire_protection_base", "0.85");
        ZombieEntity entity = zombieWearingBoots(helper, Enchants.FIRE_PROTECTION, 4);
        int result = fireTicks(entity, 200);
        int expected = (int) Math.ceil(200.0 * Math.pow(0.85, 4));
        helper.assertTrue(result == expected,
            "MoreFireProtection should give duration " + expected + " (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFireProtectionDisabled(TestContext helper) {
        ETTestHelper.setFeature("more_fire_protection", false);
        ZombieEntity entity = zombieWearingBoots(helper, Enchants.FIRE_PROTECTION, 4);
        int result = fireTicks(entity, 200);
        helper.assertTrue(result == 80, "Vanilla fire protection should give duration 80 (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreBlastProtectionEnabled(TestContext helper) {
        ETTestHelper.setFeature("more_blast_protection", true);
        ETTestHelper.setConfigValue("more_blast_protection_base", "0.85");
        ZombieEntity entity = zombieWearingBoots(helper, Enchants.BLAST_PROTECTION, 4);
        double result = explosionKnockback(helper, entity);
        double expected = Math.pow(0.85, 4);
        helper.assertTrue(Math.abs(result - expected) < 0.001,
            "MoreBlastProtection should give knockback ~" + expected + " (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreBlastProtectionDisabled(TestContext helper) {
        ETTestHelper.setFeature("more_blast_protection", false);
        ZombieEntity entity = zombieWearingBoots(helper, Enchants.BLAST_PROTECTION, 4);
        double result = explosionKnockback(helper, entity);
        helper.assertTrue(Math.abs(result - 0.4) < 0.001,
            "Vanilla blast protection should give knockback ~0.4 (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreBindingLevel1AlwaysDrops(TestContext helper) {
        ETTestHelper.setFeature("more_binding", true);
        ETTestHelper.setConfigValue("more_binding_step", "1.0");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("binding_curse", 1);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.addEnchantment(Enchants.BINDING_CURSE, 1);
        player.getInventory().armor.set(3, helmet);
        player.getInventory().dropAll();
        helper.assertTrue(player.getInventory().armor.get(3).isEmpty(),
            "MoreBinding level 1 should drop armor at the full threshold");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreProtectionCustomBase(TestContext helper) {
        ETTestHelper.setFeature("more_protection", true);
        ETTestHelper.setConfigValue("more_protection_base", "0.90");
        ZombieEntity entity = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ETTestHelper.equipArmorSet(entity, Enchants.PROTECTION, 4);
        DamageSource source = helper.getWorld().getDamageSources().generic();
        float result = ETTestHelper.modifyAppliedDamage(entity, source, 20.0f);
        float expected = (float) (20.0 * Math.pow(0.9, 16));
        helper.assertTrue(Math.abs(result - expected) < 0.01f,
            "MoreProtection with base=0.90 should give ~" + expected + " (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFireProtectionCustomBase(TestContext helper) {
        ETTestHelper.setFeature("more_fire_protection", true);
        ETTestHelper.setConfigValue("more_fire_protection_base", "0.70");
        ZombieEntity entity = zombieWearingBoots(helper, Enchants.FIRE_PROTECTION, 4);
        int result = fireTicks(entity, 200);
        int expected = (int) Math.ceil(200.0 * Math.pow(0.7, 4));
        helper.assertTrue(result == expected,
            "MoreFireProtection with base=0.70 should give duration " + expected + " (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreBlastProtectionCustomBase(TestContext helper) {
        ETTestHelper.setFeature("more_blast_protection", true);
        ETTestHelper.setConfigValue("more_blast_protection_base", "0.70");
        ZombieEntity entity = zombieWearingBoots(helper, Enchants.BLAST_PROTECTION, 4);
        double result = explosionKnockback(helper, entity);
        double expected = Math.pow(0.7, 4);
        helper.assertTrue(Math.abs(result - expected) < 0.001,
            "MoreBlastProtection with base=0.70 should give knockback ~" + expected + " (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreProtectionNegativeBase(TestContext helper) {
        ETTestHelper.setFeature("more_protection", true);
        ETTestHelper.setConfigValue("more_protection_base", "-0.5");
        ZombieEntity entity = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ETTestHelper.equipArmorSet(entity, Enchants.PROTECTION, 4);
        DamageSource source = helper.getWorld().getDamageSources().generic();
        float result = ETTestHelper.modifyAppliedDamage(entity, source, 20.0f);
        helper.assertFalse(Float.isNaN(result), "Negative more_protection_base must not produce NaN damage");
        helper.assertTrue(result == 0.0f,
            "Negative more_protection_base should clamp to 0 -> 0 damage (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreBindingAfterRespawnRestore(TestContext helper) {
        ETTestHelper.setFeature("more_binding", true);
        ETTestHelper.setConfigValue("more_binding_step", "1.0");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("binding_curse", 5);
        ServerPlayerEntity old = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        old.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.addEnchantment(Enchants.BINDING_CURSE, 5);
        old.getInventory().armor.set(3, helmet);
        old.getInventory().dropAll();
        helper.assertFalse(old.getInventory().armor.get(3).isEmpty(),
            "MoreBinding should retain the Binding-5 helmet in slot 3 after dropAll");
        ServerPlayerEntity respawned = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        respawned.getInventory().armor.set(3, ItemStack.EMPTY);
        ServerPlayerEvents.AFTER_RESPAWN.invoker().afterRespawn(old, respawned, false);
        ItemStack restored = respawned.getInventory().armor.get(3);
        helper.assertTrue(
            restored.isOf(Items.DIAMOND_HELMET) && EnchantmentHelper.getLevel(Enchants.BINDING_CURSE, restored) == 5,
            "AFTER_RESPAWN should restore the Binding-5 helmet to slot 3 (got " + restored + ")");
        respawned.getInventory().armor.set(3, ItemStack.EMPTY);
        ServerPlayerEvents.AFTER_RESPAWN.invoker().afterRespawn(old, respawned, false);
        helper.assertTrue(respawned.getInventory().armor.get(3).isEmpty(),
            "A second AFTER_RESPAWN should restore nothing (stash entry already consumed)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreBindingDisconnectClearsPendingArmor(TestContext helper) {
        ETTestHelper.setFeature("more_binding", true);
        ETTestHelper.setConfigValue("more_binding_step", "1.0");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("binding_curse", 5);
        ServerPlayerEntity old = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.addEnchantment(Enchants.BINDING_CURSE, 5);
        old.getInventory().armor.set(3, helmet);
        old.getInventory().dropAll();
        helper.assertFalse(old.getInventory().armor.get(3).isEmpty(),
            "death path should stage the bound helmet before disconnect");
        ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(old.networkHandler,
            helper.getWorld().getServer());
        ServerPlayerEntity respawned = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        respawned.getInventory().armor.set(3, ItemStack.EMPTY);
        ServerPlayerEvents.AFTER_RESPAWN.invoker().afterRespawn(old, respawned, false);
        helper.assertTrue(respawned.getInventory().armor.get(3).isEmpty(),
            "disconnect should clear armor abandoned before respawn");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreProtectionUncappedEpf(TestContext helper) {
        ETTestHelper.setFeature("more_protection", true);
        ETTestHelper.setConfigValue("more_protection_base", "0.96");
        DamageSource source = helper.getWorld().getDamageSources().generic();
        ZombieEntity e32 = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ETTestHelper.equipArmorSet(e32, Enchants.PROTECTION, 8);
        float r32 = ETTestHelper.modifyAppliedDamage(e32, source, 20.0f);
        float exp32 = (float) (20.0 * Math.pow(0.96, 32));
        helper.assertTrue(Math.abs(r32 - exp32) < 0.05f, "EPF 32 should give ~" + exp32 + " (got " + r32 + ")");
        ZombieEntity e40 = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(2, 2, 0));
        ETTestHelper.equipArmorSet(e40, Enchants.PROTECTION, 10);
        float r40 = ETTestHelper.modifyAppliedDamage(e40, source, 20.0f);
        float exp40 = (float) (20.0 * Math.pow(0.96, 40));
        helper.assertTrue(Math.abs(r40 - exp40) < 0.05f, "EPF 40 should give ~" + exp40 + " (got " + r40 + ")");
        helper.assertTrue(r40 < r32,
            "EPF 40 must deal strictly less damage than EPF 32 (scaling past the vanilla 20 cap): r40=" + r40 + ", r32="
                + r32);
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreProtectionGodArmorEpf48(TestContext helper) {
        ETTestHelper.setFeature("more_protection", true);
        ETTestHelper.setFeature("god_armor", true);
        ETTestHelper.setConfigValue("more_protection_base", "0.96");
        ZombieEntity entity = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));

        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET}) {
            ItemStack armor = new ItemStack(switch (slot) {
                case HEAD -> Items.DIAMOND_HELMET;
                case CHEST -> Items.DIAMOND_CHESTPLATE;
                case LEGS -> Items.DIAMOND_LEGGINGS;
                case FEET -> Items.DIAMOND_BOOTS;
                default -> Items.DIAMOND_HELMET;
            });
            armor.addEnchantment(Enchants.PROTECTION, 4);
            armor.addEnchantment(Enchants.BLAST_PROTECTION, 4);
            entity.equipStack(slot, armor);
        }

        DamageSource source = helper.getWorld().getDamageSources().explosion((Explosion) null);
        float result = ETTestHelper.modifyAppliedDamage(entity, source, 20.0f);
        float expected = (float) (20.0 * Math.pow(0.96, 48));
        helper.assertTrue(Math.abs(result - expected) < 0.05f,
            "EPF 48 (God Armor type-stacking) should give ~" + expected + " (got " + result + ")");
        helper.assertTrue(Math.abs(result - 4.0f) > 0.5f,
            "Multiplicative EPF 48 must differ from vanilla's 20-EPF-clamped 4.0 (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFireProtectionLevel0(TestContext helper) {
        ETTestHelper.setFeature("more_fire_protection", true);
        ETTestHelper.setConfigValue("more_fire_protection_base", "0.85");
        ZombieEntity entity = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        entity.equipStack(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        int result = fireTicks(entity, 200);
        helper.assertTrue(result == 200,
            "Fire protection level 0 should fall through to vanilla (200, got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFireProtectionNegativeBase(TestContext helper) {
        ETTestHelper.setFeature("more_fire_protection", true);
        ETTestHelper.setConfigValue("more_fire_protection_base", "-0.5");
        ZombieEntity entity = zombieWearingBoots(helper, Enchants.FIRE_PROTECTION, 4);
        int result = fireTicks(entity, 200);
        helper.assertTrue(result == 0, "Negative base clamps to 0 -> duration 0 (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFireProtectionUpperBase(TestContext helper) {
        ETTestHelper.setFeature("more_fire_protection", true);
        ETTestHelper.setConfigValue("more_fire_protection_base", "5.0");
        ZombieEntity entity = zombieWearingBoots(helper, Enchants.FIRE_PROTECTION, 4);
        int result = fireTicks(entity, 200);
        helper.assertTrue(result == 200, "base > 1 clamps to 1 -> duration unchanged at 200 (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFireProtectionNonNumericBase(TestContext helper) {
        ETTestHelper.setFeature("more_fire_protection", true);
        ETTestHelper.setConfigValue("more_fire_protection_base", "abc");
        ZombieEntity entity = zombieWearingBoots(helper, Enchants.FIRE_PROTECTION, 4);
        int result = fireTicks(entity, 200);
        int expected = (int) Math.ceil(200.0 * Math.pow(0.85, 4));
        helper.assertTrue(result == expected,
            "Non-numeric base falls back to 0.85 -> " + expected + " (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreFireProtectionLevelScaling(TestContext helper) {
        ETTestHelper.setFeature("more_fire_protection", true);
        ETTestHelper.setConfigValue("more_fire_protection_base", "0.85");
        int[] levels = {1, 2, 3};
        int[] expected = {170, 145, 123};

        for (int i = 0; i < levels.length; i++) {
            ZombieEntity entity = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(2 * i, 2, 0));
            ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
            boots.addEnchantment(Enchants.FIRE_PROTECTION, levels[i]);
            entity.equipStack(EquipmentSlot.FEET, boots);
            int result = fireTicks(entity, 200);
            helper.assertTrue(result == expected[i],
                "Fire Protection " + levels[i] + " should give " + expected[i] + " (got " + result + ")");
        }

        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreBlastProtectionUpperClamp(TestContext helper) {
        ETTestHelper.setFeature("more_blast_protection", true);
        ETTestHelper.setConfigValue("more_blast_protection_base", "5.0");
        ZombieEntity entity = zombieWearingBoots(helper, Enchants.BLAST_PROTECTION, 4);
        double result = explosionKnockback(helper, entity);
        helper.assertTrue(Math.abs(result - 1.0) < 0.001,
            "base > 1 clamps to 1 -> knockback unchanged ~1.0 (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreBlastProtectionLowerClamp(TestContext helper) {
        ETTestHelper.setFeature("more_blast_protection", true);
        ZombieEntity entity = zombieWearingBoots(helper, Enchants.BLAST_PROTECTION, 4);

        for (String base : new String[]{"0.0", "-1"}) {
            ETTestHelper.setConfigValue("more_blast_protection_base", base);
            double result = explosionKnockback(helper, entity);
            helper.assertFalse(Double.isNaN(result), "base=" + base + " must not produce NaN knockback");
            helper.assertTrue(Math.abs(result - 0.0) < 0.001,
                "base <= 0 clamps to 0 -> knockback ~0.0 (base=" + base + ", got " + result + ")");
        }

        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreBlastProtectionCapmod8(TestContext helper) {
        ETTestHelper.setFeature("more_blast_protection", true);
        ETTestHelper.setConfigValue("more_blast_protection_base", "0.85");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("blast_protection", 8);
        ZombieEntity entity = zombieWearingBoots(helper, Enchants.BLAST_PROTECTION, 8);
        double result = explosionKnockback(helper, entity);
        double expected = Math.pow(0.85, 8);
        helper.assertTrue(result > 0.0, "Multiplicative blast protection never reaches 0 (got " + result + ")");
        helper.assertTrue(Math.abs(result - expected) < 0.001,
            "Blast Protection 8 should give ~" + expected + " (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreBlastProtectionLevel0(TestContext helper) {
        ETTestHelper.setFeature("more_blast_protection", true);
        ETTestHelper.setConfigValue("more_blast_protection_base", "0.85");
        ZombieEntity entity = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        entity.equipStack(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        double result = explosionKnockback(helper, entity);
        helper.assertTrue(Math.abs(result - 1.0) < 0.001,
            "Blast protection level 0 falls through to vanilla -> knockback 1.0 (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreBlastProtectionMalformedBase(TestContext helper) {
        ETTestHelper.setFeature("more_blast_protection", true);
        ETTestHelper.setConfigValue("more_blast_protection_base", "not-a-number");
        ZombieEntity entity = zombieWearingBoots(helper, Enchants.BLAST_PROTECTION, 4);
        double result = explosionKnockback(helper, entity);
        double expected = Math.pow(0.85, 4);
        helper.assertTrue(Math.abs(result - expected) < 0.001,
            "Malformed base falls back to 0.85 -> ~" + expected + " (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreProtectionUpperClampBase(TestContext helper) {
        ETTestHelper.setFeature("more_protection", true);

        for (String base : new String[]{"5.0", "1.0"}) {
            ETTestHelper.setConfigValue("more_protection_base", base);
            ZombieEntity entity = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
            ETTestHelper.equipArmorSet(entity, Enchants.PROTECTION, 4);
            DamageSource source = helper.getWorld().getDamageSources().generic();
            float result = ETTestHelper.modifyAppliedDamage(entity, source, 20.0f);
            helper.assertTrue(Math.abs(result - 20.0f) < 0.01f,
                "base >= 1 clamps to 1 -> damage unchanged at 20.0 (base=" + base + ", got " + result + ")");
            entity.discard();
        }

        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreProtectionMalformedBase(TestContext helper) {
        ETTestHelper.setFeature("more_protection", true);
        ETTestHelper.setConfigValue("more_protection_base", "abc");
        ZombieEntity entity = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ETTestHelper.equipArmorSet(entity, Enchants.PROTECTION, 4);
        DamageSource source = helper.getWorld().getDamageSources().generic();
        float result = ETTestHelper.modifyAppliedDamage(entity, source, 20.0f);
        float expected = (float) (20.0 * Math.pow(0.96, 16));
        helper.assertTrue(Math.abs(result - expected) < 0.05f,
            "Malformed base falls back to 0.96 -> ~" + expected + " (got " + result + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void moreBindingMultipleItemsRestoredToCorrectSlots(TestContext helper) {
        ETTestHelper.setFeature("more_binding", true);
        ETTestHelper.setConfigValue("more_binding_step", "1.0");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("binding_curse", 5);
        ServerPlayerEntity old = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        old.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.addEnchantment(Enchants.BINDING_CURSE, 5);
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        boots.addEnchantment(Enchants.BINDING_CURSE, 5);
        old.getInventory().armor.set(3, helmet);
        old.getInventory().armor.set(0, boots);
        old.getInventory().dropAll();
        helper.assertTrue(
            old.getInventory().armor.get(3).isOf(Items.DIAMOND_HELMET)
                && old.getInventory().armor.get(0).isOf(Items.DIAMOND_BOOTS),
            "MoreBinding should retain BOTH bound pieces after dropAll (helmet@3, boots@0)");
        ServerPlayerEntity respawned = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        respawned.getInventory().armor.set(3, ItemStack.EMPTY);
        respawned.getInventory().armor.set(0, ItemStack.EMPTY);
        ServerPlayerEvents.AFTER_RESPAWN.invoker().afterRespawn(old, respawned, false);
        ItemStack head = respawned.getInventory().armor.get(3);
        ItemStack feet = respawned.getInventory().armor.get(0);
        helper.assertTrue(
            head.isOf(Items.DIAMOND_HELMET) && EnchantmentHelper.getLevel(Enchants.BINDING_CURSE, head) == 5,
            "AFTER_RESPAWN should restore the helmet to head slot 3 (got " + head + ")");
        helper.assertTrue(
            feet.isOf(Items.DIAMOND_BOOTS) && EnchantmentHelper.getLevel(Enchants.BINDING_CURSE, feet) == 5,
            "AFTER_RESPAWN should restore the boots to feet slot 0 (got " + feet + ")");
        respawned.getInventory().armor.set(3, ItemStack.EMPTY);
        respawned.getInventory().armor.set(0, ItemStack.EMPTY);
        ServerPlayerEvents.AFTER_RESPAWN.invoker().afterRespawn(old, respawned, false);
        helper.assertTrue(
            respawned.getInventory().armor.get(3).isEmpty() && respawned.getInventory().armor.get(0).isEmpty(),
            "A second AFTER_RESPAWN should restore nothing (stash entry already consumed)");
        helper.complete();
    }

    /** sets the entity on fire and gets how long it burns */
    private static int fireTicks(LivingEntity entity, int ticks) {
        ETTestHelper.applyEquipment(entity);
        entity.setOnFireForTicks(ticks);
        int burning = entity.getFireTicks();
        entity.extinguish();
        return burning;
    }

    /**
     * how hard an explosion pushes the entity, as a share of the push on a zombie
     * without armor in the same spot
     */
    private static double explosionKnockback(TestContext helper, LivingEntity entity) {
        ETTestHelper.applyEquipment(entity);
        ZombieEntity plain = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        plain.setPosition(entity.getPos());
        entity.setVelocity(Vec3d.ZERO);
        plain.setVelocity(Vec3d.ZERO);
        ExplosionBehavior harmless = new ExplosionBehavior() {
            @Override
            public boolean shouldDamage(Explosion explosion, Entity target) {
                return false;
            }
        };
        helper.getWorld().createExplosion(null, null, harmless, entity.getX() + 0.5, entity.getEyeY(), entity.getZ(),
            1.0f, false, World.ExplosionSourceType.NONE);
        double push = entity.getVelocity().length() / plain.getVelocity().length();
        plain.discard();
        return push;
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void protectionLevelsAddUpAcrossArmor(TestContext helper) {
        ETTestHelper.setConfig(Map.of("more_fire_protection", "true", "more_fire_protection_base", "0.9",
            "more_blast_protection", "true", "more_blast_protection_base", "0.9"));
        ZombieEntity entity = zombieWearingBoots(helper, Enchants.FIRE_PROTECTION, 2);
        ItemStack chestplate = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chestplate.addEnchantment(Enchants.FIRE_PROTECTION, 3);
        chestplate.addEnchantment(Enchants.BLAST_PROTECTION, 3);
        entity.equipStack(EquipmentSlot.CHEST, chestplate);
        ItemStack leggings = new ItemStack(Items.DIAMOND_LEGGINGS);
        leggings.addEnchantment(Enchants.BLAST_PROTECTION, 4);
        entity.equipStack(EquipmentSlot.LEGS, leggings);
        int expected = (int) Math.ceil(200 * Math.pow(0.9, 5));
        int result = fireTicks(entity, 200);
        helper.assertTrue(result == expected,
            "Fire Protection II and III should act as 5 levels: " + expected + " (got " + result + ")");
        double knockback = explosionKnockback(helper, entity);
        helper.assertTrue(Math.abs(knockback - Math.pow(0.9, 7)) < 0.001,
            "Blast Protection III and IV should act as 7 levels (got " + knockback + ")");
        helper.complete();
    }

    private static ZombieEntity zombieWearingBoots(TestContext helper, RegistryEntry<Enchantment> enchantment,
        int level) {
        ZombieEntity entity = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        boots.addEnchantment(enchantment, level);
        entity.equipStack(EquipmentSlot.FEET, boots);
        return entity;
    }
}
