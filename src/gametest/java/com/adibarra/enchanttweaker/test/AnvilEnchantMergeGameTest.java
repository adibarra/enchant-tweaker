package com.adibarra.enchanttweaker.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public class AnvilEnchantMergeGameTest implements ETGameTest {

    @GameTest
    public void godArmorAnvilMerge(GameTestHelper helper) {
        ETTestHelper.setFeature("god_armor", true);
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.enchant(Enchants.PROTECTION, 4);
        ItemStack out = ETTestHelper.anvilOutput(helper, chest,
            ETTestHelper.enchantedBook(Enchants.BLAST_PROTECTION, 4));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "God Armor merge output should be present");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.PROTECTION, out) == 4,
            "Output should keep Protection IV (got "
                + EnchantmentHelper.getItemEnchantmentLevel(Enchants.PROTECTION, out) + ")");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.BLAST_PROTECTION, out) == 4,
            "Output should gain Blast Protection IV (got "
                + EnchantmentHelper.getItemEnchantmentLevel(Enchants.BLAST_PROTECTION, out) + ")");
        helper.succeed();
    }

    @GameTest
    public void godArmorAnvilMergeDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("god_armor", false);
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.enchant(Enchants.PROTECTION, 4);
        ItemStack out = ETTestHelper.anvilOutput(helper, chest,
            ETTestHelper.enchantedBook(Enchants.BLAST_PROTECTION, 4));
        ETTestHelper.assertTrue(helper, out.isEmpty(),
            "Without God Armor, incompatible protection enchantments must not produce output");
        helper.succeed();
    }

    @GameTest
    public void godWeaponsAnvilMerge(GameTestHelper helper) {
        ETTestHelper.setFeature("god_weapons", true);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        ItemStack out = ETTestHelper.anvilOutput(helper, sword, ETTestHelper.enchantedBook(Enchants.SMITE, 2));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "God Weapons merge output should be present");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.SHARPNESS, out) == 3,
            "Output should keep Sharpness III (got "
                + EnchantmentHelper.getItemEnchantmentLevel(Enchants.SHARPNESS, out) + ")");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.SMITE, out) == 2,
            "Output should gain Smite II (got " + EnchantmentHelper.getItemEnchantmentLevel(Enchants.SMITE, out) + ")");
        helper.succeed();
    }

    @GameTest
    public void godWeaponsAnvilMergeDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("god_weapons", false);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        ItemStack out = ETTestHelper.anvilOutput(helper, sword, ETTestHelper.enchantedBook(Enchants.SMITE, 2));
        ETTestHelper.assertTrue(helper, out.isEmpty(),
            "Without God Weapons, incompatible damage enchantments must not produce output");
        helper.succeed();
    }

    @GameTest
    public void godWeaponsTridentCrossTweak(GameTestHelper helper) {
        ETTestHelper.setFeature("god_weapons", true);
        ETTestHelper.setFeature("trident_weapons", true);
        ItemStack trident = new ItemStack(Items.TRIDENT);
        trident.enchant(Enchants.IMPALING, 3);
        ItemStack out = ETTestHelper.anvilOutput(helper, trident, ETTestHelper.enchantedBook(Enchants.SHARPNESS, 2));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Cross-tweak merge output should be present");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.IMPALING, out) == 3,
            "Output should keep Impaling III (got " + EnchantmentHelper.getItemEnchantmentLevel(Enchants.IMPALING, out)
                + ")");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.SHARPNESS, out) == 2,
            "Output should gain Sharpness II (got " + EnchantmentHelper.getItemEnchantmentLevel(Enchants.SHARPNESS, out)
                + ")");
        helper.succeed();
    }

    @GameTest
    public void multishotPiercingAnvilMerge(GameTestHelper helper) {
        ETTestHelper.setFeature("multishot_piercing", true);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.enchant(Enchants.MULTISHOT, 1);
        ItemStack out = ETTestHelper.anvilOutput(helper, crossbow, ETTestHelper.enchantedBook(Enchants.PIERCING, 1));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Multishot Piercing merge output should be present");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.MULTISHOT, out) == 1,
            "Output should keep Multishot I (got " + EnchantmentHelper.getItemEnchantmentLevel(Enchants.MULTISHOT, out)
                + ")");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.PIERCING, out) == 1,
            "Output should gain Piercing I (got " + EnchantmentHelper.getItemEnchantmentLevel(Enchants.PIERCING, out)
                + ")");
        helper.succeed();
    }

    @GameTest
    public void multishotPiercingAnvilMergeDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("multishot_piercing", false);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.enchant(Enchants.MULTISHOT, 1);
        ItemStack out = ETTestHelper.anvilOutput(helper, crossbow, ETTestHelper.enchantedBook(Enchants.PIERCING, 1));
        ETTestHelper.assertTrue(helper, out.isEmpty(),
            "Without Multishot Piercing, incompatible enchantments must not produce output");
        helper.succeed();
    }

    @GameTest
    public void tridentWeaponsAnvilMerge(GameTestHelper helper) {
        ETTestHelper.setFeature("trident_weapons", true);
        ItemStack outFa = ETTestHelper.anvilOutput(helper, new ItemStack(Items.TRIDENT),
            ETTestHelper.enchantedBook(Enchants.FIRE_ASPECT, 2));
        ETTestHelper.assertFalse(helper, outFa.isEmpty(), "Fire Aspect transfer should produce an output");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.FIRE_ASPECT, outFa) == 2,
            "Fire Aspect II should transfer onto a trident (got "
                + EnchantmentHelper.getItemEnchantmentLevel(Enchants.FIRE_ASPECT, outFa) + ")");
        ItemStack outKb = ETTestHelper.anvilOutput(helper, new ItemStack(Items.TRIDENT),
            ETTestHelper.enchantedBook(Enchants.KNOCKBACK, 2));
        ETTestHelper.assertFalse(helper, outKb.isEmpty(), "Knockback transfer should produce an output");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.KNOCKBACK, outKb) == 2,
            "Knockback II should transfer onto a trident (got "
                + EnchantmentHelper.getItemEnchantmentLevel(Enchants.KNOCKBACK, outKb) + ")");
        ItemStack outLo = ETTestHelper.anvilOutput(helper, new ItemStack(Items.TRIDENT),
            ETTestHelper.enchantedBook(Enchants.LOOTING, 3));
        ETTestHelper.assertFalse(helper, outLo.isEmpty(), "Looting transfer should produce an output");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.LOOTING, outLo) == 3,
            "Looting III should transfer onto a trident (got "
                + EnchantmentHelper.getItemEnchantmentLevel(Enchants.LOOTING, outLo) + ")");
        helper.succeed();
    }

    @GameTest
    public void tridentWeaponsAnvilMergeDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("trident_weapons", false);
        ItemStack out = ETTestHelper.anvilOutput(helper, new ItemStack(Items.TRIDENT),
            ETTestHelper.enchantedBook(Enchants.FIRE_ASPECT, 2));
        ETTestHelper.assertTrue(helper, out.isEmpty(),
            "Without Trident Weapons, unsupported enchantments must not produce output");
        helper.succeed();
    }

    @GameTest
    public void axeWeaponsAnvilDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("axe_weapons", false);
        ItemStack out = ETTestHelper.anvilOutput(helper, new ItemStack(Items.DIAMOND_AXE),
            ETTestHelper.enchantedBook(Enchants.LOOTING, 3));
        ETTestHelper.assertTrue(helper, out.isEmpty(),
            "Without Axe Weapons, unsupported enchantments must not produce output");
        helper.succeed();
    }

    @GameTest
    public void axeWeaponsDisableEnchantPrecedence(GameTestHelper helper) {
        ETTestHelper.setFeature("axe_weapons", true);
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "looting");
        ItemStack out = ETTestHelper.anvilOutput(helper, new ItemStack(Items.DIAMOND_AXE),
            ETTestHelper.enchantedBook(Enchants.LOOTING, 3));
        ETTestHelper.assertTrue(helper, out.isEmpty(), "Disabled enchantments must prevent the axe merge output");
        helper.succeed();
    }

    @GameTest
    public void capmodAnvilClamp(GameTestHelper helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("sharpness", 10);
        ItemStack out = ETTestHelper.anvilOutput(helper, ETTestHelper.enchantedBook(Enchants.SHARPNESS, 5),
            ETTestHelper.enchantedBook(Enchants.SHARPNESS, 5));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Combining two Sharpness books should produce output");
        ETTestHelper.assertTrue(helper, bookOrItemLevel(Enchants.SHARPNESS, out) == 6,
            "With the cap raised to 10, two Sharpness-V books should combine to VI (got "
                + bookOrItemLevel(Enchants.SHARPNESS, out) + ")");
        helper.succeed();
    }

    @GameTest
    public void capmodAnvilClampDisabled(GameTestHelper helper) {
        ETTestHelper.setCapmod(false);
        ETTestHelper.setEnchantCap("sharpness", -1);
        ItemStack out = ETTestHelper.anvilOutput(helper, ETTestHelper.enchantedBook(Enchants.SHARPNESS, 5),
            ETTestHelper.enchantedBook(Enchants.SHARPNESS, 5));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "Vanilla Sharpness combine should produce output");
        ETTestHelper.assertTrue(helper, bookOrItemLevel(Enchants.SHARPNESS, out) == 5,
            "Without capmod the anvil clamps the combine to the vanilla max of 5 (got "
                + bookOrItemLevel(Enchants.SHARPNESS, out) + ")");
        helper.succeed();
    }

    /** reads an enchantment level from an item or a stored book */
    private static int bookOrItemLevel(Holder<Enchantment> enchantment, ItemStack stack) {
        return EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(enchantment);
    }
}
