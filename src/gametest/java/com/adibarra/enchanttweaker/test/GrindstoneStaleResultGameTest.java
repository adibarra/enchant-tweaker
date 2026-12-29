package com.adibarra.enchanttweaker.test;

import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.GrindstoneDisenchantAccess;

public class GrindstoneStaleResultGameTest implements ETGameTest {

    @GameTest
    public void grindstoneStalePickupPreservesItemsAndExperience(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_keep_item", "true"));
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.experienceLevel = 7;
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory(),
            ContainerLevelAccess.create(helper.getLevel(), pos));
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        ItemStack original = sword.copy();
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK), sword);
        ETTestHelper.assertFalse(helper, ETTestHelper.resultStack(handler).isEmpty(),
            "Disenchanting should prepare an enchanted book");
        AABB search = new AABB(pos).inflate(8);
        int orbCount = helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, search, orb -> true).size();

        ETTestHelper.setFeature("grindstone_disenchant", false);
        handler.clicked(GrindstoneMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
        ETTestHelper.assertTrue(helper, handler.getCarried().isEmpty() && ETTestHelper.resultStack(handler).isEmpty(),
            "A stale pickup must clear the preview without granting the previously prepared book");
        ETTestHelper.assertTrue(helper,
            handler.getSlot(0).getItem().is(Items.BOOK) && handler.getSlot(0).getItem().getCount() == 1
                && ItemStack.matches(original, handler.getSlot(1).getItem()),
            "Disabling an open operation must preserve the book and the enchanted input");
        ETTestHelper.assertTrue(helper, player.getInventory().isEmpty() && player.experienceLevel == 7,
            "The rejected operation must not change inventory or player experience");
        ETTestHelper.assertTrue(helper,
            helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, search, orb -> true).size() == orbCount,
            "The rejected operation must not run vanilla grindstone experience rewards");

        ETTestHelper.setFeature("grindstone_disenchant", true);
        ((GrindstoneDisenchantAccess) handler).enchanttweaker$refreshResult();
        handler.clicked(GrindstoneMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
        ETTestHelper.assertTrue(helper,
            handler.getCarried().is(Items.ENCHANTED_BOOK)
                && EnchantmentHelper.getEnchantmentsForCrafting(handler.getCarried()).getLevel(Enchants.SHARPNESS) == 3,
            "Re-enabling and refreshing should make the original inputs usable without reinsertion");
        ItemStack returned = ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD);
        ETTestHelper.assertTrue(helper,
            player.getInventory().countItem(Items.DIAMOND_SWORD) == 1
                && EnchantmentHelper.getEnchantmentsForCrafting(returned).isEmpty()
                && handler.getSlot(0).getItem().isEmpty() && handler.getSlot(1).getItem().isEmpty(),
            "The accepted operation must return one stripped item and consume each input exactly once");
        ETTestHelper.assertTrue(helper,
            helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, search, orb -> true).size() == orbCount,
            "The accepted book extraction must not duplicate enchantments as experience");
        helper.succeed();
    }

    @GameTest
    public void grindstoneCosmeticPublicationDuringPickupCommitsInputs(GameTestHelper helper) {
        cosmeticPublicationDuringTransfer(helper, ContainerInput.PICKUP);
    }

    @GameTest
    public void grindstoneCosmeticPublicationDuringQuickMoveCommitsInputs(GameTestHelper helper) {
        cosmeticPublicationDuringTransfer(helper, ContainerInput.QUICK_MOVE);
    }

    private static void cosmeticPublicationDuringTransfer(GameTestHelper helper, ContainerInput action) {
        ETTestHelper.setConfig(Map.of("mod_enabled", "true", "shiny_name", "false", "grindstone_disenchant", "true",
            "grindstone_disenchant_keep_item", "true"));
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        player.experienceLevel = 7;
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory(),
            ContainerLevelAccess.create(helper.getLevel(), pos)) {
            @Override
            public void setCarried(ItemStack stack) {
                super.setCarried(stack);
                if (!stack.isEmpty())
                    ETTestHelper.setFeature("shiny_name", true);
            }

            @Override
            protected boolean moveItemStackTo(ItemStack stack, int start, int end, boolean fromLast) {
                boolean transferred = super.moveItemStackTo(stack, start, end, fromLast);
                if (transferred)
                    ETTestHelper.setFeature("shiny_name", true);
                return transferred;
            }
        };
        ItemStack expectedSword = new ItemStack(Items.DIAMOND_SWORD);
        expectedSword.setDamageValue(100);
        expectedSword.enchant(Enchants.VANISHING_CURSE, 1);
        expectedSword.remove(DataComponents.REPAIR_COST);
        ItemStack sword = expectedSword.copy();
        sword.enchant(Enchants.SHARPNESS, 3);
        sword.set(DataComponents.REPAIR_COST, 7);
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK), sword);
        ItemStack expectedBook = ETTestHelper.resultStack(handler).copy();
        ETTestHelper.assertTrue(helper,
            expectedBook.is(Items.ENCHANTED_BOOK)
                && EnchantmentHelper.getEnchantmentsForCrafting(expectedBook).getLevel(Enchants.SHARPNESS) == 3,
            "The extraction must prepare the input's Sharpness enchantment");
        AABB search = new AABB(pos).inflate(8);
        int orbCount = helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, search, orb -> true).size();
        long revision = ETConfig.revision();
        long gameplayRevision = ETConfig.gameplayRevision();

        handler.clicked(GrindstoneMenu.RESULT_SLOT, 0, action, player);

        ETTestHelper.assertTrue(helper,
            "true".equals(ETConfig.savedValues().get("shiny_name")) && ETConfig.revision() > revision
                && ETConfig.gameplayRevision() == gameplayRevision,
            "The transfer must publish a cosmetic change without changing gameplay rules");
        boolean quickMove = action == ContainerInput.QUICK_MOVE;
        ItemStack delivered = quickMove
            ? ETTestHelper.findInInventory(player, Items.ENCHANTED_BOOK)
            : handler.getCarried();
        ETTestHelper.assertTrue(helper, ItemStack.matches(expectedBook, delivered),
            "The admitted extraction must deliver its complete book to the actual transfer destination");
        ETTestHelper.assertTrue(helper,
            player.getInventory().countItem(Items.ENCHANTED_BOOK) == (quickMove ? 1 : 0)
                && (!quickMove || handler.getCarried().isEmpty()),
            "The extraction must deliver one book, not one to each destination");
        ETTestHelper.assertTrue(helper,
            player.getInventory().countItem(Items.DIAMOND_SWORD) == 1
                && ItemStack.matches(expectedSword, ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD))
                && player.getInventory().countItem(Items.BOOK) == 0,
            "The committed extraction must return exactly the stripped source, retaining its damage and curse");
        ETTestHelper.assertTrue(helper,
            handler.getSlot(0).getItem().isEmpty() && handler.getSlot(1).getItem().isEmpty()
                && ETTestHelper.resultStack(handler).isEmpty(),
            "A cosmetic publication after admission must not leave reusable inputs or another output");
        ETTestHelper.assertTrue(helper,
            player.experienceLevel == 7
                && helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, search, orb -> true).size() == orbCount,
            "Book extraction must neither charge experience nor duplicate extracted enchantments as XP orbs");
        helper.succeed();
    }

    @GameTest
    public void grindstoneStaleDisableRejectsQuickMove(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true"));
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        ItemStack original = sword.copy();
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK), sword);

        ETTestHelper.setFeature("grindstone_disenchant", false);
        ETTestHelper.assertTrue(helper, handler.quickMoveStack(player, GrindstoneMenu.RESULT_SLOT).isEmpty(),
            "Disabling extraction must reject the still-stale output before a quick transfer");
        ETTestHelper.assertTrue(helper, ETTestHelper.resultStack(handler).isEmpty(),
            "Rejecting the stale quick move must refresh and clear the disabled extraction preview");
        ETTestHelper.assertTrue(helper, player.getInventory().isEmpty() && handler.getCarried().isEmpty(),
            "Preview invalidation must not grant an item through either output destination");
        ETTestHelper.assertTrue(helper,
            handler.getSlot(0).getItem().is(Items.BOOK) && handler.getSlot(0).getItem().getCount() == 1
                && ItemStack.matches(original, handler.getSlot(1).getItem()),
            "Rejecting a stale quick move must leave both inputs untouched");
        helper.succeed();
    }

    @GameTest
    public void grindstoneKeepItemChangeRejectsStaleQuickMove(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_keep_item", "false"));
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
        GrindstoneMenu handler = new GrindstoneMenu(0, player.getInventory());
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        ItemStack original = sword.copy();
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK), sword);

        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ETTestHelper.assertTrue(helper, handler.quickMoveStack(player, GrindstoneMenu.RESULT_SLOT).isEmpty(),
            "Changing item retention must reject the stale quick move before transferring any output");
        ETTestHelper.assertTrue(helper,
            player.getInventory().isEmpty() && ItemStack.matches(original, handler.getSlot(1).getItem())
                && handler.getSlot(0).getItem().getCount() == 1,
            "A stale operation must not consume either input or grant a free output");

        ETTestHelper.assertTrue(helper,
            handler.quickMoveStack(player, GrindstoneMenu.RESULT_SLOT).is(Items.ENCHANTED_BOOK),
            "A new quick move should use the refreshed retention policy");
        ETTestHelper.assertTrue(helper,
            player.getInventory().countItem(Items.ENCHANTED_BOOK) == 1
                && player.getInventory().countItem(Items.DIAMOND_SWORD) == 1
                && EnchantmentHelper
                    .getEnchantmentsForCrafting(ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD)).isEmpty(),
            "The accepted operation must deliver exactly one book and preserve its now-retained source item");
        ETTestHelper.assertTrue(helper,
            handler.getSlot(0).getItem().isEmpty() && handler.getSlot(1).getItem().isEmpty(),
            "The accepted operation must consume each input once");
        helper.succeed();
    }
}
