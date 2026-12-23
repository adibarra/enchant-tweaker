package com.adibarra.enchanttweaker.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Blocks;
import net.minecraft.block.EnchantingTableBlock;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.EnchantmentScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;

public class CapmodTableLevelsGameTest implements ETGameTest {

    private static final BlockPos TABLE = new BlockPos(3, 1, 3);
    private static final int SEED_PROPERTY = 3;
    private static final int ROLLS = 200;

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void raisedSharpnessReachesNewCapFromTable(TestContext helper) {
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "capmod_table_levels", "true", "sharpness", "10",
            "disable_enchantments_enabled", "false"));
        int best = 0;
        for (ItemStack sword : enchantSwords(helper)) {
            int level = EnchantmentHelper.getLevel(Enchants.SHARPNESS, sword);
            helper.assertTrue(level <= 10, "A table roll must never pass the Sharpness cap of 10 (got " + level + ")");
            best = Math.max(best, level);
        }
        helper.assertTrue(best > 5, "Level 30 table rolls should reach Sharpness above V (best " + best + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tableOffKeepsVanillaLevels(TestContext helper) {
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "capmod_table_levels", "false", "sharpness", "10",
            "disable_enchantments_enabled", "false"));
        assertVanillaSharpness(helper, enchantSwords(helper), "with the table setting off");
        ETTestHelper.setConfig(Map.of("capmod_enabled", "false", "capmod_table_levels", "true"));
        assertVanillaSharpness(helper, enchantSwords(helper), "with level caps off");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void raisedLevelsScaleTheSameRoll(TestContext helper) {
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "capmod_table_levels", "false", "sharpness", "10",
            "disable_enchantments_enabled", "false"));
        List<ItemStack> vanilla = enchantSwords(helper);
        ETTestHelper.setConfigValue("capmod_table_levels", "true");
        List<ItemStack> raised = enchantSwords(helper);
        for (int seed = 0; seed < ROLLS; seed++) {
            ItemEnchantmentsComponent before = EnchantmentHelper.getEnchantments(vanilla.get(seed));
            ItemEnchantmentsComponent after = EnchantmentHelper.getEnchantments(raised.get(seed));
            helper.assertTrue(after.getEnchantments().equals(before.getEnchantments()),
                "Raised levels must keep the same enchantments for seed " + seed);
            for (RegistryEntry<Enchantment> entry : before.getEnchantments()) {
                RegistryEntry<Enchantment> enchantment = entry;
                int expected = before.getLevel(enchantment) * (enchantment == Enchants.SHARPNESS ? 2 : 1);
                helper.assertTrue(after.getLevel(enchantment) == expected,
                    "Seed " + seed + " should give " + Enchantment.getName(enchantment, expected).getString() + " (got "
                        + after.getLevel(enchantment) + ")");
            }
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void loweredCapKeepsTableRolls(TestContext helper) {
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "capmod_table_levels", "false", "sharpness", "3",
            "disable_enchantments_enabled", "false"));
        List<ItemStack> plain = enchantSwords(helper);
        ETTestHelper.setConfigValue("capmod_table_levels", "true");
        List<ItemStack> scaled = enchantSwords(helper);
        for (int seed = 0; seed < ROLLS; seed++) {
            helper.assertTrue(
                EnchantmentHelper.getEnchantments(scaled.get(seed))
                    .equals(EnchantmentHelper.getEnchantments(plain.get(seed))),
                "A lowered cap and unset caps must roll the same as without the setting for seed " + seed);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disabledEnchantmentNeverRolls(TestContext helper) {
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "capmod_table_levels", "true", "sharpness", "10",
            "disable_enchantments_enabled", "true", "disable_enchantments", "sharpness"));
        boolean sawSmite = false;
        for (ItemStack sword : enchantSwords(helper)) {
            helper.assertTrue(EnchantmentHelper.getLevel(Enchants.SHARPNESS, sword) == 0,
                "A disabled enchantment must never come from the table, even with a raised cap");
            sawSmite |= EnchantmentHelper.getLevel(Enchants.SMITE, sword) > 0;
        }
        helper.assertTrue(sawSmite, "Other sword enchantments should still come from the table");
        helper.complete();
    }

    /**
     * checks that no sword got sharpness above the vanilla maximum and that some
     * got sharpness at all
     */
    private static void assertVanillaSharpness(TestContext helper, List<ItemStack> swords, String when) {
        boolean sawSharpness = false;
        for (ItemStack sword : swords) {
            int level = EnchantmentHelper.getLevel(Enchants.SHARPNESS, sword);
            helper.assertTrue(level <= 5, "The table must keep vanilla Sharpness " + when + " (got " + level + ")");
            sawSharpness |= level > 0;
        }
        helper.assertTrue(sawSharpness, "Level 30 rolls should give Sharpness sometimes " + when);
    }

    /**
     * enchants a fresh diamond sword at a fully powered table once for each seed
     * from 0 and returns the swords in seed order, checking that each shown hint
     * matches the enchantment it gave
     */
    private static List<ItemStack> enchantSwords(TestContext helper) {
        helper.setBlockState(TABLE, Blocks.ENCHANTING_TABLE.getDefaultState());
        for (BlockPos offset : EnchantingTableBlock.POWER_PROVIDER_OFFSETS) {
            if (offset.getY() == 0)
                helper.setBlockState(TABLE.add(offset), Blocks.BOOKSHELF.getDefaultState());
        }
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        EnchantmentScreenHandler handler = new EnchantmentScreenHandler(0, player.getInventory(),
            ScreenHandlerContext.create(helper.getWorld(), helper.getAbsolutePos(TABLE)));
        List<ItemStack> swords = new ArrayList<>();
        for (int seed = 0; seed < ROLLS; seed++) {
            handler.setProperty(SEED_PROPERTY, seed);
            handler.getSlot(0).setStack(new ItemStack(Items.DIAMOND_SWORD));
            helper.assertTrue(handler.enchantmentPower[2] == 30,
                "Sixteen bookshelves should offer a level 30 roll (got " + handler.enchantmentPower[2] + ")");
            RegistryEntry<Enchantment> hinted = Enchants.registry().getIndexedEntries().get(handler.enchantmentId[2]);
            int hintedLevel = handler.enchantmentLevel[2];
            helper.assertTrue(hinted != null, "The level 30 option should show a hint for seed " + seed);
            helper.assertTrue(handler.onButtonClick(player, 2), "The level 30 option should enchant the sword");
            ItemStack sword = handler.getSlot(0).getStack();
            helper.assertTrue(EnchantmentHelper.getLevel(hinted, sword) == hintedLevel,
                "The table hint must show the level it gives for seed " + seed);
            swords.add(sword);
        }
        return swords;
    }
}
