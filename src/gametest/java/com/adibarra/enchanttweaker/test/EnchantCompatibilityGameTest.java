package com.adibarra.enchanttweaker.test;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public class EnchantCompatibilityGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void godArmorDisabled(TestContext helper) {
        ETTestHelper.setFeature("god_armor", false);
        helper.assertTrue(!Enchantment.canBeCombined(Enchants.PROTECTION, Enchants.BLAST_PROTECTION),
            "Protection should not accept Blast Protection when disabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void godArmorAllTypes(TestContext helper) {
        ETTestHelper.setFeature("god_armor", true);
        helper.assertTrue(Enchantment.canBeCombined(Enchants.PROTECTION, Enchants.FIRE_PROTECTION),
            "Protection accepts Fire Protection");
        helper.assertTrue(Enchantment.canBeCombined(Enchants.PROTECTION, Enchants.FEATHER_FALLING),
            "Protection accepts Feather Falling");
        helper.assertTrue(Enchantment.canBeCombined(Enchants.PROTECTION, Enchants.BLAST_PROTECTION),
            "Protection accepts Blast Protection");
        helper.assertTrue(Enchantment.canBeCombined(Enchants.PROTECTION, Enchants.PROJECTILE_PROTECTION),
            "Protection accepts Projectile Protection");
        helper.assertTrue(!Enchantment.canBeCombined(Enchants.PROTECTION, Enchants.PROTECTION),
            "Protection should not accept itself");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void godWeaponsEnabled(TestContext helper) {
        ETTestHelper.setFeature("god_weapons", true);
        helper.assertTrue(Enchantment.canBeCombined(Enchants.SHARPNESS, Enchants.SMITE),
            "Sharpness should accept Smite when enabled");
        helper.assertTrue(Enchantment.canBeCombined(Enchants.SHARPNESS, Enchants.BANE_OF_ARTHROPODS),
            "Sharpness should accept Bane when enabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void godWeaponsDisabled(TestContext helper) {
        ETTestHelper.setFeature("god_weapons", false);
        helper.assertTrue(!Enchantment.canBeCombined(Enchants.SHARPNESS, Enchants.SMITE),
            "Sharpness should not accept Smite when disabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void infiniteMendingEnabled(TestContext helper) {
        ETTestHelper.setFeature("infinite_mending", true);
        helper.assertTrue(Enchantment.canBeCombined(Enchants.INFINITY, Enchants.MENDING),
            "Infinity should accept Mending when enabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void infiniteMendingDisabled(TestContext helper) {
        ETTestHelper.setFeature("infinite_mending", false);
        helper.assertTrue(!Enchantment.canBeCombined(Enchants.INFINITY, Enchants.MENDING),
            "Infinity should not accept Mending when disabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void noMendingUnbreakingEnabled(TestContext helper) {
        ETTestHelper.setFeature("no_mending_unbreaking", true);
        helper.assertFalse(Enchantment.canBeCombined(Enchants.MENDING, Enchants.UNBREAKING),
            "Mending should not accept Unbreaking when no_mending_unbreaking enabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void noMendingUnbreakingDisabled(TestContext helper) {
        ETTestHelper.setFeature("no_mending_unbreaking", false);
        helper.assertTrue(Enchantment.canBeCombined(Enchants.MENDING, Enchants.UNBREAKING),
            "Mending should accept Unbreaking when no_mending_unbreaking disabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void multishotPiercingEnabled(TestContext helper) {
        ETTestHelper.setFeature("multishot_piercing", true);
        helper.assertTrue(Enchantment.canBeCombined(Enchants.MULTISHOT, Enchants.PIERCING),
            "Multishot should accept Piercing when enabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void multishotPiercingReverse(TestContext helper) {
        ETTestHelper.setFeature("multishot_piercing", true);
        helper.assertTrue(Enchantment.canBeCombined(Enchants.PIERCING, Enchants.MULTISHOT),
            "Piercing should accept Multishot when enabled");
        ETTestHelper.setFeature("multishot_piercing", false);
        helper.assertFalse(Enchantment.canBeCombined(Enchants.PIERCING, Enchants.MULTISHOT),
            "Piercing should NOT accept Multishot when disabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void multishotPiercingDisabled(TestContext helper) {
        ETTestHelper.setFeature("multishot_piercing", false);
        helper.assertTrue(!Enchantment.canBeCombined(Enchants.MULTISHOT, Enchants.PIERCING),
            "Multishot should not accept Piercing when disabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void godWeaponsAllCombinations(TestContext helper) {
        ETTestHelper.setFeature("god_weapons", true);
        helper.assertTrue(Enchantment.canBeCombined(Enchants.SMITE, Enchants.BANE_OF_ARTHROPODS),
            "Smite should accept Bane of Arthropods");
        helper.assertTrue(Enchantment.canBeCombined(Enchants.BANE_OF_ARTHROPODS, Enchants.SMITE),
            "Bane of Arthropods should accept Smite");
        helper.assertTrue(Enchantment.canBeCombined(Enchants.BANE_OF_ARTHROPODS, Enchants.SHARPNESS),
            "Bane of Arthropods should accept Sharpness");
        helper.assertTrue(Enchantment.canBeCombined(Enchants.SMITE, Enchants.SHARPNESS),
            "Smite should accept Sharpness");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void godWeaponsSelfReject(TestContext helper) {
        ETTestHelper.setFeature("god_weapons", true);
        helper.assertFalse(Enchantment.canBeCombined(Enchants.SHARPNESS, Enchants.SHARPNESS),
            "Sharpness should NOT accept itself");
        helper.assertFalse(Enchantment.canBeCombined(Enchants.SMITE, Enchants.SMITE), "Smite should NOT accept itself");
        helper.assertFalse(Enchantment.canBeCombined(Enchants.BANE_OF_ARTHROPODS, Enchants.BANE_OF_ARTHROPODS),
            "Bane should NOT accept itself");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void godWeaponsNonDamageEnchantFallthrough(TestContext helper) {
        ETTestHelper.setFeature("god_weapons", true);
        helper.assertTrue(Enchantment.canBeCombined(Enchants.SHARPNESS, Enchants.UNBREAKING),
            "Sharpness should still accept Unbreaking (non-DamageEnchantment fall-through)");
        helper.assertTrue(Enchantment.canBeCombined(Enchants.SHARPNESS, Enchants.FIRE_ASPECT),
            "Sharpness should still accept Fire Aspect (non-DamageEnchantment fall-through)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void godWeaponsImpaling(TestContext helper) {
        ETTestHelper.setFeature("god_weapons", true);
        helper.assertTrue(Enchantment.canBeCombined(Enchants.SHARPNESS, Enchants.IMPALING),
            "Sharpness accepts Impaling");
        helper.assertTrue(Enchantment.canBeCombined(Enchants.IMPALING, Enchants.SMITE), "Impaling accepts Smite");
        helper.assertFalse(Enchantment.canBeCombined(Enchants.IMPALING, Enchants.IMPALING),
            "Impaling must NOT accept itself");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void godWeaponsMace(TestContext helper) {
        ETTestHelper.setFeature("god_weapons", true);
        helper.assertTrue(Enchantment.canBeCombined(Enchants.DENSITY, Enchants.BREACH), "Density accepts Breach");
        helper.assertTrue(Enchantment.canBeCombined(Enchants.SMITE, Enchants.DENSITY), "Smite accepts Density");
        helper.assertTrue(Enchantment.canBeCombined(Enchants.BREACH, Enchants.BANE_OF_ARTHROPODS),
            "Breach accepts Bane of Arthropods");
        helper.assertFalse(Enchantment.canBeCombined(Enchants.DENSITY, Enchants.DENSITY),
            "Density must NOT accept itself");

        ETTestHelper.setFeature("god_weapons", false);
        helper.assertFalse(Enchantment.canBeCombined(Enchants.DENSITY, Enchants.BREACH),
            "Density must not accept Breach when disabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void godWeaponsRemoveConflicts(TestContext helper) {
        EnchantmentLevelEntry picked = new EnchantmentLevelEntry(Enchants.SMITE, 1);

        ETTestHelper.setFeature("god_weapons", true);
        List<EnchantmentLevelEntry> list = new ArrayList<>();
        list.add(new EnchantmentLevelEntry(Enchants.SHARPNESS, 1));
        EnchantmentHelper.removeConflicts(list, picked);
        helper.assertTrue(list.size() == 1,
            "Sharpness should survive removeConflicts against Smite when god_weapons on (size " + list.size() + ")");

        ETTestHelper.setFeature("god_weapons", false);
        list = new ArrayList<>();
        list.add(new EnchantmentLevelEntry(Enchants.SHARPNESS, 1));
        EnchantmentHelper.removeConflicts(list, picked);
        helper.assertTrue(list.isEmpty(),
            "Sharpness should be removed by removeConflicts against Smite when god_weapons off (size " + list.size()
                + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void infiniteMendingAnvilMerge(TestContext helper) {
        ETTestHelper.setFeature("infinite_mending", true);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchants.INFINITY, 1);
        ItemStack mendingBook = ETTestHelper.enchantedBook(Enchants.MENDING, 1);
        ItemStack out = ETTestHelper.anvilOutput(helper, bow, mendingBook);
        helper.assertFalse(out.isEmpty(), "Infinity and Mending anvil merge must produce an output");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchants.INFINITY, out) == 1,
            "Merged bow should keep Infinity 1 (got " + EnchantmentHelper.getLevel(Enchants.INFINITY, out) + ")");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchants.MENDING, out) == 1,
            "Merged bow should gain Mending 1 (got " + EnchantmentHelper.getLevel(Enchants.MENDING, out) + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void infiniteMendingAnvilMergeDisabled(TestContext helper) {
        ETTestHelper.setFeature("infinite_mending", false);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.addEnchantment(Enchants.INFINITY, 1);
        ItemStack mendingBook = ETTestHelper.enchantedBook(Enchants.MENDING, 1);
        ItemStack out = ETTestHelper.anvilOutput(helper, bow, mendingBook);
        helper.assertTrue(out.isEmpty(), "Disabled Infinity and Mending anvil operation should produce no output");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void infiniteMendingNoOverApplication(TestContext helper) {
        ETTestHelper.setFeature("infinite_mending", true);
        helper.assertFalse(Enchantment.canBeCombined(Enchants.INFINITY, Enchants.INFINITY),
            "Infinity must NOT accept itself");
        helper.assertTrue(Enchantment.canBeCombined(Enchants.INFINITY, Enchants.POWER),
            "Infinity should still accept Power");
        helper.assertTrue(Enchantment.canBeCombined(Enchants.INFINITY, Enchants.PUNCH),
            "Infinity should still accept Punch");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void noMendingUnbreakingAnvilBlocks(TestContext helper) {
        ETTestHelper.setFeature("no_mending_unbreaking", true);
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.addEnchantment(Enchants.MENDING, 1);
        ItemStack unbreakingBook = ETTestHelper.enchantedBook(Enchants.UNBREAKING, 3);
        ItemStack out = ETTestHelper.anvilOutput(helper, pick, unbreakingBook);
        helper.assertTrue(out.isEmpty(), "Blocked Mending and Unbreaking anvil operation should produce no output");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void noMendingUnbreakingAnvilAllowsWhenDisabled(TestContext helper) {
        ETTestHelper.setFeature("no_mending_unbreaking", false);
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.addEnchantment(Enchants.MENDING, 1);
        ItemStack unbreakingBook = ETTestHelper.enchantedBook(Enchants.UNBREAKING, 3);
        ItemStack out = ETTestHelper.anvilOutput(helper, pick, unbreakingBook);
        helper.assertFalse(out.isEmpty(), "Vanilla Mending and Unbreaking anvil merge must produce an output");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchants.MENDING, out) == 1,
            "Vanilla anvil should keep Mending 1 (got " + EnchantmentHelper.getLevel(Enchants.MENDING, out) + ")");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchants.UNBREAKING, out) == 3,
            "Vanilla anvil should add Unbreaking 3 (got " + EnchantmentHelper.getLevel(Enchants.UNBREAKING, out) + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void noMendingUnbreakingFallthroughUnrelated(TestContext helper) {
        ETTestHelper.setFeature("no_mending_unbreaking", true);
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.addEnchantment(Enchants.MENDING, 1);
        ItemStack efficiencyBook = ETTestHelper.enchantedBook(Enchants.EFFICIENCY, 3);
        ItemStack out = ETTestHelper.anvilOutput(helper, pick, efficiencyBook);
        helper.assertFalse(out.isEmpty(), "Mending and Efficiency anvil merge must produce an output");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchants.MENDING, out) == 1,
            "Mending should be preserved (got " + EnchantmentHelper.getLevel(Enchants.MENDING, out) + ")");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchants.EFFICIENCY, out) == 3,
            "Efficiency should merge (unrelated pair) (got " + EnchantmentHelper.getLevel(Enchants.EFFICIENCY, out)
                + ")");
        helper.complete();
    }
}
