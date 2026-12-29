package com.adibarra.enchanttweaker.test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.commands.suggestions.ValueSuggestion;

public class CommandsGameTest {
    @GameTest
    public void listCategoryExecutes(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        int result = dispatch(server, "et config list all");
        ETTestHelper.assertTrue(helper, result >= 1, "config list all should succeed");
        helper.succeed();
    }

    @GameTest
    public void listInvalidCategoryFails(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        int result = dispatch(server, "et config list notacategory");
        ETTestHelper.assertTrue(helper, result == 0, "unknown category should fail (return 0)");
        helper.succeed();
    }

    @GameTest
    public void listNamedCategoryAndPage(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ETTestHelper.assertTrue(helper, dispatch(server, "et config list anvil_tweaks") >= 1,
            "listing a named category should succeed");
        ETTestHelper.assertTrue(helper, dispatch(server, "et config list all 2") >= 1,
            "listing page 2 of all keys should succeed");
        helper.succeed();
    }

    @GameTest
    public void listOutOfRangePageFails(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ETTestHelper.assertTrue(helper, dispatch(server, "et config list all 9999") == 0,
            "an out-of-range page should fail (return 0)");
        helper.succeed();
    }

    @GameTest
    public void listRendersEmptyValues(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CapturingOutput out = new CapturingOutput();
        int result = dispatchCapturing(server, "et config list other_tweaks", out);
        ETTestHelper.assertTrue(helper, result >= 1, "listing other_tweaks should succeed");
        ETTestHelper.assertTrue(helper, out.text().contains("(empty)"),
            "an empty-valued key (disable_enchantments) should render as (empty) (got: " + out.text() + ")");
        helper.succeed();
    }

    @GameTest
    public void getCommandThroughDispatch(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ETTestHelper.assertTrue(helper, dispatch(server, "et config cheap_names") >= 1,
            "GET of an existing key should succeed");
        ETTestHelper.assertTrue(helper, dispatch(server, "et config does_not_exist") == 0,
            "GET of a nonexistent key should fail (return 0)");
        helper.succeed();
    }

    @GameTest
    public void trailingWhitespaceGetsAndQuotedEmptyClearsList(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Map<String, String> originalConfig = ETTestHelper.snapshotConfig("disable_enchantments");
        Path path = Path.of(ETConfig.storage().getConfigPath());
        try {
            ETTestHelper.assertTrue(helper, dispatch(server, "et config disable_enchantments sharpness,mending") == 1,
                "the list must start with persisted restrictions");
            byte[] beforeGet = Files.readAllBytes(path);

            ETTestHelper.assertTrue(helper, dispatch(server, "et config disable_enchantments \t  ") == 1,
                "separator whitespace without a value must perform a GET");
            ETTestHelper.assertTrue(helper,
                "sharpness,mending".equals(ETConfig.storage().getOrDefault("disable_enchantments", "")),
                "a trailing-whitespace GET must not clear the saved restrictions");
            ETTestHelper.assertTrue(helper,
                "sharpness,mending".equals(ETConfig.getOrDefault("disable_enchantments", "")),
                "a trailing-whitespace GET must leave runtime restrictions active");
            ETTestHelper.assertTrue(helper, Arrays.equals(beforeGet, Files.readAllBytes(path)),
                "a trailing-whitespace GET must leave every file byte untouched");

            ETTestHelper.assertTrue(helper, dispatch(server, "et config disable_enchantments \"\" \t ") == 1,
                "an explicitly quoted empty value must still perform a SET");
            ETTestHelper.assertTrue(helper,
                ETConfig.storage().getOrDefault("disable_enchantments", "missing").isEmpty(),
                "an explicitly empty value must clear the saved list");
            ETTestHelper.assertTrue(helper, ETConfig.getOrDefault("disable_enchantments", "missing").isEmpty(),
                "an explicitly empty value must clear the active restrictions");
            ETTestHelper.assertTrue(helper, dispatch(server, "et reload") == 1,
                "the cleared list must reload successfully");
            ETTestHelper.assertTrue(helper, ETConfig.getOrDefault("disable_enchantments", "missing").isEmpty(),
                "the explicitly cleared list must remain empty after reading it back from disk");
        } catch (java.io.IOException e) {
            throw new RuntimeException("optional config value dispatch failed", e);
        } finally {
            ETConfig.storage().setAllAndPersist(originalConfig);
            ETConfig.refresh();
        }
        helper.succeed();
    }

    @GameTest
    public void reservedKeyGetAllowed(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ETTestHelper.assertTrue(helper, dispatch(server, "et config config_version") >= 1,
            "GET of a reserved key should be allowed even though SET/RESET are rejected");
        helper.succeed();
    }

    @GameTest
    public void reloadRereadsDisk(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Map<String, String> originalConfig = ETTestHelper.snapshotConfig("cheap_names");
        try {
            ETTestHelper.setConfigValue("cheap_names", "true");
            ETTestHelper.assertTrue(helper, ETConfig.storage().getOrDefault("cheap_names", false),
                "precondition: cheap_names should be true in memory before reload");
            int result = dispatch(server, "et reload");
            ETTestHelper.assertTrue(helper, result >= 1, "reload should succeed");
            ETTestHelper.assertTrue(helper,
                Objects.equals(originalConfig.get("cheap_names"), ETConfig.storage().getOrDefault("cheap_names", null)),
                "reload should restore cheap_names to its on-disk value");
        } finally {
            ETTestHelper.setConfig(originalConfig);
        }
        helper.succeed();
    }

    @GameTest
    public void resetSingleKeyRestoresDefault(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Map<String, String> originalConfig = ETTestHelper.snapshotConfig("cheap_names");
        try {
            ETTestHelper.setFeature("cheap_names", true);
            int result = dispatch(server, "et config reset cheap_names");
            ETTestHelper.assertTrue(helper, result >= 1, "reset cheap_names should succeed");
            ETTestHelper.assertTrue(helper, !ETConfig.storage().getOrDefault("cheap_names", true),
                "cheap_names should be restored to its default (false)");
        } finally {
            ETConfig.storage().setAllAndPersist(originalConfig);
            ETConfig.refresh();
        }
        helper.succeed();
    }

    @GameTest
    public void resetAllRestoresDefaults(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        String[] keys = ETConfig.storage().getKeys().toArray(new String[0]);
        Map<String, String> originalConfig = ETTestHelper.snapshotConfig(keys);
        try {
            ETTestHelper.setFeature("cheap_names", true);
            ETTestHelper.setFeature("god_armor", true);
            ETTestHelper.setConfigValue("nte_max_cost", "100");
            int result = dispatch(server, "et config reset all");
            ETTestHelper.assertTrue(helper, result >= 1, "reset all should succeed");
            ETTestHelper.assertTrue(helper, !ETConfig.storage().getOrDefault("cheap_names", true),
                "cheap_names should be restored to default");
            ETTestHelper.assertTrue(helper, !ETConfig.storage().getOrDefault("god_armor", true),
                "god_armor should be restored to default");
            ETTestHelper.assertTrue(helper, ETConfig.storage().getOrDefault("nte_max_cost", -1) == 2147483647,
                "nte_max_cost should be restored to default");
            ETTestHelper.assertTrue(helper, "1".equals(ETConfig.storage().getOrDefault("config_version", "?")),
                "config_version should remain 1 after reset all");
        } finally {
            ETConfig.storage().setAllAndPersist(originalConfig);
            ETConfig.refresh();
        }
        helper.succeed();
    }

    @GameTest
    public void resetBareAndNonexistent(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ETTestHelper.assertTrue(helper, dispatch(server, "et config reset") == 1,
            "bare reset should print usage and return SINGLE_SUCCESS");
        ETTestHelper.assertTrue(helper, dispatch(server, "et config reset not_a_real_key") == 0,
            "resetting a nonexistent key should fail (return 0)");
        helper.succeed();
    }

    @GameTest
    public void resetAllPersistsDefaultsToDisk(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        String path = ETConfig.storage().getConfigPath();
        String[] keys = ETConfig.storage().getKeys().toArray(new String[0]);
        Map<String, String> originalConfig = ETTestHelper.snapshotConfig(keys);
        ETTestHelper.assertTrue(helper, path != null, "config path should be resolvable");
        try {
            ETTestHelper.assertTrue(helper, dispatch(server, "et config nte_max_cost 500") >= 1,
                "set nte_max_cost 500 should succeed");
            ETTestHelper.assertTrue(helper, dispatch(server, "et config reset all") >= 1, "reset all should succeed");
            String fileText = Files.readString(Path.of(path));
            ETTestHelper.assertTrue(helper, fileText.contains("nte_max_cost=2147483647"),
                "reset all should persist the bundled default nte_max_cost=2147483647 to disk");
            ETTestHelper.assertTrue(helper, !fileText.contains("nte_max_cost=500"),
                "the transient value 500 must not remain in the file after reset all");
            ETTestHelper.assertTrue(helper, fileText.contains("config_version=1"),
                "config_version=1 (reserved) should survive reset all");
        } catch (java.io.IOException e) {
            throw new RuntimeException("failed to read config file", e);
        } finally {
            ETConfig.storage().setAllAndPersist(originalConfig);
            ETConfig.refresh();
        }
        helper.succeed();
    }

    @GameTest
    public void configCommandsRejectPersistenceFailure(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        String path = ETConfig.storage().getConfigPath();
        ETTestHelper.assertTrue(helper, path != null, "config path should be resolvable");
        Path configPath = Path.of(path);
        Path backup = null;
        Map<String, String> originalConfig = ETTestHelper.snapshotConfig("cheap_names");
        Map<String, String> effectiveBefore = ETConfig.effectiveValues();
        try {
            backup = Files.createTempFile(configPath.getParent(), "et-persist-failure-", ".properties");
            Files.delete(backup);
            Files.move(configPath, backup);
            Files.createDirectory(configPath);

            CapturingOutput setOutput = new CapturingOutput();
            ETTestHelper.assertTrue(helper, dispatchCapturing(server, "et config cheap_names true", setOutput) == 0,
                "set must fail when the config file cannot be read");
            ETTestHelper.assertTrue(helper,
                Objects.equals(originalConfig.get("cheap_names"), ETConfig.storage().getOrDefault("cheap_names", null)),
                "failed set must leave memory unchanged");

            CapturingOutput resetOutput = new CapturingOutput();
            ETTestHelper.assertTrue(helper, dispatchCapturing(server, "et config reset cheap_names", resetOutput) == 0,
                "single-key reset must fail when the config file cannot be read");
            ETTestHelper.assertTrue(helper,
                Objects.equals(originalConfig.get("cheap_names"), ETConfig.storage().getOrDefault("cheap_names", null)),
                "failed single-key reset must leave memory unchanged");

            CapturingOutput resetAllOutput = new CapturingOutput();
            ETTestHelper.assertTrue(helper, dispatchCapturing(server, "et config reset all", resetAllOutput) == 0,
                "reset all must fail when the config file cannot be read");
            ETTestHelper.assertTrue(helper,
                Objects.equals(originalConfig.get("cheap_names"), ETConfig.storage().getOrDefault("cheap_names", null)),
                "failed reset all must leave memory unchanged");
            ETTestHelper.assertTrue(helper, dispatch(server, "et reload") == 0,
                "reload must report failure when the configuration is unreadable");
            ETTestHelper.assertTrue(helper, ETConfig.effectiveValues().equals(effectiveBefore),
                "failed reload must leave the previous effective snapshot intact");
        } catch (java.io.IOException e) {
            throw new RuntimeException("config persistence failure setup failed", e);
        } finally {
            try {
                if (Files.isDirectory(configPath))
                    Files.delete(configPath);
                if (backup != null && Files.exists(backup))
                    Files.move(backup, configPath);
            } catch (java.io.IOException e) {
                throw new RuntimeException("config persistence failure cleanup failed", e);
            }
            ETTestHelper.setConfig(originalConfig);
        }
        helper.succeed();
    }

    @GameTest
    public void permissionLevelTwoGate(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        CommandSourceStack playerSource = player.createCommandSourceStack();

        ETTestHelper.assertTrue(helper, !Commands.LEVEL_GAMEMASTERS.check(playerSource.permissions()),
            "mock player should be below permission level 2");

        boolean denied = false;
        try {
            server.getCommands().getDispatcher().execute("et config list", playerSource);
        } catch (CommandSyntaxException e) {
            denied = true;
        }
        ETTestHelper.assertTrue(helper, denied, "a source below level 2 should be denied (dispatch throws)");

        ETTestHelper.assertTrue(helper, dispatch(server, "et config list") >= 1,
            "the level-4 server source should be allowed");
        helper.succeed();
    }

    @GameTest
    public void setBoolAliasesThroughDispatch(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Map<String, String> originalConfig = ETTestHelper.snapshotConfig("cheap_names");
        try {
            ETTestHelper.assertTrue(helper, dispatch(server, "et config cheap_names YeS") >= 1,
                "'YeS' should be accepted");
            ETTestHelper.assertTrue(helper, "true".equals(ETConfig.storage().getOrDefault("cheap_names", null)),
                "'YeS' should normalize to 'true' (got " + ETConfig.storage().getOrDefault("cheap_names", null) + ")");

            ETTestHelper.assertTrue(helper, dispatch(server, "et config cheap_names oFf") >= 1,
                "'oFf' should be accepted");
            ETTestHelper.assertTrue(helper, "false".equals(ETConfig.storage().getOrDefault("cheap_names", null)),
                "'oFf' should normalize to 'false' (got " + ETConfig.storage().getOrDefault("cheap_names", null) + ")");
        } finally {
            ETConfig.storage().setAllAndPersist(originalConfig);
            ETConfig.refresh();
        }
        helper.succeed();
    }

    @GameTest
    public void setInvalidValueRejected(GameTestHelper helper) {
        assertRejectedUnchanged(helper, helper.getLevel().getServer(), "nte_max_cost", "banana");
        helper.succeed();
    }

    @GameTest
    public void setValidValueThroughDispatch(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Map<String, String> originalConfig = ETTestHelper.snapshotConfig("nte_max_cost");
        try {
            int result = dispatch(server, "et config nte_max_cost 500");
            ETTestHelper.assertTrue(helper, result >= 1, "valid set should succeed");
            ETTestHelper.assertTrue(helper, ETConfig.storage().getOrDefault("nte_max_cost", -1) == 500,
                "nte_max_cost should be updated to 500 (got " + ETConfig.storage().getOrDefault("nte_max_cost", -1)
                    + ")");
        } finally {
            ETConfig.storage().setAllAndPersist(originalConfig);
            ETConfig.refresh();
        }
        helper.succeed();
    }

    @GameTest
    public void setBooleanThroughDispatch(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Map<String, String> originalConfig = ETTestHelper.snapshotConfig("cheap_names");
        try {
            int result = dispatch(server, "et config cheap_names true");
            ETTestHelper.assertTrue(helper, result >= 1, "boolean set should succeed");
            ETTestHelper.assertTrue(helper, ETConfig.storage().getOrDefault("cheap_names", false),
                "cheap_names should be true after set");
        } finally {
            ETConfig.storage().setAllAndPersist(originalConfig);
            ETConfig.refresh();
        }
        helper.succeed();
    }

    @GameTest
    public void setCommaListThroughDispatch(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Map<String, String> originalConfig = ETTestHelper.snapshotConfig("protection_bypass_types");
        try {
            int result = dispatch(server, "et config protection_bypass_types magic,wither");
            ETTestHelper.assertTrue(helper, result >= 1, "comma-separated list set should succeed");
            String stored = ETConfig.storage().getOrDefault("protection_bypass_types", null);
            ETTestHelper.assertTrue(helper, "magic,wither".equals(stored),
                "protection_bypass_types should be 'magic,wither' (got '" + stored + "')");
        } finally {
            ETConfig.storage().setAllAndPersist(originalConfig);
            ETConfig.refresh();
        }
        helper.succeed();
    }

    @GameTest
    public void integerSchemaRejectionsThroughDispatch(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        assertRejectedUnchanged(helper, server, "nte_max_cost", "2147483648");
        assertRejectedUnchanged(helper, server, "nte_max_cost", "1.5");
        helper.succeed();
    }

    @GameTest
    public void decimalSchemaRejectionsThroughDispatch(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        assertRejectedUnchanged(helper, server, "anvil_damage_chance", "nan");
        assertRejectedUnchanged(helper, server, "anvil_damage_chance", "infinity");
        helper.succeed();
    }

    @GameTest
    public void booleanSchemaRejectionThroughDispatch(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        assertRejectedUnchanged(helper, server, "cheap_names", "banana");
        helper.succeed();
    }

    @GameTest
    public void resetReservedRejected(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        String before = ETConfig.storage().getOrDefault("config_version", null);
        int result = dispatch(server, "et config reset config_version");
        String after = ETConfig.storage().getOrDefault("config_version", null);
        ETTestHelper.assertTrue(helper, result == 0, "resetting a reserved key should fail (return 0)");
        ETTestHelper.assertTrue(helper, java.util.Objects.equals(before, after), "config_version must be unchanged");
        helper.succeed();
    }

    @GameTest
    public void setReservedRejected(GameTestHelper helper) {
        assertRejectedUnchanged(helper, helper.getLevel().getServer(), "config_version", "5");
        helper.succeed();
    }

    @GameTest
    public void masterSwitchPersistsWithoutChangingCurrentGameplay(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Map<String, String> originalConfig = ETTestHelper.snapshotConfig("mod_enabled", "capmod_enabled", "sharpness");
        try {
            ETTestHelper.setCapmod(true);
            ETTestHelper.setEnchantCap("sharpness", 10);
            ETTestHelper.assertTrue(helper, dispatch(server, "et config mod_enabled false") == 1,
                "saving the switch should succeed");
            ETTestHelper.assertFalse(helper, ETConfig.storage().getOrDefault("mod_enabled", true),
                "the new preference is saved");
            ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() == 10,
                "the currently installed gameplay must stay active until restart");
            ETTestHelper.assertTrue(helper, dispatch(server, "et config reset mod_enabled") == 1,
                "reset should succeed");
            ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() == 10,
                "resetting the startup preference must preserve the active gameplay");
        } finally {
            ETConfig.storage().setAllAndPersist(originalConfig);
            ETConfig.refresh();
        }
        helper.succeed();
    }

    @GameTest
    public void valueSuggestionCandidates(GameTestHelper helper) {
        RegistryAccess rm = helper.getLevel().registryAccess();

        List<String> bools = ValueSuggestion.candidatesFor("cheap_names", rm);
        ETTestHelper.assertTrue(helper, bools.contains("true") && bools.contains("false") && bools.size() == 2,
            "boolean candidates should be exactly [true, false]");

        Map<String, String> originalConfig = ETTestHelper.snapshotConfig("nte_max_cost");
        try {
            ETTestHelper.setConfigValue("nte_max_cost", "100");
            List<String> ints = ValueSuggestion.candidatesFor("nte_max_cost", rm);
            ETTestHelper.assertTrue(helper, ints.contains("100"),
                "integer candidates should contain the current value");
            ETTestHelper.assertTrue(helper, ints.contains("2147483647"),
                "integer candidates should contain the bundled default");
        } finally {
            ETTestHelper.setConfig(originalConfig);
        }
        List<String> enchants = ValueSuggestion.candidatesFor("disable_enchantments", rm);
        ETTestHelper.assertTrue(helper, enchants.contains("sharpness"),
            "enchantment candidates should contain 'sharpness'");
        List<String> expectedEnchantments = rm.lookupOrThrow(Registries.ENCHANTMENT).keySet().stream()
            .map(id -> Identifier.DEFAULT_NAMESPACE.equals(id.getNamespace()) ? id.getPath() : id.toString()).sorted()
            .toList();
        ETTestHelper.assertTrue(helper, enchants.equals(expectedEnchantments),
            "enchantment candidates should mirror the active dynamic registry");

        List<String> damageTypes = ValueSuggestion.candidatesFor("protection_bypass_types", rm);
        ETTestHelper.assertTrue(helper, damageTypes.contains("arrow"),
            "damage-type candidates should contain the bare vanilla path 'arrow'");

        helper.succeed();
    }

    @GameTest
    public void valueSuggestionSegmentCompletionThroughDispatch(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();

        List<String> first = completions(server, "et config disable_enchantments sharp");
        ETTestHelper.assertTrue(helper, first.contains("sharpness"),
            "'sharp' should suggest 'sharpness' (got " + first + ")");

        List<String> segment = completions(server, "et config disable_enchantments sharpness,mend");
        ETTestHelper.assertTrue(helper, segment.contains("sharpness,mending"),
            "'sharpness,mend' should suggest 'sharpness,mending' (got " + segment + ")");

        helper.succeed();
    }

    @GameTest
    public void valueSuggestionProviderThroughDispatch(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();

        List<String> bools = completions(server, "et config cheap_names ");
        ETTestHelper.assertTrue(helper, bools.contains("true") && bools.contains("false"),
            "boolean value completion should offer true and false (got " + bools + ")");

        List<String> dec = completions(server, "et config pw_cost_multiplier ");
        ETTestHelper.assertTrue(helper, dec.contains("1.33"),
            "decimal value completion should offer the current/default 1.33 (got " + dec + ")");

        List<String> ints = completions(server, "et config nte_max_cost ");
        ETTestHelper.assertTrue(helper, ints.contains("2147483647"),
            "integer value completion should offer the bundled default (got " + ints + ")");

        List<String> reserved = completions(server, "et config config_version ");
        ETTestHelper.assertTrue(helper, reserved.isEmpty(),
            "a reserved key should offer no value completions (got " + reserved + ")");

        List<String> unknown = completions(server, "et config not_a_real_key ");
        ETTestHelper.assertTrue(helper, unknown.isEmpty(),
            "an unknown key should offer no value completions (got " + unknown + ")");

        helper.succeed();
    }

    @GameTest
    public void enchanttweakerAliasDispatches(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ETTestHelper.assertTrue(helper, dispatch(server, "enchanttweaker config list") >= 1,
            "the enchanttweaker alias should route to the same command tree");
        helper.succeed();
    }

    @GameTest
    public void trivialExecutorsSucceed(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ETTestHelper.assertTrue(helper, dispatch(server, "et") == 1, "'et' base command should return SINGLE_SUCCESS");
        ETTestHelper.assertTrue(helper, dispatch(server, "et config") == 1,
            "'et config' usage should return SINGLE_SUCCESS");
        ETTestHelper.assertTrue(helper, dispatch(server, "et help") == 1, "'et help' should return SINGLE_SUCCESS");
        helper.succeed();
    }

    @GameTest
    public void setUnknownKeyRejected(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CapturingOutput out = new CapturingOutput();
        int result = dispatchCapturing(server, "et config not_a_real_key true", out);
        ETTestHelper.assertTrue(helper, result == 0, "setting an unknown key should fail (return 0)");
        ETTestHelper.assertTrue(helper, out.text().contains("does not exist"),
            "an unknown-key SET should report it does not exist (got: " + out.text() + ")");
        ETTestHelper.assertTrue(helper, ETConfig.storage().getOrDefault("not_a_real_key", null) == null,
            "a rejected SET must not create the key");
        helper.succeed();
    }

    @GameTest
    public void keyIsCaseInsensitiveThroughDispatch(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Map<String, String> originalConfig = ETTestHelper.snapshotConfig("cheap_names");
        ETTestHelper.assertTrue(helper, dispatch(server, "et config CHEAP_NAMES") >= 1,
            "GET of an uppercase key should resolve after lowercasing");
        try {
            ETTestHelper.assertTrue(helper, dispatch(server, "et config CHEAP_NAMES true") >= 1,
                "SET of an uppercase key should succeed");
            ETTestHelper.assertTrue(helper, ETConfig.storage().getOrDefault("cheap_names", false),
                "the lowercased key 'cheap_names' should be true after an uppercase SET");
        } finally {
            ETConfig.storage().setAllAndPersist(originalConfig);
            ETConfig.refresh();
        }
        helper.succeed();
    }

    @GameTest
    public void helpListsAllSubcommands(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CapturingOutput out = new CapturingOutput();
        int result = dispatchCapturing(server, "et help", out);
        ETTestHelper.assertTrue(helper, result == 1, "help should return SINGLE_SUCCESS");
        String text = out.text();
        for (String sub : new String[]{"config", "reload", "diagnose", "help"}) {
            ETTestHelper.assertTrue(helper, text.contains("/et " + sub),
                "help should list the '" + sub + "' subcommand (got: " + text + ")");
        }
        helper.succeed();
    }

    @GameTest
    public void outOfRangeValuesRejected(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        assertRejectedUnchanged(helper, server, "anvil_damage_chance", "2.0");
        assertRejectedUnchanged(helper, server, "nte_max_cost", "-5");
        helper.succeed();
    }

    @GameTest
    public void commaListStoredVerbatim(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Map<String, String> originalConfig = ETTestHelper.snapshotConfig("protection_bypass_types");
        try {
            ETTestHelper.assertTrue(helper,
                dispatch(server, "et config protection_bypass_types magic, example:custom_damage") == 1,
                "valid comma lists should accept namespaced IDs and interior spacing");
            String stored = ETConfig.storage().getOrDefault("protection_bypass_types", null);
            ETTestHelper.assertTrue(helper, "magic, example:custom_damage".equals(stored),
                "a valid list should preserve its interior spacing");
            assertRejectedUnchanged(helper, server, "protection_bypass_types", "Magic,,Wither");
        } finally {
            ETConfig.storage().setAllAndPersist(originalConfig);
            ETConfig.refresh();
        }
        helper.succeed();
    }

    @GameTest
    public void listKeyClearedViaReset(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Map<String, String> originalConfig = ETTestHelper.snapshotConfig("disable_enchantments");
        try {
            ETTestHelper.assertTrue(helper, dispatch(server, "et config disable_enchantments sharpness,mending") >= 1,
                "setting an enchantment comma list should succeed");
            ETTestHelper.assertTrue(helper,
                "sharpness,mending".equals(ETConfig.storage().getOrDefault("disable_enchantments", null)),
                "disable_enchantments should hold the comma list");

            ETTestHelper.assertTrue(helper, dispatch(server, "et config reset disable_enchantments") >= 1,
                "resetting the list key should succeed");
            ETTestHelper.assertTrue(helper, "".equals(ETConfig.storage().getOrDefault("disable_enchantments", null)),
                "reset should restore disable_enchantments to its empty default");
        } finally {
            ETConfig.storage().setAllAndPersist(originalConfig);
            ETConfig.refresh();
        }
        helper.succeed();
    }

    @GameTest
    public void clientLocalKeySetFromServer(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Map<String, String> originalConfig = ETTestHelper.snapshotConfig("roman_numerals");
        try {
            ETTestHelper.assertTrue(helper, dispatch(server, "et config roman_numerals false") >= 1,
                "setting a client-local key from the server should succeed");
            ETTestHelper.assertFalse(helper, ETConfig.storage().getOrDefault("roman_numerals", true),
                "roman_numerals should be false after the SET");
        } finally {
            ETConfig.storage().setAllAndPersist(originalConfig);
            ETConfig.refresh();
        }
        helper.succeed();
    }

    @GameTest
    public void overviewOmitsReservedOnlyCategory(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CapturingOutput out = new CapturingOutput();
        int result = dispatchCapturing(server, "et config list", out);
        ETTestHelper.assertTrue(helper, result >= 1, "overview should succeed");
        String text = out.text();
        ETTestHelper.assertTrue(helper, text.contains("anvil_tweaks"),
            "overview should list real categories like anvil_tweaks (got: " + text + ")");
        ETTestHelper.assertFalse(helper, text.contains("config_version"),
            "overview must not expose the reserved config_version key (got: " + text + ")");
        ETTestHelper.assertFalse(helper, text.contains("internal"),
            "overview must not list the reserved-only 'internal' category (got: " + text + ")");
        helper.succeed();
    }

    @GameTest
    public void perCategoryPageOutOfRange(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ETTestHelper.assertTrue(helper, dispatch(server, "et config list anvil_tweaks 2") == 0,
            "an out-of-range page for a single category should fail (return 0)");
        helper.succeed();
    }

    @GameTest
    public void namespacedTradeOverrideSurvivesCommandsAndReload(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Path path = Path.of(ETConfig.storage().getConfigPath());
        String original;
        try {
            original = Files.readString(path);
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
        try {
            ETTestHelper.assertTrue(helper, dispatch(server, "et config trade_minecraft:sharpness 2") == 1,
                "commands should create a valid namespaced trade override");
            ETTestHelper.assertTrue(helper,
                completions(server, "et config trade_minecraft:sha").contains("trade_minecraft:sharpness"),
                "completion should preserve namespaced keys as one command argument");
            ETTestHelper.assertTrue(helper, completions(server, "et config trade_minecraft:sharpness ").contains("2"),
                "value completion must begin after the complete namespaced key");
            assertRejectedUnchanged(helper, server, "trade_Minecraft:sharpness", "3");
            ETTestHelper.assertTrue(helper, dispatch(server, "et reload") == 1, "the override should be reloadable");
            ETTestHelper.assertTrue(helper, ETConfig.getOrDefault("trade_minecraft:sharpness", -1) == 2,
                "the reload must preserve the override");
            ETTestHelper.assertTrue(helper,
                dispatch(server, "et config reset trade_minecraft:sharpness") == 1
                    && ETConfig.getOrDefault("trade_minecraft:sharpness", 0) == -1,
                "single-key reset should accept a namespaced override");
            ETTestHelper.assertTrue(helper, dispatch(server, "et config trade_minecraft:sharpness 2") == 1,
                "the override should remain editable after resetting");
            ETTestHelper.assertTrue(helper, dispatch(server, "et config reset all") == 1,
                "reset all should include dynamic keys");
            ETTestHelper.assertTrue(helper, ETConfig.getOrDefault("trade_minecraft:sharpness", 0) == -1,
                "reset all must restore dynamic overrides to global fallback");
        } finally {
            try {
                Files.writeString(path, original);
            } catch (java.io.IOException e) {
                throw new RuntimeException(e);
            }
            ETConfig.reload(null);
        }
        helper.succeed();
    }

    private static int dispatch(MinecraftServer server, String command) {
        try {
            return server.getCommands().getDispatcher().execute(command, server.createCommandSourceStack());
        } catch (CommandSyntaxException e) {
            throw new RuntimeException("command dispatch failed: " + command, e);
        }
    }

    /**
     * dispatches through a level-four source records every feedback and error
     * message
     */
    private static int dispatchCapturing(MinecraftServer server, String command, CapturingOutput out) {
        CommandSourceStack source = server.createCommandSourceStack().withSource(out);
        try {
            return server.getCommands().getDispatcher().execute(command, source);
        } catch (CommandSyntaxException e) {
            throw new RuntimeException("command dispatch failed: " + command, e);
        }
    }

    /**
     * dispatches a rejected set and checks the value remains unchanged
     */
    private static void assertRejectedUnchanged(GameTestHelper helper, MinecraftServer server, String key,
        String value) {
        String before = ETConfig.storage().getOrDefault(key, null);
        int result = dispatch(server, "et config " + key + " " + value);
        String after = ETConfig.storage().getOrDefault(key, null);
        ETTestHelper.assertTrue(helper, result == 0,
            "set " + key + "=" + value + " should be rejected (return 0) but returned " + result);
        ETTestHelper.assertTrue(helper, Objects.equals(before, after),
            key + " must be unchanged after a rejected set (before=" + before + " after=" + after + ")");
    }

    private static List<String> completions(MinecraftServer server, String command) {
        ParseResults<CommandSourceStack> parse = server.getCommands().getDispatcher().parse(command,
            server.createCommandSourceStack());
        Suggestions suggestions = server.getCommands().getDispatcher().getCompletionSuggestions(parse).join();
        return suggestions.getList().stream().map(Suggestion::getText).toList();
    }

    private static final class CapturingOutput implements CommandSource {
        final List<Component> messages = new ArrayList<>();

        @Override
        public void sendSystemMessage(Component message) {
            messages.add(message);
        }

        @Override
        public boolean acceptsSuccess() {
            return true;
        }

        @Override
        public boolean acceptsFailure() {
            return true;
        }

        @Override
        public boolean shouldInformAdmins() {
            return false;
        }

        String text() {
            StringBuilder sb = new StringBuilder();
            for (Component t : messages) {
                sb.append(t.getString()).append('\n');
            }
            return sb.toString();
        }
    }
}
