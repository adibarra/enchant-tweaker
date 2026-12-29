package com.adibarra.enchanttweaker.test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

public class EnchantWeightsGameTest implements ETGameTest {
    private static final int ROLLS = 200;

    /** seeded level 30 enchanting table rolls on a diamond sword */
    private static List<List<EnchantmentInstance>> tableRolls(GameTestHelper helper) {
        List<List<EnchantmentInstance>> rolls = new ArrayList<>();
        for (int seed = 0; seed < ROLLS; seed++)
            rolls.add(EnchantmentHelper.selectEnchantment(RandomSource.create(seed), new ItemStack(Items.DIAMOND_SWORD),
                30, Enchants.registry().get(EnchantmentTags.IN_ENCHANTING_TABLE).orElseThrow().stream()));
        return rolls;
    }

    /** the rolls as enchantment ids and levels, so two runs can be compared */
    private static List<List<String>> describe(List<List<EnchantmentInstance>> rolls) {
        return rolls.stream().map(
            roll -> roll.stream().map(entry -> entry.enchantment().getRegisteredName() + " " + entry.level()).toList())
            .toList();
    }

    /** how many rolls include the enchantment */
    private static long count(List<List<EnchantmentInstance>> rolls, Holder<Enchantment> enchantment) {
        return rolls.stream().filter(roll -> ETTestHelper.containsEnchant(roll, enchantment)).count();
    }

    @GameTest
    public void weightsChangeTableRolls(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("enchant_weights_enabled", "false", "disable_enchantments_enabled", "false",
            "capmod_enabled", "false"));
        List<List<EnchantmentInstance>> vanilla = tableRolls(helper);
        ETTestHelper
            .setConfig(Map.of("enchant_weights_enabled", "true", "weight_unbreaking", "0", "weight_sharpness", "100"));
        List<List<EnchantmentInstance>> weighted = tableRolls(helper);

        ETTestHelper.assertTrue(helper, count(vanilla, Enchants.UNBREAKING) > 0,
            "vanilla rolls on a diamond sword must include Unbreaking sometimes");
        ETTestHelper.assertTrue(helper, count(weighted, Enchants.UNBREAKING) == 0,
            "weight 0 must keep Unbreaking out of every table roll");
        ETTestHelper.assertTrue(helper,
            count(weighted, Enchants.SHARPNESS) >= count(vanilla, Enchants.SHARPNESS) * 3 / 2,
            "weight 100 must make Sharpness far more common than vanilla, got " + count(weighted, Enchants.SHARPNESS)
                + " against " + count(vanilla, Enchants.SHARPNESS));
        helper.succeed();
    }

    @GameTest
    public void minusOneKeepsVanillaWeight(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("enchant_weights_enabled", "false", "disable_enchantments_enabled", "false",
            "capmod_enabled", "false"));
        List<List<String>> vanilla = describe(tableRolls(helper));
        ETTestHelper
            .setConfig(Map.of("enchant_weights_enabled", "true", "weight_unbreaking", "-1", "weight_sharpness", "-1"));

        ETTestHelper.assertTrue(helper,
            Enchants.SHARPNESS.value().getWeight() == 10 && Enchants.UNBREAKING.value().getWeight() == 5,
            "-1 must keep the vanilla weights of 10 and 5");
        ETTestHelper.assertTrue(helper, describe(tableRolls(helper)).equals(vanilla),
            "-1 must give the same seeded rolls as vanilla");
        helper.succeed();
    }

    @GameTest
    public void switchOffKeepsVanillaWeight(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("enchant_weights_enabled", "false", "weight_unbreaking", "0", "weight_sharpness",
            "100", "disable_enchantments_enabled", "false", "capmod_enabled", "false"));

        ETTestHelper.assertTrue(helper,
            Enchants.SHARPNESS.value().getWeight() == 10 && Enchants.UNBREAKING.value().getWeight() == 5,
            "saved weights must not apply while the switch is off");
        ETTestHelper.assertTrue(helper, count(tableRolls(helper), Enchants.UNBREAKING) > 0,
            "Unbreaking must still roll while the switch is off");
        helper.succeed();
    }

    @GameTest
    public void disabledEnchantmentsIgnoreWeight(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("enchant_weights_enabled", "true", "weight_sharpness", "100",
            "disable_enchantments_enabled", "true", "disable_enchantments", "sharpness", "capmod_enabled", "false"));

        ETTestHelper.assertTrue(helper, count(tableRolls(helper), Enchants.SHARPNESS) == 0,
            "a disabled enchantment must never roll however high its weight is");
        helper.succeed();
    }

    @GameTest
    public void zeroWeightStillComesFromEvenLoot(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("enchant_weights_enabled", "true", "weight_unbreaking", "0",
            "disable_enchantments_enabled", "false", "capmod_enabled", "false"));
        LootParams parameters = new LootParams.Builder(helper.getLevel()).create(LootContextParamSets.EMPTY);
        LootItemFunction function = EnchantRandomlyFunction.randomEnchantment().build();
        int unbreaking = 0;
        for (int seed = 0; seed < ROLLS; seed++) {
            LootContext context = new LootContext.Builder(parameters).withOptionalRandomSeed(seed)
                .create(Optional.empty());
            ItemStack result = function.apply(new ItemStack(Items.DIAMOND_SWORD), context);
            if (EnchantmentHelper.getItemEnchantmentLevel(Enchants.UNBREAKING, result) > 0)
                unbreaking++;
        }

        ETTestHelper.assertTrue(helper, unbreaking > 0,
            "weight 0 must not keep Unbreaking out of loot that picks evenly");
        helper.succeed();
    }

    @GameTest
    public void everyWeightKeyChangesItsOwnEnchantment(GameTestHelper helper) {
        Map<String, Integer> weights = ETTestHelper.numberedKeys("weight_", 11);
        Map<String, String> config = new HashMap<>(Map.of("enchant_weights_enabled", "true"));
        weights.forEach((id, weight) -> config.put("weight_" + id, String.valueOf(weight)));
        ETTestHelper.setConfig(config);

        weights.forEach((id, weight) -> {
            int actual = Enchants.of(id).value().getWeight();
            ETTestHelper.assertTrue(helper, actual == weight,
                "weight_" + id + "=" + weight + " must set that enchantment's weight (got " + actual + ")");
        });
        helper.succeed();
    }
}
