package com.adibarra.enchanttweaker.test;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.village.MerchantInventory;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradedItem;
import net.minecraft.world.GameMode;

public class TradeLimitsGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tradeLimitsMaxUsesEnabled(TestContext helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "3");
        ItemStack book = ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 1);
        TradeOffer offer = new TradeOffer(new TradedItem(Items.EMERALD, 10), book, 12, 1, 0.2f);
        offer.use();
        offer.use();
        offer.use();
        helper.assertTrue(offer.isDisabled(), "Enchantment trade should be disabled after 3 uses (max_uses=3)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tradeLimitsPerEnchantOverride(TestContext helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "-1");
        ETTestHelper.setConfigValue("trade_sharpness", "2");
        ItemStack book = ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 1);
        TradeOffer offer = new TradeOffer(new TradedItem(Items.EMERALD, 10), book, 12, 1, 0.2f);
        offer.use();
        offer.use();
        helper.assertTrue(offer.isDisabled(), "Sharpness trade should be disabled after 2 uses (trade_sharpness=2)");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tradeLimitsDisabledEnchantment(TestContext helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("trade_mending", "0");
        ItemStack book = ETTestHelper.enchantedBook(Enchantments.MENDING, 1);
        TradeOffer offer = new TradeOffer(new TradedItem(Items.EMERALD, 10), book, 12, 1, 0.2f);
        helper.assertTrue(offer.isDisabled(), "Mending trade should be disabled immediately when trade_mending=0");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tradeLimitsRestockEnabled(TestContext helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_restock", "true");
        ItemStack book = ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 1);
        TradeOffer offer = new TradeOffer(new TradedItem(Items.EMERALD, 10), book, 12, 1, 0.2f);
        offer.use();
        offer.use();
        offer.resetUses();
        helper.assertTrue(offer.getUses() == 0,
            "Enchantment trade should restock when enchant_trade_restock=true (uses=" + offer.getUses() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tradeLimitsRestockDisabled(TestContext helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_restock", "false");
        ItemStack book = ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 1);
        TradeOffer offer = new TradeOffer(new TradedItem(Items.EMERALD, 10), book, 12, 1, 0.2f);
        offer.use();
        offer.use();
        offer.resetUses();
        helper.assertTrue(offer.getUses() == 2,
            "Enchantment trade should NOT restock when enchant_trade_restock=false (uses=" + offer.getUses() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tradeLimitsNoRestockList(TestContext helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_restock", "true");
        ETTestHelper.setConfigValue("enchant_trade_no_restock", "sharpness");
        ItemStack sharpBook = ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 1);
        TradeOffer sharpOffer = new TradeOffer(new TradedItem(Items.EMERALD, 10), sharpBook, 12, 1, 0.2f);
        sharpOffer.use();
        sharpOffer.resetUses();
        ItemStack mendingBook = ETTestHelper.enchantedBook(Enchantments.MENDING, 1);
        TradeOffer mendingOffer = new TradeOffer(new TradedItem(Items.EMERALD, 10), mendingBook, 12, 1, 0.2f);
        mendingOffer.use();
        mendingOffer.resetUses();
        helper.assertTrue(sharpOffer.getUses() == 1,
            "Sharpness trade in no_restock list should NOT restock (uses=" + sharpOffer.getUses() + ")");
        helper.assertTrue(mendingOffer.getUses() == 0,
            "Mending trade NOT in no_restock list should restock (uses=" + mendingOffer.getUses() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tradeLimitsNonEnchantedUnaffected(TestContext helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "1");
        ETTestHelper.setConfigValue("enchant_trade_restock", "false");
        TradeOffer offer = new TradeOffer(new TradedItem(Items.EMERALD, 1), new ItemStack(Items.WHEAT, 6), 12, 1, 0.2f);
        offer.use();
        offer.use();
        offer.use();
        offer.resetUses();
        helper.assertTrue(offer.getUses() == 0,
            "Non-enchanted trade should still restock normally (uses=" + offer.getUses() + ")");
        helper.assertFalse(offer.isDisabled(), "Non-enchanted trade should not be affected by enchant_trade_max_uses");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tradeLimitsMostRestrictiveWins(TestContext helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "-1");
        ETTestHelper.setConfigValue("trade_sharpness", "5");
        ETTestHelper.setConfigValue("trade_looting", "2");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 1);
        sword.addEnchantment(Enchantments.LOOTING, 1);
        TradeOffer offer = new TradeOffer(new TradedItem(Items.EMERALD, 10), sword, 12, 1, 0.2f);
        offer.use();
        helper.assertFalse(offer.isDisabled(), "After 1 use the trade should still be enabled (min limit 2)");
        offer.use();
        helper.assertTrue(offer.isDisabled(),
            "After 2 uses the most-restrictive limit (min(5,2)=2) should disable the trade");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tradeLimitsGlobalFallbackParticipatesInMinimum(TestContext helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "3");
        ETTestHelper.setConfigValue("trade_sharpness", "50");
        ETTestHelper.setConfigValue("trade_looting", "-1");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 1);
        sword.addEnchantment(Enchantments.LOOTING, 1);
        TradeOffer offer = new TradeOffer(new TradedItem(Items.EMERALD, 10), sword, 12, 1, 0.2f);
        offer.use();
        offer.use();
        helper.assertFalse(offer.isDisabled(), "Global fallback should allow two uses");
        offer.use();
        helper.assertTrue(offer.isDisabled(), "Global fallback should cap the trade at three uses");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tradeLimitsMostRestrictiveZeroDisables(TestContext helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "-1");
        ETTestHelper.setConfigValue("trade_sharpness", "5");
        ETTestHelper.setConfigValue("trade_looting", "0");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 1);
        sword.addEnchantment(Enchantments.LOOTING, 1);
        TradeOffer offer = new TradeOffer(new TradedItem(Items.EMERALD, 10), sword, 12, 1, 0.2f);
        helper.assertTrue(offer.isDisabled(), "trade_looting=0 should disable the multi-enchant trade immediately");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tradeLimitsGlobalZeroDisablesAll(TestContext helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "0");
        ItemStack book = ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 1);
        TradeOffer offer = new TradeOffer(new TradedItem(Items.EMERALD, 10), book, 12, 1, 0.2f);
        helper.assertTrue(offer.isDisabled(), "enchant_trade_max_uses=0 should disable an enchant trade at 0 uses");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tradeLimitsOverridesVanillaMaxUses(TestContext helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "-1");
        ETTestHelper.setConfigValue("trade_sharpness", "50");
        ItemStack book = ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 1);
        TradeOffer offer = new TradeOffer(new TradedItem(Items.EMERALD, 10), book, 12, 1, 0.2f);
        for (int i = 0; i < 49; i++)
            offer.use();
        helper.assertFalse(offer.isDisabled(), "After 49 uses the trade should remain below the configured maxUses 50");
        offer.use();
        helper.assertTrue(offer.isDisabled(), "The trade should disable on its configured 50th use");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tradeLimitsUnderLimitEnabled(TestContext helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "3");
        ItemStack book = ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 1);
        TradeOffer offer = new TradeOffer(new TradedItem(Items.EMERALD, 10), book, 12, 1, 0.2f);
        offer.use();
        offer.use();
        helper.assertFalse(offer.isDisabled(), "2 uses under a limit of 3 should stay enabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tradeLimitsNoRestockListEdges(TestContext helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_restock", "true");
        ETTestHelper.setConfigValue("enchant_trade_no_restock", " mending , sharpness ,, ");
        TradeOffer mending = new TradeOffer(new TradedItem(Items.EMERALD, 10),
            ETTestHelper.enchantedBook(Enchantments.MENDING, 1), 12, 1, 0.2f);
        TradeOffer sharpness = new TradeOffer(new TradedItem(Items.EMERALD, 10),
            ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 1), 12, 1, 0.2f);
        TradeOffer looting = new TradeOffer(new TradedItem(Items.EMERALD, 10),
            ETTestHelper.enchantedBook(Enchantments.LOOTING, 1), 12, 1, 0.2f);
        mending.use();
        mending.resetUses();
        sharpness.use();
        sharpness.resetUses();
        looting.use();
        looting.resetUses();
        helper.assertTrue(mending.getUses() == 1, "Mending is in the no-restock list (uses=" + mending.getUses() + ")");
        helper.assertTrue(sharpness.getUses() == 1,
            "Sharpness is in the no-restock list (uses=" + sharpness.getUses() + ")");
        helper.assertTrue(looting.getUses() == 0,
            "Looting is not listed and should restock (uses=" + looting.getUses() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tradeLimitsGarbagePerEnchant(TestContext helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "-1");
        ItemStack book = ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 1);
        ETTestHelper.setConfigValue("trade_sharpness", "-5");
        TradeOffer neg = new TradeOffer(new TradedItem(Items.EMERALD, 10), book.copy(), 12, 1, 0.2f);
        neg.use();
        neg.use();
        neg.use();
        helper.assertFalse(neg.isDisabled(),
            "Negative per-enchant value should fall back to global (-1) -> not disabled");

        ETTestHelper.setConfigValue("trade_sharpness", "abc");
        TradeOffer garbage = new TradeOffer(new TradedItem(Items.EMERALD, 10), book.copy(), 12, 1, 0.2f);
        garbage.use();
        garbage.use();
        garbage.use();
        helper.assertFalse(garbage.isDisabled(),
            "Non-numeric per-enchant value should fall back to global (-1) -> not disabled");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tradeLimitsRealPurchasability(TestContext helper) {
        ETTestHelper.setFeature("villager_trade_limits", true);
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack book = ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 1);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "0");
        MerchantInventory disabledInv = ETTestHelper.buildMerchantInventory(player, book.copy());
        disabledInv.updateOffers();
        helper.assertTrue(disabledInv.getStack(2).isEmpty(),
            "A disabled enchant trade should leave the merchant output slot empty");

        ETTestHelper.setConfigValue("enchant_trade_max_uses", "3");
        MerchantInventory enabledInv = ETTestHelper.buildMerchantInventory(player, book.copy());
        enabledInv.updateOffers();
        helper.assertFalse(enabledInv.getStack(2).isEmpty(),
            "An under-limit enchant trade should populate the merchant output slot");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void tradeLimitsMasterSwitchGatesBothFacets(TestContext helper) {
        ETTestHelper.setFeature("villager_trade_limits", false);
        ETTestHelper.setConfigValue("enchant_trade_max_uses", "1");
        ETTestHelper.setConfigValue("enchant_trade_restock", "false");
        ETTestHelper.setConfigValue("enchant_trade_no_restock", "sharpness");
        ItemStack book = ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 1);
        TradeOffer offer = new TradeOffer(new TradedItem(Items.EMERALD, 10), book, 12, 1, 0.2f);
        offer.use();
        offer.use();
        helper.assertFalse(offer.isDisabled(),
            "Switch OFF: max_uses=1 must be ignored (trade still enabled after 2 uses)");
        offer.resetUses();
        helper.assertTrue(offer.getUses() == 0,
            "Switch OFF: restock=false and no_restock must be ignored (vanilla restock runs, uses=" + offer.getUses()
                + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void everyTradeKeyLimitsItsOwnEnchantment(TestContext helper) {
        Map<String, Integer> limits = ETTestHelper.numberedKeys("trade_", 1);
        Map<String, String> config = new HashMap<>(
            Map.of("villager_trade_limits", "true", "enchant_trade_max_uses", "-1"));
        limits.forEach((id, limit) -> config.put("trade_" + id, String.valueOf(limit)));
        ETTestHelper.setConfig(config);

        limits.forEach((id, limit) -> {
            ItemStack book = ETTestHelper.enchantedBook(Registries.ENCHANTMENT.get(new Identifier(id)), 1);
            TradeOffer offer = new TradeOffer(new TradedItem(Items.EMERALD, 10), book, 12, 1, 0.2f);
            int uses = 0;
            while (!offer.isDisabled() && uses <= limits.size()) {
                offer.use();
                uses++;
            }
            helper.assertTrue(uses == limit,
                "trade_" + id + "=" + limit + " must allow exactly that many trades (got " + uses + ")");
        });
        helper.complete();
    }
}
