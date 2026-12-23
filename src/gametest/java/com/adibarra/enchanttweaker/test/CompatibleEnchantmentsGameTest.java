package com.adibarra.enchanttweaker.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.test.TestContext;

public class CompatibleEnchantmentsGameTest implements ETGameTest {

    /** turns the feature on with the given pairs and god weapons off */
    private static void listPairs(String pairs) {
        ETTestHelper.setConfig(Map.of("compatible_enchantments_enabled", "true", "compatible_enchantments", pairs,
            "god_weapons", "false", "disable_enchantments_enabled", "false"));
    }

    /** a diamond sword with one enchantment */
    private static ItemStack sword(RegistryEntry<Enchantment> enchantment, int level) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(enchantment, level);
        return sword;
    }

    @GameTest
    public void listedPairCombinesInAnvil(TestContext helper) {
        listPairs("sharpness+smite");
        ItemStack out = ETTestHelper.anvilOutput(helper, sword(Enchants.SHARPNESS, 2),
            ETTestHelper.enchantedBook(Enchants.SMITE, 3));
        ETTestHelper.assertFalse(helper, out.isEmpty(), "A listed pair must produce an anvil output");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getLevel(Enchants.SHARPNESS, out) == 2,
            "The sword should keep Sharpness 2 (got " + EnchantmentHelper.getLevel(Enchants.SHARPNESS, out) + ")");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getLevel(Enchants.SMITE, out) == 3,
            "The sword should gain Smite 3 (got " + EnchantmentHelper.getLevel(Enchants.SMITE, out) + ")");
        helper.complete();
    }

    @GameTest
    public void listedPairWorksInBothOrders(TestContext helper) {
        listPairs("sharpness+smite");
        ItemStack out = ETTestHelper.anvilOutput(helper, sword(Enchants.SMITE, 1),
            ETTestHelper.enchantedBook(Enchants.SHARPNESS, 1));
        ETTestHelper.assertTrue(helper,
            EnchantmentHelper.getLevel(Enchants.SMITE, out) == 1
                && EnchantmentHelper.getLevel(Enchants.SHARPNESS, out) == 1,
            "A Smite sword and a Sharpness book should combine when sharpness+smite is listed");
        ETTestHelper.assertTrue(helper, Enchantment.canBeCombined(Enchants.SMITE, Enchants.SHARPNESS),
            "Smite should combine with Sharpness");
        listPairs("smite+sharpness");
        ETTestHelper.assertTrue(helper, Enchantment.canBeCombined(Enchants.SHARPNESS, Enchants.SMITE),
            "Sharpness should combine with Smite when the pair is written the other way round");
        helper.complete();
    }

    @GameTest
    public void unlistedPairsStayIncompatible(TestContext helper) {
        listPairs("sharpness+smite, silk_touch+fortune");
        ItemStack out = ETTestHelper.anvilOutput(helper, sword(Enchants.SHARPNESS, 1),
            ETTestHelper.enchantedBook(Enchants.BANE_OF_ARTHROPODS, 1));
        ETTestHelper.assertTrue(helper, out.isEmpty(),
            "Sharpness and Bane of Arthropods are not listed and must not combine");
        ETTestHelper.assertFalse(helper, Enchantment.canBeCombined(Enchants.SMITE, Enchants.BANE_OF_ARTHROPODS),
            "Smite and Bane of Arthropods are not listed and must stay incompatible");
        ETTestHelper.assertFalse(helper, Enchantment.canBeCombined(Enchants.LOYALTY, Enchants.RIPTIDE),
            "Loyalty and Riptide are not listed and must stay incompatible");
        ETTestHelper.assertTrue(helper, Enchantment.canBeCombined(Enchants.FORTUNE, Enchants.SILK_TOUCH),
            "The second listed pair should also apply");
        helper.complete();
    }

    @GameTest
    public void namespacesMatchExactly(TestContext helper) {
        listPairs("minecraft:loyalty+riptide");
        ETTestHelper.assertTrue(helper, Enchantment.canBeCombined(Enchants.RIPTIDE, Enchants.LOYALTY),
            "minecraft:loyalty and the bare riptide should name the vanilla enchantments");
        listPairs("othermod:loyalty+riptide");
        ETTestHelper.assertFalse(helper, Enchantment.canBeCombined(Enchants.RIPTIDE, Enchants.LOYALTY),
            "A pair in another namespace must not match the vanilla enchantment");
        helper.complete();
    }

    @GameTest
    public void enchantingAndCommandChecksUseTheList(TestContext helper) {
        listPairs("depth_strider+frost_walker");
        List<EnchantmentLevelEntry> entries = new ArrayList<>();
        entries.add(new EnchantmentLevelEntry(Enchants.DEPTH_STRIDER, 1));
        EnchantmentHelper.removeConflicts(entries, new EnchantmentLevelEntry(Enchants.FROST_WALKER, 1));
        ETTestHelper.assertTrue(helper, entries.size() == 1,
            "Enchanting should keep Depth Strider next to Frost Walker (size " + entries.size() + ")");
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        boots.addEnchantment(Enchants.FROST_WALKER, 1);
        ETTestHelper.assertTrue(helper, EnchantmentHelper
            .isCompatible(EnchantmentHelper.getEnchantments(boots).getEnchantments(), Enchants.DEPTH_STRIDER),
            "The /enchant check should accept Depth Strider on Frost Walker boots");
        helper.complete();
    }

    @GameTest
    public void disabledEnchantmentsStayDisabled(TestContext helper) {
        ETTestHelper
            .setConfig(Map.of("compatible_enchantments_enabled", "true", "compatible_enchantments", "sharpness+smite",
                "god_weapons", "false", "disable_enchantments_enabled", "true", "disable_enchantments", "smite"));
        ItemStack out = ETTestHelper.anvilOutput(helper, sword(Enchants.SHARPNESS, 1),
            ETTestHelper.enchantedBook(Enchants.SMITE, 1));
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getLevel(Enchants.SMITE, out) == 0,
            "A disabled enchantment must not reach the anvil output even when its pair is listed");
        helper.complete();
    }

    @GameTest
    public void switchOffRestoresVanilla(TestContext helper) {
        listPairs("sharpness+smite");
        ETTestHelper.assertTrue(helper, Enchantment.canBeCombined(Enchants.SHARPNESS, Enchants.SMITE),
            "Sharpness should combine with Smite while the switch is on");
        ETTestHelper.setFeature("compatible_enchantments_enabled", false);
        ETTestHelper.assertFalse(helper, Enchantment.canBeCombined(Enchants.SHARPNESS, Enchants.SMITE),
            "Sharpness must not combine with Smite once the switch is off");
        ItemStack out = ETTestHelper.anvilOutput(helper, sword(Enchants.SHARPNESS, 1),
            ETTestHelper.enchantedBook(Enchants.SMITE, 1));
        ETTestHelper.assertTrue(helper, out.isEmpty(), "With the switch off the anvil must refuse Sharpness and Smite");
        helper.complete();
    }
}
