package com.adibarra.enchanttweaker.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * per-world settings in the gametest world, removing the world file after every
 * test
 */
public class WorldSettingsGameTest implements ETGameTest {

    @GameTest
    public void createCopiesGlobalValuesAndWorldFileWins(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Path file = ETConfig.worldFile();
        String global = ETConfig.globalStorage().getOrDefault("nte_max_cost", null);
        try {
            ETTestHelper.assertFalse(helper, Files.exists(file), "the gametest world starts without its own settings");
            ETTestHelper.assertTrue(helper, dispatch(server, "et world create") == 1, "world create should succeed");
            ETTestHelper.assertTrue(helper, Files.exists(file) && ETConfig.worldSettings(),
                "the world file should be active");
            ETTestHelper.assertTrue(helper, global.equals(ETConfig.storage().getOrDefault("nte_max_cost", null)),
                "the world file should start with the global values");
            ETTestHelper.assertTrue(helper, dispatch(server, "et world create") == 0,
                "a second create should report the file");

            ETTestHelper.assertTrue(helper, ETConfig.storage().setAllAndPersist(Map.of("nte_max_cost", "123")),
                "the world file should accept an edit");
            ETTestHelper.assertTrue(helper, dispatch(server, "et reload") == 1, "reload should read the world file");
            ETTestHelper.assertTrue(helper, "123".equals(ETConfig.getOrDefault("nte_max_cost", "?")),
                "the world value should be in effect");
            ETTestHelper.assertTrue(helper, global.equals(ETConfig.globalStorage().getOrDefault("nte_max_cost", null)),
                "the global value should stay as it was");

            ETConfig.enterWorld(server);
            ETTestHelper.assertTrue(helper,
                ETConfig.worldSettings() && "123".equals(ETConfig.getOrDefault("nte_max_cost", "?")),
                "starting the world again should pick up its own file");
        } finally {
            cleanUp(server);
        }
        helper.succeed();
    }

    @GameTest
    public void removeRestoresGlobalValues(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Path file = ETConfig.worldFile();
        String global = ETConfig.getOrDefault("nte_max_cost", "?");
        try {
            ETTestHelper.assertTrue(helper, dispatch(server, "et world remove confirm") == 0,
                "remove without a world file should fail");
            ETTestHelper.assertTrue(helper, ETConfig.createWorldSettings(server), "the world file should be created");
            ETTestHelper.assertTrue(helper, ETConfig.apply(Map.of("nte_max_cost", "123"), server),
                "the world value should save");
            ETTestHelper.assertTrue(helper, dispatch(server, "et world remove") == 1 && Files.exists(file),
                "remove without confirm should keep the file");
            ETTestHelper.assertTrue(helper, dispatch(server, "et world remove confirm") == 1,
                "confirmed remove should succeed");
            ETTestHelper.assertFalse(helper, Files.exists(file) || ETConfig.worldSettings(),
                "the world file should be gone");
            ETTestHelper.assertTrue(helper, global.equals(ETConfig.getOrDefault("nte_max_cost", "?")),
                "the global value should be back in effect");
        } finally {
            cleanUp(server);
        }
        helper.succeed();
    }

    @GameTest
    public void cosmeticKeysStayGlobal(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        String global = ETConfig.globalStorage().getOrDefault("shiny_name", null);
        String flipped = Boolean.toString(!Boolean.parseBoolean(global));
        try {
            ETTestHelper.assertTrue(helper, ETConfig.createWorldSettings(server), "the world file should be created");
            ETTestHelper.assertTrue(helper, ETConfig.storage().setAllAndPersist(Map.of("shiny_name", flipped)),
                "the world file should accept the edit");
            ETTestHelper.assertTrue(helper, ETConfig.reload(server), "the world file should reload");
            ETTestHelper.assertTrue(helper, global.equals(ETConfig.savedValues().get("shiny_name")),
                "a cosmetic key in the world file should be ignored");

            ETTestHelper.assertTrue(helper, ETConfig.apply(Map.of("shiny_name", global), server),
                "the cosmetic key should save");
            ETTestHelper.assertTrue(helper, flipped.equals(ETConfig.storage().getOrDefault("shiny_name", null)),
                "saving a cosmetic key should not touch the world file");
            ETTestHelper.assertTrue(helper, global.equals(ETConfig.globalStorage().getOrDefault("shiny_name", null)),
                "saving a cosmetic key should write the global file");
        } finally {
            ETConfig.globalStorage().setAllAndPersist(Map.of("shiny_name", global));
            cleanUp(server);
        }
        helper.succeed();
    }

    @GameTest
    public void rejectedGameplayPartSavesNoCosmetics(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        String global = ETConfig.globalStorage().getOrDefault("shiny_name", null);
        String flipped = Boolean.toString(!Boolean.parseBoolean(global));
        String tooLong = "minecraft:" + "a".repeat(40000);
        try {
            ETTestHelper.assertTrue(helper, ETConfig.createWorldSettings(server), "the world file should be created");
            ETTestHelper.assertFalse(helper,
                ETConfig.apply(Map.of("shiny_name", flipped, "protection_bypass_types", tooLong), server),
                "a batch with a rejected gameplay value should fail");
            ETTestHelper.assertTrue(helper, global.equals(ETConfig.globalStorage().getOrDefault("shiny_name", null)),
                "the cosmetic part should not be saved when the gameplay part is rejected");
            ETTestHelper.assertTrue(helper, global.equals(ETConfig.savedValues().get("shiny_name")),
                "the published cosmetic value should be unchanged");
        } finally {
            ETConfig.globalStorage().setAllAndPersist(Map.of("shiny_name", global));
            cleanUp(server);
        }
        helper.succeed();
    }

    @GameTest
    public void worldModEnabledFalseIsVanilla(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        try {
            ETTestHelper.assertTrue(helper, ETConfig.createWorldSettings(server), "the world file should be created");
            ETTestHelper.assertTrue(
                helper, ETConfig.apply(Map.of("capmod_enabled", "true", "sharpness", "3",
                    "disable_enchantments_enabled", "true", "disable_enchantments", "minecraft:mending"), server),
                "the world tweaks should save");
            ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() == 3, "the cap should apply");
            ETTestHelper.assertTrue(helper, ADUtils.isDisabled(Enchants.MENDING.value()),
                "the listed enchantment should be disabled");
            ETTestHelper.assertTrue(helper, ADUtils.isDisabled(Enchants.TAGGED.value()),
                "the tagged enchantment should be disabled");

            ETTestHelper.assertTrue(helper, dispatch(server, "et config mod_enabled false") == 1,
                "mod_enabled should save");
            ETTestHelper.assertFalse(helper, ETConfig.enabled("mod_enabled"), "the mod should be off in this world");
            ETTestHelper.assertFalse(helper, ETConfig.needsRestart("mod_enabled", "true"),
                "a world switch needs no restart");
            ETTestHelper.assertTrue(helper, ETConfig.reason("mod_enabled").isEmpty(),
                "a world switch is not a restart change");
            ETTestHelper.assertFalse(helper, ETConfig.reason("sharpness").isEmpty(),
                "the reason should explain the world switch");
            ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() == 5,
                "the vanilla max should be back");
            ETTestHelper.assertFalse(helper, ADUtils.isDisabled(Enchants.MENDING.value()),
                "the listed enchantment should be back");
            ETTestHelper.assertFalse(helper, ADUtils.isDisabled(Enchants.TAGGED.value()),
                "the tagged enchantment should be back");

            ETTestHelper.assertTrue(helper, dispatch(server, "et config mod_enabled true") == 1,
                "mod_enabled should save");
            ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() == 3,
                "the cap should apply again");
            ETTestHelper.assertTrue(helper, ADUtils.isDisabled(Enchants.MENDING.value()),
                "the enchantment should be disabled again");
        } finally {
            cleanUp(server);
        }
        helper.succeed();
    }

    @GameTest
    public void configSetWritesWorldFile(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Path globalFile = Path.of(ETConfig.globalStorage().getConfigPath());
        try {
            byte[] before = Files.readAllBytes(globalFile);
            ETTestHelper.assertTrue(helper, ETConfig.createWorldSettings(server), "the world file should be created");
            ETTestHelper.assertTrue(helper, dispatch(server, "et config nte_max_cost 321") == 1,
                "the set should succeed");
            ETTestHelper.assertTrue(helper, Files.readString(ETConfig.worldFile()).contains("nte_max_cost=321"),
                "the world file should hold the new value");
            ETTestHelper.assertTrue(helper, Arrays.equals(before, Files.readAllBytes(globalFile)),
                "the global file should be untouched");
            ETTestHelper.assertTrue(helper,
                dispatch(server, "et reload") == 1 && "321".equals(ETConfig.getOrDefault("nte_max_cost", "?")),
                "the value should survive a reload");
        } catch (IOException e) {
            throw new RuntimeException("reading the config files failed", e);
        } finally {
            cleanUp(server);
        }
        helper.succeed();
    }

    @GameTest
    public void brokenWorldFileKeepsValuesAndSetsReason(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        String global = ETConfig.getOrDefault("nte_max_cost", "?");
        try {
            Files.createDirectories(ETConfig.worldFile());
            ETTestHelper.assertTrue(helper, dispatch(server, "et reload") == 0,
                "reloading a broken world file should fail");
            ETTestHelper.assertTrue(helper, ETConfig.worldFailed() && !ETConfig.worldSettings(),
                "the world should be marked failed");
            ETTestHelper.assertTrue(helper, global.equals(ETConfig.getOrDefault("nte_max_cost", "?")),
                "the previous values should stay active");
            ETTestHelper.assertTrue(helper, ETConfig.reason("nte_max_cost").contains("could not be loaded"),
                "the reason should explain the failure");
            ETTestHelper.assertTrue(helper, dispatch(server, "et config nte_max_cost 5") == 0,
                "gameplay edits should not go to the global file instead");
            ETTestHelper.assertTrue(helper, global.equals(ETConfig.globalStorage().getOrDefault("nte_max_cost", null)),
                "the global file should keep its value");
        } catch (IOException e) {
            throw new RuntimeException("creating the broken world file failed", e);
        } finally {
            cleanUp(server);
        }
        ETTestHelper.assertFalse(helper, ETConfig.worldFailed(), "removing the broken file should clear the failure");
        helper.succeed();
    }

    private static void cleanUp(MinecraftServer server) {
        if (!ETConfig.removeWorldSettings(server))
            throw new IllegalStateException("the world settings file could not be removed");
    }

    private static int dispatch(MinecraftServer server, String command) {
        try {
            return server.getCommands().getDispatcher().execute(command, server.createCommandSourceStack());
        } catch (CommandSyntaxException e) {
            throw new RuntimeException("command dispatch failed: " + command, e);
        }
    }
}
