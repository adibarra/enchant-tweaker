package com.adibarra.enchanttweaker.test;

import java.util.Map;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EnhancedArmorGameTest implements ETGameTest {

    @GameTest
    public void moreBindingNegativeStepDropsUnboundArmor(GameTestHelper helper) {
        ETTestHelper.setFeature("more_binding", true);
        ETTestHelper.setConfigValue("more_binding_step", "-1.0");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(39, new ItemStack(Items.DIAMOND_HELMET));
        player.getInventory().dropAll();
        ETTestHelper.assertTrue(helper, player.getInventory().getItem(39).isEmpty(),
            "armor without Curse of Binding must always drop, even with a negative step");
        helper.succeed();
    }

    @GameTest
    public void moreBindingDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_binding", false);
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("binding_curse", 10);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.enchant(Enchants.BINDING_CURSE, 10);
        player.getInventory().setItem(39, helmet);
        player.getInventory().dropAll();
        ETTestHelper.assertTrue(helper, player.getInventory().getItem(39).isEmpty(),
            "Vanilla dropAll should always drop Binding Curse armor when more_binding disabled");
        helper.succeed();
    }

    @GameTest
    public void moreProtectionEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_protection", true);
        ETTestHelper.setConfigValue("more_protection_base", "0.96");
        Zombie entity = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ETTestHelper.equipArmorSet(entity, Enchants.PROTECTION, 4);
        DamageSource source = helper.getLevel().damageSources().generic();
        float result = ETTestHelper.modifyAppliedDamage(entity, source, 20.0f);
        float expected = (float) (20.0 * Math.pow(0.96, 16));
        ETTestHelper.assertTrue(helper, Math.abs(result - expected) < 0.01f,
            "MoreProtection should give ~" + expected + " damage (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreProtectionDisabled(GameTestHelper helper) {
        Zombie entity = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ETTestHelper.equipArmorSet(entity, Enchants.PROTECTION, 4);
        DamageSource source = helper.getLevel().damageSources().generic();
        float result = ETTestHelper.modifyAppliedDamage(entity, source, 20.0f);
        float expected = CombatRules.getDamageAfterMagicAbsorb(20.0f, 16.0f);
        ETTestHelper.assertTrue(helper, Math.abs(result - expected) < 0.01f,
            "Vanilla protection should give ~" + expected + " damage (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreFireProtectionEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_fire_protection", true);
        ETTestHelper.setConfigValue("more_fire_protection_base", "0.85");
        Zombie entity = zombieWearingBoots(helper, Enchants.FIRE_PROTECTION, 4);
        int result = fireTicks(entity, 200);
        int expected = (int) (200.0 * Math.pow(0.85, 4));
        ETTestHelper.assertTrue(helper, result == expected,
            "MoreFireProtection should give duration " + expected + " (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreFireProtectionDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_fire_protection", false);
        Zombie entity = zombieWearingBoots(helper, Enchants.FIRE_PROTECTION, 4);
        int result = fireTicks(entity, 200);
        ETTestHelper.assertTrue(helper, result == 80,
            "Vanilla fire protection should give duration 80 (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreBlastProtectionEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_blast_protection", true);
        ETTestHelper.setConfigValue("more_blast_protection_base", "0.85");
        Zombie entity = zombieWearingBoots(helper, Enchants.BLAST_PROTECTION, 4);
        double result = explosionKnockback(helper, entity);
        double expected = Math.pow(0.85, 4);
        ETTestHelper.assertTrue(helper, Math.abs(result - expected) < 0.001,
            "MoreBlastProtection should give knockback ~" + expected + " (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreBlastProtectionDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("more_blast_protection", false);
        Zombie entity = zombieWearingBoots(helper, Enchants.BLAST_PROTECTION, 4);
        double result = explosionKnockback(helper, entity);
        ETTestHelper.assertTrue(helper, Math.abs(result - 0.4) < 0.001,
            "Vanilla blast protection should give knockback ~0.4 (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreBindingLevel1AlwaysDrops(GameTestHelper helper) {
        ETTestHelper.setFeature("more_binding", true);
        ETTestHelper.setConfigValue("more_binding_step", "1.0");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("binding_curse", 1);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.enchant(Enchants.BINDING_CURSE, 1);
        player.getInventory().setItem(39, helmet);
        player.getInventory().dropAll();
        ETTestHelper.assertTrue(helper, player.getInventory().getItem(39).isEmpty(),
            "MoreBinding level 1 should drop armor at the full threshold");
        helper.succeed();
    }

    @GameTest
    public void moreProtectionCustomBase(GameTestHelper helper) {
        ETTestHelper.setFeature("more_protection", true);
        ETTestHelper.setConfigValue("more_protection_base", "0.90");
        Zombie entity = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ETTestHelper.equipArmorSet(entity, Enchants.PROTECTION, 4);
        DamageSource source = helper.getLevel().damageSources().generic();
        float result = ETTestHelper.modifyAppliedDamage(entity, source, 20.0f);
        float expected = (float) (20.0 * Math.pow(0.9, 16));
        ETTestHelper.assertTrue(helper, Math.abs(result - expected) < 0.01f,
            "MoreProtection with base=0.90 should give ~" + expected + " (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreFireProtectionCustomBase(GameTestHelper helper) {
        ETTestHelper.setFeature("more_fire_protection", true);
        ETTestHelper.setConfigValue("more_fire_protection_base", "0.70");
        Zombie entity = zombieWearingBoots(helper, Enchants.FIRE_PROTECTION, 4);
        int result = fireTicks(entity, 200);
        int expected = (int) (200.0 * Math.pow(0.7, 4));
        ETTestHelper.assertTrue(helper, result == expected,
            "MoreFireProtection with base=0.70 should give duration " + expected + " (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreBlastProtectionCustomBase(GameTestHelper helper) {
        ETTestHelper.setFeature("more_blast_protection", true);
        ETTestHelper.setConfigValue("more_blast_protection_base", "0.70");
        Zombie entity = zombieWearingBoots(helper, Enchants.BLAST_PROTECTION, 4);
        double result = explosionKnockback(helper, entity);
        double expected = Math.pow(0.7, 4);
        ETTestHelper.assertTrue(helper, Math.abs(result - expected) < 0.001,
            "MoreBlastProtection with base=0.70 should give knockback ~" + expected + " (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreProtectionNegativeBase(GameTestHelper helper) {
        ETTestHelper.setFeature("more_protection", true);
        ETTestHelper.setConfigValue("more_protection_base", "-0.5");
        Zombie entity = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ETTestHelper.equipArmorSet(entity, Enchants.PROTECTION, 4);
        DamageSource source = helper.getLevel().damageSources().generic();
        float result = ETTestHelper.modifyAppliedDamage(entity, source, 20.0f);
        ETTestHelper.assertFalse(helper, Float.isNaN(result),
            "Negative more_protection_base must not produce NaN damage");
        ETTestHelper.assertTrue(helper, result == 0.0f,
            "Negative more_protection_base should clamp to 0 -> 0 damage (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreBindingAfterRespawnRestore(GameTestHelper helper) {
        ETTestHelper.setFeature("more_binding", true);
        ETTestHelper.setConfigValue("more_binding_step", "1.0");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("binding_curse", 5);
        ServerPlayer old = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        old.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.enchant(Enchants.BINDING_CURSE, 5);
        old.getInventory().setItem(39, helmet);
        old.getInventory().dropAll();
        ETTestHelper.assertFalse(helper, old.getInventory().getItem(39).isEmpty(),
            "MoreBinding should retain the Binding-5 helmet in slot 3 after dropAll");
        ServerPlayer respawned = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        respawned.getInventory().setItem(39, ItemStack.EMPTY);
        ServerPlayerEvents.AFTER_RESPAWN.invoker().afterRespawn(old, respawned, false);
        ItemStack restored = respawned.getInventory().getItem(39);
        ETTestHelper.assertTrue(helper,
            restored.is(Items.DIAMOND_HELMET)
                && EnchantmentHelper.getItemEnchantmentLevel(Enchants.BINDING_CURSE, restored) == 5,
            "AFTER_RESPAWN should restore the Binding-5 helmet to slot 3 (got " + restored + ")");
        respawned.getInventory().setItem(39, ItemStack.EMPTY);
        ServerPlayerEvents.AFTER_RESPAWN.invoker().afterRespawn(old, respawned, false);
        ETTestHelper.assertTrue(helper, respawned.getInventory().getItem(39).isEmpty(),
            "A second AFTER_RESPAWN should restore nothing (stash entry already consumed)");
        helper.succeed();
    }

    @GameTest
    public void moreBindingDisconnectClearsPendingArmor(GameTestHelper helper) {
        ETTestHelper.setFeature("more_binding", true);
        ETTestHelper.setConfigValue("more_binding_step", "1.0");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("binding_curse", 5);
        ServerPlayer old = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.enchant(Enchants.BINDING_CURSE, 5);
        old.getInventory().setItem(39, helmet);
        old.getInventory().dropAll();
        ETTestHelper.assertFalse(helper, old.getInventory().getItem(39).isEmpty(),
            "death path should stage the bound helmet before disconnect");
        ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(old.connection, helper.getLevel().getServer());
        ServerPlayer respawned = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        respawned.getInventory().setItem(39, ItemStack.EMPTY);
        ServerPlayerEvents.AFTER_RESPAWN.invoker().afterRespawn(old, respawned, false);
        ETTestHelper.assertTrue(helper, respawned.getInventory().getItem(39).isEmpty(),
            "disconnect should clear armor abandoned before respawn");
        helper.succeed();
    }

    @GameTest
    public void moreProtectionUncappedEpf(GameTestHelper helper) {
        ETTestHelper.setFeature("more_protection", true);
        ETTestHelper.setConfigValue("more_protection_base", "0.96");
        DamageSource source = helper.getLevel().damageSources().generic();
        Zombie e32 = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ETTestHelper.equipArmorSet(e32, Enchants.PROTECTION, 8);
        float r32 = ETTestHelper.modifyAppliedDamage(e32, source, 20.0f);
        float exp32 = (float) (20.0 * Math.pow(0.96, 32));
        ETTestHelper.assertTrue(helper, Math.abs(r32 - exp32) < 0.05f,
            "EPF 32 should give ~" + exp32 + " (got " + r32 + ")");
        Zombie e40 = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 0));
        ETTestHelper.equipArmorSet(e40, Enchants.PROTECTION, 10);
        float r40 = ETTestHelper.modifyAppliedDamage(e40, source, 20.0f);
        float exp40 = (float) (20.0 * Math.pow(0.96, 40));
        ETTestHelper.assertTrue(helper, Math.abs(r40 - exp40) < 0.05f,
            "EPF 40 should give ~" + exp40 + " (got " + r40 + ")");
        ETTestHelper.assertTrue(helper, r40 < r32,
            "EPF 40 must deal strictly less damage than EPF 32 (scaling past the vanilla 20 cap): r40=" + r40 + ", r32="
                + r32);
        helper.succeed();
    }

    @GameTest
    public void moreProtectionGodArmorEpf48(GameTestHelper helper) {
        ETTestHelper.setFeature("more_protection", true);
        ETTestHelper.setFeature("god_armor", true);
        ETTestHelper.setConfigValue("more_protection_base", "0.96");
        Zombie entity = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));

        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET}) {
            ItemStack armor = new ItemStack(switch (slot) {
                case HEAD -> Items.DIAMOND_HELMET;
                case CHEST -> Items.DIAMOND_CHESTPLATE;
                case LEGS -> Items.DIAMOND_LEGGINGS;
                case FEET -> Items.DIAMOND_BOOTS;
                default -> Items.DIAMOND_HELMET;
            });
            armor.enchant(Enchants.PROTECTION, 4);
            armor.enchant(Enchants.BLAST_PROTECTION, 4);
            entity.setItemSlot(slot, armor);
        }

        DamageSource source = helper.getLevel().damageSources().explosion((Explosion) null);
        float result = ETTestHelper.modifyAppliedDamage(entity, source, 20.0f);
        float expected = (float) (20.0 * Math.pow(0.96, 48));
        ETTestHelper.assertTrue(helper, Math.abs(result - expected) < 0.05f,
            "EPF 48 (God Armor type-stacking) should give ~" + expected + " (got " + result + ")");
        ETTestHelper.assertTrue(helper, Math.abs(result - 4.0f) > 0.5f,
            "Multiplicative EPF 48 must differ from vanilla's 20-EPF-clamped 4.0 (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreFireProtectionLevel0(GameTestHelper helper) {
        ETTestHelper.setFeature("more_fire_protection", true);
        ETTestHelper.setConfigValue("more_fire_protection_base", "0.85");
        Zombie entity = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        entity.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        int result = fireTicks(entity, 200);
        ETTestHelper.assertTrue(helper, result == 200,
            "Fire protection level 0 should fall through to vanilla (200, got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreFireProtectionNegativeBase(GameTestHelper helper) {
        ETTestHelper.setFeature("more_fire_protection", true);
        ETTestHelper.setConfigValue("more_fire_protection_base", "-0.5");
        Zombie entity = zombieWearingBoots(helper, Enchants.FIRE_PROTECTION, 4);
        int result = fireTicks(entity, 200);
        ETTestHelper.assertTrue(helper, result == 0, "Negative base clamps to 0 -> duration 0 (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreFireProtectionUpperBase(GameTestHelper helper) {
        ETTestHelper.setFeature("more_fire_protection", true);
        ETTestHelper.setConfigValue("more_fire_protection_base", "5.0");
        Zombie entity = zombieWearingBoots(helper, Enchants.FIRE_PROTECTION, 4);
        int result = fireTicks(entity, 200);
        ETTestHelper.assertTrue(helper, result == 200,
            "base > 1 clamps to 1 -> duration unchanged at 200 (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreFireProtectionNonNumericBase(GameTestHelper helper) {
        ETTestHelper.setFeature("more_fire_protection", true);
        ETTestHelper.setConfigValue("more_fire_protection_base", "abc");
        Zombie entity = zombieWearingBoots(helper, Enchants.FIRE_PROTECTION, 4);
        int result = fireTicks(entity, 200);
        int expected = (int) (200.0 * Math.pow(0.85, 4));
        ETTestHelper.assertTrue(helper, result == expected,
            "Non-numeric base falls back to 0.85 -> " + expected + " (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreFireProtectionLevelScaling(GameTestHelper helper) {
        ETTestHelper.setFeature("more_fire_protection", true);
        ETTestHelper.setConfigValue("more_fire_protection_base", "0.85");
        int[] levels = {1, 2, 3};
        int[] expected = {170, 144, 122};

        for (int i = 0; i < levels.length; i++) {
            Zombie entity = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2 * i, 2, 0));
            ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
            boots.enchant(Enchants.FIRE_PROTECTION, levels[i]);
            entity.setItemSlot(EquipmentSlot.FEET, boots);
            int result = fireTicks(entity, 200);
            ETTestHelper.assertTrue(helper, result == expected[i],
                "Fire Protection " + levels[i] + " should give " + expected[i] + " (got " + result + ")");
        }

        helper.succeed();
    }

    @GameTest
    public void moreBlastProtectionUpperClamp(GameTestHelper helper) {
        ETTestHelper.setFeature("more_blast_protection", true);
        ETTestHelper.setConfigValue("more_blast_protection_base", "5.0");
        Zombie entity = zombieWearingBoots(helper, Enchants.BLAST_PROTECTION, 4);
        double result = explosionKnockback(helper, entity);
        ETTestHelper.assertTrue(helper, Math.abs(result - 1.0) < 0.001,
            "base > 1 clamps to 1 -> knockback unchanged ~1.0 (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreBlastProtectionLowerClamp(GameTestHelper helper) {
        ETTestHelper.setFeature("more_blast_protection", true);
        Zombie entity = zombieWearingBoots(helper, Enchants.BLAST_PROTECTION, 4);

        for (String base : new String[]{"0.0", "-1"}) {
            ETTestHelper.setConfigValue("more_blast_protection_base", base);
            double result = explosionKnockback(helper, entity);
            ETTestHelper.assertFalse(helper, Double.isNaN(result), "base=" + base + " must not produce NaN knockback");
            ETTestHelper.assertTrue(helper, Math.abs(result - 0.0) < 0.001,
                "base <= 0 clamps to 0 -> knockback ~0.0 (base=" + base + ", got " + result + ")");
        }

        helper.succeed();
    }

    @GameTest
    public void moreBlastProtectionCapmod8(GameTestHelper helper) {
        ETTestHelper.setFeature("more_blast_protection", true);
        ETTestHelper.setConfigValue("more_blast_protection_base", "0.85");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("blast_protection", 8);
        Zombie entity = zombieWearingBoots(helper, Enchants.BLAST_PROTECTION, 8);
        double result = explosionKnockback(helper, entity);
        double expected = Math.pow(0.85, 8);
        ETTestHelper.assertTrue(helper, result > 0.0,
            "Multiplicative blast protection never reaches 0 (got " + result + ")");
        ETTestHelper.assertTrue(helper, Math.abs(result - expected) < 0.001,
            "Blast Protection 8 should give ~" + expected + " (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreBlastProtectionLevel0(GameTestHelper helper) {
        ETTestHelper.setFeature("more_blast_protection", true);
        ETTestHelper.setConfigValue("more_blast_protection_base", "0.85");
        Zombie entity = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        entity.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        double result = explosionKnockback(helper, entity);
        ETTestHelper.assertTrue(helper, Math.abs(result - 1.0) < 0.001,
            "Blast protection level 0 falls through to vanilla -> knockback 1.0 (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreBlastProtectionMalformedBase(GameTestHelper helper) {
        ETTestHelper.setFeature("more_blast_protection", true);
        ETTestHelper.setConfigValue("more_blast_protection_base", "not-a-number");
        Zombie entity = zombieWearingBoots(helper, Enchants.BLAST_PROTECTION, 4);
        double result = explosionKnockback(helper, entity);
        double expected = Math.pow(0.85, 4);
        ETTestHelper.assertTrue(helper, Math.abs(result - expected) < 0.001,
            "Malformed base falls back to 0.85 -> ~" + expected + " (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreProtectionUpperClampBase(GameTestHelper helper) {
        ETTestHelper.setFeature("more_protection", true);

        for (String base : new String[]{"5.0", "1.0"}) {
            ETTestHelper.setConfigValue("more_protection_base", base);
            Zombie entity = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
            ETTestHelper.equipArmorSet(entity, Enchants.PROTECTION, 4);
            DamageSource source = helper.getLevel().damageSources().generic();
            float result = ETTestHelper.modifyAppliedDamage(entity, source, 20.0f);
            ETTestHelper.assertTrue(helper, Math.abs(result - 20.0f) < 0.01f,
                "base >= 1 clamps to 1 -> damage unchanged at 20.0 (base=" + base + ", got " + result + ")");
            entity.discard();
        }

        helper.succeed();
    }

    @GameTest
    public void moreProtectionMalformedBase(GameTestHelper helper) {
        ETTestHelper.setFeature("more_protection", true);
        ETTestHelper.setConfigValue("more_protection_base", "abc");
        Zombie entity = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ETTestHelper.equipArmorSet(entity, Enchants.PROTECTION, 4);
        DamageSource source = helper.getLevel().damageSources().generic();
        float result = ETTestHelper.modifyAppliedDamage(entity, source, 20.0f);
        float expected = (float) (20.0 * Math.pow(0.96, 16));
        ETTestHelper.assertTrue(helper, Math.abs(result - expected) < 0.05f,
            "Malformed base falls back to 0.96 -> ~" + expected + " (got " + result + ")");
        helper.succeed();
    }

    @GameTest
    public void moreBindingMultipleItemsRestoredToCorrectSlots(GameTestHelper helper) {
        ETTestHelper.setFeature("more_binding", true);
        ETTestHelper.setConfigValue("more_binding_step", "1.0");
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("binding_curse", 5);
        ServerPlayer old = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        old.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.enchant(Enchants.BINDING_CURSE, 5);
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        boots.enchant(Enchants.BINDING_CURSE, 5);
        old.getInventory().setItem(39, helmet);
        old.getInventory().setItem(36, boots);
        old.getInventory().dropAll();
        ETTestHelper.assertTrue(helper,
            old.getInventory().getItem(39).is(Items.DIAMOND_HELMET)
                && old.getInventory().getItem(36).is(Items.DIAMOND_BOOTS),
            "MoreBinding should retain BOTH bound pieces after dropAll (helmet@3, boots@0)");
        ServerPlayer respawned = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        respawned.getInventory().setItem(39, ItemStack.EMPTY);
        respawned.getInventory().setItem(36, ItemStack.EMPTY);
        ServerPlayerEvents.AFTER_RESPAWN.invoker().afterRespawn(old, respawned, false);
        ItemStack head = respawned.getInventory().getItem(39);
        ItemStack feet = respawned.getInventory().getItem(36);
        ETTestHelper.assertTrue(helper,
            head.is(Items.DIAMOND_HELMET)
                && EnchantmentHelper.getItemEnchantmentLevel(Enchants.BINDING_CURSE, head) == 5,
            "AFTER_RESPAWN should restore the helmet to head slot 3 (got " + head + ")");
        ETTestHelper.assertTrue(helper,
            feet.is(Items.DIAMOND_BOOTS)
                && EnchantmentHelper.getItemEnchantmentLevel(Enchants.BINDING_CURSE, feet) == 5,
            "AFTER_RESPAWN should restore the boots to feet slot 0 (got " + feet + ")");
        respawned.getInventory().setItem(39, ItemStack.EMPTY);
        respawned.getInventory().setItem(36, ItemStack.EMPTY);
        ServerPlayerEvents.AFTER_RESPAWN.invoker().afterRespawn(old, respawned, false);
        ETTestHelper.assertTrue(helper,
            respawned.getInventory().getItem(39).isEmpty() && respawned.getInventory().getItem(36).isEmpty(),
            "A second AFTER_RESPAWN should restore nothing (stash entry already consumed)");
        helper.succeed();
    }

    /** sets the entity on fire and gets how long it burns */
    private static int fireTicks(LivingEntity entity, int ticks) {
        ETTestHelper.applyEquipment(entity);
        entity.igniteForTicks(ticks);
        int burning = entity.getRemainingFireTicks();
        entity.clearFire();
        return burning;
    }

    /**
     * how hard an explosion pushes the entity, as a share of the push on a zombie
     * without armor in the same spot
     */
    private static double explosionKnockback(GameTestHelper helper, LivingEntity entity) {
        ETTestHelper.applyEquipment(entity);
        Zombie plain = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        plain.setPos(entity.position());
        entity.setDeltaMovement(Vec3.ZERO);
        plain.setDeltaMovement(Vec3.ZERO);
        ExplosionDamageCalculator harmless = new ExplosionDamageCalculator() {
            @Override
            public boolean shouldDamageEntity(Explosion explosion, Entity target) {
                return false;
            }
        };
        helper.getLevel().explode(null, null, harmless, entity.getX() + 0.5, entity.getEyeY(), entity.getZ(), 1.0f,
            false, Level.ExplosionInteraction.NONE);
        double push = entity.getDeltaMovement().length() / plain.getDeltaMovement().length();
        plain.discard();
        return push;
    }

    @GameTest
    public void highestProtectionLevelCounts(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("more_fire_protection", "true", "more_fire_protection_base", "0.9",
            "more_blast_protection", "true", "more_blast_protection_base", "0.9"));
        Zombie entity = zombieWearingBoots(helper, Enchants.FIRE_PROTECTION, 2);
        ItemStack chestplate = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chestplate.enchant(Enchants.FIRE_PROTECTION, 3);
        chestplate.enchant(Enchants.BLAST_PROTECTION, 3);
        entity.setItemSlot(EquipmentSlot.CHEST, chestplate);
        ItemStack leggings = new ItemStack(Items.DIAMOND_LEGGINGS);
        leggings.enchant(Enchants.BLAST_PROTECTION, 4);
        entity.setItemSlot(EquipmentSlot.LEGS, leggings);
        int expected = (int) (200 * Math.pow(0.9, 3));
        int result = fireTicks(entity, 200);
        ETTestHelper.assertTrue(helper, result == expected,
            "Fire Protection II and III should act as level 3: " + expected + " (got " + result + ")");
        double knockback = explosionKnockback(helper, entity);
        ETTestHelper.assertTrue(helper, Math.abs(knockback - Math.pow(0.9, 4)) < 0.001,
            "Blast Protection III and IV should act as level 4 (got " + knockback + ")");
        helper.succeed();
    }

    private static Zombie zombieWearingBoots(GameTestHelper helper, Holder<Enchantment> enchantment, int level) {
        Zombie entity = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        boots.enchant(enchantment, level);
        entity.setItemSlot(EquipmentSlot.FEET, boots);
        return entity;
    }
}
