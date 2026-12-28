package com.adibarra.enchanttweaker.test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.world.GameMode;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;

public class CapmodGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodVanillaKeyDoesNotAffectOtherNamespaces(TestContext helper) {
        ETTestHelper
            .setConfig(Map.of("capmod_enabled", "true", "sharpness", "9", "disable_enchantments_enabled", "false"));
        helper.assertTrue(Enchants.SHARPNESS.value().getMaxLevel() == 9,
            "The bare Sharpness cap should still configure minecraft:sharpness");
        helper.assertTrue(ETConfig.getCapmodLevel(Identifier.of("othermod", "sharpness"), 2) == 2,
            "A different namespace with the same path must preserve its own vanilla level");
        helper.assertTrue(ETConfig.getCapmodLevel(Identifier.of("othermod", "sharpness"), 6) == 6,
            "An unsupported namespaced cap must not cache a previous fallback");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodDisabled(TestContext helper) {
        ETTestHelper.setCapmod(false);
        ETTestHelper.setEnchantCap("sharpness", 10);
        helper.assertTrue(Enchants.SHARPNESS.value().getMaxLevel() == 5,
            "Sharpness should be vanilla 5 when capmod disabled (got " + Enchants.SHARPNESS.value().getMaxLevel()
                + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodVanillaPassthrough(TestContext helper) {
        ETTestHelper.setCapmod(true);
        helper.assertTrue(Enchants.SHARPNESS.value().getMaxLevel() == 5,
            "Sharpness -1 should passthrough to vanilla 5");
        helper.assertTrue(Enchants.UNBREAKING.value().getMaxLevel() == 3,
            "Unbreaking -1 should passthrough to vanilla 3");
        helper.assertTrue(Enchants.LOOTING.value().getMaxLevel() == 3, "Looting -1 should passthrough to vanilla 3");
        helper.assertTrue(Enchants.PROTECTION.value().getMaxLevel() == 4,
            "Protection -1 should passthrough to vanilla 4");
        helper.assertTrue(Enchants.MENDING.value().getMaxLevel() == 1, "Mending -1 should passthrough to vanilla 1");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodPassthroughDoesNotCacheVanillaLevel(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("sharpness", -1);
        helper.assertTrue(ETConfig.getCapmodLevel(Identifier.of("minecraft", "sharpness"), 5) == 5,
            "a missing cap should preserve vanilla level 5");
        helper.assertTrue(ETConfig.getCapmodLevel(Identifier.of("minecraft", "sharpness"), 10) == 10,
            "a missing cap should preserve a later vanilla level 10");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodDamageCustom(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("sharpness", 10);
        ETTestHelper.setEnchantCap("smite", 7);
        ETTestHelper.setEnchantCap("bane_of_arthropods", 8);
        helper.assertTrue(Enchants.SHARPNESS.value().getMaxLevel() == 10, "Sharpness should be 10");
        helper.assertTrue(Enchants.SMITE.value().getMaxLevel() == 7, "Smite should be 7");
        helper.assertTrue(Enchants.BANE_OF_ARTHROPODS.value().getMaxLevel() == 8, "Bane of Arthropods should be 8");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodDamageClampMax(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("sharpness", 300);
        helper.assertTrue(Enchants.SHARPNESS.value().getMaxLevel() == 255, "Sharpness 300 should clamp to 255");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodDamageZero(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("sharpness", 0);
        helper.assertTrue(Enchants.SHARPNESS.value().getMaxLevel() == 0, "Sharpness should be 0");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodGenericCustom(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("unbreaking", 10);
        ETTestHelper.setEnchantCap("efficiency", 8);
        helper.assertTrue(Enchants.UNBREAKING.value().getMaxLevel() == 10, "Unbreaking should be 10");
        helper.assertTrue(Enchants.EFFICIENCY.value().getMaxLevel() == 8, "Efficiency should be 8");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodGenericAllRemaining(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("depth_strider", 5);
        ETTestHelper.setEnchantCap("fire_aspect", 4);
        ETTestHelper.setEnchantCap("frost_walker", 4);
        ETTestHelper.setEnchantCap("impaling", 8);
        ETTestHelper.setEnchantCap("knockback", 5);
        ETTestHelper.setEnchantCap("loyalty", 6);
        ETTestHelper.setEnchantCap("lure", 6);
        ETTestHelper.setEnchantCap("piercing", 8);
        ETTestHelper.setEnchantCap("power", 8);
        ETTestHelper.setEnchantCap("punch", 5);
        ETTestHelper.setEnchantCap("quick_charge", 5);
        ETTestHelper.setEnchantCap("respiration", 5);
        ETTestHelper.setEnchantCap("riptide", 6);
        ETTestHelper.setEnchantCap("soul_speed", 5);
        ETTestHelper.setEnchantCap("sweeping_edge", 5);
        ETTestHelper.setEnchantCap("swift_sneak", 5);
        ETTestHelper.setEnchantCap("thorns", 5);
        helper.assertTrue(Enchants.DEPTH_STRIDER.value().getMaxLevel() == 5, "Depth Strider should be 5");
        helper.assertTrue(Enchants.FIRE_ASPECT.value().getMaxLevel() == 4, "Fire Aspect should be 4");
        helper.assertTrue(Enchants.FROST_WALKER.value().getMaxLevel() == 4, "Frost Walker should be 4");
        helper.assertTrue(Enchants.IMPALING.value().getMaxLevel() == 8, "Impaling should be 8");
        helper.assertTrue(Enchants.KNOCKBACK.value().getMaxLevel() == 5, "Knockback should be 5");
        helper.assertTrue(Enchants.LOYALTY.value().getMaxLevel() == 6, "Loyalty should be 6");
        helper.assertTrue(Enchants.LURE.value().getMaxLevel() == 6, "Lure should be 6");
        helper.assertTrue(Enchants.PIERCING.value().getMaxLevel() == 8, "Piercing should be 8");
        helper.assertTrue(Enchants.POWER.value().getMaxLevel() == 8, "Power should be 8");
        helper.assertTrue(Enchants.PUNCH.value().getMaxLevel() == 5, "Punch should be 5");
        helper.assertTrue(Enchants.QUICK_CHARGE.value().getMaxLevel() == 5, "Quick Charge should be 5");
        helper.assertTrue(Enchants.RESPIRATION.value().getMaxLevel() == 5, "Respiration should be 5");
        helper.assertTrue(Enchants.RIPTIDE.value().getMaxLevel() == 6, "Riptide should be 6");
        helper.assertTrue(Enchants.SOUL_SPEED.value().getMaxLevel() == 5, "Soul Speed should be 5");
        helper.assertTrue(Enchants.SWEEPING_EDGE.value().getMaxLevel() == 5, "Sweeping Edge should be 5");
        helper.assertTrue(Enchants.SWIFT_SNEAK.value().getMaxLevel() == 5, "Swift Sneak should be 5");
        helper.assertTrue(Enchants.THORNS.value().getMaxLevel() == 5, "Thorns should be 5");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodLuckCustom(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("looting", 10);
        ETTestHelper.setEnchantCap("fortune", 8);
        ETTestHelper.setEnchantCap("luck_of_the_sea", 6);
        helper.assertTrue(Enchants.LOOTING.value().getMaxLevel() == 10, "Looting should be 10");
        helper.assertTrue(Enchants.FORTUNE.value().getMaxLevel() == 8, "Fortune should be 8");
        helper.assertTrue(Enchants.LUCK_OF_THE_SEA.value().getMaxLevel() == 6, "Luck of the Sea should be 6");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodProtectionAllTypes(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("protection", 6);
        ETTestHelper.setEnchantCap("fire_protection", 6);
        ETTestHelper.setEnchantCap("feather_falling", 6);
        ETTestHelper.setEnchantCap("blast_protection", 6);
        ETTestHelper.setEnchantCap("projectile_protection", 6);
        helper.assertTrue(Enchants.PROTECTION.value().getMaxLevel() == 6, "Protection should be 6");
        helper.assertTrue(Enchants.FIRE_PROTECTION.value().getMaxLevel() == 6, "Fire Protection should be 6");
        helper.assertTrue(Enchants.FEATHER_FALLING.value().getMaxLevel() == 6, "Feather Falling should be 6");
        helper.assertTrue(Enchants.BLAST_PROTECTION.value().getMaxLevel() == 6, "Blast Protection should be 6");
        helper.assertTrue(Enchants.PROJECTILE_PROTECTION.value().getMaxLevel() == 6,
            "Projectile Protection should be 6");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodSpecialCustom(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("mending", 5);
        ETTestHelper.setEnchantCap("infinity", 3);
        ETTestHelper.setEnchantCap("silk_touch", 2);
        helper.assertTrue(Enchants.MENDING.value().getMaxLevel() == 5, "Mending should be 5");
        helper.assertTrue(Enchants.INFINITY.value().getMaxLevel() == 3, "Infinity should be 3");
        helper.assertTrue(Enchants.SILK_TOUCH.value().getMaxLevel() == 2, "Silk Touch should be 2");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodSpecialAllRemaining(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("aqua_affinity", 3);
        ETTestHelper.setEnchantCap("binding_curse", 5);
        ETTestHelper.setEnchantCap("channeling", 3);
        ETTestHelper.setEnchantCap("multishot", 5);
        ETTestHelper.setEnchantCap("vanishing_curse", 3);
        helper.assertTrue(Enchants.AQUA_AFFINITY.value().getMaxLevel() == 3, "Aqua Affinity should be 3");
        helper.assertTrue(Enchants.BINDING_CURSE.value().getMaxLevel() == 5, "Binding Curse should be 5");
        helper.assertTrue(Enchants.CHANNELING.value().getMaxLevel() == 3, "Channeling should be 3");
        helper.assertTrue(Enchants.MULTISHOT.value().getMaxLevel() == 5, "Multishot should be 5");
        helper.assertTrue(Enchants.VANISHING_CURSE.value().getMaxLevel() == 3, "Vanishing Curse should be 3");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodNegativeClamp(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("sharpness", -5);
        helper.assertTrue(Enchants.SHARPNESS.value().getMaxLevel() == 5,
            "Sharpness -5 should passthrough to vanilla 5 (got " + Enchants.SHARPNESS.value().getMaxLevel() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodValueOf1(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("sharpness", 1);
        helper.assertTrue(Enchants.SHARPNESS.value().getMaxLevel() == 1,
            "Sharpness 1 should give max level 1 (got " + Enchants.SHARPNESS.value().getMaxLevel() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodDisableEnchantmentsHeadCancelWins(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("sharpness", 10);
        ETTestHelper.setEnchantCap("smite", 7);
        ETTestHelper.setFeature("disable_enchantments_enabled", true);
        ETTestHelper.setConfigValue("disable_enchantments", "sharpness");
        helper.assertTrue(Enchants.SHARPNESS.value().getMaxLevel() == 0,
            "Disabled Sharpness should report max level 0 even with capmod cap 10 (HEAD cancel wins, got "
                + Enchants.SHARPNESS.value().getMaxLevel() + ")");
        helper.assertTrue(Enchants.SMITE.value().getMaxLevel() == 7,
            "Non-disabled Smite should still honor capmod cap 7 (got " + Enchants.SMITE.value().getMaxLevel() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodOverflowNonNumericCap(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setConfigValue("sharpness", "9999999999");
        helper.assertTrue(Enchants.SHARPNESS.value().getMaxLevel() == 5,
            "Overflowing cap '9999999999' should fall back to vanilla 5 (got "
                + Enchants.SHARPNESS.value().getMaxLevel() + ")");

        ETTestHelper.setConfigValue("sharpness", "abc");
        helper.assertTrue(Enchants.SHARPNESS.value().getMaxLevel() == 5,
            "Non-numeric cap 'abc' should fall back to vanilla 5 (got " + Enchants.SHARPNESS.value().getMaxLevel()
                + ")");

        ETTestHelper.setConfigValue("sharpness", "2147483647");
        helper.assertTrue(Enchants.SHARPNESS.value().getMaxLevel() == 255,
            "Cap Integer.MAX_VALUE should clamp to 255 (got " + Enchants.SHARPNESS.value().getMaxLevel() + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodEnchantTableAboveVanilla(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("sharpness", 10);
        int raised = maxOfferedLevel(helper, Enchants.SHARPNESS, new ItemStack(Items.BOOK));
        helper.assertTrue(raised > 5,
            "With capmod cap 10, an enchant-table Sharpness entry above vanilla 5 should be offered (got max " + raised
                + ")");

        ETTestHelper.setEnchantCap("sharpness", -1);
        int vanilla = maxOfferedLevel(helper, Enchants.SHARPNESS, new ItemStack(Items.BOOK));
        helper.assertTrue(vanilla > 0 && vanilla <= 5,
            "With capmod off, Sharpness enchant-table entries must stay within vanilla 1..5 (got max " + vanilla + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodEnchantCommandRejectsAboveRaisedCap(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("sharpness", 10);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        player.getInventory().setStack(0, sword);
        player.getInventory().selectedSlot = 0;
        MinecraftServer server = helper.getWorld().getServer();
        server.getCommandManager().executeWithPrefix(player.getCommandSource().withLevel(4),
            "enchant @s minecraft:sharpness 11");
        int overCap = EnchantmentHelper.getLevel(Enchants.SHARPNESS, player.getInventory().getStack(0));
        helper.assertTrue(overCap == 0,
            "Sharpness 11 exceeds the raised cap of 10 and must be rejected (got " + overCap + ")");

        server.getCommandManager().executeWithPrefix(player.getCommandSource().withLevel(4),
            "enchant @s minecraft:sharpness 10");
        int atCap = EnchantmentHelper.getLevel(Enchants.SHARPNESS, player.getInventory().getStack(0));
        helper.assertTrue(atCap == 10, "Sharpness 10 is exactly at the raised cap and must apply (got " + atCap + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void capmodEnchantCommandAppliesHighestCap(TestContext helper) {
        ETTestHelper.setCapmod(true);
        ETTestHelper.setEnchantCap("sharpness", 255);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        player.getInventory().setStack(0, new ItemStack(Items.NETHERITE_SWORD));
        player.getInventory().selectedSlot = 0;
        helper.getWorld().getServer().getCommandManager().executeWithPrefix(player.getCommandSource().withLevel(4),
            "enchant @s minecraft:sharpness 255");
        int level = EnchantmentHelper.getLevel(Enchants.SHARPNESS, player.getInventory().getStack(0));
        helper.assertTrue(level == 255, "Sharpness 255 must apply at the highest cap (got " + level + ")");
        helper.complete();
    }

    private static int maxOfferedLevel(TestContext helper, RegistryEntry<Enchantment> target, ItemStack stack) {
        int best = 0;
        for (int power = 1; power <= 300; power++) {
            for (EnchantmentLevelEntry entry : ETTestHelper.tableEntries(stack, power)) {
                if (entry.enchantment.equals(target) && entry.level > best)
                    best = entry.level;
            }
        }
        return best;
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void everyVanillaEnchantmentHasItsSettings(TestContext helper) {
        ETTestHelper.setConfig(Map.of("capmod_enabled", "false", "enchant_weights_enabled", "false",
            "disable_enchantments_enabled", "false"));
        Set<String> missing = new TreeSet<>();
        Set<String> wrong = new TreeSet<>();
        for (Identifier id : Enchants.registry().getIds()) {
            if (!Identifier.DEFAULT_NAMESPACE.equals(id.getNamespace()))
                continue;
            String path = id.getPath();
            for (String key : List.of(path, "trade_" + path, "weight_" + path)) {
                if (!ETConfigSchema.defaults().containsKey(key))
                    missing.add(key);
            }
            if (!missing.isEmpty())
                continue;
            Enchantment enchantment = Enchants.of(path).value();
            if (!ETConfigSchema.descriptionOf(path).arguments().contains(enchantment.getMaxLevel()))
                wrong.add(path + " maximum is " + enchantment.getMaxLevel());
            if (!ETConfigSchema.descriptionOf("weight_" + path).arguments().contains(enchantment.getWeight()))
                wrong.add(path + " weight is " + enchantment.getWeight());
        }

        helper.assertTrue(missing.isEmpty(), "every vanilla enchantment needs its settings, missing " + missing);
        helper.assertTrue(wrong.isEmpty(), "descriptions must state the vanilla values, but " + wrong);
        helper.complete();
    }
}
