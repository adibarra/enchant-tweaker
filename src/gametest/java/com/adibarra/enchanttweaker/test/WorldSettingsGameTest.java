package com.adibarra.enchanttweaker.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.server.MinecraftServer;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * per-world settings in the gametest world, removing the world file after every
 * test
 */
public class WorldSettingsGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void createCopiesGlobalValuesAndWorldFileWins(TestContext helper) {
        MinecraftServer server = helper.getWorld().getServer();
        Path file = ETConfig.worldFile();
        String global = ETConfig.globalStorage().getOrDefault("nte_max_cost", null);
        try {
            helper.assertFalse(Files.exists(file), "the gametest world starts without its own settings");
            helper.assertTrue(dispatch(server, "et world create") == 1, "world create should succeed");
            helper.assertTrue(Files.exists(file) && ETConfig.worldSettings(), "the world file should be active");
            helper.assertTrue(global.equals(ETConfig.storage().getOrDefault("nte_max_cost", null)),
                "the world file should start with the global values");
            helper.assertTrue(dispatch(server, "et world create") == 0, "a second create should report the file");

            helper.assertTrue(ETConfig.storage().setAllAndPersist(Map.of("nte_max_cost", "123")),
                "the world file should accept an edit");
            helper.assertTrue(dispatch(server, "et reload") == 1, "reload should read the world file");
            helper.assertTrue("123".equals(ETConfig.getOrDefault("nte_max_cost", "?")),
                "the world value should be in effect");
            helper.assertTrue(global.equals(ETConfig.globalStorage().getOrDefault("nte_max_cost", null)),
                "the global value should stay as it was");

            ETConfig.enterWorld(server);
            helper.assertTrue(ETConfig.worldSettings() && "123".equals(ETConfig.getOrDefault("nte_max_cost", "?")),
                "starting the world again should pick up its own file");
        } finally {
            cleanUp(server);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void removeRestoresGlobalValues(TestContext helper) {
        MinecraftServer server = helper.getWorld().getServer();
        Path file = ETConfig.worldFile();
        String global = ETConfig.getOrDefault("nte_max_cost", "?");
        try {
            helper.assertTrue(dispatch(server, "et world remove confirm") == 0,
                "remove without a world file should fail");
            helper.assertTrue(ETConfig.createWorldSettings(server), "the world file should be created");
            helper.assertTrue(ETConfig.apply(Map.of("nte_max_cost", "123"), server), "the world value should save");
            helper.assertTrue(dispatch(server, "et world remove") == 1 && Files.exists(file),
                "remove without confirm should keep the file");
            helper.assertTrue(dispatch(server, "et world remove confirm") == 1, "confirmed remove should succeed");
            helper.assertFalse(Files.exists(file) || ETConfig.worldSettings(), "the world file should be gone");
            helper.assertTrue(global.equals(ETConfig.getOrDefault("nte_max_cost", "?")),
                "the global value should be back in effect");
        } finally {
            cleanUp(server);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void cosmeticKeysStayGlobal(TestContext helper) {
        MinecraftServer server = helper.getWorld().getServer();
        String global = ETConfig.globalStorage().getOrDefault("shiny_name", null);
        String flipped = Boolean.toString(!Boolean.parseBoolean(global));
        try {
            helper.assertTrue(ETConfig.createWorldSettings(server), "the world file should be created");
            helper.assertTrue(ETConfig.storage().setAllAndPersist(Map.of("shiny_name", flipped)),
                "the world file should accept the edit");
            helper.assertTrue(ETConfig.reload(server), "the world file should reload");
            helper.assertTrue(global.equals(ETConfig.savedValues().get("shiny_name")),
                "a cosmetic key in the world file should be ignored");

            helper.assertTrue(ETConfig.apply(Map.of("shiny_name", global), server), "the cosmetic key should save");
            helper.assertTrue(flipped.equals(ETConfig.storage().getOrDefault("shiny_name", null)),
                "saving a cosmetic key should not touch the world file");
            helper.assertTrue(global.equals(ETConfig.globalStorage().getOrDefault("shiny_name", null)),
                "saving a cosmetic key should write the global file");
        } finally {
            ETConfig.globalStorage().setAllAndPersist(Map.of("shiny_name", global));
            cleanUp(server);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void rejectedGameplayPartSavesNoCosmetics(TestContext helper) {
        MinecraftServer server = helper.getWorld().getServer();
        String global = ETConfig.globalStorage().getOrDefault("shiny_name", null);
        String flipped = Boolean.toString(!Boolean.parseBoolean(global));
        String tooLong = "minecraft:" + "a".repeat(40000);
        try {
            helper.assertTrue(ETConfig.createWorldSettings(server), "the world file should be created");
            helper.assertFalse(
                ETConfig.apply(Map.of("shiny_name", flipped, "protection_bypass_types", tooLong), server),
                "a batch with a rejected gameplay value should fail");
            helper.assertTrue(global.equals(ETConfig.globalStorage().getOrDefault("shiny_name", null)),
                "the cosmetic part should not be saved when the gameplay part is rejected");
            helper.assertTrue(global.equals(ETConfig.savedValues().get("shiny_name")),
                "the published cosmetic value should be unchanged");
        } finally {
            ETConfig.globalStorage().setAllAndPersist(Map.of("shiny_name", global));
            cleanUp(server);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void worldModEnabledFalseIsVanilla(TestContext helper) {
        MinecraftServer server = helper.getWorld().getServer();
        try {
            helper.assertTrue(ETConfig.createWorldSettings(server), "the world file should be created");
            helper.assertTrue(ETConfig.apply(Map.of("capmod_enabled", "true", "sharpness", "3",
                "disable_enchantments_enabled", "true", "disable_enchantments", "minecraft:mending"), server),
                "the world tweaks should save");
            helper.assertTrue(Enchantments.SHARPNESS.getMaxLevel() == 3, "the cap should apply");
            helper.assertTrue(ADUtils.isDisabled(Enchantments.MENDING), "the listed enchantment should be disabled");
            helper.assertTrue(ADUtils.isDisabled(TaggedEnchantment.TAGGED),
                "the tagged enchantment should be disabled");

            helper.assertTrue(dispatch(server, "et config mod_enabled false") == 1, "mod_enabled should save");
            helper.assertFalse(ETConfig.enabled("mod_enabled"), "the mod should be off in this world");
            helper.assertFalse(ETConfig.needsRestart("mod_enabled", "true"), "a world switch needs no restart");
            helper.assertTrue(ETConfig.reason("mod_enabled").isEmpty(), "a world switch is not a restart change");
            helper.assertFalse(ETConfig.reason("sharpness").isEmpty(), "the reason should explain the world switch");
            helper.assertTrue(Enchantments.SHARPNESS.getMaxLevel() == 5, "the vanilla max should be back");
            helper.assertFalse(ADUtils.isDisabled(Enchantments.MENDING), "the listed enchantment should be back");
            helper.assertFalse(ADUtils.isDisabled(TaggedEnchantment.TAGGED), "the tagged enchantment should be back");

            helper.assertTrue(dispatch(server, "et config mod_enabled true") == 1, "mod_enabled should save");
            helper.assertTrue(Enchantments.SHARPNESS.getMaxLevel() == 3, "the cap should apply again");
            helper.assertTrue(ADUtils.isDisabled(Enchantments.MENDING), "the enchantment should be disabled again");
        } finally {
            cleanUp(server);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void configSetWritesWorldFile(TestContext helper) {
        MinecraftServer server = helper.getWorld().getServer();
        Path globalFile = Path.of(ETConfig.globalStorage().getConfigPath());
        try {
            byte[] before = Files.readAllBytes(globalFile);
            helper.assertTrue(ETConfig.createWorldSettings(server), "the world file should be created");
            helper.assertTrue(dispatch(server, "et config nte_max_cost 321") == 1, "the set should succeed");
            helper.assertTrue(Files.readString(ETConfig.worldFile()).contains("nte_max_cost=321"),
                "the world file should hold the new value");
            helper.assertTrue(Arrays.equals(before, Files.readAllBytes(globalFile)),
                "the global file should be untouched");
            helper.assertTrue(
                dispatch(server, "et reload") == 1 && "321".equals(ETConfig.getOrDefault("nte_max_cost", "?")),
                "the value should survive a reload");
        } catch (IOException e) {
            throw new RuntimeException("reading the config files failed", e);
        } finally {
            cleanUp(server);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void brokenWorldFileKeepsValuesAndSetsReason(TestContext helper) {
        MinecraftServer server = helper.getWorld().getServer();
        String global = ETConfig.getOrDefault("nte_max_cost", "?");
        try {
            Files.createDirectories(ETConfig.worldFile());
            helper.assertTrue(dispatch(server, "et reload") == 0, "reloading a broken world file should fail");
            helper.assertTrue(ETConfig.worldFailed() && !ETConfig.worldSettings(), "the world should be marked failed");
            helper.assertTrue(global.equals(ETConfig.getOrDefault("nte_max_cost", "?")),
                "the previous values should stay active");
            helper.assertTrue(ETConfig.reason("nte_max_cost").contains("could not be loaded"),
                "the reason should explain the failure");
            helper.assertTrue(dispatch(server, "et config nte_max_cost 5") == 0,
                "gameplay edits should not go to the global file instead");
            helper.assertTrue(global.equals(ETConfig.globalStorage().getOrDefault("nte_max_cost", null)),
                "the global file should keep its value");
        } catch (IOException e) {
            throw new RuntimeException("creating the broken world file failed", e);
        } finally {
            cleanUp(server);
        }
        helper.assertFalse(ETConfig.worldFailed(), "removing the broken file should clear the failure");
        helper.complete();
    }

    private static void cleanUp(MinecraftServer server) {
        if (!ETConfig.removeWorldSettings(server))
            throw new IllegalStateException("the world settings file could not be removed");
    }

    private static int dispatch(MinecraftServer server, String command) {
        try {
            return server.getCommandManager().getDispatcher().execute(command, server.getCommandSource());
        } catch (CommandSyntaxException e) {
            throw new RuntimeException("command dispatch failed: " + command, e);
        }
    }
}
