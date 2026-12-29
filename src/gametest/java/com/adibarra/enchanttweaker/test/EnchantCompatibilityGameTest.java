package com.adibarra.enchanttweaker.test;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

public class EnchantCompatibilityGameTest implements ETGameTest {

    @GameTest
    public void godArmorDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("god_armor", false);
        ETTestHelper.assertTrue(helper, !Enchantment.areCompatible(Enchants.PROTECTION, Enchants.BLAST_PROTECTION),
            "Protection should not accept Blast Protection when disabled");
        helper.succeed();
    }

    @GameTest
    public void godArmorAllTypes(GameTestHelper helper) {
        ETTestHelper.setFeature("god_armor", true);
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.PROTECTION, Enchants.FIRE_PROTECTION),
            "Protection accepts Fire Protection");
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.PROTECTION, Enchants.FEATHER_FALLING),
            "Protection accepts Feather Falling");
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.PROTECTION, Enchants.BLAST_PROTECTION),
            "Protection accepts Blast Protection");
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.PROTECTION, Enchants.PROJECTILE_PROTECTION),
            "Protection accepts Projectile Protection");
        ETTestHelper.assertTrue(helper, !Enchantment.areCompatible(Enchants.PROTECTION, Enchants.PROTECTION),
            "Protection should not accept itself");
        helper.succeed();
    }

    @GameTest
    public void godWeaponsEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("god_weapons", true);
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.SHARPNESS, Enchants.SMITE),
            "Sharpness should accept Smite when enabled");
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.SHARPNESS, Enchants.BANE_OF_ARTHROPODS),
            "Sharpness should accept Bane when enabled");
        helper.succeed();
    }

    @GameTest
    public void godWeaponsDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("god_weapons", false);
        ETTestHelper.assertTrue(helper, !Enchantment.areCompatible(Enchants.SHARPNESS, Enchants.SMITE),
            "Sharpness should not accept Smite when disabled");
        helper.succeed();
    }

    @GameTest
    public void infiniteMendingEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("infinite_mending", true);
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.INFINITY, Enchants.MENDING),
            "Infinity should accept Mending when enabled");
        helper.succeed();
    }

    @GameTest
    public void infiniteMendingDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("infinite_mending", false);
        ETTestHelper.assertTrue(helper, !Enchantment.areCompatible(Enchants.INFINITY, Enchants.MENDING),
            "Infinity should not accept Mending when disabled");
        helper.succeed();
    }

    @GameTest
    public void noMendingUnbreakingEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("no_mending_unbreaking", true);
        ETTestHelper.assertFalse(helper, Enchantment.areCompatible(Enchants.MENDING, Enchants.UNBREAKING),
            "Mending should not accept Unbreaking when no_mending_unbreaking enabled");
        helper.succeed();
    }

    @GameTest
    public void noMendingUnbreakingDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("no_mending_unbreaking", false);
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.MENDING, Enchants.UNBREAKING),
            "Mending should accept Unbreaking when no_mending_unbreaking disabled");
        helper.succeed();
    }

    @GameTest
    public void multishotPiercingEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("multishot_piercing", true);
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.MULTISHOT, Enchants.PIERCING),
            "Multishot should accept Piercing when enabled");
        helper.succeed();
    }

    @GameTest
    public void multishotPiercingReverse(GameTestHelper helper) {
        ETTestHelper.setFeature("multishot_piercing", true);
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.PIERCING, Enchants.MULTISHOT),
            "Piercing should accept Multishot when enabled");
        ETTestHelper.setFeature("multishot_piercing", false);
        ETTestHelper.assertFalse(helper, Enchantment.areCompatible(Enchants.PIERCING, Enchants.MULTISHOT),
            "Piercing should NOT accept Multishot when disabled");
        helper.succeed();
    }

    @GameTest
    public void multishotPiercingDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("multishot_piercing", false);
        ETTestHelper.assertTrue(helper, !Enchantment.areCompatible(Enchants.MULTISHOT, Enchants.PIERCING),
            "Multishot should not accept Piercing when disabled");
        helper.succeed();
    }

    @GameTest
    public void godWeaponsAllCombinations(GameTestHelper helper) {
        ETTestHelper.setFeature("god_weapons", true);
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.SMITE, Enchants.BANE_OF_ARTHROPODS),
            "Smite should accept Bane of Arthropods");
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.BANE_OF_ARTHROPODS, Enchants.SMITE),
            "Bane of Arthropods should accept Smite");
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.BANE_OF_ARTHROPODS, Enchants.SHARPNESS),
            "Bane of Arthropods should accept Sharpness");
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.SMITE, Enchants.SHARPNESS),
            "Smite should accept Sharpness");
        helper.succeed();
    }

    @GameTest
    public void godWeaponsSelfReject(GameTestHelper helper) {
        ETTestHelper.setFeature("god_weapons", true);
        ETTestHelper.assertFalse(helper, Enchantment.areCompatible(Enchants.SHARPNESS, Enchants.SHARPNESS),
            "Sharpness should NOT accept itself");
        ETTestHelper.assertFalse(helper, Enchantment.areCompatible(Enchants.SMITE, Enchants.SMITE),
            "Smite should NOT accept itself");
        ETTestHelper.assertFalse(helper,
            Enchantment.areCompatible(Enchants.BANE_OF_ARTHROPODS, Enchants.BANE_OF_ARTHROPODS),
            "Bane should NOT accept itself");
        helper.succeed();
    }

    @GameTest
    public void godWeaponsNonDamageEnchantFallthrough(GameTestHelper helper) {
        ETTestHelper.setFeature("god_weapons", true);
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.SHARPNESS, Enchants.UNBREAKING),
            "Sharpness should still accept Unbreaking (non-DamageEnchantment fall-through)");
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.SHARPNESS, Enchants.FIRE_ASPECT),
            "Sharpness should still accept Fire Aspect (non-DamageEnchantment fall-through)");
        helper.succeed();
    }

    @GameTest
    public void godWeaponsImpaling(GameTestHelper helper) {
        ETTestHelper.setFeature("god_weapons", true);
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.SHARPNESS, Enchants.IMPALING),
            "Sharpness accepts Impaling");
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.IMPALING, Enchants.SMITE),
            "Impaling accepts Smite");
        ETTestHelper.assertFalse(helper, Enchantment.areCompatible(Enchants.IMPALING, Enchants.IMPALING),
            "Impaling must NOT accept itself");
        helper.succeed();
    }

    @GameTest
    public void godWeaponsMace(GameTestHelper helper) {
        ETTestHelper.setFeature("god_weapons", true);
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.DENSITY, Enchants.BREACH),
            "Density accepts Breach");
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.SMITE, Enchants.DENSITY),
            "Smite accepts Density");
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.BREACH, Enchants.BANE_OF_ARTHROPODS),
            "Breach accepts Bane of Arthropods");
        ETTestHelper.assertFalse(helper, Enchantment.areCompatible(Enchants.DENSITY, Enchants.DENSITY),
            "Density must NOT accept itself");

        ETTestHelper.setFeature("god_weapons", false);
        ETTestHelper.assertFalse(helper, Enchantment.areCompatible(Enchants.DENSITY, Enchants.BREACH),
            "Density must not accept Breach when disabled");
        helper.succeed();
    }

    @GameTest
    public void godWeaponsRemoveConflicts(GameTestHelper helper) {
        EnchantmentInstance picked = new EnchantmentInstance(Enchants.SMITE, 1);

        ETTestHelper.setFeature("god_weapons", true);
        List<EnchantmentInstance> list = new ArrayList<>();
        list.add(new EnchantmentInstance(Enchants.SHARPNESS, 1));
        EnchantmentHelper.filterCompatibleEnchantments(list, picked);
        ETTestHelper.assertTrue(helper, list.size() == 1,
            "Sharpness should survive removeConflicts against Smite when god_weapons on (size " + list.size() + ")");

        ETTestHelper.setFeature("god_weapons", false);
        list = new ArrayList<>();
        list.add(new EnchantmentInstance(Enchants.SHARPNESS, 1));
        EnchantmentHelper.filterCompatibleEnchantments(list, picked);
        ETTestHelper.assertTrue(helper, list.isEmpty(),
            "Sharpness should be removed by removeConflicts against Smite when god_weapons off (size " + list.size()
                + ")");
        helper.succeed();
    }

    @GameTest
    public void infiniteMendingAnvilMerge(GameTestHelper helper) {
        ETTestHelper.setFeature("infinite_mending", true);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchants.INFINITY, 1);
        ItemStack mendingBook = ETTestHelper.enchantedBook(Enchants.MENDING, 1);
        ItemStack out = ETTestHelper.anvilOutput(helper, bow, mendingBook);
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Infinity and Mending anvil merge must produce an output");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.INFINITY, out) == 1,
            "Merged bow should keep Infinity 1 (got "
                + EnchantmentHelper.getItemEnchantmentLevel(Enchants.INFINITY, out) + ")");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.MENDING, out) == 1,
            "Merged bow should gain Mending 1 (got " + EnchantmentHelper.getItemEnchantmentLevel(Enchants.MENDING, out)
                + ")");
        helper.succeed();
    }

    @GameTest
    public void infiniteMendingAnvilMergeDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("infinite_mending", false);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchants.INFINITY, 1);
        ItemStack mendingBook = ETTestHelper.enchantedBook(Enchants.MENDING, 1);
        ItemStack out = ETTestHelper.anvilOutput(helper, bow, mendingBook);
        ETTestHelper.assertTrue(helper, out.isEmpty(),
            "Disabled Infinity and Mending anvil operation should produce no output");
        helper.succeed();
    }

    @GameTest
    public void infiniteMendingNoOverApplication(GameTestHelper helper) {
        ETTestHelper.setFeature("infinite_mending", true);
        ETTestHelper.assertFalse(helper, Enchantment.areCompatible(Enchants.INFINITY, Enchants.INFINITY),
            "Infinity must NOT accept itself");
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.INFINITY, Enchants.POWER),
            "Infinity should still accept Power");
        ETTestHelper.assertTrue(helper, Enchantment.areCompatible(Enchants.INFINITY, Enchants.PUNCH),
            "Infinity should still accept Punch");
        helper.succeed();
    }

    @GameTest
    public void noMendingUnbreakingAnvilBlocks(GameTestHelper helper) {
        ETTestHelper.setFeature("no_mending_unbreaking", true);
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.enchant(Enchants.MENDING, 1);
        ItemStack unbreakingBook = ETTestHelper.enchantedBook(Enchants.UNBREAKING, 3);
        ItemStack out = ETTestHelper.anvilOutput(helper, pick, unbreakingBook);
        ETTestHelper.assertTrue(helper, out.isEmpty(),
            "Blocked Mending and Unbreaking anvil operation should produce no output");
        helper.succeed();
    }

    @GameTest
    public void noMendingUnbreakingAnvilAllowsWhenDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("no_mending_unbreaking", false);
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.enchant(Enchants.MENDING, 1);
        ItemStack unbreakingBook = ETTestHelper.enchantedBook(Enchants.UNBREAKING, 3);
        ItemStack out = ETTestHelper.anvilOutput(helper, pick, unbreakingBook);
        ETTestHelper.assertFalse(helper, out.isEmpty(),
            "Vanilla Mending and Unbreaking anvil merge must produce an output");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.MENDING, out) == 1,
            "Vanilla anvil should keep Mending 1 (got "
                + EnchantmentHelper.getItemEnchantmentLevel(Enchants.MENDING, out) + ")");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.UNBREAKING, out) == 3,
            "Vanilla anvil should add Unbreaking 3 (got "
                + EnchantmentHelper.getItemEnchantmentLevel(Enchants.UNBREAKING, out) + ")");
        helper.succeed();
    }

    @GameTest
    public void noMendingUnbreakingFallthroughUnrelated(GameTestHelper helper) {
        ETTestHelper.setFeature("no_mending_unbreaking", true);
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.enchant(Enchants.MENDING, 1);
        ItemStack efficiencyBook = ETTestHelper.enchantedBook(Enchants.EFFICIENCY, 3);
        ItemStack out = ETTestHelper.anvilOutput(helper, pick, efficiencyBook);
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Mending and Efficiency anvil merge must produce an output");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.MENDING, out) == 1,
            "Mending should be preserved (got " + EnchantmentHelper.getItemEnchantmentLevel(Enchants.MENDING, out)
                + ")");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.EFFICIENCY, out) == 3,
            "Efficiency should merge (unrelated pair) (got "
                + EnchantmentHelper.getItemEnchantmentLevel(Enchants.EFFICIENCY, out) + ")");
        helper.succeed();
    }
}
