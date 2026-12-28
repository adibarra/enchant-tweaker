package com.adibarra.enchanttweaker.test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.loot.function.EnchantRandomlyLootFunction;
import net.minecraft.loot.function.LootFunction;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.EnchantmentTags;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.random.Random;

public class EnchantWeightsGameTest implements ETGameTest {
    private static final int ROLLS = 200;

    /** seeded level 30 enchanting table rolls on a diamond sword */
    private static List<List<EnchantmentLevelEntry>> tableRolls(TestContext helper) {
        List<List<EnchantmentLevelEntry>> rolls = new ArrayList<>();
        for (int seed = 0; seed < ROLLS; seed++)
            rolls.add(EnchantmentHelper.generateEnchantments(Random.create(seed), new ItemStack(Items.DIAMOND_SWORD),
                30, Enchants.registry().getEntryList(EnchantmentTags.IN_ENCHANTING_TABLE).orElseThrow().stream()));
        return rolls;
    }

    /** the rolls as enchantment ids and levels, so two runs can be compared */
    private static List<List<String>> describe(List<List<EnchantmentLevelEntry>> rolls) {
        return rolls.stream()
            .map(roll -> roll.stream().map(entry -> entry.enchantment.getIdAsString() + " " + entry.level).toList())
            .toList();
    }

    /** how many rolls include the enchantment */
    private static long count(List<List<EnchantmentLevelEntry>> rolls, RegistryEntry<Enchantment> enchantment) {
        return rolls.stream().filter(roll -> ETTestHelper.containsEnchant(roll, enchantment)).count();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void weightsChangeTableRolls(TestContext helper) {
        ETTestHelper.setConfig(Map.of("enchant_weights_enabled", "false", "disable_enchantments_enabled", "false",
            "capmod_enabled", "false"));
        List<List<EnchantmentLevelEntry>> vanilla = tableRolls(helper);
        ETTestHelper
            .setConfig(Map.of("enchant_weights_enabled", "true", "weight_unbreaking", "0", "weight_sharpness", "100"));
        List<List<EnchantmentLevelEntry>> weighted = tableRolls(helper);

        helper.assertTrue(count(vanilla, Enchants.UNBREAKING) > 0,
            "vanilla rolls on a diamond sword must include Unbreaking sometimes");
        helper.assertTrue(count(weighted, Enchants.UNBREAKING) == 0,
            "weight 0 must keep Unbreaking out of every table roll");
        helper.assertTrue(count(weighted, Enchants.SHARPNESS) >= count(vanilla, Enchants.SHARPNESS) * 3 / 2,
            "weight 100 must make Sharpness far more common than vanilla, got " + count(weighted, Enchants.SHARPNESS)
                + " against " + count(vanilla, Enchants.SHARPNESS));
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void minusOneKeepsVanillaWeight(TestContext helper) {
        ETTestHelper.setConfig(Map.of("enchant_weights_enabled", "false", "disable_enchantments_enabled", "false",
            "capmod_enabled", "false"));
        List<List<String>> vanilla = describe(tableRolls(helper));
        ETTestHelper
            .setConfig(Map.of("enchant_weights_enabled", "true", "weight_unbreaking", "-1", "weight_sharpness", "-1"));

        helper.assertTrue(Enchants.SHARPNESS.value().getWeight() == 10 && Enchants.UNBREAKING.value().getWeight() == 5,
            "-1 must keep the vanilla weights of 10 and 5");
        helper.assertTrue(describe(tableRolls(helper)).equals(vanilla),
            "-1 must give the same seeded rolls as vanilla");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void switchOffKeepsVanillaWeight(TestContext helper) {
        ETTestHelper.setConfig(Map.of("enchant_weights_enabled", "false", "weight_unbreaking", "0", "weight_sharpness",
            "100", "disable_enchantments_enabled", "false", "capmod_enabled", "false"));

        helper.assertTrue(Enchants.SHARPNESS.value().getWeight() == 10 && Enchants.UNBREAKING.value().getWeight() == 5,
            "saved weights must not apply while the switch is off");
        helper.assertTrue(count(tableRolls(helper), Enchants.UNBREAKING) > 0,
            "Unbreaking must still roll while the switch is off");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disabledEnchantmentsIgnoreWeight(TestContext helper) {
        ETTestHelper.setConfig(Map.of("enchant_weights_enabled", "true", "weight_sharpness", "100",
            "disable_enchantments_enabled", "true", "disable_enchantments", "sharpness", "capmod_enabled", "false"));

        helper.assertTrue(count(tableRolls(helper), Enchants.SHARPNESS) == 0,
            "a disabled enchantment must never roll however high its weight is");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void zeroWeightStillComesFromEvenLoot(TestContext helper) {
        ETTestHelper.setConfig(Map.of("enchant_weights_enabled", "true", "weight_unbreaking", "0",
            "disable_enchantments_enabled", "false", "capmod_enabled", "false"));
        LootContextParameterSet parameters = new LootContextParameterSet.Builder(helper.getWorld())
            .build(LootContextTypes.EMPTY);
        LootFunction function = EnchantRandomlyLootFunction.create().build();
        int unbreaking = 0;
        for (int seed = 0; seed < ROLLS; seed++) {
            LootContext context = new LootContext.Builder(parameters).random(seed).build(Optional.empty());
            ItemStack result = function.apply(new ItemStack(Items.DIAMOND_SWORD), context);
            if (EnchantmentHelper.getLevel(Enchants.UNBREAKING, result) > 0)
                unbreaking++;
        }

        helper.assertTrue(unbreaking > 0, "weight 0 must not keep Unbreaking out of loot that picks evenly");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void everyWeightKeyChangesItsOwnEnchantment(TestContext helper) {
        Map<String, Integer> weights = ETTestHelper.numberedKeys("weight_", 11);
        Map<String, String> config = new HashMap<>(Map.of("enchant_weights_enabled", "true"));
        weights.forEach((id, weight) -> config.put("weight_" + id, String.valueOf(weight)));
        ETTestHelper.setConfig(config);

        weights.forEach((id, weight) -> {
            int actual = Enchants.of(id).value().getWeight();
            helper.assertTrue(actual == weight,
                "weight_" + id + "=" + weight + " must set that enchantment's weight (got " + actual + ")");
        });
        helper.complete();
    }
}
