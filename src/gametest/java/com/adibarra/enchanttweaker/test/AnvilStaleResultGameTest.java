package com.adibarra.enchanttweaker.test;

import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

import com.adibarra.enchanttweaker.ETConfig;

public class AnvilStaleResultGameTest implements ETGameTest {

    @GameTest
    public void anvilStalePickupPreservesInputsAndExperience(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("cheap_names", "true", "prior_work_free", "false", "prior_work_cheaper", "false",
            "not_too_expensive", "false"));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.experienceLevel = 1;
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponents.REPAIR_COST, 10);
        ItemStack original = sword.copy();
        AnvilMenu handler = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, ItemStack.EMPTY);
        handler.setItemName("Updated Sword");
        ETTestHelper.assertTrue(helper, handler.getCost() == 1, "The initial rename should be affordable");

        ETTestHelper.setFeature("cheap_names", false);
        handler.clicked(AnvilMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
        ETTestHelper.assertTrue(helper, handler.getCarried().isEmpty(), "A stale pickup must not grant the old output");
        ETTestHelper.assertTrue(helper, ItemStack.matches(original, handler.getSlot(AnvilMenu.INPUT_SLOT).getItem()),
            "Rejecting the stale operation must preserve the entire input stack");
        ETTestHelper.assertTrue(helper, player.experienceLevel == 1,
            "Rejecting the stale operation must not charge experience");
        ETTestHelper.assertTrue(helper, handler.getCost() == 11,
            "The refreshed preview must use the current rename cost");

        player.experienceLevel = 20;
        handler.clicked(AnvilMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
        ETTestHelper.assertTrue(helper,
            handler.getCarried().is(Items.DIAMOND_SWORD)
                && "Updated Sword".equals(handler.getCarried().getHoverName().getString()),
            "A fresh affordable pickup should deliver exactly the requested renamed sword");
        ETTestHelper.assertTrue(helper, handler.getSlot(AnvilMenu.INPUT_SLOT).getItem().isEmpty(),
            "The accepted rename should consume its input once");
        ETTestHelper.assertTrue(helper, player.experienceLevel == 9,
            "The accepted rename should charge the new eleven-level cost");
        helper.succeed();
    }

    @GameTest
    public void anvilStaleTooExpensiveQuickMovePreservesInputsAndExperience(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("not_too_expensive", "true", "nte_max_cost", Integer.toString(Integer.MAX_VALUE),
            "prior_work_free", "false", "prior_work_cheaper", "false", "cheap_names", "false"));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.experienceLevel = 100;
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(100);
        sword.set(DataComponents.REPAIR_COST, 50);
        ItemStack original = sword.copy();
        AnvilMenu handler = new AnvilMenu(0, player.getInventory());
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND, 3));
        handler.createResult();
        int cost = handler.getCost();
        ETTestHelper.assertFalse(helper, handler.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(),
            "The enabled feature should prepare the high-cost repair");

        ETTestHelper.setFeature("not_too_expensive", false);
        ETTestHelper.assertTrue(helper, handler.quickMoveStack(player, AnvilMenu.RESULT_SLOT).isEmpty(),
            "Disabling the feature must reject the still-stale output before a quick transfer");
        ETTestHelper.assertTrue(helper, handler.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(),
            "The rejected stale quick move must refresh and clear the now-too-expensive result");
        ETTestHelper.assertTrue(helper,
            ItemStack.matches(original, handler.getSlot(AnvilMenu.INPUT_SLOT).getItem())
                && handler.getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem().getCount() == 3,
            "Preview invalidation must leave both repair inputs untouched");
        ETTestHelper.assertTrue(helper, player.experienceLevel == 100 && player.getInventory().isEmpty(),
            "The rejected quick move must neither grant items nor charge experience");

        ETTestHelper.setFeature("not_too_expensive", true);
        handler.createResult();
        ItemStack taken = handler.quickMoveStack(player, AnvilMenu.RESULT_SLOT);
        ETTestHelper.assertTrue(helper, taken.is(Items.DIAMOND_SWORD) && taken.getDamageValue() == 0,
            "Re-enabling and refreshing should restore the repair without reinserting inputs");
        ETTestHelper.assertTrue(helper,
            player.getInventory().countItem(Items.DIAMOND_SWORD) == 1
                && handler.getSlot(AnvilMenu.INPUT_SLOT).getItem().isEmpty()
                && handler.getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem().getCount() == 2,
            "The accepted quick move must deliver one sword and consume exactly one repair material");
        ETTestHelper.assertTrue(helper, player.experienceLevel == 100 - cost,
            "The accepted quick move must charge exactly the refreshed operation's experience cost");
        helper.succeed();
    }

    @GameTest
    public void anvilCosmeticPublicationDuringPickupCommitsInputsAndExperience(GameTestHelper helper) {
        cosmeticPublicationDuringTransfer(helper, ContainerInput.PICKUP);
    }

    @GameTest
    public void anvilCosmeticPublicationDuringQuickMoveCommitsInputsAndExperience(GameTestHelper helper) {
        cosmeticPublicationDuringTransfer(helper, ContainerInput.QUICK_MOVE);
    }

    private static void cosmeticPublicationDuringTransfer(GameTestHelper helper, ContainerInput action) {
        ETTestHelper.setConfig(Map.of("mod_enabled", "true", "shiny_name", "false", "prior_work_free", "false",
            "prior_work_cheaper", "false", "not_too_expensive", "false"));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.experienceLevel = 20;
        AnvilMenu handler = new AnvilMenu(0, player.getInventory()) {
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
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(100);
        sword.set(DataComponents.REPAIR_COST, 10);
        ETTestHelper.setAnvilInputs(handler, sword, new ItemStack(Items.DIAMOND, 3));
        handler.createResult();
        ItemStack expected = handler.getSlot(AnvilMenu.RESULT_SLOT).getItem().copy();
        ETTestHelper.assertTrue(helper,
            expected.is(Items.DIAMOND_SWORD) && expected.getDamageValue() == 0 && handler.getCost() == 11,
            "The prepared repair must cost eleven levels and one diamond");
        long revision = ETConfig.revision();
        long gameplayRevision = ETConfig.gameplayRevision();

        handler.clicked(AnvilMenu.RESULT_SLOT, 0, action, player);

        ETTestHelper.assertTrue(helper,
            "true".equals(ETConfig.savedValues().get("shiny_name")) && ETConfig.revision() > revision
                && ETConfig.gameplayRevision() == gameplayRevision,
            "The transfer must publish a cosmetic change without changing gameplay rules");
        boolean quickMove = action == ContainerInput.QUICK_MOVE;
        ItemStack delivered = quickMove
            ? player.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.is(Items.DIAMOND_SWORD))
                .findFirst().orElse(ItemStack.EMPTY)
            : handler.getCarried();
        ETTestHelper.assertTrue(helper, ItemStack.matches(expected, delivered),
            "The admitted operation must deliver the complete repaired sword to its actual destination");
        ETTestHelper.assertTrue(helper,
            player.getInventory().countItem(Items.DIAMOND_SWORD) == (quickMove ? 1 : 0)
                && (!quickMove || handler.getCarried().isEmpty()),
            "The transfer must deliver exactly one sword, not one to each destination");
        ETTestHelper.assertTrue(helper,
            handler.getSlot(AnvilMenu.INPUT_SLOT).getItem().isEmpty()
                && handler.getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem().is(Items.DIAMOND)
                && handler.getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem().getCount() == 2
                && handler.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(),
            "A cosmetic publication after admission must not retain the source sword or consumed diamond");
        ETTestHelper.assertTrue(helper, player.experienceLevel == 9,
            "A transferred repair must still charge its eleven-level preview cost exactly once");
        helper.succeed();
    }
}
