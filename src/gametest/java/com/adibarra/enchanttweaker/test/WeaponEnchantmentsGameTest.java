package com.adibarra.enchanttweaker.test;

import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.TestContext;

public class WeaponEnchantmentsGameTest implements ETGameTest {

    @GameTest
    public void tridentWeaponsEnabled(TestContext helper) {
        ETTestHelper.setFeature("trident_weapons", true);
        ItemStack trident = new ItemStack(Items.TRIDENT);
        ETTestHelper.assertTrue(helper, Enchants.FIRE_ASPECT.value().isAcceptableItem(trident),
            "Fire Aspect should be acceptable on trident");
        ETTestHelper.assertTrue(helper, Enchants.KNOCKBACK.value().isAcceptableItem(trident),
            "Knockback should be acceptable on trident");
        ETTestHelper.assertTrue(helper, Enchants.LOOTING.value().isAcceptableItem(trident),
            "Looting should be acceptable on trident");
        helper.complete();
    }

    @GameTest
    public void tridentWeaponsDisabled(TestContext helper) {
        ETTestHelper.setFeature("trident_weapons", false);
        ItemStack trident = new ItemStack(Items.TRIDENT);
        ETTestHelper.assertTrue(helper, !Enchants.FIRE_ASPECT.value().isAcceptableItem(trident),
            "Fire Aspect should not be acceptable on trident when disabled");
        ETTestHelper.assertTrue(helper, !Enchants.KNOCKBACK.value().isAcceptableItem(trident),
            "Knockback should not be acceptable on trident when disabled");
        ETTestHelper.assertTrue(helper, !Enchants.LOOTING.value().isAcceptableItem(trident),
            "Looting should not be acceptable on trident when disabled");
        helper.complete();
    }

    @GameTest
    public void axeWeaponsEnabled(TestContext helper) {
        ETTestHelper.setFeature("axe_weapons", true);
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        ETTestHelper.assertTrue(helper, Enchants.FIRE_ASPECT.value().isAcceptableItem(axe),
            "Fire Aspect should be acceptable on axe");
        ETTestHelper.assertTrue(helper, Enchants.KNOCKBACK.value().isAcceptableItem(axe),
            "Knockback should be acceptable on axe");
        ETTestHelper.assertTrue(helper, Enchants.LOOTING.value().isAcceptableItem(axe),
            "Looting should be acceptable on axe");
        helper.complete();
    }

    @GameTest
    public void axeWeaponsDisabled(TestContext helper) {
        ETTestHelper.setFeature("axe_weapons", false);
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        ETTestHelper.assertTrue(helper, !Enchants.FIRE_ASPECT.value().isAcceptableItem(axe),
            "Fire Aspect should not be acceptable on axe when disabled");
        ETTestHelper.assertTrue(helper, !Enchants.KNOCKBACK.value().isAcceptableItem(axe),
            "Knockback should not be acceptable on axe when disabled");
        ETTestHelper.assertTrue(helper, !Enchants.LOOTING.value().isAcceptableItem(axe),
            "Looting should not be acceptable on axe when disabled");
        helper.complete();
    }

    @GameTest
    public void bowLootingEnabled(TestContext helper) {
        ETTestHelper.setFeature("bow_looting", true);
        ItemStack bow = new ItemStack(Items.BOW);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        ETTestHelper.assertTrue(helper, Enchants.LOOTING.value().isAcceptableItem(bow),
            "Looting should be acceptable on bow");
        ETTestHelper.assertTrue(helper, Enchants.LOOTING.value().isAcceptableItem(crossbow),
            "Looting should be acceptable on crossbow");
        helper.complete();
    }

    @GameTest
    public void bowLootingDisabled(TestContext helper) {
        ETTestHelper.setFeature("bow_looting", false);
        ItemStack bow = new ItemStack(Items.BOW);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        ETTestHelper.assertTrue(helper, !Enchants.LOOTING.value().isAcceptableItem(bow),
            "Looting should not be acceptable on bow when disabled");
        ETTestHelper.assertTrue(helper, !Enchants.LOOTING.value().isAcceptableItem(crossbow),
            "Looting should not be acceptable on crossbow when disabled");
        helper.complete();
    }

    @GameTest
    public void bowLootingIdentityGuardNegative(TestContext helper) {
        ETTestHelper.setFeature("bow_looting", true);
        ItemStack bow = new ItemStack(Items.BOW);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        ETTestHelper.assertFalse(helper, Enchants.SHARPNESS.value().isAcceptableItem(bow),
            "Sharpness must NOT become acceptable on a bow (identity guard)");
        ETTestHelper.assertFalse(helper, Enchants.SHARPNESS.value().isAcceptableItem(crossbow),
            "Sharpness must NOT become acceptable on a crossbow (identity guard)");
        helper.complete();
    }

    @GameTest
    public void bowLootingNonBowGuard(TestContext helper) {
        ETTestHelper.setFeature("bow_looting", true);
        ETTestHelper.assertFalse(helper,
            Enchants.LOOTING.value().isAcceptableItem(new ItemStack(Items.DIAMOND_PICKAXE)),
            "Looting must NOT become acceptable on a pickaxe via bow_looting");
        helper.complete();
    }

    @GameTest
    public void tridentWeaponsDamageEnchantBranch(TestContext helper) {
        ItemStack trident = new ItemStack(Items.TRIDENT);

        ETTestHelper.setFeature("trident_weapons", true);
        ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().isAcceptableItem(trident),
            "Sharpness acceptable on trident when enabled");
        ETTestHelper.assertTrue(helper, Enchants.SMITE.value().isAcceptableItem(trident),
            "Smite acceptable on trident when enabled");
        ETTestHelper.assertTrue(helper, Enchants.BANE_OF_ARTHROPODS.value().isAcceptableItem(trident),
            "Bane acceptable on trident when enabled");
        ETTestHelper.setFeature("trident_weapons", false);
        ETTestHelper.assertFalse(helper, Enchants.SHARPNESS.value().isAcceptableItem(trident),
            "Sharpness NOT acceptable on trident when disabled");
        ETTestHelper.assertFalse(helper, Enchants.SMITE.value().isAcceptableItem(trident),
            "Smite NOT acceptable on trident when disabled");
        ETTestHelper.assertFalse(helper, Enchants.BANE_OF_ARTHROPODS.value().isAcceptableItem(trident),
            "Bane NOT acceptable on trident when disabled");
        helper.complete();
    }

    @GameTest
    public void tridentWeaponsNonTridentGuardAndFallthrough(TestContext helper) {
        ETTestHelper.setFeature("trident_weapons", true);
        ETTestHelper.assertFalse(helper,
            Enchants.FIRE_ASPECT.value().isAcceptableItem(new ItemStack(Items.DIAMOND_PICKAXE)),
            "Fire Aspect must NOT be acceptable on a pickaxe via trident_weapons");
        ETTestHelper.assertFalse(helper, Enchants.SWEEPING_EDGE.value().isAcceptableItem(new ItemStack(Items.TRIDENT)),
            "Sweeping Edge must fall through to vanilla and be rejected on a trident");
        helper.complete();
    }

    @GameTest
    public void weaponTweaksCrossLootingAcceptability(TestContext helper) {
        ETTestHelper.setFeature("axe_weapons", true);
        ETTestHelper.setFeature("bow_looting", true);
        ETTestHelper.setFeature("trident_weapons", true);
        ETTestHelper.assertTrue(helper, Enchants.LOOTING.value().isAcceptableItem(new ItemStack(Items.DIAMOND_AXE)),
            "Looting acceptable on axe");
        ETTestHelper.assertTrue(helper, Enchants.LOOTING.value().isAcceptableItem(new ItemStack(Items.BOW)),
            "Looting acceptable on bow");
        ETTestHelper.assertTrue(helper, Enchants.LOOTING.value().isAcceptableItem(new ItemStack(Items.TRIDENT)),
            "Looting acceptable on trident");
        ETTestHelper.assertFalse(helper,
            Enchants.LOOTING.value().isAcceptableItem(new ItemStack(Items.DIAMOND_PICKAXE)),
            "Looting NOT acceptable on pickaxe");
        helper.complete();
    }

    @GameTest
    public void axeWeaponsGuardNegatives(TestContext helper) {
        ETTestHelper.setFeature("axe_weapons", true);
        ETTestHelper.assertFalse(helper,
            Enchants.LOOTING.value().isAcceptableItem(new ItemStack(Items.DIAMOND_PICKAXE)),
            "Looting must NOT be acceptable on a pickaxe via axe_weapons");
        ETTestHelper.assertFalse(helper, Enchants.PROTECTION.value().isAcceptableItem(new ItemStack(Items.DIAMOND_AXE)),
            "Protection must NOT be granted on an axe by axe_weapons");
        helper.complete();
    }

    @GameTest
    public void axeWeaponsEnchantTablePresence(TestContext helper) {
        ETTestHelper.setFeature("axe_weapons", true);
        List<EnchantmentLevelEntry> axeEntries = ETTestHelper.tableEntries(new ItemStack(Items.DIAMOND_AXE), 30);
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(axeEntries, Enchants.LOOTING),
            "Looting must be offered on an axe from the enchant table when axe_weapons is on");
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(axeEntries, Enchants.FIRE_ASPECT),
            "Fire Aspect must be offered on an axe from the enchant table when axe_weapons is on");
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(axeEntries, Enchants.KNOCKBACK),
            "Knockback must be offered on an axe from the enchant table when axe_weapons is on");

        List<EnchantmentLevelEntry> pickEntries = ETTestHelper.tableEntries(new ItemStack(Items.DIAMOND_PICKAXE), 30);
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(pickEntries, Enchants.LOOTING),
            "Looting must NOT be offered on a pickaxe via axe_weapons");
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(pickEntries, Enchants.FIRE_ASPECT),
            "Fire Aspect must NOT be offered on a pickaxe via axe_weapons");
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(pickEntries, Enchants.KNOCKBACK),
            "Knockback must NOT be offered on a pickaxe via axe_weapons");
        ETTestHelper.setFeature("axe_weapons", false);

        List<EnchantmentLevelEntry> offEntries = ETTestHelper.tableEntries(new ItemStack(Items.DIAMOND_AXE), 30);
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(offEntries, Enchants.LOOTING),
            "Looting must be absent from axe enchant-table entries when axe_weapons is off");
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(offEntries, Enchants.FIRE_ASPECT),
            "Fire Aspect must be absent from axe enchant-table entries when axe_weapons is off");
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(offEntries, Enchants.KNOCKBACK),
            "Knockback must be absent from axe enchant-table entries when axe_weapons is off");
        helper.complete();
    }

    @GameTest
    public void bowLootingEnchantTablePresence(TestContext helper) {
        ETTestHelper.setFeature("bow_looting", true);
        List<EnchantmentLevelEntry> bowEntries = ETTestHelper.tableEntries(new ItemStack(Items.BOW), 30);
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(bowEntries, Enchants.LOOTING),
            "Looting must be offered on a bow from the enchant table when bow_looting is on");
        List<EnchantmentLevelEntry> crossbowEntries = ETTestHelper.tableEntries(new ItemStack(Items.CROSSBOW), 30);
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(crossbowEntries, Enchants.LOOTING),
            "Looting must be offered on a crossbow from the enchant table when bow_looting is on");
        List<EnchantmentLevelEntry> pickEntries = ETTestHelper.tableEntries(new ItemStack(Items.DIAMOND_PICKAXE), 30);
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(pickEntries, Enchants.LOOTING),
            "Looting must NOT be offered on a pickaxe via bow_looting");
        ETTestHelper.setFeature("bow_looting", false);
        List<EnchantmentLevelEntry> offEntries = ETTestHelper.tableEntries(new ItemStack(Items.BOW), 30);
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(offEntries, Enchants.LOOTING),
            "Looting must be absent from bow enchant-table entries when bow_looting is off");
        helper.complete();
    }

    @GameTest
    public void tridentWeaponsEnchantTablePresence(TestContext helper) {
        ItemStack trident = new ItemStack(Items.TRIDENT);

        ETTestHelper.setFeature("trident_weapons", true);
        List<EnchantmentLevelEntry> entries = ETTestHelper.tableEntries(trident, 30);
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
        ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().isAcceptableItem(trident),
            "Sharpness must remain anvil-acceptable on a trident");
        ETTestHelper.assertTrue(helper, Enchants.LOOTING.value().isAcceptableItem(trident),
            "Looting must remain anvil-acceptable on a trident");
        ETTestHelper.setFeature("trident_weapons", false);
        List<EnchantmentLevelEntry> off = ETTestHelper.tableEntries(trident, 30);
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
        helper.complete();
    }
}
