package com.adibarra.enchanttweaker.test;

import java.util.List;
import java.util.Map;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public class MaceWeaponsGameTest implements ETGameTest {

    /** every enchantment in the game on a mace, in the anvil and the table */
    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void maceWeaponsOnlyAddsItsThreeEnchantments(TestContext helper) {
        List<RegistryEntry<Enchantment>> added = List.of(Enchants.SHARPNESS, Enchants.KNOCKBACK, Enchants.LOOTING);
        ItemStack mace = new ItemStack(Items.MACE);
        for (Enchantment enchantment : Enchants.registry()) {
            boolean isAdded = added.stream().anyMatch(entry -> entry.value() == enchantment);
            ETTestHelper.setFeature("mace_weapons", false);
            boolean anvil = enchantment.isAcceptableItem(mace);
            boolean table = enchantment.isPrimaryItem(mace);
            helper.assertFalse(isAdded && (anvil || table),
                enchantment + " should not go on maces while the setting is off");
            ETTestHelper.setFeature("mace_weapons", true);
            helper.assertTrue(
                enchantment.isAcceptableItem(mace) == (anvil || isAdded)
                    && enchantment.isPrimaryItem(mace) == (table || isAdded),
                "The setting should add Sharpness, Knockback and Looting and leave " + enchantment + " alone");
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void maceWeaponsWorksInTablesAndAnvils(TestContext helper) {
        ETTestHelper.setConfig(Map.of("mace_weapons", "true", "god_weapons", "false"));
        ItemStack mace = new ItemStack(Items.MACE);
        for (RegistryEntry<Enchantment> enchantment : List.of(Enchants.SHARPNESS, Enchants.KNOCKBACK,
            Enchants.LOOTING)) {
            helper.assertTrue(ETTestHelper.containsEnchant(ETTestHelper.tableEntries(mace, 20), enchantment),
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
            for (Enchantment enchantment : Enchants.registry()) {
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
        for (RegistryEntry<Enchantment> damage : List.of(Enchants.DENSITY, Enchants.BREACH, Enchants.SMITE,
            Enchants.BANE_OF_ARTHROPODS)) {
            ItemStack mace = new ItemStack(Items.MACE);
            mace.addEnchantment(damage, 1);
            ItemStack book = ETTestHelper.enchantedBook(Enchants.SHARPNESS, 3);
            ETTestHelper.setFeature("god_weapons", false);
            helper.assertTrue(ETTestHelper.anvilOutput(helper, mace.copy(), book.copy()).isEmpty(),
                "Sharpness should not go with " + damage + " on a mace");
            ETTestHelper.setFeature("god_weapons", true);
            ItemStack mixed = ETTestHelper.anvilOutput(helper, mace.copy(), book.copy());
            helper.assertTrue(
                EnchantmentHelper.getLevel(Enchants.SHARPNESS, mixed) == 3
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
        helper.assertTrue(
            ETTestHelper.anvilOutput(helper, mace.copy(), ETTestHelper.enchantedBook(Enchants.LOOTING, 1)).isEmpty(),
            "Disabled Looting must stay off maces in anvils");
        helper.assertFalse(ETTestHelper.containsEnchant(ETTestHelper.tableEntries(mace, 20), Enchants.LOOTING),
            "Disabled Looting must stay off maces in enchanting tables");
        helper.complete();
    }
}
