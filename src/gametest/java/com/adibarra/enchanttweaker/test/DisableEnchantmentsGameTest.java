package com.adibarra.enchanttweaker.test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.loot.context.LootWorldContext;
import net.minecraft.loot.function.EnchantRandomlyLootFunction;
import net.minecraft.loot.function.LootFunction;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.EnchantmentTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.village.MerchantInventory;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOffers;
import net.minecraft.village.TradedItem;
import net.minecraft.world.GameMode;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

public class DisableEnchantmentsGameTest implements ETGameTest {

    @GameTest
    public void disabledEnchantmentsBlockExistingTradesWithoutBlockingOrdinaryTrades(TestContext helper) {
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "false", "disable_enchantments", "",
            "villager_trade_limits", "false"));
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack book = ETTestHelper.enchantedBook(Enchants.MENDING, 1);
        MerchantInventory existingInventory = ETTestHelper.buildMerchantInventory(player, book);
        TradeOffer existingBookOffer = existingInventory.getTradeOffer();
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 3);
        sword.addEnchantment(Enchants.MENDING, 1);
        TradeOffer existingItemOffer = new TradeOffer(new TradedItem(Items.EMERALD, 10), sword, 12, 1, 0.2f);
        TradeOffer ordinaryOffer = new TradeOffer(new TradedItem(Items.EMERALD, 1), new ItemStack(Items.WHEAT, 6), 12,
            1, 0.2f);
        ETTestHelper.assertTrue(helper,
            existingBookOffer != null && existingInventory.getStack(2).isOf(Items.ENCHANTED_BOOK),
            "The already-created merchant offer must initially be purchasable");

        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "othermod:mending");
        ETTestHelper.assertFalse(helper, existingBookOffer.isDisabled(),
            "A namespaced deny-list entry must not collide with minecraft:mending");

        ETTestHelper.setConfigValue("disable_enchantments", " minecraft:mending , invalid entry ");
        ETTestHelper.assertTrue(helper, existingBookOffer.isDisabled() && existingItemOffer.isDisabled(),
            "Enabling a ban must disable already-created book and enchanted-item offers independently of trade limits");
        ETTestHelper.assertFalse(helper, librarianSells(helper, Enchants.MENDING),
            "The same deny-list must also prevent generation of new banned book offers");
        ETTestHelper.assertTrue(helper,
            new TradeOffer(new TradedItem(Items.EMERALD, 10), book.copy(), 12, 1, 0.2f).isDisabled(),
            "A newly-created offer must not bypass the shared deny-list");
        existingInventory.markDirty();
        ETTestHelper.assertTrue(helper,
            existingInventory.getStack(2).isEmpty() && existingInventory.getStack(0).getCount() == 64,
            "Refreshing an existing merchant must remove the banned preview without consuming payment");

        ordinaryOffer.use();
        ordinaryOffer.resetUses();
        ETTestHelper.assertFalse(helper, ordinaryOffer.isDisabled(),
            "Ordinary non-enchantment offers must remain purchasable");
        ETTestHelper.assertTrue(helper, ordinaryOffer.getUses() == 0,
            "Ordinary non-enchantment offers must retain vanilla restocking");

        ETTestHelper.setFeature("disable_enchantments_enabled", false);
        existingInventory.markDirty();
        ETTestHelper.assertFalse(helper, existingBookOffer.isDisabled(),
            "Disabling the feature must restore existing offers");
        ETTestHelper.assertTrue(helper, existingInventory.getStack(2).isOf(Items.ENCHANTED_BOOK),
            "The restored offer must be purchasable without replacing its payment or recreating the merchant");
        helper.complete();
    }

    @GameTest
    public void disableEnchantmentsRandomSelection(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        ETTestHelper.assertFalse(helper, ETTestHelper.canBePicked(Enchants.SHARPNESS),
            "Sharpness should not be available for random selection when disabled");
        ETTestHelper.assertTrue(helper, ETTestHelper.canBePicked(Enchants.SMITE),
            "Smite should still be available for random selection");
        helper.complete();
    }

    @GameTest
    public void disableEnchantmentsExplicitLootList(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "swift_sneak");
        LootWorldContext parameters = new LootWorldContext.Builder(helper.getWorld()).build(LootContextTypes.EMPTY);
        LootContext context = new LootContext.Builder(parameters).random(1).build(Optional.empty());
        LootFunction function = EnchantRandomlyLootFunction.create().option(Enchants.SWIFT_SNEAK).build();
        ItemStack result = function.apply(new ItemStack(Items.BOOK), context);

        ETTestHelper.assertTrue(helper, result.isOf(Items.BOOK),
            "An explicit loot list containing only a disabled enchantment must leave the book unchanged");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getLevel(Enchants.SWIFT_SNEAK, result) == 0,
            "Explicit enchant_randomly lists must not bypass disable_enchantments");

        LootFunction allowedFunction = EnchantRandomlyLootFunction.create().option(Enchants.SMITE).build();
        ItemStack allowed = allowedFunction.apply(new ItemStack(Items.DIAMOND_SWORD), context);
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getLevel(Enchants.SMITE, allowed) > 0,
            "A non-disabled explicit enchantment should still be applied");
        helper.complete();
    }

    @GameTest
    public void disableEnchantmentsBookOffer(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        ETTestHelper.assertFalse(helper, librarianSells(helper, Enchants.SHARPNESS),
            "Sharpness should not be available for book offers when disabled");
        ETTestHelper.assertTrue(helper, librarianSells(helper, Enchants.SMITE),
            "Smite should still be available for book offers");
        helper.complete();
    }

    @GameTest
    public void disableEnchantmentsMaxLevel(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() == 0,
            "Sharpness max level should be 0 when disabled (got " + Enchants.SHARPNESS.value().getMaxLevel() + ")");
        ETTestHelper.assertTrue(helper, Enchants.SMITE.value().getMaxLevel() > 0,
            "Smite max level should be unchanged");
        helper.complete();
    }

    @GameTest
    public void disableEnchantmentsEmpty(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "");
        ETTestHelper.assertTrue(helper, ETTestHelper.canBePicked(Enchants.SHARPNESS),
            "Sharpness should be available when disable list is empty");
        ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() > 0,
            "Sharpness max level should be normal when disable list is empty");
        helper.complete();
    }

    @GameTest
    public void disableEnchantmentsGetPossibleEntries(TestContext helper) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);

        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        List<EnchantmentLevelEntry> entries = ETTestHelper.tableEntries(sword, 30);
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(entries, Enchants.SHARPNESS),
            "Disabled Sharpness must be absent from enchant-table entries");
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(entries, Enchants.SMITE),
            "Non-disabled Smite should remain in enchant-table entries");
        ETTestHelper.setConfigValue("disable_enchantments", "");
        ETTestHelper.setFeature("disable_enchantments_enabled", false);
        List<EnchantmentLevelEntry> mirror = ETTestHelper.tableEntries(sword, 30);
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(mirror, Enchants.SHARPNESS),
            "Sharpness should be present again once the feature is off");
        helper.complete();
    }

    @GameTest
    public void disableEnchantmentsMultiEntry(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness,mending");
        ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() == 0,
            "Sharpness disabled (maxLevel 0)");
        ETTestHelper.assertTrue(helper, Enchants.MENDING.value().getMaxLevel() == 0, "Mending disabled (maxLevel 0)");
        ETTestHelper.assertTrue(helper, Enchants.SMITE.value().getMaxLevel() > 0, "Smite unaffected");
        helper.complete();
    }

    @GameTest
    public void disableEnchantmentsBookFactory(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        ETTestHelper.assertFalse(helper, librarianSells(helper, Enchants.SHARPNESS),
            "A fresh EnchantBookFactory built after disabling Sharpness must never offer a Sharpness book");
        for (TradeOffer offer : librarianOffers(helper))
            ETTestHelper.assertTrue(helper, offer.getSellItem().isOf(Items.ENCHANTED_BOOK),
                "A disabled enchantment must be replaced by another one, not by a plain book");
        helper.complete();
    }

    /** whether 500 seeded librarian offers include an enchantment */
    private static boolean librarianSells(TestContext helper, RegistryEntry<Enchantment> enchantment) {
        return librarianOffers(helper).stream()
            .anyMatch(offer -> EnchantmentHelper.getEnchantments(offer.getSellItem()).getLevel(enchantment) > 0);
    }

    private static List<TradeOffer> librarianOffers(TestContext helper) {
        Entity anchor = helper.createMockPlayer(GameMode.SURVIVAL);
        Random random = Random.create(0L);
        TradeOffers.Factory factory = new TradeOffers.EnchantBookFactory(1, EnchantmentTags.TRADEABLE);
        return IntStream.range(0, 500)
            .mapToObj(i -> factory.create((ServerWorld) anchor.getEntityWorld(), anchor, random)).toList();
    }

    @GameTest
    public void disableEnchantmentsWhitespaceTrimming(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", " sharpness , , mending ,");
        ETTestHelper.assertFalse(helper, ETTestHelper.canBePicked(Enchants.SHARPNESS), "Trimmed 'sharpness' disabled");
        ETTestHelper.assertFalse(helper, ETTestHelper.canBePicked(Enchants.MENDING), "Trimmed 'mending' disabled");
        ETTestHelper.assertTrue(helper, ETTestHelper.canBePicked(Enchants.SMITE), "Smite still available");
        helper.complete();
    }

    @GameTest
    public void disableEnchantmentsNamespacedAndUnknown(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "minecraft:sharpness");
        ETTestHelper.assertFalse(helper, ETTestHelper.canBePicked(Enchants.SHARPNESS),
            "minecraft:sharpness should disable the exact namespaced enchantment");

        ETTestHelper.setConfigValue("disable_enchantments", "notarealenchant");
        ETTestHelper.assertTrue(helper, ETTestHelper.canBePicked(Enchants.SHARPNESS),
            "An unknown id should be a harmless no-op");
        helper.complete();
    }

    @GameTest
    public void disableEnchantmentsFeatureGateOff(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", false);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        ETTestHelper.assertTrue(helper, ETTestHelper.canBePicked(Enchants.SHARPNESS),
            "Sharpness must stay available when the master switch is off");
        ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() > 0,
            "Sharpness max level must be normal when the master switch is off");
        helper.complete();
    }

    @GameTest
    public void disableEnchantmentsAnvilBlocked(TestContext helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        ItemStack sharpBook = ETTestHelper.enchantedBook(Enchants.SHARPNESS, 1);
        ItemStack out = ETTestHelper.anvilOutput(helper, sword, sharpBook);
        ETTestHelper.assertTrue(helper, out.isEmpty(), "Disabled Sharpness anvil operation should produce no output");
        ETTestHelper.setConfigValue("disable_enchantments", "");
        ETTestHelper.setFeature("disable_enchantments_enabled", false);
        ItemStack sword2 = new ItemStack(Items.DIAMOND_SWORD);
        ItemStack sharpBook2 = ETTestHelper.enchantedBook(Enchants.SHARPNESS, 1);
        ItemStack out2 = ETTestHelper.anvilOutput(helper, sword2, sharpBook2);
        ETTestHelper.assertFalse(helper, out2.isEmpty(),
            "Sharpness anvil merge with feature off must produce an output");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getLevel(Enchants.SHARPNESS, out2) == 1,
            "With the feature off, Sharpness 1 should transfer onto the anvil output (got "
                + EnchantmentHelper.getLevel(Enchants.SHARPNESS, out2) + ")");
        helper.complete();
    }

    @GameTest
    public void disableEnchantmentsDatapackTag(TestContext helper) {
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "false", "disable_enchantments", ""));
        ETTestHelper.assertTrue(helper, Enchants.TAGGED.value().getMaxLevel() == 0,
            "An enchantment in #enchanttweaker:disabled should have max level 0 with the config list off");
        ETTestHelper.assertFalse(helper, librarianSells(helper, Enchants.TAGGED),
            "An enchantment in #enchanttweaker:disabled should not appear in book trades");
        ETTestHelper.assertTrue(helper, Enchants.BREACH.value().getMaxLevel() > 0,
            "Enchantments outside the tag should be unchanged");
        helper.complete();
    }

    /** every item trial chambers give with fixed enchantments, over many rolls */
    @GameTest
    public void disableEnchantmentsCoversTrialChambers(TestContext helper) {
        List<String> tables = List.of("chests/trial_chambers/reward_ominous_rare", "equipment/trial_chamber",
            "equipment/trial_chamber_melee", "equipment/trial_chamber_ranged");
        String fixed = "wind_burst,protection,projectile_protection,fire_protection,sharpness,knockback,power,punch";
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "false", "disable_enchantments", fixed));
        for (String table : tables)
            ETTestHelper.assertTrue(helper,
                loot(helper, table).stream().anyMatch(DisableEnchantmentsGameTest::hasDisabled),
                table + " should give the listed enchantments while the feature is off");
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        for (String table : tables)
            for (ItemStack stack : loot(helper, table)) {
                ETTestHelper.assertFalse(helper, hasDisabled(stack), table + " gave a disabled enchantment: " + stack);
                ETTestHelper.assertFalse(helper,
                    stack.isOf(Items.ENCHANTED_BOOK) && EnchantmentHelper.getEnchantments(stack).isEmpty(),
                    table + " gave an enchanted book with nothing on it");
                ETTestHelper.assertTrue(helper,
                    !stack.isOf(Items.BOOK) || ItemStack.areItemsAndComponentsEqual(stack, new ItemStack(Items.BOOK)),
                    "A book left without enchantments should stack with other books");
            }
        helper.complete();
    }

    @GameTest
    public void disableEnchantmentsKeepsOtherFixedEnchantments(TestContext helper) {
        ETTestHelper
            .setConfig(Map.of("disable_enchantments_enabled", "true", "disable_enchantments", "fire_protection"));
        boolean kept = false;
        for (ItemStack stack : loot(helper, "equipment/trial_chamber")) {
            ItemEnchantmentsComponent enchantments = EnchantmentHelper.getEnchantments(stack);
            ETTestHelper.assertTrue(helper, enchantments.getLevel(Enchants.FIRE_PROTECTION) == 0,
                "Disabled Fire Protection should be gone from mob armor");
            kept |= enchantments.getLevel(Enchants.PROTECTION) == 4
                && enchantments.getLevel(Enchants.PROJECTILE_PROTECTION) == 4;
        }
        ETTestHelper.assertTrue(helper, kept, "The other enchantments on that armor should stay");
        helper.complete();
    }

    private static boolean hasDisabled(ItemStack stack) {
        String disabled = ETConfig.getOrDefault("disable_enchantments", "");
        return EnchantmentHelper.getEnchantments(stack).getEnchantments().stream()
            .anyMatch(entry -> ADUtils.containsEnchantment(ADUtils.parseIds(disabled), entry.value()));
    }

    private static List<ItemStack> loot(TestContext helper, String table) {
        LootWorldContext params = new LootWorldContext.Builder(helper.getWorld())
            .add(LootContextParameters.ORIGIN, Vec3d.ZERO)
            .add(LootContextParameters.THIS_ENTITY, helper.createMockPlayer(GameMode.SURVIVAL))
            .build(LootContextTypes.EQUIPMENT);
        LootTable loot = helper.getWorld().getServer().getReloadableRegistries()
            .getLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.ofVanilla(table)));
        return LongStream.rangeClosed(1, 200).boxed().flatMap(seed -> loot.generateLoot(params, seed).stream())
            .toList();
    }
}
