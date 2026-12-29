package com.adibarra.enchanttweaker.test;

import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

public class WeaponEnchantmentsGameTest implements ETGameTest {

    @GameTest
    public void tridentWeaponsEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("trident_weapons", true);
        ItemStack trident = new ItemStack(Items.TRIDENT);
        ETTestHelper.assertTrue(helper, Enchants.FIRE_ASPECT.value().canEnchant(trident),
            "Fire Aspect should be acceptable on trident");
        ETTestHelper.assertTrue(helper, Enchants.KNOCKBACK.value().canEnchant(trident),
            "Knockback should be acceptable on trident");
        ETTestHelper.assertTrue(helper, Enchants.LOOTING.value().canEnchant(trident),
            "Looting should be acceptable on trident");
        helper.succeed();
    }

    @GameTest
    public void tridentWeaponsDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("trident_weapons", false);
        ItemStack trident = new ItemStack(Items.TRIDENT);
        ETTestHelper.assertTrue(helper, !Enchants.FIRE_ASPECT.value().canEnchant(trident),
            "Fire Aspect should not be acceptable on trident when disabled");
        ETTestHelper.assertTrue(helper, !Enchants.KNOCKBACK.value().canEnchant(trident),
            "Knockback should not be acceptable on trident when disabled");
        ETTestHelper.assertTrue(helper, !Enchants.LOOTING.value().canEnchant(trident),
            "Looting should not be acceptable on trident when disabled");
        helper.succeed();
    }

    @GameTest
    public void axeWeaponsEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("axe_weapons", true);
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        ETTestHelper.assertTrue(helper, Enchants.FIRE_ASPECT.value().canEnchant(axe),
            "Fire Aspect should be acceptable on axe");
        ETTestHelper.assertTrue(helper, Enchants.KNOCKBACK.value().canEnchant(axe),
            "Knockback should be acceptable on axe");
        ETTestHelper.assertTrue(helper, Enchants.LOOTING.value().canEnchant(axe),
            "Looting should be acceptable on axe");
        helper.succeed();
    }

    @GameTest
    public void axeWeaponsDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("axe_weapons", false);
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        ETTestHelper.assertTrue(helper, !Enchants.FIRE_ASPECT.value().canEnchant(axe),
            "Fire Aspect should not be acceptable on axe when disabled");
        ETTestHelper.assertTrue(helper, !Enchants.KNOCKBACK.value().canEnchant(axe),
            "Knockback should not be acceptable on axe when disabled");
        ETTestHelper.assertTrue(helper, !Enchants.LOOTING.value().canEnchant(axe),
            "Looting should not be acceptable on axe when disabled");
        helper.succeed();
    }

    @GameTest
    public void bowLootingEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("bow_looting", true);
        ItemStack bow = new ItemStack(Items.BOW);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        ETTestHelper.assertTrue(helper, Enchants.LOOTING.value().canEnchant(bow),
            "Looting should be acceptable on bow");
        ETTestHelper.assertTrue(helper, Enchants.LOOTING.value().canEnchant(crossbow),
            "Looting should be acceptable on crossbow");
        helper.succeed();
    }

    @GameTest
    public void bowLootingDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("bow_looting", false);
        ItemStack bow = new ItemStack(Items.BOW);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        ETTestHelper.assertTrue(helper, !Enchants.LOOTING.value().canEnchant(bow),
            "Looting should not be acceptable on bow when disabled");
        ETTestHelper.assertTrue(helper, !Enchants.LOOTING.value().canEnchant(crossbow),
            "Looting should not be acceptable on crossbow when disabled");
        helper.succeed();
    }

    @GameTest
    public void bowLootingIdentityGuardNegative(GameTestHelper helper) {
        ETTestHelper.setFeature("bow_looting", true);
        ItemStack bow = new ItemStack(Items.BOW);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        ETTestHelper.assertFalse(helper, Enchants.SHARPNESS.value().canEnchant(bow),
            "Sharpness must NOT become acceptable on a bow (identity guard)");
        ETTestHelper.assertFalse(helper, Enchants.SHARPNESS.value().canEnchant(crossbow),
            "Sharpness must NOT become acceptable on a crossbow (identity guard)");
        helper.succeed();
    }

    @GameTest
    public void bowLootingNonBowGuard(GameTestHelper helper) {
        ETTestHelper.setFeature("bow_looting", true);
        ETTestHelper.assertFalse(helper, Enchants.LOOTING.value().canEnchant(new ItemStack(Items.DIAMOND_PICKAXE)),
            "Looting must NOT become acceptable on a pickaxe via bow_looting");
        helper.succeed();
    }

    @GameTest
    public void tridentWeaponsDamageEnchantBranch(GameTestHelper helper) {
        ItemStack trident = new ItemStack(Items.TRIDENT);

        ETTestHelper.setFeature("trident_weapons", true);
        ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().canEnchant(trident),
            "Sharpness acceptable on trident when enabled");
        ETTestHelper.assertTrue(helper, Enchants.SMITE.value().canEnchant(trident),
            "Smite acceptable on trident when enabled");
        ETTestHelper.assertTrue(helper, Enchants.BANE_OF_ARTHROPODS.value().canEnchant(trident),
            "Bane acceptable on trident when enabled");
        ETTestHelper.setFeature("trident_weapons", false);
        ETTestHelper.assertFalse(helper, Enchants.SHARPNESS.value().canEnchant(trident),
            "Sharpness NOT acceptable on trident when disabled");
        ETTestHelper.assertFalse(helper, Enchants.SMITE.value().canEnchant(trident),
            "Smite NOT acceptable on trident when disabled");
        ETTestHelper.assertFalse(helper, Enchants.BANE_OF_ARTHROPODS.value().canEnchant(trident),
            "Bane NOT acceptable on trident when disabled");
        helper.succeed();
    }

    @GameTest
    public void tridentWeaponsNonTridentGuardAndFallthrough(GameTestHelper helper) {
        ETTestHelper.setFeature("trident_weapons", true);
        ETTestHelper.assertFalse(helper, Enchants.FIRE_ASPECT.value().canEnchant(new ItemStack(Items.DIAMOND_PICKAXE)),
            "Fire Aspect must NOT be acceptable on a pickaxe via trident_weapons");
        ETTestHelper.assertFalse(helper, Enchants.SWEEPING_EDGE.value().canEnchant(new ItemStack(Items.TRIDENT)),
            "Sweeping Edge must fall through to vanilla and be rejected on a trident");
        helper.succeed();
    }

    @GameTest
    public void weaponTweaksCrossLootingAcceptability(GameTestHelper helper) {
        ETTestHelper.setFeature("axe_weapons", true);
        ETTestHelper.setFeature("bow_looting", true);
        ETTestHelper.setFeature("trident_weapons", true);
        ETTestHelper.assertTrue(helper, Enchants.LOOTING.value().canEnchant(new ItemStack(Items.DIAMOND_AXE)),
            "Looting acceptable on axe");
        ETTestHelper.assertTrue(helper, Enchants.LOOTING.value().canEnchant(new ItemStack(Items.BOW)),
            "Looting acceptable on bow");
        ETTestHelper.assertTrue(helper, Enchants.LOOTING.value().canEnchant(new ItemStack(Items.TRIDENT)),
            "Looting acceptable on trident");
        ETTestHelper.assertFalse(helper, Enchants.LOOTING.value().canEnchant(new ItemStack(Items.DIAMOND_PICKAXE)),
            "Looting NOT acceptable on pickaxe");
        helper.succeed();
    }

    @GameTest
    public void axeWeaponsGuardNegatives(GameTestHelper helper) {
        ETTestHelper.setFeature("axe_weapons", true);
        ETTestHelper.assertFalse(helper, Enchants.LOOTING.value().canEnchant(new ItemStack(Items.DIAMOND_PICKAXE)),
            "Looting must NOT be acceptable on a pickaxe via axe_weapons");
        ETTestHelper.assertFalse(helper, Enchants.PROTECTION.value().canEnchant(new ItemStack(Items.DIAMOND_AXE)),
            "Protection must NOT be granted on an axe by axe_weapons");
        helper.succeed();
    }

    @GameTest
    public void axeWeaponsEnchantTablePresence(GameTestHelper helper) {
        ETTestHelper.setFeature("axe_weapons", true);
        List<EnchantmentInstance> axeEntries = ETTestHelper.tableEntries(new ItemStack(Items.DIAMOND_AXE), 30);
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(axeEntries, Enchants.LOOTING),
            "Looting must be offered on an axe from the enchant table when axe_weapons is on");
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(axeEntries, Enchants.FIRE_ASPECT),
            "Fire Aspect must be offered on an axe from the enchant table when axe_weapons is on");
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(axeEntries, Enchants.KNOCKBACK),
            "Knockback must be offered on an axe from the enchant table when axe_weapons is on");

        List<EnchantmentInstance> pickEntries = ETTestHelper.tableEntries(new ItemStack(Items.DIAMOND_PICKAXE), 30);
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(pickEntries, Enchants.LOOTING),
            "Looting must NOT be offered on a pickaxe via axe_weapons");
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(pickEntries, Enchants.FIRE_ASPECT),
            "Fire Aspect must NOT be offered on a pickaxe via axe_weapons");
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(pickEntries, Enchants.KNOCKBACK),
            "Knockback must NOT be offered on a pickaxe via axe_weapons");
        ETTestHelper.setFeature("axe_weapons", false);

        List<EnchantmentInstance> offEntries = ETTestHelper.tableEntries(new ItemStack(Items.DIAMOND_AXE), 30);
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(offEntries, Enchants.LOOTING),
            "Looting must be absent from axe enchant-table entries when axe_weapons is off");
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(offEntries, Enchants.FIRE_ASPECT),
            "Fire Aspect must be absent from axe enchant-table entries when axe_weapons is off");
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(offEntries, Enchants.KNOCKBACK),
            "Knockback must be absent from axe enchant-table entries when axe_weapons is off");
        helper.succeed();
    }

    @GameTest
    public void bowLootingEnchantTablePresence(GameTestHelper helper) {
        ETTestHelper.setFeature("bow_looting", true);
        List<EnchantmentInstance> bowEntries = ETTestHelper.tableEntries(new ItemStack(Items.BOW), 30);
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(bowEntries, Enchants.LOOTING),
            "Looting must be offered on a bow from the enchant table when bow_looting is on");
        List<EnchantmentInstance> crossbowEntries = ETTestHelper.tableEntries(new ItemStack(Items.CROSSBOW), 30);
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(crossbowEntries, Enchants.LOOTING),
            "Looting must be offered on a crossbow from the enchant table when bow_looting is on");
        List<EnchantmentInstance> pickEntries = ETTestHelper.tableEntries(new ItemStack(Items.DIAMOND_PICKAXE), 30);
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(pickEntries, Enchants.LOOTING),
            "Looting must NOT be offered on a pickaxe via bow_looting");
        ETTestHelper.setFeature("bow_looting", false);
        List<EnchantmentInstance> offEntries = ETTestHelper.tableEntries(new ItemStack(Items.BOW), 30);
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(offEntries, Enchants.LOOTING),
            "Looting must be absent from bow enchant-table entries when bow_looting is off");
        helper.succeed();
    }

    @GameTest
    public void tridentWeaponsEnchantTablePresence(GameTestHelper helper) {
        ItemStack trident = new ItemStack(Items.TRIDENT);

        ETTestHelper.setFeature("trident_weapons", true);
        List<EnchantmentInstance> entries = ETTestHelper.tableEntries(trident, 30);
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(entries, Enchants.FIRE_ASPECT),
            "Fire Aspect must appear on a trident from the table");
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(entries, Enchants.KNOCKBACK),
            "Knockback must appear on a trident from the table");
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(entries, Enchants.LOOTING),
            "Looting must appear on a trident from the table");
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(entries, Enchants.SHARPNESS),
            "Sharpness must appear on a trident from the table");
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(entries, Enchants.SMITE),
            "Smite must appear on a trident from the table");
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(entries, Enchants.BANE_OF_ARTHROPODS),
            "Bane must appear on a trident from the table");
        ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().canEnchant(trident),
            "Sharpness must remain anvil-acceptable on a trident");
        ETTestHelper.assertTrue(helper, Enchants.LOOTING.value().canEnchant(trident),
            "Looting must remain anvil-acceptable on a trident");
        ETTestHelper.setFeature("trident_weapons", false);
        List<EnchantmentInstance> off = ETTestHelper.tableEntries(trident, 30);
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(off, Enchants.FIRE_ASPECT),
            "Fire Aspect absent from trident table when trident_weapons off");
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(off, Enchants.KNOCKBACK),
            "Knockback absent from trident table when trident_weapons off");
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(off, Enchants.LOOTING),
            "Looting absent from trident table when trident_weapons off");
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(off, Enchants.SHARPNESS),
            "Sharpness absent from trident table when trident_weapons off");
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(off, Enchants.SMITE),
            "Smite absent from trident table when trident_weapons off");
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(off, Enchants.BANE_OF_ARTHROPODS),
            "Bane absent from trident table when trident_weapons off");
        helper.succeed();
    }
}
