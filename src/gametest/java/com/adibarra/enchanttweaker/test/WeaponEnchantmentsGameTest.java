package com.adibarra.enchanttweaker.test;

import java.util.List;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public class WeaponEnchantmentsGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tridentWeaponsEnabled(TestContext helper) {
        ETTestHelper.setFeature("trident_weapons", true);
        ItemStack trident = new ItemStack(Items.TRIDENT);
        helper.assertTrue(ETTestHelper.isAcceptableItem(Enchantments.FIRE_ASPECT, trident),
            "Fire Aspect should be acceptable on trident");
        helper.assertTrue(ETTestHelper.isAcceptableItem(Enchantments.KNOCKBACK, trident),
            "Knockback should be acceptable on trident");
        helper.assertTrue(ETTestHelper.isAcceptableItem(Enchantments.LOOTING, trident),
            "Looting should be acceptable on trident");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tridentWeaponsDisabled(TestContext helper) {
        ETTestHelper.setFeature("trident_weapons", false);
        ItemStack trident = new ItemStack(Items.TRIDENT);
        helper.assertTrue(!ETTestHelper.isAcceptableItem(Enchantments.FIRE_ASPECT, trident),
            "Fire Aspect should not be acceptable on trident when disabled");
        helper.assertTrue(!ETTestHelper.isAcceptableItem(Enchantments.KNOCKBACK, trident),
            "Knockback should not be acceptable on trident when disabled");
        helper.assertTrue(!ETTestHelper.isAcceptableItem(Enchantments.LOOTING, trident),
            "Looting should not be acceptable on trident when disabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void axeWeaponsEnabled(TestContext helper) {
        ETTestHelper.setFeature("axe_weapons", true);
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        helper.assertTrue(ETTestHelper.isAcceptableItem(Enchantments.FIRE_ASPECT, axe),
            "Fire Aspect should be acceptable on axe");
        helper.assertTrue(ETTestHelper.isAcceptableItem(Enchantments.KNOCKBACK, axe),
            "Knockback should be acceptable on axe");
        helper.assertTrue(ETTestHelper.isAcceptableItem(Enchantments.LOOTING, axe),
            "Looting should be acceptable on axe");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void axeWeaponsDisabled(TestContext helper) {
        ETTestHelper.setFeature("axe_weapons", false);
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        helper.assertTrue(!ETTestHelper.isAcceptableItem(Enchantments.FIRE_ASPECT, axe),
            "Fire Aspect should not be acceptable on axe when disabled");
        helper.assertTrue(!ETTestHelper.isAcceptableItem(Enchantments.KNOCKBACK, axe),
            "Knockback should not be acceptable on axe when disabled");
        helper.assertTrue(!ETTestHelper.isAcceptableItem(Enchantments.LOOTING, axe),
            "Looting should not be acceptable on axe when disabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bowLootingEnabled(TestContext helper) {
        ETTestHelper.setFeature("bow_looting", true);
        ItemStack bow = new ItemStack(Items.BOW);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        helper.assertTrue(ETTestHelper.isAcceptableItem(Enchantments.LOOTING, bow),
            "Looting should be acceptable on bow");
        helper.assertTrue(ETTestHelper.isAcceptableItem(Enchantments.LOOTING, crossbow),
            "Looting should be acceptable on crossbow");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bowLootingDisabled(TestContext helper) {
        ETTestHelper.setFeature("bow_looting", false);
        ItemStack bow = new ItemStack(Items.BOW);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        helper.assertTrue(!ETTestHelper.isAcceptableItem(Enchantments.LOOTING, bow),
            "Looting should not be acceptable on bow when disabled");
        helper.assertTrue(!ETTestHelper.isAcceptableItem(Enchantments.LOOTING, crossbow),
            "Looting should not be acceptable on crossbow when disabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bowLootingIdentityGuardNegative(TestContext helper) {
        ETTestHelper.setFeature("bow_looting", true);
        ItemStack bow = new ItemStack(Items.BOW);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        helper.assertFalse(ETTestHelper.isAcceptableItem(Enchantments.SHARPNESS, bow),
            "Sharpness must NOT become acceptable on a bow (identity guard)");
        helper.assertFalse(ETTestHelper.isAcceptableItem(Enchantments.SHARPNESS, crossbow),
            "Sharpness must NOT become acceptable on a crossbow (identity guard)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bowLootingNonBowGuard(TestContext helper) {
        ETTestHelper.setFeature("bow_looting", true);
        helper.assertFalse(ETTestHelper.isAcceptableItem(Enchantments.LOOTING, new ItemStack(Items.DIAMOND_PICKAXE)),
            "Looting must NOT become acceptable on a pickaxe via bow_looting");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tridentWeaponsDamageEnchantBranch(TestContext helper) {
        ItemStack trident = new ItemStack(Items.TRIDENT);

        ETTestHelper.setFeature("trident_weapons", true);
        helper.assertTrue(ETTestHelper.isAcceptableItem(Enchantments.SHARPNESS, trident),
            "Sharpness acceptable on trident when enabled");
        helper.assertTrue(ETTestHelper.isAcceptableItem(Enchantments.SMITE, trident),
            "Smite acceptable on trident when enabled");
        helper.assertTrue(ETTestHelper.isAcceptableItem(Enchantments.BANE_OF_ARTHROPODS, trident),
            "Bane acceptable on trident when enabled");
        ETTestHelper.setFeature("trident_weapons", false);
        helper.assertFalse(ETTestHelper.isAcceptableItem(Enchantments.SHARPNESS, trident),
            "Sharpness NOT acceptable on trident when disabled");
        helper.assertFalse(ETTestHelper.isAcceptableItem(Enchantments.SMITE, trident),
            "Smite NOT acceptable on trident when disabled");
        helper.assertFalse(ETTestHelper.isAcceptableItem(Enchantments.BANE_OF_ARTHROPODS, trident),
            "Bane NOT acceptable on trident when disabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tridentWeaponsNonTridentGuardAndFallthrough(TestContext helper) {
        ETTestHelper.setFeature("trident_weapons", true);
        helper.assertFalse(
            ETTestHelper.isAcceptableItem(Enchantments.FIRE_ASPECT, new ItemStack(Items.DIAMOND_PICKAXE)),
            "Fire Aspect must NOT be acceptable on a pickaxe via trident_weapons");
        helper.assertFalse(ETTestHelper.isAcceptableItem(Enchantments.SWEEPING_EDGE, new ItemStack(Items.TRIDENT)),
            "Sweeping Edge must fall through to vanilla and be rejected on a trident");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void weaponTweaksCrossLootingAcceptability(TestContext helper) {
        ETTestHelper.setFeature("axe_weapons", true);
        ETTestHelper.setFeature("bow_looting", true);
        ETTestHelper.setFeature("trident_weapons", true);
        helper.assertTrue(ETTestHelper.isAcceptableItem(Enchantments.LOOTING, new ItemStack(Items.DIAMOND_AXE)),
            "Looting acceptable on axe");
        helper.assertTrue(ETTestHelper.isAcceptableItem(Enchantments.LOOTING, new ItemStack(Items.BOW)),
            "Looting acceptable on bow");
        helper.assertTrue(ETTestHelper.isAcceptableItem(Enchantments.LOOTING, new ItemStack(Items.TRIDENT)),
            "Looting acceptable on trident");
        helper.assertFalse(ETTestHelper.isAcceptableItem(Enchantments.LOOTING, new ItemStack(Items.DIAMOND_PICKAXE)),
            "Looting NOT acceptable on pickaxe");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void axeWeaponsGuardNegatives(TestContext helper) {
        ETTestHelper.setFeature("axe_weapons", true);
        helper.assertFalse(ETTestHelper.isAcceptableItem(Enchantments.LOOTING, new ItemStack(Items.DIAMOND_PICKAXE)),
            "Looting must NOT be acceptable on a pickaxe via axe_weapons");
        helper.assertFalse(ETTestHelper.isAcceptableItem(Enchantments.PROTECTION, new ItemStack(Items.DIAMOND_AXE)),
            "Protection must NOT be granted on an axe by axe_weapons");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void axeWeaponsEnchantTablePresence(TestContext helper) {
        ETTestHelper.setFeature("axe_weapons", true);
        List<EnchantmentLevelEntry> axeEntries = EnchantmentHelper
            .getPossibleEntries(helper.getWorld().getEnabledFeatures(), 30, new ItemStack(Items.DIAMOND_AXE), false);
        helper.assertTrue(ETTestHelper.containsEnchant(axeEntries, Enchantments.LOOTING),
            "Looting must be offered on an axe from the enchant table when axe_weapons is on");
        helper.assertTrue(ETTestHelper.containsEnchant(axeEntries, Enchantments.FIRE_ASPECT),
            "Fire Aspect must be offered on an axe from the enchant table when axe_weapons is on");
        helper.assertTrue(ETTestHelper.containsEnchant(axeEntries, Enchantments.KNOCKBACK),
            "Knockback must be offered on an axe from the enchant table when axe_weapons is on");

        List<EnchantmentLevelEntry> pickEntries = EnchantmentHelper.getPossibleEntries(
            helper.getWorld().getEnabledFeatures(), 30, new ItemStack(Items.DIAMOND_PICKAXE), false);
        helper.assertFalse(ETTestHelper.containsEnchant(pickEntries, Enchantments.LOOTING),
            "Looting must NOT be offered on a pickaxe via axe_weapons");
        helper.assertFalse(ETTestHelper.containsEnchant(pickEntries, Enchantments.FIRE_ASPECT),
            "Fire Aspect must NOT be offered on a pickaxe via axe_weapons");
        helper.assertFalse(ETTestHelper.containsEnchant(pickEntries, Enchantments.KNOCKBACK),
            "Knockback must NOT be offered on a pickaxe via axe_weapons");
        ETTestHelper.setFeature("axe_weapons", false);

        List<EnchantmentLevelEntry> offEntries = EnchantmentHelper
            .getPossibleEntries(helper.getWorld().getEnabledFeatures(), 30, new ItemStack(Items.DIAMOND_AXE), false);
        helper.assertFalse(ETTestHelper.containsEnchant(offEntries, Enchantments.LOOTING),
            "Looting must be absent from axe enchant-table entries when axe_weapons is off");
        helper.assertFalse(ETTestHelper.containsEnchant(offEntries, Enchantments.FIRE_ASPECT),
            "Fire Aspect must be absent from axe enchant-table entries when axe_weapons is off");
        helper.assertFalse(ETTestHelper.containsEnchant(offEntries, Enchantments.KNOCKBACK),
            "Knockback must be absent from axe enchant-table entries when axe_weapons is off");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void bowLootingEnchantTablePresence(TestContext helper) {
        ETTestHelper.setFeature("bow_looting", true);
        List<EnchantmentLevelEntry> bowEntries = EnchantmentHelper
            .getPossibleEntries(helper.getWorld().getEnabledFeatures(), 30, new ItemStack(Items.BOW), false);
        helper.assertTrue(ETTestHelper.containsEnchant(bowEntries, Enchantments.LOOTING),
            "Looting must be offered on a bow from the enchant table when bow_looting is on");
        List<EnchantmentLevelEntry> crossbowEntries = EnchantmentHelper
            .getPossibleEntries(helper.getWorld().getEnabledFeatures(), 30, new ItemStack(Items.CROSSBOW), false);
        helper.assertTrue(ETTestHelper.containsEnchant(crossbowEntries, Enchantments.LOOTING),
            "Looting must be offered on a crossbow from the enchant table when bow_looting is on");
        List<EnchantmentLevelEntry> pickEntries = EnchantmentHelper.getPossibleEntries(
            helper.getWorld().getEnabledFeatures(), 30, new ItemStack(Items.DIAMOND_PICKAXE), false);
        helper.assertFalse(ETTestHelper.containsEnchant(pickEntries, Enchantments.LOOTING),
            "Looting must NOT be offered on a pickaxe via bow_looting");
        ETTestHelper.setFeature("bow_looting", false);
        List<EnchantmentLevelEntry> offEntries = EnchantmentHelper
            .getPossibleEntries(helper.getWorld().getEnabledFeatures(), 30, new ItemStack(Items.BOW), false);
        helper.assertFalse(ETTestHelper.containsEnchant(offEntries, Enchantments.LOOTING),
            "Looting must be absent from bow enchant-table entries when bow_looting is off");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tridentWeaponsEnchantTablePresence(TestContext helper) {
        ItemStack trident = new ItemStack(Items.TRIDENT);

        ETTestHelper.setFeature("trident_weapons", true);
        List<EnchantmentLevelEntry> entries = EnchantmentHelper
            .getPossibleEntries(helper.getWorld().getEnabledFeatures(), 30, trident, false);
        helper.assertTrue(ETTestHelper.containsEnchant(entries, Enchantments.FIRE_ASPECT),
            "Fire Aspect must appear on a trident from the table");
        helper.assertTrue(ETTestHelper.containsEnchant(entries, Enchantments.KNOCKBACK),
            "Knockback must appear on a trident from the table");
        helper.assertTrue(ETTestHelper.containsEnchant(entries, Enchantments.LOOTING),
            "Looting must appear on a trident from the table");
        helper.assertTrue(ETTestHelper.containsEnchant(entries, Enchantments.SHARPNESS),
            "Sharpness must appear on a trident from the table");
        helper.assertTrue(ETTestHelper.containsEnchant(entries, Enchantments.SMITE),
            "Smite must appear on a trident from the table");
        helper.assertTrue(ETTestHelper.containsEnchant(entries, Enchantments.BANE_OF_ARTHROPODS),
            "Bane must appear on a trident from the table");
        helper.assertTrue(ETTestHelper.isAcceptableItem(Enchantments.SHARPNESS, trident),
            "Sharpness must remain anvil-acceptable on a trident");
        helper.assertTrue(ETTestHelper.isAcceptableItem(Enchantments.LOOTING, trident),
            "Looting must remain anvil-acceptable on a trident");
        ETTestHelper.setFeature("trident_weapons", false);
        List<EnchantmentLevelEntry> off = EnchantmentHelper.getPossibleEntries(helper.getWorld().getEnabledFeatures(),
            30, trident, false);
        helper.assertFalse(ETTestHelper.containsEnchant(off, Enchantments.FIRE_ASPECT),
            "Fire Aspect absent from trident table when trident_weapons off");
        helper.assertFalse(ETTestHelper.containsEnchant(off, Enchantments.KNOCKBACK),
            "Knockback absent from trident table when trident_weapons off");
        helper.assertFalse(ETTestHelper.containsEnchant(off, Enchantments.LOOTING),
            "Looting absent from trident table when trident_weapons off");
        helper.assertFalse(ETTestHelper.containsEnchant(off, Enchantments.SHARPNESS),
            "Sharpness absent from trident table when trident_weapons off");
        helper.assertFalse(ETTestHelper.containsEnchant(off, Enchantments.SMITE),
            "Smite absent from trident table when trident_weapons off");
        helper.assertFalse(ETTestHelper.containsEnchant(off, Enchantments.BANE_OF_ARTHROPODS),
            "Bane absent from trident table when trident_weapons off");
        helper.complete();
    }
}
