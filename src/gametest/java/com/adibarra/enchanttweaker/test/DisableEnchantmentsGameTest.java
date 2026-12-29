package com.adibarra.enchanttweaker.test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.loot.function.EnchantRandomlyLootFunction;
import net.minecraft.loot.function.LootFunction;
import net.minecraft.loot.function.SetEnchantmentsLootFunction;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.village.MerchantInventory;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradedItem;
import net.minecraft.world.GameMode;

public class DisableEnchantmentsGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disabledEnchantmentsBlockExistingTradesWithoutBlockingOrdinaryTrades(TestContext helper) {
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "false", "disable_enchantments", "",
            "villager_trade_limits", "false"));
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack book = ETTestHelper.enchantedBook(Enchantments.MENDING, 1);
        MerchantInventory existingInventory = ETTestHelper.buildMerchantInventory(player, book);
        TradeOffer existingBookOffer = existingInventory.getTradeOffer();
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, 3);
        sword.addEnchantment(Enchantments.MENDING, 1);
        TradeOffer existingItemOffer = new TradeOffer(new TradedItem(Items.EMERALD, 10), sword, 12, 1, 0.2f);
        TradeOffer ordinaryOffer = new TradeOffer(new TradedItem(Items.EMERALD, 1), new ItemStack(Items.WHEAT, 6), 12,
            1, 0.2f);
        helper.assertTrue(existingBookOffer != null && existingInventory.getStack(2).isOf(Items.ENCHANTED_BOOK),
            "The already-created merchant offer must initially be purchasable");

        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "othermod:mending");
        helper.assertFalse(existingBookOffer.isDisabled(),
            "A namespaced deny-list entry must not collide with minecraft:mending");

        ETTestHelper.setConfigValue("disable_enchantments", " minecraft:mending , invalid entry ");
        helper.assertTrue(existingBookOffer.isDisabled() && existingItemOffer.isDisabled(),
            "Enabling a ban must disable already-created book and enchanted-item offers independently of trade limits");
        helper.assertFalse(Enchantments.MENDING.isAvailableForEnchantedBookOffer(),
            "The same deny-list must also prevent generation of new banned book offers");
        helper.assertTrue(new TradeOffer(new TradedItem(Items.EMERALD, 10), book.copy(), 12, 1, 0.2f).isDisabled(),
            "A newly-created offer must not bypass the shared deny-list");
        existingInventory.markDirty();
        helper.assertTrue(existingInventory.getStack(2).isEmpty() && existingInventory.getStack(0).getCount() == 64,
            "Refreshing an existing merchant must remove the banned preview without consuming payment");

        ordinaryOffer.use();
        ordinaryOffer.resetUses();
        helper.assertFalse(ordinaryOffer.isDisabled(), "Ordinary non-enchantment offers must remain purchasable");
        helper.assertTrue(ordinaryOffer.getUses() == 0,
            "Ordinary non-enchantment offers must retain vanilla restocking");

        ETTestHelper.setFeature("disable_enchantments_enabled", false);
        existingInventory.markDirty();
        helper.assertFalse(existingBookOffer.isDisabled(), "Disabling the feature must restore existing offers");
        helper.assertTrue(existingInventory.getStack(2).isOf(Items.ENCHANTED_BOOK),
            "The restored offer must be purchasable without replacing its payment or recreating the merchant");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disableEnchantmentsRandomSelection(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        helper.assertFalse(Enchantments.SHARPNESS.isAvailableForRandomSelection(),
            "Sharpness should not be available for random selection when disabled");
        helper.assertTrue(Enchantments.SMITE.isAvailableForRandomSelection(),
            "Smite should still be available for random selection");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disableEnchantmentsExplicitLootList(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "swift_sneak");
        LootContextParameterSet parameters = new LootContextParameterSet.Builder(helper.getWorld())
            .build(LootContextTypes.EMPTY);
        LootContext context = new LootContext.Builder(parameters).random(1).build(Optional.empty());
        LootFunction function = EnchantRandomlyLootFunction.create().add(Enchantments.SWIFT_SNEAK).build();
        ItemStack result = function.apply(new ItemStack(Items.BOOK), context);

        helper.assertTrue(result.isOf(Items.BOOK),
            "An explicit loot list containing only a disabled enchantment must leave the book unchanged");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchantments.SWIFT_SNEAK, result) == 0,
            "Explicit enchant_randomly lists must not bypass disable_enchantments");

        LootFunction allowedFunction = EnchantRandomlyLootFunction.create().add(Enchantments.SMITE).build();
        ItemStack allowed = allowedFunction.apply(new ItemStack(Items.DIAMOND_SWORD), context);
        helper.assertTrue(EnchantmentHelper.getLevel(Enchantments.SMITE, allowed) > 0,
            "A non-disabled explicit enchantment should still be applied");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disableEnchantmentsBookOffer(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        helper.assertFalse(Enchantments.SHARPNESS.isAvailableForEnchantedBookOffer(),
            "Sharpness should not be available for book offers when disabled");
        helper.assertTrue(Enchantments.SMITE.isAvailableForEnchantedBookOffer(),
            "Smite should still be available for book offers");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disableEnchantmentsMaxLevel(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        helper.assertTrue(Enchantments.SHARPNESS.getMaxLevel() == 0,
            "Sharpness max level should be 0 when disabled (got " + Enchantments.SHARPNESS.getMaxLevel() + ")");
        helper.assertTrue(Enchantments.SMITE.getMaxLevel() > 0, "Smite max level should be unchanged");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disableEnchantmentsEmpty(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "");
        helper.assertTrue(Enchantments.SHARPNESS.isAvailableForRandomSelection(),
            "Sharpness should be available when disable list is empty");
        helper.assertTrue(Enchantments.SHARPNESS.getMaxLevel() > 0,
            "Sharpness max level should be normal when disable list is empty");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disableEnchantmentsGetPossibleEntries(TestContext helper) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);

        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        List<EnchantmentLevelEntry> entries = EnchantmentHelper
            .getPossibleEntries(helper.getWorld().getEnabledFeatures(), 30, sword, true);
        helper.assertFalse(ETTestHelper.containsEnchant(entries, Enchantments.SHARPNESS),
            "Disabled Sharpness must be absent from enchant-table entries");
        helper.assertTrue(ETTestHelper.containsEnchant(entries, Enchantments.SMITE),
            "Non-disabled Smite should remain in enchant-table entries");
        ETTestHelper.setConfigValue("disable_enchantments", "");
        ETTestHelper.setFeature("disable_enchantments_enabled", false);
        List<EnchantmentLevelEntry> mirror = EnchantmentHelper
            .getPossibleEntries(helper.getWorld().getEnabledFeatures(), 30, sword, true);
        helper.assertTrue(ETTestHelper.containsEnchant(mirror, Enchantments.SHARPNESS),
            "Sharpness should be present again once the feature is off");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disableEnchantmentsMultiEntry(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness,mending");
        helper.assertTrue(Enchantments.SHARPNESS.getMaxLevel() == 0, "Sharpness disabled (maxLevel 0)");
        helper.assertTrue(Enchantments.MENDING.getMaxLevel() == 0, "Mending disabled (maxLevel 0)");
        helper.assertTrue(Enchantments.SMITE.getMaxLevel() > 0, "Smite unaffected");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disableEnchantmentsBookFactory(TestContext helper) {
        try {
            ETTestHelper.setFeature("disable_enchantments_enabled", true);
            ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
            Entity anchor = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
            Random random = Random.create(0L);
            Class<?> cls = Class.forName("net.minecraft.village.TradeOffers$EnchantBookFactory");
            Constructor<?> ctor = cls.getDeclaredConstructor(int.class);
            ctor.setAccessible(true);
            Object factory = ctor.newInstance(1);
            Method create = cls.getDeclaredMethod("create", Entity.class, Random.class);
            create.setAccessible(true);
            boolean sawSharpness = false;
            boolean sawNonSharpness = false;
            for (int i = 0; i < 500; i++) {
                TradeOffer offer = (TradeOffer) create.invoke(factory, anchor, random);
                var enchants = EnchantmentHelper.getEnchantments(offer.getSellItem());
                if (enchants.getLevel(Enchantments.SHARPNESS) > 0) {
                    sawSharpness = true;
                } else if (!enchants.isEmpty()) {
                    sawNonSharpness = true;
                }
            }
            helper.assertFalse(sawSharpness,
                "A fresh EnchantBookFactory built after disabling Sharpness must never offer a Sharpness book");
            helper.assertTrue(sawNonSharpness,
                "The deterministic factory fixture should still generate non-disabled enchanted-book offers");
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disableEnchantmentsWhitespaceTrimming(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", " sharpness , , mending ,");
        helper.assertFalse(Enchantments.SHARPNESS.isAvailableForRandomSelection(), "Trimmed 'sharpness' disabled");
        helper.assertFalse(Enchantments.MENDING.isAvailableForRandomSelection(), "Trimmed 'mending' disabled");
        helper.assertTrue(Enchantments.SMITE.isAvailableForRandomSelection(), "Smite still available");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disableEnchantmentsNamespacedAndUnknown(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "minecraft:sharpness");
        helper.assertFalse(Enchantments.SHARPNESS.isAvailableForRandomSelection(),
            "minecraft:sharpness should disable the exact namespaced enchantment");

        ETTestHelper.setConfigValue("disable_enchantments", "notarealenchant");
        helper.assertTrue(Enchantments.SHARPNESS.isAvailableForRandomSelection(),
            "An unknown id should be a harmless no-op");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disableEnchantmentsFeatureGateOff(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", false);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        helper.assertTrue(Enchantments.SHARPNESS.isAvailableForRandomSelection(),
            "Sharpness must stay available when the master switch is off");
        helper.assertTrue(Enchantments.SHARPNESS.getMaxLevel() > 0,
            "Sharpness max level must be normal when the master switch is off");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disableEnchantmentsAnvilBlocked(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        ItemStack sharpBook = ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 1);
        ItemStack out = ETTestHelper.anvilOutput(helper, sword, sharpBook);
        helper.assertTrue(out.isEmpty(), "Disabled Sharpness anvil operation should produce no output");
        ETTestHelper.setConfigValue("disable_enchantments", "");
        ETTestHelper.setFeature("disable_enchantments_enabled", false);
        ItemStack sword2 = new ItemStack(Items.DIAMOND_SWORD);
        ItemStack sharpBook2 = ETTestHelper.enchantedBook(Enchantments.SHARPNESS, 1);
        ItemStack out2 = ETTestHelper.anvilOutput(helper, sword2, sharpBook2);
        helper.assertFalse(out2.isEmpty(), "Sharpness anvil merge with feature off must produce an output");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchantments.SHARPNESS, out2) == 1,
            "With the feature off, Sharpness 1 should transfer onto the anvil output (got "
                + EnchantmentHelper.getLevel(Enchantments.SHARPNESS, out2) + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disableEnchantmentsDatapackTag(TestContext helper) {
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "false", "disable_enchantments", ""));
        helper.assertTrue(TaggedEnchantment.TAGGED.getMaxLevel() == 0,
            "An enchantment in #enchanttweaker:disabled should have max level 0 with the config list off");
        helper.assertFalse(TaggedEnchantment.TAGGED.isAvailableForEnchantedBookOffer(),
            "An enchantment in #enchanttweaker:disabled should not appear in book trades");
        helper.assertTrue(Enchantments.BREACH.getMaxLevel() > 0, "Enchantments outside the tag should be unchanged");
        helper.complete();
    }

    /** trial chambers in the 1.21 preview pack and datapacks use fixed loot */
    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void disableEnchantmentsCoversFixedLoot(TestContext helper) {
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "false", "disable_enchantments", "mending"));
        ItemStack enabled = fixedLoot(helper, Items.BOOK, 0);
        helper.assertTrue(enabled.isOf(Items.ENCHANTED_BOOK) && level(enabled, Enchantments.MENDING) == 1,
            "A fixed Mending book should be given while the feature is off");
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        helper.assertTrue(
            ItemStack.areItemsAndComponentsEqual(fixedLoot(helper, Items.BOOK, 0), new ItemStack(Items.BOOK)),
            "A book left without enchantments should become a book that stacks with other books");
        ItemStack book = fixedLoot(helper, Items.BOOK, 3);
        helper.assertTrue(
            book.isOf(Items.ENCHANTED_BOOK) && level(book, Enchantments.MENDING) == 0
                && level(book, Enchantments.UNBREAKING) == 3,
            "Only the disabled enchantment should be gone from a fixed book");
        ItemStack boots = fixedLoot(helper, Items.DIAMOND_BOOTS, 2);
        helper.assertTrue(
            boots.isOf(Items.DIAMOND_BOOTS) && level(boots, Enchantments.MENDING) == 0
                && level(boots, Enchantments.UNBREAKING) == 2,
            "Only the disabled enchantment should be gone from fixed gear");
        helper.complete();
    }

    /** an item given Mending, and Unbreaking when its level is above 0 */
    private static ItemStack fixedLoot(TestContext helper, Item item, int unbreaking) {
        LootContextParameterSet parameters = new LootContextParameterSet.Builder(helper.getWorld())
            .build(LootContextTypes.EMPTY);
        LootContext context = new LootContext.Builder(parameters).random(1).build(Optional.empty());
        SetEnchantmentsLootFunction.Builder function = new SetEnchantmentsLootFunction.Builder()
            .enchantment(Enchantments.MENDING, ConstantLootNumberProvider.create(1));
        if (unbreaking > 0)
            function.enchantment(Enchantments.UNBREAKING, ConstantLootNumberProvider.create(unbreaking));
        return function.build().apply(new ItemStack(item), context);
    }

    private static int level(ItemStack stack, Enchantment enchantment) {
        return EnchantmentHelper.getEnchantments(stack).getLevel(enchantment);
    }
}
