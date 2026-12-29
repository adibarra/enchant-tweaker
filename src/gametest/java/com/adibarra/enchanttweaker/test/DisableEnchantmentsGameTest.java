package com.adibarra.enchanttweaker.test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.TradeCost;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.SetEnchantmentsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.phys.Vec3;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

public class DisableEnchantmentsGameTest implements ETGameTest {

    @GameTest
    public void disabledEnchantmentsBlockExistingTradesWithoutBlockingOrdinaryTrades(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "false", "disable_enchantments", "",
            "villager_trade_limits", "false"));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack book = ETTestHelper.enchantedBook(Enchants.MENDING, 1);
        MerchantContainer existingInventory = ETTestHelper.buildMerchantInventory(player, book);
        MerchantOffer existingBookOffer = existingInventory.getActiveOffer();
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 3);
        sword.enchant(Enchants.MENDING, 1);
        MerchantOffer existingItemOffer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), sword, 12, 1, 0.2f);
        MerchantOffer ordinaryOffer = new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(Items.WHEAT, 6),
            12, 1, 0.2f);
        ETTestHelper.assertTrue(helper,
            existingBookOffer != null && existingInventory.getItem(2).is(Items.ENCHANTED_BOOK),
            "The already-created merchant offer must initially be purchasable");

        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "othermod:mending");
        ETTestHelper.assertFalse(helper, existingBookOffer.isOutOfStock(),
            "A namespaced deny-list entry must not collide with minecraft:mending");

        ETTestHelper.setConfigValue("disable_enchantments", " minecraft:mending , invalid entry ");
        ETTestHelper.assertTrue(helper, existingBookOffer.isOutOfStock() && existingItemOffer.isOutOfStock(),
            "Enabling a ban must disable already-created book and enchanted-item offers independently of trade limits");
        ETTestHelper.assertFalse(helper, librarianSells(helper, Enchants.MENDING),
            "The same deny-list must also prevent generation of new banned book offers");
        ETTestHelper.assertTrue(helper,
            new MerchantOffer(new ItemCost(Items.EMERALD, 10), book.copy(), 12, 1, 0.2f).isOutOfStock(),
            "A newly-created offer must not bypass the shared deny-list");
        existingInventory.setChanged();
        ETTestHelper.assertTrue(helper,
            existingInventory.getItem(2).isEmpty() && existingInventory.getItem(0).getCount() == 64,
            "Refreshing an existing merchant must remove the banned preview without consuming payment");

        ordinaryOffer.increaseUses();
        ordinaryOffer.resetUses();
        ETTestHelper.assertFalse(helper, ordinaryOffer.isOutOfStock(),
            "Ordinary non-enchantment offers must remain purchasable");
        ETTestHelper.assertTrue(helper, ordinaryOffer.getUses() == 0,
            "Ordinary non-enchantment offers must retain vanilla restocking");

        ETTestHelper.setFeature("disable_enchantments_enabled", false);
        existingInventory.setChanged();
        ETTestHelper.assertFalse(helper, existingBookOffer.isOutOfStock(),
            "Disabling the feature must restore existing offers");
        ETTestHelper.assertTrue(helper, existingInventory.getItem(2).is(Items.ENCHANTED_BOOK),
            "The restored offer must be purchasable without replacing its payment or recreating the merchant");
        helper.succeed();
    }

    @GameTest
    public void disableEnchantmentsRandomSelection(GameTestHelper helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        ETTestHelper.assertFalse(helper, ETTestHelper.canBePicked(Enchants.SHARPNESS),
            "Sharpness should not be available for random selection when disabled");
        ETTestHelper.assertTrue(helper, ETTestHelper.canBePicked(Enchants.SMITE),
            "Smite should still be available for random selection");
        helper.succeed();
    }

    @GameTest
    public void disableEnchantmentsExplicitLootList(GameTestHelper helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "swift_sneak");
        LootParams parameters = new LootParams.Builder(helper.getLevel()).create(LootContextParamSets.EMPTY);
        LootContext context = new LootContext.Builder(parameters).withOptionalRandomSeed(1).create(Optional.empty());
        LootItemFunction function = EnchantRandomlyFunction.randomEnchantment().withEnchantment(Enchants.SWIFT_SNEAK)
            .build();
        ItemStack result = function.apply(new ItemStack(Items.BOOK), context);

        ETTestHelper.assertTrue(helper, result.is(Items.BOOK),
            "An explicit loot list containing only a disabled enchantment must leave the book unchanged");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.SWIFT_SNEAK, result) == 0,
            "Explicit enchant_randomly lists must not bypass disable_enchantments");

        LootItemFunction allowedFunction = EnchantRandomlyFunction.randomEnchantment().withEnchantment(Enchants.SMITE)
            .build();
        ItemStack allowed = allowedFunction.apply(new ItemStack(Items.DIAMOND_SWORD), context);
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.SMITE, allowed) > 0,
            "A non-disabled explicit enchantment should still be applied");
        helper.succeed();
    }

    @GameTest
    public void disableEnchantmentsBookOffer(GameTestHelper helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        ETTestHelper.assertFalse(helper, librarianSells(helper, Enchants.SHARPNESS),
            "Sharpness should not be available for book offers when disabled");
        ETTestHelper.assertTrue(helper, librarianSells(helper, Enchants.SMITE),
            "Smite should still be available for book offers");
        helper.succeed();
    }

    @GameTest
    public void disableEnchantmentsMaxLevel(GameTestHelper helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() == 0,
            "Sharpness max level should be 0 when disabled (got " + Enchants.SHARPNESS.value().getMaxLevel() + ")");
        ETTestHelper.assertTrue(helper, Enchants.SMITE.value().getMaxLevel() > 0,
            "Smite max level should be unchanged");
        helper.succeed();
    }

    @GameTest
    public void disableEnchantmentsEmpty(GameTestHelper helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "");
        ETTestHelper.assertTrue(helper, ETTestHelper.canBePicked(Enchants.SHARPNESS),
            "Sharpness should be available when disable list is empty");
        ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() > 0,
            "Sharpness max level should be normal when disable list is empty");
        helper.succeed();
    }

    @GameTest
    public void disableEnchantmentsGetPossibleEntries(GameTestHelper helper) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);

        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        List<EnchantmentInstance> entries = ETTestHelper.tableEntries(sword, 30);
        ETTestHelper.assertFalse(helper, ETTestHelper.containsEnchant(entries, Enchants.SHARPNESS),
            "Disabled Sharpness must be absent from enchant-table entries");
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(entries, Enchants.SMITE),
            "Non-disabled Smite should remain in enchant-table entries");
        ETTestHelper.setConfigValue("disable_enchantments", "");
        ETTestHelper.setFeature("disable_enchantments_enabled", false);
        List<EnchantmentInstance> mirror = ETTestHelper.tableEntries(sword, 30);
        ETTestHelper.assertTrue(helper, ETTestHelper.containsEnchant(mirror, Enchants.SHARPNESS),
            "Sharpness should be present again once the feature is off");
        helper.succeed();
    }

    @GameTest
    public void disableEnchantmentsMultiEntry(GameTestHelper helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness,mending");
        ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() == 0,
            "Sharpness disabled (maxLevel 0)");
        ETTestHelper.assertTrue(helper, Enchants.MENDING.value().getMaxLevel() == 0, "Mending disabled (maxLevel 0)");
        ETTestHelper.assertTrue(helper, Enchants.SMITE.value().getMaxLevel() > 0, "Smite unaffected");
        helper.succeed();
    }

    @GameTest
    public void disableEnchantmentsBookFactory(GameTestHelper helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        ETTestHelper.assertFalse(helper, librarianSells(helper, Enchants.SHARPNESS),
            "A librarian who gets trades after Sharpness is disabled must never offer a Sharpness book");
        for (MerchantOffer offer : librarianOffers(helper))
            ETTestHelper.assertTrue(helper, offer.getResult().is(Items.ENCHANTED_BOOK),
                "A disabled enchantment must be replaced by another one, not by a plain book");
        helper.succeed();
    }

    /** whether 500 seeded librarian offers include an enchantment */
    private static boolean librarianSells(GameTestHelper helper, Holder<Enchantment> enchantment) {
        return librarianOffers(helper).stream().anyMatch(
            offer -> EnchantmentHelper.getEnchantmentsForCrafting(offer.getResult()).getLevel(enchantment) > 0);
    }

    private static List<MerchantOffer> librarianOffers(GameTestHelper helper) {
        return LongStream.rangeClosed(1, 500).mapToObj(seed -> ETTestHelper.librarianBook(helper, seed)).toList();
    }

    @GameTest
    public void disableEnchantmentsWhitespaceTrimming(GameTestHelper helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", " sharpness , , mending ,");
        ETTestHelper.assertFalse(helper, ETTestHelper.canBePicked(Enchants.SHARPNESS), "Trimmed 'sharpness' disabled");
        ETTestHelper.assertFalse(helper, ETTestHelper.canBePicked(Enchants.MENDING), "Trimmed 'mending' disabled");
        ETTestHelper.assertTrue(helper, ETTestHelper.canBePicked(Enchants.SMITE), "Smite still available");
        helper.succeed();
    }

    @GameTest
    public void disableEnchantmentsNamespacedAndUnknown(GameTestHelper helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "minecraft:sharpness");
        ETTestHelper.assertFalse(helper, ETTestHelper.canBePicked(Enchants.SHARPNESS),
            "minecraft:sharpness should disable the exact namespaced enchantment");

        ETTestHelper.setConfigValue("disable_enchantments", "notarealenchant");
        ETTestHelper.assertTrue(helper, ETTestHelper.canBePicked(Enchants.SHARPNESS),
            "An unknown id should be a harmless no-op");
        helper.succeed();
    }

    @GameTest
    public void disableEnchantmentsFeatureGateOff(GameTestHelper helper) {
        ETTestHelper.setFeature("disable_enchantments_enabled", false);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        ETTestHelper.assertTrue(helper, ETTestHelper.canBePicked(Enchants.SHARPNESS),
            "Sharpness must stay available when the master switch is off");
        ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() > 0,
            "Sharpness max level must be normal when the master switch is off");
        helper.succeed();
    }

    @GameTest
    public void disableEnchantmentsAnvilBlocked(GameTestHelper helper) {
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
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.SHARPNESS, out2) == 1,
            "With the feature off, Sharpness 1 should transfer onto the anvil output (got "
                + EnchantmentHelper.getItemEnchantmentLevel(Enchants.SHARPNESS, out2) + ")");
        helper.succeed();
    }

    @GameTest
    public void disableEnchantmentsDatapackTag(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "false", "disable_enchantments", ""));
        ETTestHelper.assertTrue(helper, Enchants.TAGGED.value().getMaxLevel() == 0,
            "An enchantment in #enchanttweaker:disabled should have max level 0 with the config list off");
        ETTestHelper.assertFalse(helper, librarianSells(helper, Enchants.TAGGED),
            "An enchantment in #enchanttweaker:disabled should not appear in book trades");
        ETTestHelper.assertTrue(helper, Enchants.BREACH.value().getMaxLevel() > 0,
            "Enchantments outside the tag should be unchanged");
        helper.succeed();
    }

    @GameTest
    public void disableEnchantmentsReplacesFixedBooks(GameTestHelper helper) {
        VillagerTrade trade = new VillagerTrade(new TradeCost(Items.EMERALD, 20),
            new ItemStackTemplate(Items.ENCHANTED_BOOK), 12, 1, 0.2f, Optional.empty(),
            List.of(new SetEnchantmentsFunction.Builder().withEnchantment(Enchants.EFFICIENCY, ConstantValue.exactly(3))
                .build()));
        Villager librarian = ETTestHelper.librarian(helper.getLevel());
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "false", "disable_enchantments", "efficiency"));
        ETTestHelper.assertTrue(helper, ETTestHelper.offer(helper, trade, librarian, 1) != null,
            "A trade that always gives Efficiency III should be offered while the feature is off");
        ETTestHelper.setConfigValue("disable_enchantments_enabled", "true");
        for (long seed = 1; seed <= 200; seed++) {
            MerchantOffer offer = ETTestHelper.offer(helper, trade, librarian, seed);
            ETTestHelper.assertTrue(helper, offer != null && offer.getResult().is(Items.ENCHANTED_BOOK),
                "A book with a disabled enchantment should be replaced by another book");
            ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(offer.getResult());
            ETTestHelper.assertTrue(helper, enchantments.size() == 1 && enchantments.getLevel(Enchants.EFFICIENCY) == 0,
                "The other book should have one enchantment that isn't disabled (got " + enchantments + ")");
        }

        String all = Enchants.registry().keySet().stream().map(Object::toString).collect(Collectors.joining(","));
        ETTestHelper.setConfigValue("disable_enchantments", all);
        ETTestHelper.assertTrue(helper, ETTestHelper.offer(helper, trade, librarian, 1) == null,
            "With every enchantment disabled there is no other book to offer");
        helper.succeed();
    }

    /** every item trial chambers give with fixed enchantments, over many rolls */
    @GameTest
    public void disableEnchantmentsCoversTrialChambers(GameTestHelper helper) {
        List<ResourceKey<LootTable>> tables = List.of(BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS_RARE,
            BuiltInLootTables.EQUIPMENT_TRIAL_CHAMBER, BuiltInLootTables.EQUIPMENT_TRIAL_CHAMBER_MELEE,
            BuiltInLootTables.EQUIPMENT_TRIAL_CHAMBER_RANGED);
        String fixed = "wind_burst,protection,projectile_protection,fire_protection,sharpness,knockback,power,punch";
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "false", "disable_enchantments", fixed));
        for (ResourceKey<LootTable> table : tables)
            ETTestHelper.assertTrue(helper,
                loot(helper, table).stream().anyMatch(DisableEnchantmentsGameTest::hasDisabled),
                table + " should give the listed enchantments while the feature is off");
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        for (ResourceKey<LootTable> table : tables)
            for (ItemStack stack : loot(helper, table)) {
                ETTestHelper.assertFalse(helper, hasDisabled(stack), table + " gave a disabled enchantment: " + stack);
                ETTestHelper.assertFalse(helper,
                    stack.is(Items.ENCHANTED_BOOK) && EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty(),
                    table + " gave an enchanted book with nothing on it");
                ETTestHelper.assertTrue(helper,
                    !stack.is(Items.BOOK) || ItemStack.isSameItemSameComponents(stack, new ItemStack(Items.BOOK)),
                    "A book left without enchantments should stack with other books");
            }
        helper.succeed();
    }

    @GameTest
    public void disableEnchantmentsKeepsOtherFixedEnchantments(GameTestHelper helper) {
        ETTestHelper
            .setConfig(Map.of("disable_enchantments_enabled", "true", "disable_enchantments", "fire_protection"));
        boolean kept = false;
        for (ItemStack stack : loot(helper, BuiltInLootTables.EQUIPMENT_TRIAL_CHAMBER)) {
            ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
            ETTestHelper.assertTrue(helper, enchantments.getLevel(Enchants.FIRE_PROTECTION) == 0,
                "Disabled Fire Protection should be gone from mob armor");
            kept |= enchantments.getLevel(Enchants.PROTECTION) == 4
                && enchantments.getLevel(Enchants.PROJECTILE_PROTECTION) == 4;
        }
        ETTestHelper.assertTrue(helper, kept, "The other enchantments on that armor should stay");
        helper.succeed();
    }

    private static boolean hasDisabled(ItemStack stack) {
        String disabled = ETConfig.getOrDefault("disable_enchantments", "");
        return EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet().stream()
            .anyMatch(entry -> ADUtils.containsEnchantment(ADUtils.parseIds(disabled), entry.value()));
    }

    private static List<ItemStack> loot(GameTestHelper helper, ResourceKey<LootTable> table) {
        ServerLevel level = helper.getLevel();
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
            .withParameter(LootContextParams.THIS_ENTITY, ETTestHelper.librarian(level))
            .create(LootContextParamSets.EQUIPMENT);
        LootTable loot = level.getServer().reloadableRegistries().getLootTable(table);
        return LongStream.rangeClosed(1, 200).boxed().flatMap(seed -> loot.getRandomItems(params, seed).stream())
            .toList();
    }
}
