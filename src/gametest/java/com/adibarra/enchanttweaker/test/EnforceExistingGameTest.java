package com.adibarra.enchanttweaker.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import org.apache.commons.io.file.PathUtils;

import com.adibarra.enchanttweaker.ETConfig;

public class EnforceExistingGameTest implements ETGameTest {

    @GameTest
    public void enforceExistingCapsLevelsWithoutChangingItems(GameTestHelper helper) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchants.SHARPNESS, 7);
        ServerLevel world = helper.getLevel();
        Zombie target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        DamageSource source = world.damageSources().generic();
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "sharpness", "5", "enforce_existing", "false"));
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.SHARPNESS, sword) == 7,
            "without enforcement the stored Sharpness VII must count as VII");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.modifyDamage(world, sword, target, source, 0) == 4.0f,
            "without enforcement Sharpness VII must add 4 damage");

        ETTestHelper.setConfigValue("enforce_existing", "true");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.SHARPNESS, sword) == 5,
            "with enforcement Sharpness VII must act as the Sharpness V cap");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.modifyDamage(world, sword, target, source, 0) == 3.0f,
            "with enforcement Sharpness VII must add Sharpness V damage");
        ETTestHelper.assertTrue(helper,
            EnchantmentHelper.getEnchantmentsForCrafting(sword).getLevel(Enchants.SHARPNESS) == 7,
            "enforcement must not rewrite the stored level");

        ETTestHelper.setConfigValue("capmod_enabled", "false");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.SHARPNESS, sword) == 7,
            "caps must not apply while maximum levels are not modified");
        helper.succeed();
    }

    @GameTest
    public void enforceExistingIgnoresDisabledEnchantments(GameTestHelper helper) {
        ItemStack chestplate = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chestplate.enchant(Enchants.PROTECTION, 4);
        chestplate.enchant(Enchants.MENDING, 1);
        Zombie wearer = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        wearer.setItemSlot(EquipmentSlot.CHEST, chestplate);
        DamageSource source = helper.getLevel().damageSources().generic();
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "true", "disable_enchantments",
            "mending,protection", "enforce_existing", "false"));
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.MENDING, chestplate) == 1,
            "without enforcement an existing disabled Mending must still work");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getDamageProtection(helper.getLevel(), wearer, source) == 4,
            "without enforcement an existing disabled Protection IV must still protect");

        ETTestHelper.setConfigValue("enforce_existing", "true");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchants.MENDING, chestplate) == 0,
            "with enforcement a disabled Mending must act as missing");
        ETTestHelper.assertTrue(helper, EnchantmentHelper.getDamageProtection(helper.getLevel(), wearer, source) == 0,
            "with enforcement a disabled Protection must not protect");
        ETTestHelper.assertTrue(helper,
            EnchantmentHelper.getEnchantmentsForCrafting(chestplate).getLevel(Enchants.MENDING) == 1,
            "enforcement must not remove the stored enchantment");
        helper.succeed();
    }

    @GameTest
    public void enforceExistingUpdatesWornAttributes(GameTestHelper helper) {
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.enchant(Enchants.RESPIRATION, 3);
        Zombie wearer = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        wearer.setItemSlot(EquipmentSlot.HEAD, helmet);
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "respiration", "1", "disable_enchantments_enabled",
            "false", "disable_enchantments", "respiration", "enforce_existing", "false"));
        assertOxygenBonus(helper, wearer, 3, "without enforcement");
        ETTestHelper.setConfigValue("enforce_existing", "true");
        assertOxygenBonus(helper, wearer, 1, "after enforcing a cap of 1");
        ETTestHelper.setConfigValue("disable_enchantments_enabled", "true");
        assertOxygenBonus(helper, wearer, 0, "after disabling it");
        ETTestHelper.setConfigValue("enforce_existing", "false");
        assertOxygenBonus(helper, wearer, 3, "after turning enforcement off");
        ETTestHelper.setConfigValue("enforce_existing", "true");
        wearer.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        assertOxygenBonus(helper, wearer, 0, "after taking the helmet off in the same tick");
        helper.succeed();
    }

    private static void assertOxygenBonus(GameTestHelper helper, Zombie wearer, double expected, String when) {
        ETTestHelper.applyEquipment(wearer);
        double bonus = wearer.getAttributeValue(Attributes.OXYGEN_BONUS);
        ETTestHelper.assertTrue(helper, bonus == expected,
            when + ", worn Respiration III should act as level " + expected + " (got " + bonus + ")");
        ETTestHelper.assertTrue(helper, wearer.getAttributeValue(Attributes.ARMOR) == wearer.getArmorValue(),
            "the armor itself must keep protecting " + when);
    }

    @GameTest
    public void enforceExistingUpdatesSoulSpeedWhileWalking(GameTestHelper helper) {
        helper.setBlock(new BlockPos(0, 1, 0), Blocks.SOUL_SAND.defaultBlockState());
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        boots.enchant(Enchants.SOUL_SPEED, 3);
        Zombie wearer = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        double walking = wearer.getAttributeValue(Attributes.MOVEMENT_SPEED);
        wearer.setOnGround(true);
        wearer.setItemSlot(EquipmentSlot.FEET, boots);
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "true", "disable_enchantments", "soul_speed",
            "enforce_existing", "false"));
        ETTestHelper.applyEquipment(wearer);
        EnchantmentHelper.runLocationChangedEffects(helper.getLevel(), wearer);
        ETTestHelper.assertTrue(helper, wearer.getAttributeValue(Attributes.MOVEMENT_SPEED) > walking,
            "without enforcement Soul Speed must still speed up walking on soul sand");

        ETTestHelper.setConfigValue("enforce_existing", "true");
        ETTestHelper.applyEquipment(wearer);
        ETTestHelper.assertTrue(helper, wearer.getAttributeValue(Attributes.MOVEMENT_SPEED) == walking,
            "with enforcement a disabled Soul Speed must stop at once");
        helper.succeed();
    }

    @GameTest
    public void enforceExistingUpdatesWornItemsOnReload(GameTestHelper helper) throws IOException {
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.enchant(Enchants.RESPIRATION, 3);
        Zombie wearer = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        wearer.setItemSlot(EquipmentSlot.HEAD, helmet);

        MinecraftServer server = helper.getLevel().getServer();
        Path config = Path.of(ETConfig.storage().getConfigPath());
        byte[] savedConfig = Files.readAllBytes(config);
        List<String> enabled = List.copyOf(server.getPackRepository().getSelectedIds());
        Path pack = server.getWorldPath(LevelResource.DATAPACK_DIR).resolve("et_reload");
        Path tag = pack.resolve("data/enchanttweaker/tags/enchantment/disabled.json");
        try {
            ETTestHelper.assertTrue(helper,
                ETConfig.apply(Map.of("capmod_enabled", "false", "enforce_existing", "true"), server),
                "the settings must be saved, since a reload reads them from disk");
            assertOxygenBonus(helper, wearer, 3, "before the reload");
            Files.createDirectories(tag.getParent());
            Files.writeString(pack.resolve("pack.mcmeta"),
                "{\"pack\": {\"min_format\": 101, \"max_format\": 101, \"description\": \"reload test\"}}");
            Files.writeString(tag, "{\"values\": [\"minecraft:respiration\"]}");
            server.getPackRepository().reload();
            List<String> withPack = new ArrayList<>(enabled);
            withPack.add("file/et_reload");
            double[] duringReload = {-1};
            server.schedule(new TickTask(server.getTickCount() - 10, () -> {
                ETTestHelper.applyEquipment(wearer);
                duringReload[0] = wearer.getAttributeValue(Attributes.OXYGEN_BONUS);
            }));
            server.reloadResources(withPack).join();
            ETTestHelper.assertTrue(helper, duringReload[0] == 3,
                "the wearer must update before the new tags load (got " + duringReload[0] + ")");
            assertOxygenBonus(helper, wearer, 0, "after a reload disabled it");
            server.reloadResources(enabled).join();
            assertOxygenBonus(helper, wearer, 3, "after a reload allowed it again");
        } finally {
            Files.write(config, savedConfig);
            server.reloadResources(enabled).join();
            PathUtils.deleteDirectory(pack);
            server.getPackRepository().reload();
        }
        helper.succeed();
    }
}
