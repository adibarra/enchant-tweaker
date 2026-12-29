package com.adibarra.enchanttweaker.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;

public class CapmodTableLevelsGameTest implements ETGameTest {

    private static final BlockPos TABLE = new BlockPos(3, 1, 3);
    private static final int SEED_PROPERTY = 3;
    private static final int ROLLS = 200;

    @GameTest
    public void raisedSharpnessReachesNewCapFromTable(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "capmod_table_levels", "true", "sharpness", "10",
            "disable_enchantments_enabled", "false"));
        int best = 0;
        for (ItemStack sword : enchantSwords(helper)) {
            int level = EnchantmentHelper.getItemEnchantmentLevel(Enchants.SHARPNESS, sword);
            ETTestHelper.assertTrue(helper, level <= 10,
                "A table roll must never pass the Sharpness cap of 10 (got " + level + ")");
            best = Math.max(best, level);
        }
        ETTestHelper.assertTrue(helper, best > 5,
            "Level 30 table rolls should reach Sharpness above V (best " + best + ")");
        helper.succeed();
    }

    @GameTest
    public void tableOffKeepsVanillaLevels(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "capmod_table_levels", "false", "sharpness", "10",
            "disable_enchantments_enabled", "false"));
        assertVanillaSharpness(helper, enchantSwords(helper), "with the table setting off");
        ETTestHelper.setConfig(Map.of("capmod_enabled", "false", "capmod_table_levels", "true"));
        assertVanillaSharpness(helper, enchantSwords(helper), "with level caps off");
        helper.succeed();
    }

    @GameTest
    public void raisedLevelsScaleTheSameRoll(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "capmod_table_levels", "false", "sharpness", "10",
            "disable_enchantments_enabled", "false"));
        List<ItemStack> vanilla = enchantSwords(helper);
        ETTestHelper.setConfigValue("capmod_table_levels", "true");
        List<ItemStack> raised = enchantSwords(helper);
        for (int seed = 0; seed < ROLLS; seed++) {
            ItemEnchantments before = EnchantmentHelper.getEnchantmentsForCrafting(vanilla.get(seed));
            ItemEnchantments after = EnchantmentHelper.getEnchantmentsForCrafting(raised.get(seed));
            ETTestHelper.assertTrue(helper, after.keySet().equals(before.keySet()),
                "Raised levels must keep the same enchantments for seed " + seed);
            for (Holder<Enchantment> entry : before.keySet()) {
                Holder<Enchantment> enchantment = entry;
                int expected = before.getLevel(enchantment) * (enchantment == Enchants.SHARPNESS ? 2 : 1);
                ETTestHelper.assertTrue(helper, after.getLevel(enchantment) == expected,
                    "Seed " + seed + " should give " + Enchantment.getFullname(enchantment, expected).getString()
                        + " (got " + after.getLevel(enchantment) + ")");
            }
        }
        helper.succeed();
    }

    @GameTest
    public void loweredCapKeepsTableRolls(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "capmod_table_levels", "false", "sharpness", "3",
            "disable_enchantments_enabled", "false"));
        List<ItemStack> plain = enchantSwords(helper);
        ETTestHelper.setConfigValue("capmod_table_levels", "true");
        List<ItemStack> scaled = enchantSwords(helper);
        for (int seed = 0; seed < ROLLS; seed++) {
            ETTestHelper.assertTrue(helper,
                EnchantmentHelper.getEnchantmentsForCrafting(scaled.get(seed))
                    .equals(EnchantmentHelper.getEnchantmentsForCrafting(plain.get(seed))),
                "A lowered cap and unset caps must roll the same as without the setting for seed " + seed);
        }
        helper.succeed();
    }

    @GameTest
    public void disabledEnchantmentNeverRolls(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "capmod_table_levels", "true", "sharpness", "10",
            "disable_enchantments_enabled", "true", "disable_enchantments", "sharpness"));
        boolean sawSmite = false;
        for (ItemStack sword : enchantSwords(helper)) {
            ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.SHARPNESS, sword) == 0,
                "A disabled enchantment must never come from the table, even with a raised cap");
            sawSmite |= EnchantmentHelper.getItemEnchantmentLevel(Enchants.SMITE, sword) > 0;
        }
        ETTestHelper.assertTrue(helper, sawSmite, "Other sword enchantments should still come from the table");
        helper.succeed();
    }

    /**
     * checks that no sword got sharpness above the vanilla maximum and that some
     * got sharpness at all
     */
    private static void assertVanillaSharpness(GameTestHelper helper, List<ItemStack> swords, String when) {
        boolean sawSharpness = false;
        for (ItemStack sword : swords) {
            int level = EnchantmentHelper.getItemEnchantmentLevel(Enchants.SHARPNESS, sword);
            ETTestHelper.assertTrue(helper, level <= 5,
                "The table must keep vanilla Sharpness " + when + " (got " + level + ")");
            sawSharpness |= level > 0;
        }
        ETTestHelper.assertTrue(helper, sawSharpness, "Level 30 rolls should give Sharpness sometimes " + when);
    }

    /**
     * enchants a fresh diamond sword at a fully powered table once for each seed
     * from 0 and returns the swords in seed order, checking that each shown hint
     * matches the enchantment it gave
     */
    private static List<ItemStack> enchantSwords(GameTestHelper helper) {
        helper.setBlock(TABLE, Blocks.ENCHANTING_TABLE.defaultBlockState());
        for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
            if (offset.getY() == 0)
                helper.setBlock(TABLE.offset(offset), Blocks.BOOKSHELF.defaultBlockState());
        }
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        EnchantmentMenu handler = new EnchantmentMenu(0, player.getInventory(),
            ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(TABLE)));
        List<ItemStack> swords = new ArrayList<>();
        for (int seed = 0; seed < ROLLS; seed++) {
            handler.setData(SEED_PROPERTY, seed);
            handler.getSlot(0).setByPlayer(new ItemStack(Items.DIAMOND_SWORD));
            ETTestHelper.assertTrue(helper, handler.costs[2] == 30,
                "Sixteen bookshelves should offer a level 30 roll (got " + handler.costs[2] + ")");
            Holder<Enchantment> hinted = Enchants.registry().asHolderIdMap().byId(handler.enchantClue[2]);
            int hintedLevel = handler.levelClue[2];
            ETTestHelper.assertTrue(helper, hinted != null, "The level 30 option should show a hint for seed " + seed);
            ETTestHelper.assertTrue(helper, handler.clickMenuButton(player, 2),
                "The level 30 option should enchant the sword");
            ItemStack sword = handler.getSlot(0).getItem();
            ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(hinted, sword) == hintedLevel,
                "The table hint must show the level it gives for seed " + seed);
            swords.add(sword);
        }
        return swords;
    }
}
