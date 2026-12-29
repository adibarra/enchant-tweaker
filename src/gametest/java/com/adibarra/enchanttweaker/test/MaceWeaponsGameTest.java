package com.adibarra.enchanttweaker.test;

import java.util.List;
import java.util.Map;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public class MaceWeaponsGameTest implements ETGameTest {

    /** every enchantment in the game on a mace, in the anvil and the table */
    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void maceWeaponsOnlyAddsItsThreeEnchantments(TestContext helper) {
        List<Enchantment> added = List.of(Enchantments.SHARPNESS, Enchantments.KNOCKBACK, Enchantments.LOOTING);
        ItemStack mace = new ItemStack(Items.MACE);
        for (Enchantment enchantment : Registries.ENCHANTMENT) {
            boolean isAdded = added.contains(enchantment);
            ETTestHelper.setFeature("mace_weapons", false);
            boolean anvil = enchantment.isAcceptableItem(mace);
            boolean table = anvil && enchantment.isPrimaryItem(mace);
            helper.assertFalse(isAdded && (anvil || table),
                enchantment + " should not go on maces while the setting is off");
            ETTestHelper.setFeature("mace_weapons", true);
            helper.assertTrue(
                enchantment.isAcceptableItem(mace) == (anvil || isAdded)
                    && (enchantment.isAcceptableItem(mace) && enchantment.isPrimaryItem(mace)) == (table || isAdded),
                "The setting should add Sharpness, Knockback and Looting and leave " + enchantment + " alone");
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void maceWeaponsWorksInTablesAndAnvils(TestContext helper) {
        ETTestHelper.setConfig(Map.of("mace_weapons", "true", "god_weapons", "false"));
        ItemStack mace = new ItemStack(Items.MACE);
        for (Enchantment enchantment : List.of(Enchantments.SHARPNESS, Enchantments.KNOCKBACK, Enchantments.LOOTING)) {
            helper.assertTrue(ETTestHelper.containsEnchant(tableEntries(helper, mace), enchantment),
                enchantment + " should come up for maces in enchanting tables");
            ItemStack result = ETTestHelper.anvilOutput(helper, mace.copy(),
                ETTestHelper.enchantedBook(enchantment, 2));
            helper.assertTrue(EnchantmentHelper.getLevel(enchantment, result) == 2,
                enchantment + " should go on a mace in an anvil");
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void maceWeaponsLeavesOtherItemsAlone(TestContext helper) {
        for (Item item : List.of(Items.DIAMOND_AXE, Items.TRIDENT, Items.BOW, Items.DIAMOND_PICKAXE, Items.STICK,
            Items.DIAMOND_SWORD)) {
            ItemStack stack = new ItemStack(item);
            for (Enchantment enchantment : Registries.ENCHANTMENT) {
                ETTestHelper.setFeature("mace_weapons", false);
                boolean before = enchantment.isAcceptableItem(stack);
                ETTestHelper.setFeature("mace_weapons", true);
                helper.assertTrue(enchantment.isAcceptableItem(stack) == before,
                    "Mace Weapons must not change " + enchantment + " on " + item);
            }
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void maceWeaponsNeedsGodWeaponsToMixDamage(TestContext helper) {
        ETTestHelper.setFeature("mace_weapons", true);
        for (Enchantment damage : List.of(Enchantments.SMITE, Enchantments.BANE_OF_ARTHROPODS)) {
            ItemStack mace = new ItemStack(Items.MACE);
            mace.addEnchantment(damage, 1);
            ItemStack book = ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 3);
            ETTestHelper.setFeature("god_weapons", false);
            helper.assertTrue(ETTestHelper.anvilOutput(helper, mace.copy(), book.copy()).isEmpty(),
                "Sharpness should not go with " + damage + " on a mace");
            ETTestHelper.setFeature("god_weapons", true);
            ItemStack mixed = ETTestHelper.anvilOutput(helper, mace.copy(), book.copy());
            helper.assertTrue(
                EnchantmentHelper.getLevel(Enchantments.SHARPNESS, mixed) == 3
                    && EnchantmentHelper.getLevel(damage, mixed) == 1,
                "God Weapons should let Sharpness go with " + damage + " on a mace");
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void maceWeaponsRespectsDisabledEnchantments(TestContext helper) {
        ETTestHelper.setConfig(
            Map.of("mace_weapons", "true", "disable_enchantments_enabled", "true", "disable_enchantments", "looting"));
        ItemStack mace = new ItemStack(Items.MACE);
        helper.assertTrue(ETTestHelper
            .anvilOutput(helper, mace.copy(), ETTestHelper.enchantedBook(Enchantments.LOOTING, 1)).isEmpty(),
            "Disabled Looting must stay off maces in anvils");
        helper.assertFalse(ETTestHelper.containsEnchant(tableEntries(helper, mace), Enchantments.LOOTING),
            "Disabled Looting must stay off maces in enchanting tables");
        helper.complete();
    }

    private static List<EnchantmentLevelEntry> tableEntries(TestContext helper, ItemStack stack) {
        return EnchantmentHelper.getPossibleEntries(helper.getWorld().getEnabledFeatures(), 20, stack, false);
    }
}
