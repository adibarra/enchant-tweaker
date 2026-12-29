package com.adibarra.enchanttweaker.test;

import java.util.HashMap;
import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.GameType;

public class TradeLimitsGameTest implements ETGameTest {

    @GameTest
    public void tradeLimitsMaxUsesEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "3");
        ItemStack book = ETTestHelper.enchantedBook(Enchants.SHARPNESS, 1);
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), book, 12, 1, 0.2f);
        offer.increaseUses();
        offer.increaseUses();
        offer.increaseUses();
        ETTestHelper.assertTrue(helper, offer.isOutOfStock(),
            "Enchantment trade should be disabled after 3 uses (max_uses=3)");
        helper.succeed();
    }

    @GameTest
    public void tradeLimitsPerEnchantOverride(GameTestHelper helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "-1");
        ETTestHelper.setConfigValue("trade_sharpness", "2");
        ItemStack book = ETTestHelper.enchantedBook(Enchants.SHARPNESS, 1);
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), book, 12, 1, 0.2f);
        offer.increaseUses();
        offer.increaseUses();
        ETTestHelper.assertTrue(helper, offer.isOutOfStock(),
            "Sharpness trade should be disabled after 2 uses (trade_sharpness=2)");
        helper.succeed();
    }

    @GameTest
    public void tradeLimitsDisabledEnchantment(GameTestHelper helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("trade_mending", "0");
        ItemStack book = ETTestHelper.enchantedBook(Enchants.MENDING, 1);
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), book, 12, 1, 0.2f);
        ETTestHelper.assertTrue(helper, offer.isOutOfStock(),
            "Mending trade should be disabled immediately when trade_mending=0");
        helper.succeed();
    }

    @GameTest
    public void tradeLimitsRestockEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_restock", "true");
        ItemStack book = ETTestHelper.enchantedBook(Enchants.SHARPNESS, 1);
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), book, 12, 1, 0.2f);
        offer.increaseUses();
        offer.increaseUses();
        offer.resetUses();
        ETTestHelper.assertTrue(helper, offer.getUses() == 0,
            "Enchantment trade should restock when enchant_trade_restock=true (uses=" + offer.getUses() + ")");
        helper.succeed();
    }

    @GameTest
    public void tradeLimitsRestockDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_restock", "false");
        ItemStack book = ETTestHelper.enchantedBook(Enchants.SHARPNESS, 1);
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), book, 12, 1, 0.2f);
        offer.increaseUses();
        offer.increaseUses();
        offer.resetUses();
        ETTestHelper.assertTrue(helper, offer.getUses() == 2,
            "Enchantment trade should NOT restock when enchant_trade_restock=false (uses=" + offer.getUses() + ")");
        helper.succeed();
    }

    @GameTest
    public void tradeLimitsNoRestockList(GameTestHelper helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_restock", "true");
        ETTestHelper.setConfigValue("enchant_trade_no_restock", "sharpness");
        ItemStack sharpBook = ETTestHelper.enchantedBook(Enchants.SHARPNESS, 1);
        MerchantOffer sharpOffer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), sharpBook, 12, 1, 0.2f);
        sharpOffer.increaseUses();
        sharpOffer.resetUses();
        ItemStack mendingBook = ETTestHelper.enchantedBook(Enchants.MENDING, 1);
        MerchantOffer mendingOffer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), mendingBook, 12, 1, 0.2f);
        mendingOffer.increaseUses();
        mendingOffer.resetUses();
        ETTestHelper.assertTrue(helper, sharpOffer.getUses() == 1,
            "Sharpness trade in no_restock list should NOT restock (uses=" + sharpOffer.getUses() + ")");
        ETTestHelper.assertTrue(helper, mendingOffer.getUses() == 0,
            "Mending trade NOT in no_restock list should restock (uses=" + mendingOffer.getUses() + ")");
        helper.succeed();
    }

    @GameTest
    public void tradeLimitsNonEnchantedUnaffected(GameTestHelper helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "1");
        ETTestHelper.setConfigValue("enchant_trade_restock", "false");
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(Items.WHEAT, 6), 12, 1,
            0.2f);
        offer.increaseUses();
        offer.increaseUses();
        offer.increaseUses();
        offer.resetUses();
        ETTestHelper.assertTrue(helper, offer.getUses() == 0,
            "Non-enchanted trade should still restock normally (uses=" + offer.getUses() + ")");
        ETTestHelper.assertFalse(helper, offer.isOutOfStock(),
            "Non-enchanted trade should not be affected by enchant_trade_max_uses");
        helper.succeed();
    }

    @GameTest
    public void tradeLimitsMostRestrictiveWins(GameTestHelper helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "-1");
        ETTestHelper.setConfigValue("trade_sharpness", "5");
        ETTestHelper.setConfigValue("trade_looting", "2");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 1);
        sword.enchant(Enchants.LOOTING, 1);
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), sword, 12, 1, 0.2f);
        offer.increaseUses();
        ETTestHelper.assertFalse(helper, offer.isOutOfStock(),
            "After 1 use the trade should still be enabled (min limit 2)");
        offer.increaseUses();
        ETTestHelper.assertTrue(helper, offer.isOutOfStock(),
            "After 2 uses the most-restrictive limit (min(5,2)=2) should disable the trade");
        helper.succeed();
    }

    @GameTest
    public void tradeLimitsGlobalFallbackParticipatesInMinimum(GameTestHelper helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "3");
        ETTestHelper.setConfigValue("trade_sharpness", "50");
        ETTestHelper.setConfigValue("trade_looting", "-1");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 1);
        sword.enchant(Enchants.LOOTING, 1);
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), sword, 12, 1, 0.2f);
        offer.increaseUses();
        offer.increaseUses();
        ETTestHelper.assertFalse(helper, offer.isOutOfStock(), "Global fallback should allow two uses");
        offer.increaseUses();
        ETTestHelper.assertTrue(helper, offer.isOutOfStock(), "Global fallback should cap the trade at three uses");
        helper.succeed();
    }

    @GameTest
    public void tradeLimitsMostRestrictiveZeroDisables(GameTestHelper helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "-1");
        ETTestHelper.setConfigValue("trade_sharpness", "5");
        ETTestHelper.setConfigValue("trade_looting", "0");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 1);
        sword.enchant(Enchants.LOOTING, 1);
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), sword, 12, 1, 0.2f);
        ETTestHelper.assertTrue(helper, offer.isOutOfStock(),
            "trade_looting=0 should disable the multi-enchant trade immediately");
        helper.succeed();
    }

    @GameTest
    public void tradeLimitsGlobalZeroDisablesAll(GameTestHelper helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "0");
        ItemStack book = ETTestHelper.enchantedBook(Enchants.SHARPNESS, 1);
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), book, 12, 1, 0.2f);
        ETTestHelper.assertTrue(helper, offer.isOutOfStock(),
            "enchant_trade_max_uses=0 should disable an enchant trade at 0 uses");
        helper.succeed();
    }

    @GameTest
    public void tradeLimitsOverridesVanillaMaxUses(GameTestHelper helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "-1");
        ETTestHelper.setConfigValue("trade_sharpness", "50");
        ItemStack book = ETTestHelper.enchantedBook(Enchants.SHARPNESS, 1);
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), book, 12, 1, 0.2f);
        for (int i = 0; i < 49; i++)
            offer.increaseUses();
        ETTestHelper.assertFalse(helper, offer.isOutOfStock(),
            "After 49 uses the trade should remain below the configured maxUses 50");
        offer.increaseUses();
        ETTestHelper.assertTrue(helper, offer.isOutOfStock(), "The trade should disable on its configured 50th use");
        helper.succeed();
    }

    @GameTest
    public void tradeLimitsUnderLimitEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "3");
        ItemStack book = ETTestHelper.enchantedBook(Enchants.SHARPNESS, 1);
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), book, 12, 1, 0.2f);
        offer.increaseUses();
        offer.increaseUses();
        ETTestHelper.assertFalse(helper, offer.isOutOfStock(), "2 uses under a limit of 3 should stay enabled");
        helper.succeed();
    }

    @GameTest
    public void tradeLimitsNoRestockListEdges(GameTestHelper helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_restock", "true");
        ETTestHelper.setConfigValue("enchant_trade_no_restock", " mending , sharpness ,, ");
        MerchantOffer mending = new MerchantOffer(new ItemCost(Items.EMERALD, 10),
            ETTestHelper.enchantedBook(Enchants.MENDING, 1), 12, 1, 0.2f);
        MerchantOffer sharpness = new MerchantOffer(new ItemCost(Items.EMERALD, 10),
            ETTestHelper.enchantedBook(Enchants.SHARPNESS, 1), 12, 1, 0.2f);
        MerchantOffer looting = new MerchantOffer(new ItemCost(Items.EMERALD, 10),
            ETTestHelper.enchantedBook(Enchants.LOOTING, 1), 12, 1, 0.2f);
        mending.increaseUses();
        mending.resetUses();
        sharpness.increaseUses();
        sharpness.resetUses();
        looting.increaseUses();
        looting.resetUses();
        ETTestHelper.assertTrue(helper, mending.getUses() == 1,
            "Mending is in the no-restock list (uses=" + mending.getUses() + ")");
        ETTestHelper.assertTrue(helper, sharpness.getUses() == 1,
            "Sharpness is in the no-restock list (uses=" + sharpness.getUses() + ")");
        ETTestHelper.assertTrue(helper, looting.getUses() == 0,
            "Looting is not listed and should restock (uses=" + looting.getUses() + ")");
        helper.succeed();
    }

    @GameTest
    public void tradeLimitsGarbagePerEnchant(GameTestHelper helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "-1");
        ItemStack book = ETTestHelper.enchantedBook(Enchants.SHARPNESS, 1);
        ETTestHelper.setConfigValue("trade_sharpness", "-5");
        MerchantOffer neg = new MerchantOffer(new ItemCost(Items.EMERALD, 10), book.copy(), 12, 1, 0.2f);
        neg.increaseUses();
        neg.increaseUses();
        neg.increaseUses();
        ETTestHelper.assertFalse(helper, neg.isOutOfStock(),
            "Negative per-enchant value should fall back to global (-1) -> not disabled");

        ETTestHelper.setConfigValue("trade_sharpness", "abc");
        MerchantOffer garbage = new MerchantOffer(new ItemCost(Items.EMERALD, 10), book.copy(), 12, 1, 0.2f);
        garbage.increaseUses();
        garbage.increaseUses();
        garbage.increaseUses();
        ETTestHelper.assertFalse(helper, garbage.isOutOfStock(),
            "Non-numeric per-enchant value should fall back to global (-1) -> not disabled");
        helper.succeed();
    }

    @GameTest
    public void tradeLimitsRealPurchasability(GameTestHelper helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack book = ETTestHelper.enchantedBook(Enchants.SHARPNESS, 1);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "0");
        MerchantContainer disabledInv = ETTestHelper.buildMerchantInventory(player, book.copy());
        disabledInv.updateSellItem();
        ETTestHelper.assertTrue(helper, disabledInv.getItem(2).isEmpty(),
            "A disabled enchant trade should leave the merchant output slot empty");

        ETTestHelper.setConfigValue("enchant_trade_max_uses", "3");
        MerchantContainer enabledInv = ETTestHelper.buildMerchantInventory(player, book.copy());
        enabledInv.updateSellItem();
        ETTestHelper.assertFalse(helper, enabledInv.getItem(2).isEmpty(),
            "An under-limit enchant trade should populate the merchant output slot");
        helper.succeed();
    }

    @GameTest
    public void tradeLimitsMasterSwitchGatesBothFacets(GameTestHelper helper) {
        ETTestHelper.setFeature("villager_trade_limits", false);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "1");
        ETTestHelper.setConfigValue("enchant_trade_restock", "false");
        ETTestHelper.setConfigValue("enchant_trade_no_restock", "sharpness");
        ItemStack book = ETTestHelper.enchantedBook(Enchants.SHARPNESS, 1);
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), book, 12, 1, 0.2f);
        offer.increaseUses();
        offer.increaseUses();
        ETTestHelper.assertFalse(helper, offer.isOutOfStock(),
            "Switch OFF: max_uses=1 must be ignored (trade still enabled after 2 uses)");
        offer.resetUses();
        ETTestHelper.assertTrue(helper, offer.getUses() == 0,
            "Switch OFF: restock=false and no_restock must be ignored (vanilla restock runs, uses=" + offer.getUses()
                + ")");
        helper.succeed();
    }

    @GameTest
    public void everyTradeKeyLimitsItsOwnEnchantment(GameTestHelper helper) {
        Map<String, Integer> limits = ETTestHelper.numberedKeys("trade_", 1);
        Map<String, String> config = new HashMap<>(
            Map.of("villager_trade_limits", "true", "enchant_trade_max_uses", "-1"));
        limits.forEach((id, limit) -> config.put("trade_" + id, String.valueOf(limit)));
        ETTestHelper.setConfig(config);

        limits.forEach((id, limit) -> {
            ItemStack book = ETTestHelper.enchantedBook(Enchants.of(id), 1);
            MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), book, 12, 1, 0.2f);
            int uses = 0;
            while (!offer.isOutOfStock() && uses <= limits.size()) {
                offer.increaseUses();
                uses++;
            }
            ETTestHelper.assertTrue(helper, uses == limit,
                "trade_" + id + "=" + limit + " must allow exactly that many trades (got " + uses + ")");
        });
        helper.succeed();
    }
}
