package com.adibarra.enchanttweaker.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.test.TestContext;

public class AnvilEnchantMergeGameTest implements ETGameTest {

    @GameTest
    public void godArmorAnvilMerge(TestContext helper) {
        ETTestHelper.setFeature("god_armor", true);
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.addEnchantment(Enchants.PROTECTION, 4);
        ItemStack out = ETTestHelper.anvilOutput(helper, chest,
            ETTestHelper.enchantedBook(Enchants.BLAST_PROTECTION, 4));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "God Armor merge output should be present");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getLevel(Enchants.PROTECTION, out) == 4,
            "Output should keep Protection IV (got " + EnchantmentHelper.getLevel(Enchants.PROTECTION, out) + ")");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getLevel(Enchants.BLAST_PROTECTION, out) == 4,
            "Output should gain Blast Protection IV (got " + EnchantmentHelper.getLevel(Enchants.BLAST_PROTECTION, out)
                + ")");
        helper.complete();
    }

    @GameTest
    public void godArmorAnvilMergeDisabled(TestContext helper) {
        ETTestHelper.setFeature("god_armor", false);
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.addEnchantment(Enchants.PROTECTION, 4);
        ItemStack out = ETTestHelper.anvilOutput(helper, chest,
            ETTestHelper.enchantedBook(Enchants.BLAST_PROTECTION, 4));
        ETTestHelper.assertTrue(helper, out.isEmpty(),
            "Without God Armor, incompatible protection enchantments must not produce output");
        helper.complete();
    }

    @GameTest
    public void godWeaponsAnvilMerge(TestContext helper) {
        ETTestHelper.setFeature("god_weapons", true);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        ItemStack out = ETTestHelper.anvilOutput(helper, sword, ETTestHelper.enchantedBook(Enchants.SMITE, 2));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "God Weapons merge output should be present");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getLevel(Enchants.SHARPNESS, out) == 3,
            "Output should keep Sharpness III (got " + EnchantmentHelper.getLevel(Enchants.SHARPNESS, out) + ")");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getLevel(Enchants.SMITE, out) == 2,
            "Output should gain Smite II (got " + EnchantmentHelper.getLevel(Enchants.SMITE, out) + ")");
        helper.complete();
    }

    @GameTest
    public void godWeaponsAnvilMergeDisabled(TestContext helper) {
        ETTestHelper.setFeature("god_weapons", false);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        ItemStack out = ETTestHelper.anvilOutput(helper, sword, ETTestHelper.enchantedBook(Enchants.SMITE, 2));
        ETTestHelper.assertTrue(helper, out.isEmpty(),
            "Without God Weapons, incompatible damage enchantments must not produce output");
        helper.complete();
    }

    @GameTest
    public void godWeaponsTridentCrossTweak(TestContext helper) {
        ETTestHelper.setFeature("god_weapons", true);
        ETTestHelper.setFeature("trident_weapons", true);
        ItemStack trident = new ItemStack(Items.TRIDENT);
        trident.addEnchantment(Enchants.IMPALING, 3);
        ItemStack out = ETTestHelper.anvilOutput(helper, trident, ETTestHelper.enchantedBook(Enchants.SHARPNESS, 2));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Cross-tweak merge output should be present");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getLevel(Enchants.IMPALING, out) == 3,
            "Output should keep Impaling III (got " + EnchantmentHelper.getLevel(Enchants.IMPALING, out) + ")");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getLevel(Enchants.SHARPNESS, out) == 2,
            "Output should gain Sharpness II (got " + EnchantmentHelper.getLevel(Enchants.SHARPNESS, out) + ")");
        helper.complete();
    }

    @GameTest
    public void multishotPiercingAnvilMerge(TestContext helper) {
        ETTestHelper.setFeature("multishot_piercing", true);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.addEnchantment(Enchants.MULTISHOT, 1);
        ItemStack out = ETTestHelper.anvilOutput(helper, crossbow, ETTestHelper.enchantedBook(Enchants.PIERCING, 1));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Multishot Piercing merge output should be present");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getLevel(Enchants.MULTISHOT, out) == 1,
            "Output should keep Multishot I (got " + EnchantmentHelper.getLevel(Enchants.MULTISHOT, out) + ")");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getLevel(Enchants.PIERCING, out) == 1,
            "Output should gain Piercing I (got " + EnchantmentHelper.getLevel(Enchants.PIERCING, out) + ")");
        helper.complete();
    }

    @GameTest
    public void multishotPiercingAnvilMergeDisabled(TestContext helper) {
        ETTestHelper.setFeature("multishot_piercing", false);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.addEnchantment(Enchants.MULTISHOT, 1);
        ItemStack out = ETTestHelper.anvilOutput(helper, crossbow, ETTestHelper.enchantedBook(Enchants.PIERCING, 1));
        ETTestHelper.assertTrue(helper, out.isEmpty(),
            "Without Multishot Piercing, incompatible enchantments must not produce output");
        helper.complete();
    }

    @GameTest
    public void tridentWeaponsAnvilMerge(TestContext helper) {
        ETTestHelper.setFeature("trident_weapons", true);
        ItemStack outFa = ETTestHelper.anvilOutput(helper, new ItemStack(Items.TRIDENT),
            ETTestHelper.enchantedBook(Enchants.FIRE_ASPECT, 2));
        ETTestHelper.assertFalse(helper, outFa.isEmpty(), "Fire Aspect transfer should produce an output");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getLevel(Enchants.FIRE_ASPECT, outFa) == 2,
            "Fire Aspect II should transfer onto a trident (got "
                + EnchantmentHelper.getLevel(Enchants.FIRE_ASPECT, outFa) + ")");
        ItemStack outKb = ETTestHelper.anvilOutput(helper, new ItemStack(Items.TRIDENT),
            ETTestHelper.enchantedBook(Enchants.KNOCKBACK, 2));
        ETTestHelper.assertFalse(helper, outKb.isEmpty(), "Knockback transfer should produce an output");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getLevel(Enchants.KNOCKBACK, outKb) == 2,
            "Knockback II should transfer onto a trident (got " + EnchantmentHelper.getLevel(Enchants.KNOCKBACK, outKb)
                + ")");
        ItemStack outLo = ETTestHelper.anvilOutput(helper, new ItemStack(Items.TRIDENT),
            ETTestHelper.enchantedBook(Enchants.LOOTING, 3));
        ETTestHelper.assertFalse(helper, outLo.isEmpty(), "Looting transfer should produce an output");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getLevel(Enchants.LOOTING, outLo) == 3,
            "Looting III should transfer onto a trident (got " + EnchantmentHelper.getLevel(Enchants.LOOTING, outLo)
                + ")");
        helper.complete();
    }

    @GameTest
    public void tridentWeaponsAnvilMergeDisabled(TestContext helper) {
        ETTestHelper.setFeature("trident_weapons", false);
        ItemStack out = ETTestHelper.anvilOutput(helper, new ItemStack(Items.TRIDENT),
            ETTestHelper.enchantedBook(Enchants.FIRE_ASPECT, 2));
        ETTestHelper.assertTrue(helper, out.isEmpty(),
            "Without Trident Weapons, unsupported enchantments must not produce output");
        helper.complete();
    }

    @GameTest
    public void axeWeaponsAnvilDisabled(TestContext helper) {
        ETTestHelper.setFeature("axe_weapons", false);
        ItemStack out = ETTestHelper.anvilOutput(helper, new ItemStack(Items.DIAMOND_AXE),
            ETTestHelper.enchantedBook(Enchants.LOOTING, 3));
        ETTestHelper.assertTrue(helper, out.isEmpty(),
            "Without Axe Weapons, unsupported enchantments must not produce output");
        helper.complete();
    }

    @GameTest
    public void axeWeaponsDisableEnchantPrecedence(TestContext helper) {
        ETTestHelper.setFeature("axe_weapons", true);
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "looting");
        ItemStack out = ETTestHelper.anvilOutput(helper, new ItemStack(Items.DIAMOND_AXE),
            ETTestHelper.enchantedBook(Enchants.LOOTING, 3));
        ETTestHelper.assertTrue(helper, out.isEmpty(), "Disabled enchantments must prevent the axe merge output");
        helper.complete();
    }

    @GameTest
    public void capmodAnvilClamp(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("sharpness", 10);
        ItemStack out = ETTestHelper.anvilOutput(helper, ETTestHelper.enchantedBook(Enchants.SHARPNESS, 5),
            ETTestHelper.enchantedBook(Enchants.SHARPNESS, 5));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Combining two Sharpness books should produce output");
        ETTestHelper.assertTrue(helper, bookOrItemLevel(Enchants.SHARPNESS, out) == 6,
            "With the cap raised to 10, two Sharpness-V books should combine to VI (got "
                + bookOrItemLevel(Enchants.SHARPNESS, out) + ")");
        helper.complete();
    }

    @GameTest
    public void capmodAnvilClampDisabled(TestContext helper) {
        ETTestHelper.setCapmod(false);
        ETTestHelper.setEnchantCap("sharpness", -1);
        ItemStack out = ETTestHelper.anvilOutput(helper, ETTestHelper.enchantedBook(Enchants.SHARPNESS, 5),
            ETTestHelper.enchantedBook(Enchants.SHARPNESS, 5));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Vanilla Sharpness combine should produce output");
        ETTestHelper.assertTrue(helper, bookOrItemLevel(Enchants.SHARPNESS, out) == 5,
            "Without capmod the anvil clamps the combine to the vanilla max of 5 (got "
                + bookOrItemLevel(Enchants.SHARPNESS, out) + ")");
        helper.complete();
    }

    /** reads an enchantment level from an item or a stored book */
    private static int bookOrItemLevel(RegistryEntry<Enchantment> enchantment, ItemStack stack) {
        return EnchantmentHelper.getEnchantments(stack).getLevel(enchantment);
    }
}
