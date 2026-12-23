package com.adibarra.enchanttweaker.test;

import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GrindstoneScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.GameMode;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.GrindstoneDisenchantAccess;

public class GrindstoneStaleResultGameTest implements ETGameTest {

    @GameTest
    public void grindstoneStalePickupPreservesItemsAndExperience(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_keep_item", "true"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.experienceLevel = 7;
        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory(),
            ScreenHandlerContext.create(helper.getWorld(), pos));
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        ItemStack original = sword.copy();
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK), sword);
        ETTestHelper.assertFalse(helper, ETTestHelper.resultStack(handler).isEmpty(),
            "Disenchanting should prepare an enchanted book");
        Box search = new Box(pos).expand(8);
        int orbCount = helper.getWorld().getEntitiesByClass(ExperienceOrbEntity.class, search, orb -> true).size();

        ETTestHelper.setFeature("grindstone_disenchant", false);
        handler.onSlotClick(GrindstoneScreenHandler.OUTPUT_ID, 0, SlotActionType.PICKUP, player);
        ETTestHelper.assertTrue(helper,
            handler.getCursorStack().isEmpty() && ETTestHelper.resultStack(handler).isEmpty(),
            "A stale pickup must clear the preview without granting the previously prepared book");
        ETTestHelper.assertTrue(helper,
            handler.getSlot(0).getStack().isOf(Items.BOOK) && handler.getSlot(0).getStack().getCount() == 1
                && ItemStack.areEqual(original, handler.getSlot(1).getStack()),
            "Disabling an open operation must preserve the book and the enchanted input");
        ETTestHelper.assertTrue(helper, player.getInventory().isEmpty() && player.experienceLevel == 7,
            "The rejected operation must not change inventory or player experience");
        ETTestHelper.assertTrue(helper,
            helper.getWorld().getEntitiesByClass(ExperienceOrbEntity.class, search, orb -> true).size() == orbCount,
            "The rejected operation must not run vanilla grindstone experience rewards");

        ETTestHelper.setFeature("grindstone_disenchant", true);
        ((GrindstoneDisenchantAccess) handler).enchanttweaker$refreshResult();
        handler.onSlotClick(GrindstoneScreenHandler.OUTPUT_ID, 0, SlotActionType.PICKUP, player);
        ETTestHelper.assertTrue(helper,
            handler.getCursorStack().isOf(Items.ENCHANTED_BOOK)
                && EnchantmentHelper.getEnchantments(handler.getCursorStack()).getLevel(Enchants.SHARPNESS) == 3,
            "Re-enabling and refreshing should make the original inputs usable without reinsertion");
        ItemStack returned = ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD);
        ETTestHelper.assertTrue(helper,
            player.getInventory().count(Items.DIAMOND_SWORD) == 1
                && EnchantmentHelper.getEnchantments(returned).isEmpty() && handler.getSlot(0).getStack().isEmpty()
                && handler.getSlot(1).getStack().isEmpty(),
            "The accepted operation must return one stripped item and consume each input exactly once");
        ETTestHelper.assertTrue(helper,
            helper.getWorld().getEntitiesByClass(ExperienceOrbEntity.class, search, orb -> true).size() == orbCount,
            "The accepted book extraction must not duplicate enchantments as experience");
        helper.complete();
    }

    @GameTest
    public void grindstoneCosmeticPublicationDuringPickupCommitsInputs(TestContext helper) {
        cosmeticPublicationDuringTransfer(helper, SlotActionType.PICKUP);
    }

    @GameTest
    public void grindstoneCosmeticPublicationDuringQuickMoveCommitsInputs(TestContext helper) {
        cosmeticPublicationDuringTransfer(helper, SlotActionType.QUICK_MOVE);
    }

    private static void cosmeticPublicationDuringTransfer(TestContext helper, SlotActionType action) {
        ETTestHelper.setConfig(Map.of("mod_enabled", "true", "shiny_name", "false", "grindstone_disenchant", "true",
            "grindstone_disenchant_keep_item", "true"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        player.experienceLevel = 7;
        BlockPos pos = helper.getAbsolutePos(new BlockPos(1, 2, 1));
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory(),
            ScreenHandlerContext.create(helper.getWorld(), pos)) {
            @Override
            public void setCursorStack(ItemStack stack) {
                super.setCursorStack(stack);
                if (!stack.isEmpty())
                    ETTestHelper.setFeature("shiny_name", true);
            }

            @Override
            protected boolean insertItem(ItemStack stack, int start, int end, boolean fromLast) {
                boolean transferred = super.insertItem(stack, start, end, fromLast);
                if (transferred)
                    ETTestHelper.setFeature("shiny_name", true);
                return transferred;
            }
        };
        ItemStack expectedSword = new ItemStack(Items.DIAMOND_SWORD);
        expectedSword.setDamage(100);
        expectedSword.addEnchantment(Enchants.VANISHING_CURSE, 1);
        expectedSword.remove(DataComponentTypes.REPAIR_COST);
        ItemStack sword = expectedSword.copy();
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        sword.set(DataComponentTypes.REPAIR_COST, 7);
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK), sword);
        ItemStack expectedBook = ETTestHelper.resultStack(handler).copy();
        ETTestHelper.assertTrue(helper,
            expectedBook.isOf(Items.ENCHANTED_BOOK)
                && EnchantmentHelper.getEnchantments(expectedBook).getLevel(Enchants.SHARPNESS) == 3,
            "The extraction must prepare the input's Sharpness enchantment");
        Box search = new Box(pos).expand(8);
        int orbCount = helper.getWorld().getEntitiesByClass(ExperienceOrbEntity.class, search, orb -> true).size();
        long revision = ETConfig.revision();
        long gameplayRevision = ETConfig.gameplayRevision();

        handler.onSlotClick(GrindstoneScreenHandler.OUTPUT_ID, 0, action, player);

        ETTestHelper.assertTrue(helper,
            "true".equals(ETConfig.savedValues().get("shiny_name")) && ETConfig.revision() > revision
                && ETConfig.gameplayRevision() == gameplayRevision,
            "The transfer must publish a cosmetic change without changing gameplay rules");
        boolean quickMove = action == SlotActionType.QUICK_MOVE;
        ItemStack delivered = quickMove
            ? ETTestHelper.findInInventory(player, Items.ENCHANTED_BOOK)
            : handler.getCursorStack();
        ETTestHelper.assertTrue(helper, ItemStack.areEqual(expectedBook, delivered),
            "The admitted extraction must deliver its complete book to the actual transfer destination");
        ETTestHelper.assertTrue(helper,
            player.getInventory().count(Items.ENCHANTED_BOOK) == (quickMove ? 1 : 0)
                && (!quickMove || handler.getCursorStack().isEmpty()),
            "The extraction must deliver one book, not one to each destination");
        ETTestHelper.assertTrue(helper,
            player.getInventory().count(Items.DIAMOND_SWORD) == 1
                && ItemStack.areEqual(expectedSword, ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD))
                && player.getInventory().count(Items.BOOK) == 0,
            "The committed extraction must return exactly the stripped source, retaining its damage and curse");
        ETTestHelper.assertTrue(helper,
            handler.getSlot(0).getStack().isEmpty() && handler.getSlot(1).getStack().isEmpty()
                && ETTestHelper.resultStack(handler).isEmpty(),
            "A cosmetic publication after admission must not leave reusable inputs or another output");
        ETTestHelper.assertTrue(helper, player.experienceLevel == 7
            && helper.getWorld().getEntitiesByClass(ExperienceOrbEntity.class, search, orb -> true).size() == orbCount,
            "Book extraction must neither charge experience nor duplicate extracted enchantments as XP orbs");
        helper.complete();
    }

    @GameTest
    public void grindstoneStaleDisableRejectsQuickMove(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        ItemStack original = sword.copy();
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK), sword);

        ETTestHelper.setFeature("grindstone_disenchant", false);
        ETTestHelper.assertTrue(helper, handler.quickMove(player, GrindstoneScreenHandler.OUTPUT_ID).isEmpty(),
            "Disabling extraction must reject the still-stale output before a quick transfer");
        ETTestHelper.assertTrue(helper, ETTestHelper.resultStack(handler).isEmpty(),
            "Rejecting the stale quick move must refresh and clear the disabled extraction preview");
        ETTestHelper.assertTrue(helper, player.getInventory().isEmpty() && handler.getCursorStack().isEmpty(),
            "Preview invalidation must not grant an item through either output destination");
        ETTestHelper.assertTrue(helper,
            handler.getSlot(0).getStack().isOf(Items.BOOK) && handler.getSlot(0).getStack().getCount() == 1
                && ItemStack.areEqual(original, handler.getSlot(1).getStack()),
            "Rejecting a stale quick move must leave both inputs untouched");
        helper.complete();
    }

    @GameTest
    public void grindstoneKeepItemChangeRejectsStaleQuickMove(TestContext helper) {
        ETTestHelper.setConfig(Map.of("grindstone_disenchant", "true", "grindstone_disenchant_keep_item", "false"));
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
        GrindstoneScreenHandler handler = new GrindstoneScreenHandler(0, player.getInventory());
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        ItemStack original = sword.copy();
        ETTestHelper.placeAndUpdate(handler, new ItemStack(Items.BOOK), sword);

        ETTestHelper.setConfigValue("grindstone_disenchant_keep_item", "true");
        ETTestHelper.assertTrue(helper, handler.quickMove(player, GrindstoneScreenHandler.OUTPUT_ID).isEmpty(),
            "Changing item retention must reject the stale quick move before transferring any output");
        ETTestHelper.assertTrue(helper,
            player.getInventory().isEmpty() && ItemStack.areEqual(original, handler.getSlot(1).getStack())
                && handler.getSlot(0).getStack().getCount() == 1,
            "A stale operation must not consume either input or grant a free output");

        ETTestHelper.assertTrue(helper,
            handler.quickMove(player, GrindstoneScreenHandler.OUTPUT_ID).isOf(Items.ENCHANTED_BOOK),
            "A new quick move should use the refreshed retention policy");
        ETTestHelper.assertTrue(helper,
            player.getInventory().count(Items.ENCHANTED_BOOK) == 1
                && player.getInventory().count(Items.DIAMOND_SWORD) == 1
                && EnchantmentHelper.getEnchantments(ETTestHelper.findInInventory(player, Items.DIAMOND_SWORD))
                    .isEmpty(),
            "The accepted operation must deliver exactly one book and preserve its now-retained source item");
        ETTestHelper.assertTrue(helper,
            handler.getSlot(0).getStack().isEmpty() && handler.getSlot(1).getStack().isEmpty(),
            "The accepted operation must consume each input once");
        helper.complete();
    }
}
