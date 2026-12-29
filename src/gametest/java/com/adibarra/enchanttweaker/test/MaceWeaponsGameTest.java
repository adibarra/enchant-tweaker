package com.adibarra.enchanttweaker.test;

import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public class MaceWeaponsGameTest implements ETGameTest {

    /** every enchantment in the game on a mace, in the anvil and the table */
    @GameTest
    public void maceWeaponsOnlyAddsItsThreeEnchantments(GameTestHelper helper) {
        List<Holder<Enchantment>> added = List.of(Enchants.SHARPNESS, Enchants.KNOCKBACK, Enchants.LOOTING);
        ItemStack mace = new ItemStack(Items.MACE);
        for (Enchantment enchantment : Enchants.registry()) {
            boolean isAdded = added.stream().anyMatch(entry -> entry.value() == enchantment);
            ETTestHelper.setFeature("mace_weapons", false);
            boolean anvil = enchantment.canEnchant(mace);
            boolean table = enchantment.isPrimaryItem(mace);
            ETTestHelper.assertFalse(helper, isAdded && (anvil || table),
                enchantment + " should not go on maces while the setting is off");
            ETTestHelper.setFeature("mace_weapons", true);
            ETTestHelper.assertTrue(helper,
                enchantment.canEnchant(mace) == (anvil || isAdded)
                    && enchantment.isPrimaryItem(mace) == (table || isAdded),
                "The setting should add Sharpness, Knockback and Looting and leave " + enchantment + " alone");
        }
        helper.succeed();
    }

    @GameTest
    public void maceWeaponsWorksInTablesAndAnvils(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("mace_weapons", "true", "god_weapons", "false"));
        ItemStack mace = new ItemStack(Items.MACE);
        for (Holder<Enchantment> enchantment : List.of(Enchants.SHARPNESS, Enchants.KNOCKBACK, Enchants.LOOTING)) {
            ETTestHelper.assertTrue(helper,
                ETTestHelper.containsEnchant(ETTestHelper.tableEntries(mace, 20), enchantment),
                enchantment + " should come up for maces in enchanting tables");
            ItemStack result = ETTestHelper.anvilOutput(helper, mace.copy(),
                ETTestHelper.enchantedBook(enchantment, 2));
            ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(enchantment, result) == 2,
                enchantment + " should go on a mace in an anvil");
        }
        helper.succeed();
    }

    @GameTest
    public void maceWeaponsLeavesOtherItemsAlone(GameTestHelper helper) {
        for (Item item : List.of(Items.DIAMOND_AXE, Items.TRIDENT, Items.BOW, Items.DIAMOND_PICKAXE, Items.STICK,
            Items.DIAMOND_SWORD)) {
            ItemStack stack = new ItemStack(item);
            for (Enchantment enchantment : Enchants.registry()) {
                ETTestHelper.setFeature("mace_weapons", false);
                boolean before = enchantment.canEnchant(stack);
                ETTestHelper.setFeature("mace_weapons", true);
                ETTestHelper.assertTrue(helper, enchantment.canEnchant(stack) == before,
                    "Mace Weapons must not change " + enchantment + " on " + item);
            }
        }
        helper.succeed();
    }

    @GameTest
    public void maceWeaponsNeedsGodWeaponsToMixDamage(GameTestHelper helper) {
        ETTestHelper.setFeature("mace_weapons", true);
        for (Holder<Enchantment> damage : List.of(Enchants.DENSITY, Enchants.BREACH, Enchants.SMITE,
            Enchants.BANE_OF_ARTHROPODS)) {
            ItemStack mace = new ItemStack(Items.MACE);
            mace.enchant(damage, 1);
            ItemStack book = ETTestHelper.enchantedBook(Enchants.SHARPNESS, 3);
            ETTestHelper.setFeature("god_weapons", false);
            ETTestHelper.assertTrue(helper, ETTestHelper.anvilOutput(helper, mace.copy(), book.copy()).isEmpty(),
                "Sharpness should not go with " + damage + " on a mace");
            ETTestHelper.setFeature("god_weapons", true);
            ItemStack mixed = ETTestHelper.anvilOutput(helper, mace.copy(), book.copy());
            ETTestHelper.assertTrue(helper,
                EnchantmentHelper.getItemEnchantmentLevel(Enchants.SHARPNESS, mixed) == 3
                    && EnchantmentHelper.getItemEnchantmentLevel(damage, mixed) == 1,
                "God Weapons should let Sharpness go with " + damage + " on a mace");
        }
        helper.succeed();
    }

    @GameTest
    public void maceWeaponsRespectsDisabledEnchantments(GameTestHelper helper) {
        ETTestHelper.setConfig(
            Map.of("mace_weapons", "true", "disable_enchantments_enabled", "true", "disable_enchantments", "looting"));
        ItemStack mace = new ItemStack(Items.MACE);
        ETTestHelper.assertTrue(helper,
            ETTestHelper.anvilOutput(helper, mace.copy(), ETTestHelper.enchantedBook(Enchants.LOOTING, 1)).isEmpty(),
            "Disabled Looting must stay off maces in anvils");
        ETTestHelper.assertFalse(helper,
            ETTestHelper.containsEnchant(ETTestHelper.tableEntries(mace, 20), Enchants.LOOTING),
            "Disabled Looting must stay off maces in enchanting tables");
        helper.succeed();
    }
}
