package com.adibarra.enchanttweaker.test;

import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

public class GrindstoneRemoveCursesGameTest implements ETGameTest {

    @GameTest
    public void disabledRemovalKeepsCursesAndCharges(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("grindstone_remove_curses", "false", "grindstone_curse_cost", "5"));
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.experienceLevel = 10;
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());
        ETTestHelper.placeAndUpdate(handler, cursedSword(), ItemStack.EMPTY);

        ItemEnchantments result = EnchantmentHelper.getEnchantmentsForCrafting(ETTestHelper.resultStack(handler));
        ETTestHelper.assertTrue(helper,
            result.getLevel(Enchants.BINDING_CURSE) == 1 && result.getLevel(Enchants.VANISHING_CURSE) == 1
                && result.getLevel(Enchants.SHARPNESS) == 0,
            "With curse removal off the grindstone must keep both curses and strip only Sharpness");
        ETTestHelper.pickupResult(helper, handler, player);
        ETTestHelper.assertTrue(helper, player.experienceLevel == 10, "Vanilla grinding must not charge levels");
        helper.succeed();
    }

    @GameTest
    public void removalChargesCostPerCurseAndSkipsExperience(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.experienceLevel = 12;
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory(),
            ContainerLevelAccess.create(helper.getLevel(), pos));
        ETTestHelper.placeAndUpdate(handler, cursedSword(), ItemStack.EMPTY);
        ETTestHelper.assertTrue(helper,
            ETTestHelper.resultStack(handler).is(Items.DIAMOND_SWORD)
                && EnchantmentHelper.getEnchantmentsForCrafting(ETTestHelper.resultStack(handler)).isEmpty(),
            "Curse removal must strip both curses along with Sharpness");
        AABB search = new AABB(pos).inflate(8);
        int orbCount = helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, search, orb -> true).size();

        ETTestHelper.pickupResult(helper, handler, player);
        ETTestHelper.assertTrue(helper, player.experienceLevel == 2,
            "Removing two curses at 5 levels each must cost 10 levels (left " + player.experienceLevel + ")");
        ETTestHelper.assertTrue(helper, handler.getSlot(0).getItem().isEmpty(),
            "Taking the result must consume the input");
        ETTestHelper.assertTrue(helper,
            helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, search, orb -> true).size() == orbCount,
            "A paid curse removal must not also drop grindstone XP");
        helper.succeed();
    }

    @GameTest
    public void removalRejectsPlayerWithoutEnoughLevels(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.experienceLevel = 9;
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());
        ItemStack sword = cursedSword();
        ItemStack original = sword.copy();
        ETTestHelper.placeAndUpdate(handler, sword, ItemStack.EMPTY);

        handler.clicked(GrindstoneMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
        handler.clicked(GrindstoneMenu.RESULT_SLOT, 0, ContainerInput.QUICK_MOVE, player);
        ETTestHelper.assertTrue(helper, handler.getCarried().isEmpty() && player.getInventory().isEmpty(),
            "Neither a click nor a quick move may take the result with 9 of 10 levels");
        ETTestHelper.assertTrue(helper,
            ItemStack.matches(original, handler.getSlot(0).getItem()) && !ETTestHelper.resultStack(handler).isEmpty()
                && player.experienceLevel == 9,
            "A refused removal must keep the input, the preview and the player's levels");

        player.experienceLevel = 10;
        ETTestHelper.pickupResult(helper, handler, player);
        ETTestHelper.assertTrue(helper, player.experienceLevel == 0, "Exactly enough levels must allow the removal");
        helper.succeed();
    }

    @GameTest
    public void creativeRemovalIsFree(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        player.experienceLevel = 3;
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());
        ETTestHelper.placeAndUpdate(handler, cursedSword(), ItemStack.EMPTY);

        ETTestHelper.pickupResult(helper, handler, player);
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getEnchantmentsForCrafting(handler.getCarried()).isEmpty(),
            "Creative players must get the curse-free item");
        ETTestHelper.assertTrue(helper, player.experienceLevel == 3, "Creative players must not pay for curse removal");
        helper.succeed();
    }

    @GameTest
    public void quickMoveChargesSameCost(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.experienceLevel = 12;
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());
        ETTestHelper.placeAndUpdate(handler, cursedSword(), ItemStack.EMPTY);

        handler.clicked(GrindstoneMenu.RESULT_SLOT, 0, ContainerInput.QUICK_MOVE, player);
        ItemStack moved = ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD);
        ETTestHelper.assertTrue(helper,
            player.getInventory().countItem(Items.DIAMOND_SWORD) == 1
                && EnchantmentHelper.getEnchantmentsForCrafting(moved).isEmpty(),
            "Quick move must deliver one curse-free sword");
        ETTestHelper.assertTrue(helper, player.experienceLevel == 2,
            "Quick move must charge the same 10 levels as a click (left " + player.experienceLevel + ")");
        ETTestHelper.assertTrue(helper, handler.getSlot(0).getItem().isEmpty(),
            "Quick move must consume the input once");
        helper.succeed();
    }

    @GameTest
    public void cursedBookBecomesPlainBook(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.experienceLevel = 5;
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());
        ETTestHelper.placeAndUpdate(handler, ETTestHelper.enchantedBook(Enchants.VANISHING_CURSE, 1), ItemStack.EMPTY);

        ETTestHelper.assertTrue(helper, ETTestHelper.resultStack(handler).is(Items.BOOK),
            "A book holding only a curse must grind into a plain book");
        ETTestHelper.pickupResult(helper, handler, player);
        ETTestHelper.assertTrue(helper, player.experienceLevel == 0, "Removing one curse must cost 5 levels");
        helper.succeed();
    }

    @GameTest
    public void disenchantToBookRemovesCursesFromKeptItem(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_keep_item", "true",
            "grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.experienceLevel = 11;
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK), cursedSword());

        ItemEnchantments book = EnchantmentHelper.getEnchantmentsForCrafting(ETTestHelper.resultStack(handler));
        ETTestHelper.assertTrue(helper,
            book.getLevel(Enchants.SHARPNESS) == 3 && ETTestHelper.enchantCount(ETTestHelper.resultStack(handler)) == 1,
            "The book must carry only Sharpness 3");
        ETTestHelper.pickupResult(helper, handler, player);
        ItemStack kept = ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD);
        ETTestHelper.assertTrue(helper, !kept.isEmpty() && EnchantmentHelper.getEnchantmentsForCrafting(kept).isEmpty(),
            "The kept sword must come back without its curses");
        ETTestHelper.assertTrue(helper, player.experienceLevel == 1,
            "Removing two curses while disenchanting must cost 10 levels (left " + player.experienceLevel + ")");
        ETTestHelper.assertTrue(helper,
            handler.getSlot(0).getItem().isEmpty() && handler.getSlot(1).getItem().isEmpty(),
            "Disenchanting must consume both inputs once");
        helper.succeed();
    }

    @GameTest
    public void disenchantWithoutKeptItemChargesNothing(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_keep_item", "false",
            "grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.experienceLevel = 4;
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK), cursedSword());

        ETTestHelper.pickupResult(helper, handler, player);
        ETTestHelper.assertTrue(helper,
            player.experienceLevel == 4 && player.getInventory().countItem(Items.DIAMOND_SWORD) == 0,
            "When the source is used up its curses are not removed, so nothing is charged");
        helper.succeed();
    }

    @GameTest
    public void costChangeRejectsStalePreview(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("grindstone_remove_curses", "true", "grindstone_curse_cost", "5"));
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.experienceLevel = 20;
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());
        ETTestHelper.placeAndUpdate(handler, cursedSword(), ItemStack.EMPTY);

        ETTestHelper.setConfigValue("grindstone_curse_cost", "8");
        handler.clicked(GrindstoneMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
        ETTestHelper.assertTrue(helper, handler.getCarried().isEmpty() && player.experienceLevel == 20,
            "A cost change must reject the open preview without charging");
        ETTestHelper.pickupResult(helper, handler, player);
        ETTestHelper.assertTrue(helper, player.experienceLevel == 4,
            "The next take must charge the new cost of 8 per curse (left " + player.experienceLevel + ")");
        helper.succeed();
    }

    /** builds a sword with Sharpness 3, Curse of Binding and Curse of Vanishing */
    private static ItemStack cursedSword() {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        sword.enchant(Enchants.BINDING_CURSE, 1);
        sword.enchant(Enchants.VANISHING_CURSE, 1);
        return sword;
    }
}
