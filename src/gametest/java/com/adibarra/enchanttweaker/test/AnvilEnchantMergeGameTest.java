package com.adibarra.enchanttweaker.test;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public class AnvilEnchantMergeGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void godArmorAnvilMerge(TestContext helper) {
        ETTestHelper.setFeature("god_armor", true);
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.addEnchantment(Enchantments.PROTECTION, 4);
        ItemStack out = ETTestHelper.anvilOutput(helper, chest,
            ETTestHelper.enchantedBook(Enchantments.BLAST_PROTECTION, 4));
        helper.assertFalse(out.isEmpty(), "God Armor merge output should be present");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchantments.PROTECTION, out) == 4,
            "Output should keep Protection IV (got " + EnchantmentHelper.getLevel(Enchantments.PROTECTION, out) + ")");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchantments.BLAST_PROTECTION, out) == 4,
            "Output should gain Blast Protection IV (got "
                + EnchantmentHelper.getLevel(Enchantments.BLAST_PROTECTION, out) + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void godArmorAnvilMergeDisabled(TestContext helper) {
        ETTestHelper.setFeature("god_armor", false);
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.addEnchantment(Enchantments.PROTECTION, 4);
        ItemStack out = ETTestHelper.anvilOutput(helper, chest,
            ETTestHelper.enchantedBook(Enchantments.BLAST_PROTECTION, 4));
        helper.assertTrue(out.isEmpty(),
            "Without God Armor, incompatible protection enchantments must not produce output");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void godWeaponsAnvilMerge(TestContext helper) {
        ETTestHelper.setFeature("god_weapons", true);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 3);
        ItemStack out = ETTestHelper.anvilOutput(helper, sword, ETTestHelper.enchantedBook(Enchantments.SMITE, 2));
        helper.assertFalse(out.isEmpty(), "God Weapons merge output should be present");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchantments.SHARPNESS, out) == 3,
            "Output should keep Sharpness III (got " + EnchantmentHelper.getLevel(Enchantments.SHARPNESS, out) + ")");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchantments.SMITE, out) == 2,
            "Output should gain Smite II (got " + EnchantmentHelper.getLevel(Enchantments.SMITE, out) + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void godWeaponsAnvilMergeDisabled(TestContext helper) {
        ETTestHelper.setFeature("god_weapons", false);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 3);
        ItemStack out = ETTestHelper.anvilOutput(helper, sword, ETTestHelper.enchantedBook(Enchantments.SMITE, 2));
        helper.assertTrue(out.isEmpty(),
            "Without God Weapons, incompatible damage enchantments must not produce output");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void godWeaponsTridentCrossTweak(TestContext helper) {
        ETTestHelper.setFeature("god_weapons", true);
        ETTestHelper.setFeature("trident_weapons", true);
        ItemStack trident = new ItemStack(Items.TRIDENT);
        trident.addEnchantment(Enchantments.IMPALING, 3);
        ItemStack out = ETTestHelper.anvilOutput(helper, trident,
            ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 2));
        helper.assertFalse(out.isEmpty(), "Cross-tweak merge output should be present");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchantments.IMPALING, out) == 3,
            "Output should keep Impaling III (got " + EnchantmentHelper.getLevel(Enchantments.IMPALING, out) + ")");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchantments.SHARPNESS, out) == 2,
            "Output should gain Sharpness II (got " + EnchantmentHelper.getLevel(Enchantments.SHARPNESS, out) + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void multishotPiercingAnvilMerge(TestContext helper) {
        ETTestHelper.setFeature("multishot_piercing", true);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.addEnchantment(Enchantments.MULTISHOT, 1);
        ItemStack out = ETTestHelper.anvilOutput(helper, crossbow,
            ETTestHelper.enchantedBook(Enchantments.PIERCING, 1));
        helper.assertFalse(out.isEmpty(), "Multishot Piercing merge output should be present");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchantments.MULTISHOT, out) == 1,
            "Output should keep Multishot I (got " + EnchantmentHelper.getLevel(Enchantments.MULTISHOT, out) + ")");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchantments.PIERCING, out) == 1,
            "Output should gain Piercing I (got " + EnchantmentHelper.getLevel(Enchantments.PIERCING, out) + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void multishotPiercingAnvilMergeDisabled(TestContext helper) {
        ETTestHelper.setFeature("multishot_piercing", false);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.addEnchantment(Enchantments.MULTISHOT, 1);
        ItemStack out = ETTestHelper.anvilOutput(helper, crossbow,
            ETTestHelper.enchantedBook(Enchantments.PIERCING, 1));
        helper.assertTrue(out.isEmpty(),
            "Without Multishot Piercing, incompatible enchantments must not produce output");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tridentWeaponsAnvilMerge(TestContext helper) {
        ETTestHelper.setFeature("trident_weapons", true);
        ItemStack outFa = ETTestHelper.anvilOutput(helper, new ItemStack(Items.TRIDENT),
            ETTestHelper.enchantedBook(Enchantments.FIRE_ASPECT, 2));
        helper.assertFalse(outFa.isEmpty(), "Fire Aspect transfer should produce an output");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchantments.FIRE_ASPECT, outFa) == 2,
            "Fire Aspect II should transfer onto a trident (got "
                + EnchantmentHelper.getLevel(Enchantments.FIRE_ASPECT, outFa) + ")");
        ItemStack outKb = ETTestHelper.anvilOutput(helper, new ItemStack(Items.TRIDENT),
            ETTestHelper.enchantedBook(Enchantments.KNOCKBACK, 2));
        helper.assertFalse(outKb.isEmpty(), "Knockback transfer should produce an output");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchantments.KNOCKBACK, outKb) == 2,
            "Knockback II should transfer onto a trident (got "
                + EnchantmentHelper.getLevel(Enchantments.KNOCKBACK, outKb) + ")");
        ItemStack outLo = ETTestHelper.anvilOutput(helper, new ItemStack(Items.TRIDENT),
            ETTestHelper.enchantedBook(Enchantments.LOOTING, 3));
        helper.assertFalse(outLo.isEmpty(), "Looting transfer should produce an output");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchantments.LOOTING, outLo) == 3,
            "Looting III should transfer onto a trident (got " + EnchantmentHelper.getLevel(Enchantments.LOOTING, outLo)
                + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tridentWeaponsAnvilMergeDisabled(TestContext helper) {
        ETTestHelper.setFeature("trident_weapons", false);
        ItemStack out = ETTestHelper.anvilOutput(helper, new ItemStack(Items.TRIDENT),
            ETTestHelper.enchantedBook(Enchantments.FIRE_ASPECT, 2));
        helper.assertTrue(out.isEmpty(), "Without Trident Weapons, unsupported enchantments must not produce output");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void axeWeaponsAnvilDisabled(TestContext helper) {
        ETTestHelper.setFeature("axe_weapons", false);
        ItemStack out = ETTestHelper.anvilOutput(helper, new ItemStack(Items.DIAMOND_AXE),
            ETTestHelper.enchantedBook(Enchantments.LOOTING, 3));
        helper.assertTrue(out.isEmpty(), "Without Axe Weapons, unsupported enchantments must not produce output");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void axeWeaponsDisableEnchantPrecedence(TestContext helper) {
        ETTestHelper.setFeature("axe_weapons", true);
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "looting");
        ItemStack out = ETTestHelper.anvilOutput(helper, new ItemStack(Items.DIAMOND_AXE),
            ETTestHelper.enchantedBook(Enchantments.LOOTING, 3));
        helper.assertTrue(out.isEmpty(), "Disabled enchantments must prevent the axe merge output");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodAnvilClamp(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("sharpness", 10);
        ItemStack out = ETTestHelper.anvilOutput(helper, ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 5),
            ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 5));
        helper.assertFalse(out.isEmpty(), "Combining two Sharpness books should produce output");
        helper.assertTrue(bookOrItemLevel(Enchantments.SHARPNESS, out) == 6,
            "With the cap raised to 10, two Sharpness-V books should combine to VI (got "
                + bookOrItemLevel(Enchantments.SHARPNESS, out) + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodAnvilClampDisabled(TestContext helper) {
        ETTestHelper.setCapmod(false);
        ETTestHelper.setEnchantCap("sharpness", -1);
        ItemStack out = ETTestHelper.anvilOutput(helper, ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 5),
            ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 5));
        helper.assertFalse(out.isEmpty(), "Vanilla Sharpness combine should produce output");
        helper.assertTrue(bookOrItemLevel(Enchantments.SHARPNESS, out) == 5,
            "Without capmod the anvil clamps the combine to the vanilla max of 5 (got "
                + bookOrItemLevel(Enchantments.SHARPNESS, out) + ")");
        helper.complete();
    }

    /** reads an enchantment level from an item or a stored book */
    private static int bookOrItemLevel(Enchantment enchantment, ItemStack stack) {
        return EnchantmentHelper.getEnchantments(stack).getLevel(enchantment);
    }
}
