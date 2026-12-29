package com.adibarra.enchanttweaker.test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.EnchantTweaker;
import com.adibarra.utils.ADConfig;

public class ConfigSchemaGameTest {
    @GameTest
    public void schemaKeyLookupsNormalize(GameTestHelper helper) {
        ETTestHelper.assertTrue(helper, ETConfigSchema.typeOf(" CHEAP_NAMES ") == ETConfigSchema.ValueType.BOOLEAN,
            "typeOf should trim and lowercase keys");
        ETTestHelper.assertTrue(helper, ETConfigSchema.isValid(" CHEAP_NAMES ", "true"),
            "isValid should normalize keys");
        ETTestHelper.assertTrue(helper, ETConfigSchema.isReserved(" CONFIG_VERSION "),
            "isReserved should normalize keys");
        ETTestHelper.assertFalse(helper, ETConfigSchema.isReserved(null), "null reserved-key lookup should be false");
        ETTestHelper.assertTrue(helper,
            ETConfigSchema.defaultOf(" CHEAP_NAMES ").equals(ETConfigSchema.defaultOf("cheap_names")),
            "default lookup should normalize keys");
        ETTestHelper.assertTrue(helper,
            ETConfigSchema.descriptionOf(" CHEAP_NAMES ").equals(ETConfigSchema.descriptionOf("cheap_names")),
            "description lookup should accept normalized static keys");
        ETTestHelper.assertTrue(helper, "master_switch".equals(ETConfigSchema.categoryOf(" MOD_ENABLED ")),
            "categoryOf should normalize keys");
        ETTestHelper.assertTrue(helper,
            ETConfigSchema.keysIn(" ANVIL_TWEAKS ").equals(ETConfigSchema.keysIn("anvil_tweaks")),
            "keysIn should normalize category slugs");
        helper.succeed();
    }

    @GameTest
    public void schemaIsValid(GameTestHelper helper) {
        ETTestHelper.assertTrue(helper, ETConfigSchema.isValid("cheap_names", "true"),
            "cheap_names=true should be valid");
        ETTestHelper.assertTrue(helper, ETConfigSchema.isValid("cheap_names", "false"),
            "cheap_names=false should be valid");
        ETTestHelper.assertTrue(helper, !ETConfigSchema.isValid("cheap_names", "banana"),
            "cheap_names=banana should be invalid");
        ETTestHelper.assertFalse(helper, ETConfigSchema.isValid("cheap_names", null),
            "known keys must reject null values without throwing");

        ETTestHelper.assertTrue(helper, ETConfigSchema.isValid("nte_max_cost", "100"),
            "nte_max_cost=100 should be valid");
        ETTestHelper.assertTrue(helper, !ETConfigSchema.isValid("nte_max_cost", "banana"),
            "nte_max_cost=banana should be invalid");
        ETTestHelper.assertTrue(helper, !ETConfigSchema.isValid("nte_max_cost", "1.5"),
            "nte_max_cost=1.5 should be invalid");

        ETTestHelper.assertTrue(helper, ETConfigSchema.isValid("anvil_damage_chance", "0.5"),
            "anvil_damage_chance=0.5 should be valid");
        ETTestHelper.assertTrue(helper, !ETConfigSchema.isValid("anvil_damage_chance", "banana"),
            "anvil_damage_chance=banana should be invalid");
        ETTestHelper.assertTrue(helper, !ETConfigSchema.isValid("anvil_damage_chance", "Infinity"),
            "infinite decimal should be invalid");
        ETTestHelper.assertTrue(helper, !ETConfigSchema.isValid("anvil_damage_chance", "NaN"),
            "NaN decimal should be invalid");

        ETTestHelper.assertTrue(helper, ETConfigSchema.isValid("disable_enchantments", "sharpness,mending"),
            "list value should be valid");
        ETTestHelper.assertTrue(helper, ETConfigSchema.isValid("disable_enchantments", ""),
            "empty list value should be valid");
        helper.succeed();
    }

    @GameTest
    public void unknownAndMalformedKeysAreRejected(GameTestHelper helper) {
        ETTestHelper.assertTrue(helper, ETConfigSchema.option("not_a_real_key") == null,
            "unknown key should have no metadata");
        ETTestHelper.assertFalse(helper, ETConfigSchema.isValid("not_a_real_key", "anything"),
            "unknown settings must not be accepted by commands or configuration editors");
        ETTestHelper.assertFalse(helper, ETConfigSchema.isKnown(null), "null is not a known key");
        ETTestHelper.assertFalse(helper, ETConfigSchema.isDynamicKey("trade_Example:sharpness"),
            "uppercase namespaces must not alias a valid lowercase override");
        ETTestHelper.assertFalse(helper, ETConfigSchema.isDynamicKey("trade_:sharpness"),
            "an empty namespace is malformed");
        ETTestHelper.assertFalse(helper, ETConfigSchema.isDynamicKey("trade_example:"), "an empty path is malformed");
        ETTestHelper.assertFalse(helper, ETConfigSchema.isDynamicKey("trade_example:sharpness:extra"),
            "identifiers have exactly one namespace separator");
        ETTestHelper.assertTrue(helper, ETConfigSchema.option("trade_example:magic/sharpness") != null,
            "valid namespaced paths must be discoverable without a bundled property");
        ETTestHelper.assertTrue(helper, ETConfigSchema.isValid("trade_example:magic/sharpness", "-1"),
            "dynamic overrides accept the inheritance sentinel");
        ETTestHelper.assertFalse(helper, ETConfigSchema.isValid("trade_example:magic/sharpness", "-2"),
            "dynamic overrides share the static trade lower bound");
        helper.succeed();
    }

    @GameTest
    public void numericValidationAndLegacyClamping(GameTestHelper helper) {
        ETTestHelper.assertTrue(helper, ETConfigSchema.isValid("protection", "-1"),
            "the vanilla cap sentinel must remain valid");
        ETTestHelper.assertTrue(helper, ETConfigSchema.isValid("protection", "255"),
            "the maximum supported cap is valid");
        ETTestHelper.assertFalse(helper, ETConfigSchema.isValid("protection", "256"),
            "new cap edits must respect the upper bound");
        ETTestHelper.assertTrue(helper, "255".equals(ETConfigSchema.effectiveValue("protection", "256")),
            "legacy overlarge caps use the same upper bound as validation");
        ETTestHelper.assertTrue(helper, "-1".equals(ETConfigSchema.effectiveValue("protection", "-2")),
            "legacy negative caps below the sentinel must retain vanilla behavior");
        ETTestHelper.assertTrue(helper, "-1".equals(ETConfigSchema.effectiveValue("protection", "not a number")),
            "malformed caps must fall back to the registered-default sentinel");
        ETTestHelper.assertFalse(helper, ETConfigSchema.isValid("anvil_damage_chance", "1.01"),
            "new probability edits must reject values above one");
        ETTestHelper.assertTrue(helper, "1.0".equals(ETConfigSchema.effectiveValue("anvil_damage_chance", "1.01")),
            "legacy probability overflow saturates at one");
        ETTestHelper.assertTrue(helper, "0.0".equals(ETConfigSchema.effectiveValue("anvil_damage_chance", "-0.2")),
            "legacy probability underflow saturates at zero");
        ETTestHelper.assertFalse(helper, ETConfigSchema.isValid("more_mending_floor", "0.61"),
            "the repair floor cannot exceed the formula's upper cost bound");
        ETTestHelper.assertTrue(helper, "0.6".equals(ETConfigSchema.effectiveValue("more_mending_floor", "0.61")),
            "legacy repair floors clamp to the same upper bound");
        ETTestHelper.assertTrue(helper, "-2".equals(ETConfigSchema.normalizeValue("xp_scaling_step", "-2")),
            "decreasing XP curves must keep their signed coefficient");
        ETTestHelper.assertTrue(helper, "-7".equals(ETConfigSchema.effectiveValue("xp_scaling_base", "-7")),
            "XP clamps the result, not its starting coefficient");
        ETTestHelper.assertTrue(helper, "2.0".equals(ETConfigSchema.normalizeValue("more_infinity_pct", "2")),
            "Infinity is a coefficient with a clamped output, not a bounded input probability");
        ETTestHelper.assertTrue(helper, "true".equals(ETConfigSchema.normalizeValue("cheap_names", " TRUE ")),
            "accepted typed edits must be canonicalized");
        helper.succeed();
    }

    @GameTest
    public void legacyIdentifierListsKeepValidRestrictions(GameTestHelper helper) {
        String valid = " mending, example:magic/frost ";
        ETTestHelper.assertTrue(helper, valid.equals(ETConfigSchema.normalizeValue("disable_enchantments", valid)),
            "valid string content must not be silently rewritten when accepting an edit");
        String legacy = "mending, invalid namespace:bad, example:magic/frost,,";
        ETTestHelper.assertFalse(helper, ETConfigSchema.isValid("disable_enchantments", legacy),
            "new list edits must reject malformed identifiers");
        ETTestHelper.assertTrue(helper,
            "mending,example:magic/frost".equals(ETConfigSchema.effectiveValue("disable_enchantments", legacy)),
            "an invalid legacy token must not re-enable other disabled enchantments");
        ETTestHelper.assertFalse(helper, ETConfigSchema.isValid("disable_enchantments", "mending\ncheap_names=true"),
            "configuration values must not contain serialized extra lines");
        helper.succeed();
    }

    @GameTest
    public void schemaReservedKeys(GameTestHelper helper) {
        ETTestHelper.assertTrue(helper, ETConfigSchema.isReserved("config_version"),
            "config_version should be reserved");
        ETTestHelper.assertTrue(helper, !ETConfigSchema.isReserved("cheap_names"),
            "cheap_names should not be reserved");

        ETTestHelper.assertTrue(helper, !ETConfigSchema.defaults().containsKey("config_version"),
            "defaults() should exclude reserved keys");
        ETTestHelper.assertTrue(helper, !ETConfigSchema.keysIn("internal").contains("config_version"),
            "keysIn() should exclude reserved keys");
        helper.succeed();
    }

    @GameTest
    public void migrationOrdering(GameTestHelper helper) {
        ADConfig.Migration m1 = new ADConfig.Migration(1, map -> {
            map.put("new_name", map.remove("old_name"));
            map.put("trace", map.getOrDefault("trace", "") + "A");
        });
        ADConfig.Migration m2 = new ADConfig.Migration(2, map -> {
            map.put("color", "green");
            map.put("trace", map.getOrDefault("trace", "") + "B");
        });

        Map<String, String> config = new HashMap<>();
        config.put("old_name", "x");
        config.put("color", "red");
        config.put("trace", "");

        ADConfig.applyMigrations(config, List.of(m2, m1), 0, 2);

        ETTestHelper.assertTrue(helper, "x".equals(config.get("new_name")), "old_name should be renamed to new_name");
        ETTestHelper.assertTrue(helper, !config.containsKey("old_name"), "old_name should be removed by the rename");
        ETTestHelper.assertTrue(helper, "green".equals(config.get("color")), "color should be rewritten to green");
        ETTestHelper.assertTrue(helper, "AB".equals(config.get("trace")),
            "migrations should apply in ascending toVersion order (trace=AB)");
        ETTestHelper.assertTrue(helper, "2".equals(config.get(ADConfig.VERSION_KEY)),
            "VERSION_KEY should be stamped 2");
        helper.succeed();
    }

    @GameTest
    public void migrationSkip(GameTestHelper helper) {
        ADConfig.Migration m1 = new ADConfig.Migration(1, map -> map.put("new_name", map.remove("old_name")));
        ADConfig.Migration m2 = new ADConfig.Migration(2, map -> map.put("color", "green"));
        List<ADConfig.Migration> migrations = List.of(m1, m2);

        Map<String, String> a = new HashMap<>();
        a.put("old_name", "x");
        a.put("color", "red");
        ADConfig.applyMigrations(a, migrations, 1, 2);
        ETTestHelper.assertTrue(helper, a.containsKey("old_name"), "stored 1: rename (toVersion 1) should be skipped");
        ETTestHelper.assertTrue(helper, !a.containsKey("new_name"), "stored 1: new_name should not be created");
        ETTestHelper.assertTrue(helper, "green".equals(a.get("color")), "stored 1: toVersion-2 rewrite should apply");
        ETTestHelper.assertTrue(helper, "2".equals(a.get(ADConfig.VERSION_KEY)),
            "stored 1: VERSION_KEY should be stamped 2");

        Map<String, String> b = new HashMap<>();
        b.put("color", "red");
        ADConfig.applyMigrations(b, migrations, 2, 2);
        ETTestHelper.assertTrue(helper, "red".equals(b.get("color")), "stored 2: no transform should run");
        ETTestHelper.assertTrue(helper, "2".equals(b.get(ADConfig.VERSION_KEY)),
            "stored 2: VERSION_KEY should be stamped 2");

        Map<String, String> c = new HashMap<>();
        c.put("color", "red");
        ADConfig.applyMigrations(c, migrations, 3, 2);
        ETTestHelper.assertTrue(helper, "red".equals(c.get("color")), "newer config: values should be kept as-is");
        ETTestHelper.assertTrue(helper, "3".equals(c.get(ADConfig.VERSION_KEY)),
            "newer config: VERSION_KEY should remain at the stored version (3)");
        helper.succeed();
    }

    @GameTest
    public void migrateConfigKeyDiff(GameTestHelper helper) {
        Path tmp = ETTestHelper.createConfigFixture("et-migdiff-test-");
        try {
            Files.writeString(tmp, "cheap_names=true\nobsolete_key=stale_value\n");

            ADConfig cfg = new ADConfig(EnchantTweaker.MOD_NAME, tmp.getFileName().toString(), REAL_BUNDLED);

            ETTestHelper.assertTrue(helper, cfg.getOrDefault("cheap_names", false),
                "migrateConfig should preserve the user's customized cheap_names=true");
            ETTestHelper.assertTrue(helper, !cfg.getOrDefault("god_armor", true),
                "migrateConfig should add the missing god_armor key at its bundled default (false)");
            ETTestHelper.assertTrue(helper, !cfg.getKeys().contains("obsolete_key"),
                "migrateConfig should drop the stale obsolete_key");

            String fileText = Files.readString(tmp);
            ETTestHelper.assertTrue(helper, fileText.contains("god_armor="),
                "rewritten file should contain the added god_armor= line");
            ETTestHelper.assertTrue(helper, !fileText.contains("obsolete_key"),
                "rewritten file should not contain the dropped obsolete_key");
        } catch (IOException e) {
            throw new RuntimeException("migrateConfigKeyDiff I/O failed", e);
        } finally {
            ETTestHelper.deleteConfigFixture(tmp);
        }
        helper.succeed();
    }

    @GameTest
    public void migrateConfigPreservesNewerSchema(GameTestHelper helper) {
        Path tmp = null;
        String futureConfig = "config_version=999\nfuture_option=keep\ncheap_names=true\n";
        try {
            tmp = ETTestHelper.createConfigFixture("et-migfuture-test-");
            Files.writeString(tmp, futureConfig);
            ADConfig cfg = new ADConfig(EnchantTweaker.MOD_NAME, tmp.getFileName().toString(), REAL_BUNDLED);

            ETTestHelper.assertTrue(helper, "keep".equals(cfg.getOrDefault("future_option", "")),
                "newer-schema keys should remain available in memory");
            ETTestHelper.assertTrue(helper, cfg.getOrDefault("config_version", 0) == 999,
                "newer config_version should remain unchanged");
            ETTestHelper.assertTrue(helper, futureConfig.equals(Files.readString(tmp)),
                "newer-schema files should remain unchanged on disk");
        } catch (IOException e) {
            throw new RuntimeException("newer-schema preservation failed", e);
        } finally {
            ETTestHelper.deleteConfigFixture(tmp);
        }
        helper.succeed();
    }

    @GameTest
    public void newerSchemaDoesNotAliasMalformedNamespacedKeys(GameTestHelper helper) {
        Path path = ETTestHelper.createConfigFixture("et-newer-namespace-");
        byte[] original = ("# Future trading policy\r\nCONFIG_VERSION = 999\r\n Cheap_Names = TRUE \r\n"
            + " trade_example:sharpness = 0007 \r\ntrade_Example:sharpness=0\r\ntrade_example:Sharpness=1\r\n"
            + "trade_Example:frost=0\r\nfuture_option=keep").getBytes(StandardCharsets.UTF_8);
        try {
            Files.write(path, original);
            ADConfig config = new ADConfig(EnchantTweaker.MOD_NAME, path.getFileName().toString(), REAL_BUNDLED,
                ETConfigSchema::isDynamicKey);

            ETTestHelper.assertTrue(helper, config.isLoaded(), "a supported subset of a newer configuration must load");
            ETTestHelper.assertTrue(helper, config.getOrDefault("config_version", 0) == 999,
                "newer-schema loading must still normalize bundled key spelling");
            ETTestHelper.assertTrue(helper, config.getOrDefault("cheap_names", false),
                "bundled keys remain case-insensitive");
            ETTestHelper.assertTrue(helper, config.getOrDefault("trade_example:sharpness", -1) == 7,
                "uppercase namespace or path assignments must not replace a valid lowercase override");
            ETTestHelper.assertTrue(helper, config.getOrDefault("trade_example:frost", -1) == -1,
                "an uppercase-only namespace must not create a valid lowercase override");
            ETTestHelper.assertTrue(helper, "keep".equals(config.getOrDefault("future_option", "")),
                "unsupported future options must remain available without forcing a migration");
            ETTestHelper.assertTrue(helper, Arrays.equals(original, Files.readAllBytes(path)),
                "newer-schema files must retain every original byte, including malformed assignments");
        } catch (IOException e) {
            throw new RuntimeException("newer-schema namespace preservation failed", e);
        } finally {
            ETTestHelper.deleteConfigFixture(path);
        }
        helper.succeed();
    }

    @GameTest
    public void migrateConfigVersionStamp(GameTestHelper helper) {
        Path tmp = ETTestHelper.createConfigFixture("et-migver-test-");
        try {
            String bundled = readResourceText(REAL_BUNDLED);
            ETTestHelper.assertTrue(helper, bundled != null, "bundled defaults resource must be present");
            Files.writeString(tmp, bundled.replace("config_version=1", "config_version=0"));

            ADConfig cfg = new ADConfig(EnchantTweaker.MOD_NAME, tmp.getFileName().toString(), REAL_BUNDLED);

            ETTestHelper.assertTrue(helper, cfg.getOrDefault("config_version", -1) == 1,
                "applyVersionMigrations should bump config_version 0 -> 1");
            String fileText = Files.readString(tmp);
            ETTestHelper.assertTrue(helper, fileText.contains("config_version=1"),
                "the version bump should be persisted to disk (config_version=1)");
        } catch (IOException e) {
            throw new RuntimeException("migrateConfigVersionStamp I/O failed", e);
        } finally {
            ETTestHelper.deleteConfigFixture(tmp);
        }
        helper.succeed();
    }

    @GameTest
    public void migrateConfigParsePaths(GameTestHelper helper) {
        Path tmpA = ETTestHelper.createConfigFixture("et-migparse-abc-");
        try {
            String bundled = readResourceText(REAL_BUNDLED);
            ETTestHelper.assertTrue(helper, bundled != null, "bundled defaults resource must be present");
            Files.writeString(tmpA, bundled.replace("config_version=1", "config_version=abc"));

            ADConfig cfgA = new ADConfig(EnchantTweaker.MOD_NAME, tmpA.getFileName().toString(), REAL_BUNDLED);
            ETTestHelper.assertTrue(helper, cfgA.getOrDefault("config_version", -1) == 1,
                "a non-numeric config_version should parse to 0 and migrate to 1 without crashing");
        } catch (IOException e) {
            throw new RuntimeException("migrateConfigParsePaths (a) I/O failed", e);
        } finally {
            ETTestHelper.deleteConfigFixture(tmpA);
        }

        Path tmpB = ETTestHelper.createConfigFixture("et-migparse-noversion-");
        try {
            Files.writeString(tmpB, "test_no_version_marker=false\nstale_thing=x\n");

            boolean bundledPresent = getClass().getClassLoader().getResourceAsStream(NOVER_BUNDLED) != null;
            ETTestHelper.assertTrue(helper, bundledPresent, "versionless bundled defaults fixture should be present");
            ADConfig cfgB = new ADConfig(EnchantTweaker.MOD_NAME, tmpB.getFileName().toString(), NOVER_BUNDLED);

            ETTestHelper.assertTrue(helper, cfgB.getOrDefault("config_version", -99) == -99,
                "a versionless bundled resource should disable the version machinery (no config_version stamp)");
            ETTestHelper.assertTrue(helper, cfgB.getOrDefault("another_test_key", -1) == 42,
                "key-diff should add another_test_key from the versionless bundled resource");
            ETTestHelper.assertTrue(helper, "MiXeD".equals(cfgB.getOrDefault("mixed_case_default", "")),
                "key-diff should preserve case in bundled default values");
        } catch (IOException e) {
            throw new RuntimeException("migrateConfigParsePaths (b) I/O failed", e);
        } finally {
            ETTestHelper.deleteConfigFixture(tmpB);
        }
        helper.succeed();
    }

    @GameTest
    public void schemaImmutability(GameTestHelper helper) {
        boolean rejected = false;
        try {
            ETConfigSchema.defaults().put("junk_key", "junk_value");
        } catch (UnsupportedOperationException e) {
            rejected = true;
        }
        ETTestHelper.assertTrue(helper, rejected, "callers must not mutate shared defaults");
        rejected = false;
        try {
            ETConfigSchema.keysIn("anvil_tweaks").add("junk_key");
        } catch (UnsupportedOperationException e) {
            rejected = true;
        }
        ETTestHelper.assertTrue(helper, rejected, "callers must not mutate category membership");
        helper.succeed();
    }

    @GameTest
    public void schemaMatchesPersistedDefaults(GameTestHelper helper) {
        Path tmp = ETTestHelper.createConfigFixture("et-parity-test-");
        try {
            String bundled = readResourceText(REAL_BUNDLED);
            ETTestHelper.assertTrue(helper, bundled != null, "bundled defaults resource must be present");
            Files.writeString(tmp, bundled);
            ADConfig cfg = new ADConfig(EnchantTweaker.MOD_NAME, tmp.getFileName().toString(), REAL_BUNDLED);
            Set<String> savedKeys = new HashSet<>(cfg.getKeys());
            savedKeys.removeIf(ETConfigSchema::isReserved);
            ETTestHelper.assertTrue(helper, savedKeys.equals(ETConfigSchema.options().keySet()),
                "every saved option must have metadata and every editable option must be serialized");
            for (String key : savedKeys) {
                ETTestHelper.assertTrue(helper, cfg.getOrDefault(key, "").equals(ETConfigSchema.defaultOf(key)),
                    "resetting " + key + " must restore its actual bundled value");
                ETTestHelper.assertTrue(helper, ETConfigSchema.isValid(key, ETConfigSchema.defaultOf(key)),
                    "resetting " + key + " must produce an accepted value");
            }
            List<String> fileOrder = bundled.lines().map(String::trim)
                .filter(line -> !line.startsWith("#") && line.contains("="))
                .map(line -> line.substring(0, line.indexOf('=')).trim()).filter(key -> !ETConfigSchema.isReserved(key))
                .toList();
            ETTestHelper.assertTrue(helper, fileOrder.equals(List.copyOf(ETConfigSchema.options().keySet())),
                "schema navigation must retain the bundled option order");
        } catch (IOException e) {
            throw new RuntimeException("schema/default parity I/O failed", e);
        } finally {
            ETTestHelper.deleteConfigFixture(tmp);
        }
        helper.succeed();
    }

    @GameTest
    public void parseRobustness(GameTestHelper helper) {
        Path tmp = ETTestHelper.createConfigFixture("et-parse-test-");
        try {
            String fixture = String.join("\r\n", "# comment=should_be_ignored", "!bang=hello", "", "     ",
                "Cheap_Names=TRUE", "dup_key=first", "dup_key=second", "  spaced  =  padded_val  ",
                "value_with_eq=a=b=c", "empty_val=", "=empty_key", "==equals_key", "missing_eq_line");
            Files.writeString(tmp, fixture);

            ADConfig cfg = new ADConfig(EnchantTweaker.MOD_NAME, tmp.getFileName().toString(),
                "enchanttweaker-test/NONEXISTENT-defaults.properties");
            List<String> keys = cfg.getKeys();

            ETTestHelper.assertTrue(helper, keys.stream().noneMatch(k -> k.contains("comment")),
                "'#' line must not create any key");
            ETTestHelper.assertTrue(helper, keys.contains("!bang"),
                "'!' is not a comment: '!bang=hello' should create key '!bang'");
            ETTestHelper.assertTrue(helper, "hello".equals(cfg.getOrDefault("!bang", "x")),
                "'!bang' should hold value 'hello'");

            ETTestHelper.assertTrue(helper, keys.contains("cheap_names"), "key should be lowercased to cheap_names");
            ETTestHelper.assertTrue(helper, "TRUE".equals(cfg.getOrDefault("cheap_names", "")),
                "case-sensitive value TRUE should be preserved during parsing");

            ETTestHelper.assertTrue(helper, "second".equals(cfg.getOrDefault("dup_key", "x")),
                "duplicate key should keep the last value (got " + cfg.getOrDefault("dup_key", "x") + ")");

            ETTestHelper.assertTrue(helper, keys.contains("spaced"), "whitespace around key should be trimmed");
            ETTestHelper.assertTrue(helper, "padded_val".equals(cfg.getOrDefault("spaced", "x")),
                "whitespace around value should be trimmed (got '" + cfg.getOrDefault("spaced", "x") + "')");

            ETTestHelper.assertTrue(helper, "a=b=c".equals(cfg.getOrDefault("value_with_eq", "x")),
                "value with '=' should be preserved (got '" + cfg.getOrDefault("value_with_eq", "x") + "')");

            ETTestHelper.assertTrue(helper, keys.contains("empty_val"), "empty-value key should still be stored");
            ETTestHelper.assertTrue(helper, cfg.getOrDefault("empty_val", "sentinel").isEmpty(),
                "empty-value key should hold the empty string");

            ETTestHelper.assertTrue(helper, !keys.contains(""), "an empty key should be skipped");
            ETTestHelper.assertTrue(helper, !keys.contains("="), "an '=' key should be skipped");
            ETTestHelper.assertTrue(helper, !keys.contains("missing_eq_line"), "line without '=' should be skipped");
        } catch (IOException e) {
            throw new RuntimeException("parseRobustness I/O failed", e);
        } finally {
            ETTestHelper.deleteConfigFixture(tmp);
        }
        helper.succeed();
    }

    @GameTest
    public void commentPrefixedKeysAreRejected(GameTestHelper helper) {
        Path tmp = ETTestHelper.createConfigFixture("et-comment-key-test-");
        try {
            Files.writeString(tmp, "safe=before\n#persisted=ignored\n");
            ADConfig cfg = new ADConfig(EnchantTweaker.MOD_NAME, tmp.getFileName().toString(),
                "enchanttweaker-test/NONEXISTENT-defaults.properties");

            ETTestHelper.assertFalse(helper, cfg.getKeys().contains("persisted"),
                "comment-prefixed assignments must not be parsed as keys");
            ETTestHelper.assertFalse(helper, cfg.set(" #memory ", "value"),
                "set should reject keys that become comment-prefixed after trimming");
            cfg.setAll(Map.of("#memory", "value"));
            ETTestHelper.assertFalse(helper, cfg.getKeys().contains("#memory"),
                "setAll should reject comment-prefixed keys");

            String before = Files.readString(tmp);
            cfg.setAllAndPersist(Map.of("#persisted", "value"));
            ETTestHelper.assertTrue(helper, before.equals(Files.readString(tmp)),
                "setAllAndPersist should not serialize comment-prefixed keys");
        } catch (IOException e) {
            throw new RuntimeException("comment-prefixed key rejection failed", e);
        } finally {
            ETTestHelper.deleteConfigFixture(tmp);
        }
        helper.succeed();
    }

    @GameTest
    public void getOrDefaultNormalizesKeyWhitespace(GameTestHelper helper) {
        Path tmp = ETTestHelper.createConfigFixture("et-lookup-whitespace-test-");
        try {
            Files.writeString(tmp, "spaced_key=before\n");
            ADConfig cfg = new ADConfig(EnchantTweaker.MOD_NAME, tmp.getFileName().toString(),
                "enchanttweaker-test/NONEXISTENT-defaults.properties");

            ETTestHelper.assertTrue(helper, cfg.set("  SPACED_KEY  ", "after"),
                "set should continue to trim and lowercase keys");
            ETTestHelper.assertTrue(helper, "after".equals(cfg.getOrDefault("\t spaced_key \t", "missing")),
                "getOrDefault should trim and lowercase keys like set");
        } catch (IOException e) {
            throw new RuntimeException("whitespace-normalized lookup failed", e);
        } finally {
            ETTestHelper.deleteConfigFixture(tmp);
        }
        helper.succeed();
    }

    @GameTest
    public void getOrDefaultCoercion(GameTestHelper helper) {
        Path tmp = ETTestHelper.createConfigFixture("et-coerce-test-");
        try {
            Files.writeString(tmp, "");
            ADConfig cfg = new ADConfig(EnchantTweaker.MOD_NAME, tmp.getFileName().toString(),
                "enchanttweaker-test/NONEXISTENT-defaults.properties");

            Map<String, String> junk = new HashMap<>();
            junk.put("int_empty", "");
            junk.put("int_bad", "abc");
            junk.put("int_over", "99999999999999");
            junk.put("int_ok", "42");
            junk.put("dbl_bad", "xyz");
            junk.put("dbl_over", "1e400");
            junk.put("dbl_nan", "NaN");
            junk.put("dbl_ok", "3.5");
            junk.put("flt_over", "1e50");
            junk.put("flt_nan", "NaN");
            junk.put("flt_ok", "1.25");
            junk.put("bool_junk", "yes");
            junk.put("bool_empty", "");
            junk.put("bool_true", "true");
            cfg.setAll(junk);

            ETTestHelper.assertTrue(helper, cfg.getOrDefault("int_empty", 7) == 7,
                "empty int value should fall back to default");
            ETTestHelper.assertTrue(helper, cfg.getOrDefault("int_bad", 7) == 7,
                "non-numeric int value should fall back to default");
            ETTestHelper.assertTrue(helper, cfg.getOrDefault("int_over", 7) == 7,
                "overflowing int value should fall back to default");
            ETTestHelper.assertTrue(helper, cfg.getOrDefault("int_ok", 7) == 42, "clean int value should parse");

            ETTestHelper.assertTrue(helper, cfg.getOrDefault("dbl_bad", 1.5) == 1.5,
                "non-numeric double value should fall back to default");
            ETTestHelper.assertTrue(helper, cfg.getOrDefault("dbl_ok", 1.5) == 3.5, "clean double value should parse");
            ETTestHelper.assertTrue(helper, cfg.getOrDefault("dbl_over", 1.5) == 1.5,
                "overflowing double should fall back instead of returning Infinity");
            ETTestHelper.assertTrue(helper, cfg.getOrDefault("dbl_nan", 1.5) == 1.5,
                "NaN double should fall back to the default");
            ETTestHelper.assertTrue(helper, cfg.getOrDefault("flt_over", 2.5f) == 2.5f,
                "overflowing float should fall back instead of returning Infinity");
            ETTestHelper.assertTrue(helper, cfg.getOrDefault("flt_nan", 2.5f) == 2.5f,
                "NaN float should fall back to the default");
            ETTestHelper.assertTrue(helper, cfg.getOrDefault("flt_ok", 2.5f) == 1.25f,
                "clean float value should parse");

            ETTestHelper.assertTrue(helper, cfg.getOrDefault("bool_junk", true),
                "a present invalid boolean should fall back to the true default");
            ETTestHelper.assertTrue(helper, cfg.getOrDefault("bool_empty", true),
                "an empty boolean should fall back to the true default");
            ETTestHelper.assertTrue(helper, cfg.getOrDefault("bool_true", false),
                "value 'true' parses to boolean true");

            ETTestHelper.assertTrue(helper, cfg.getOrDefault("no_such_key", 99) == 99,
                "missing key should return the default");
            ETTestHelper.assertTrue(helper, cfg.getOrDefault(null, 99) == 99, "null key should return the default");
            ETTestHelper.assertTrue(helper, "d".equals(cfg.getOrDefault("no_such_key", "d")),
                "missing key (String) should return the default");
        } catch (IOException e) {
            throw new RuntimeException("getOrDefaultCoercion I/O failed", e);
        } finally {
            ETTestHelper.deleteConfigFixture(tmp);
        }
        helper.succeed();
    }

    @GameTest
    public void configRejectsLineBreakValues(GameTestHelper helper) {
        Path tmp = ETTestHelper.configDir().resolve("x");
        PathBackup original = null;
        boolean isolated = false;
        try {
            original = isolatePath(tmp);
            isolated = true;
            Files.writeString(tmp, "tiny=before\n");
            ADConfig cfg = new ADConfig(EnchantTweaker.MOD_NAME, tmp.getFileName().toString(),
                "enchanttweaker-test/NONEXISTENT-defaults.properties");
            String before = Files.readString(tmp);

            ETTestHelper.assertFalse(helper, cfg.set("tiny", "line1\nline2"), "set should reject line-break values");
            ETTestHelper.assertTrue(helper, before.equals(Files.readString(tmp)),
                "rejected set should not rewrite the file");
            cfg.setAll(Map.of("tiny", "memory\r\ninjected"));
            ETTestHelper.assertTrue(helper, "before".equals(cfg.getOrDefault("tiny", "")),
                "setAll should ignore line-break values");
            cfg.setAllAndPersist(Map.of("tiny", "disk\ninjected"));
            ETTestHelper.assertTrue(helper, before.equals(Files.readString(tmp)),
                "setAllAndPersist should ignore line-break values");

            ETTestHelper.assertTrue(helper, cfg.set("tiny", "safe"), "safe values should still persist");
            ETTestHelper.assertTrue(helper, "tiny=safe\n".equals(Files.readString(tmp)),
                "a short config filename should use a valid temporary-file prefix");
        } catch (IOException e) {
            throw new RuntimeException("config line-break rejection failed", e);
        } finally {
            if (isolated) {
                try {
                    restorePath(tmp, original);
                } catch (IOException e) {
                    throw new RuntimeException("failed to restore config fixture", e);
                }
            }
        }
        helper.succeed();
    }

    @GameTest
    public void migrationMissingVersionAppends(GameTestHelper helper) {
        Path tmp = ETTestHelper.createConfigFixture("et-mignover-test-");
        try {
            String bundled = readResourceText(REAL_BUNDLED);
            ETTestHelper.assertTrue(helper, bundled != null, "bundled defaults resource must be present");
            String noVersion = String.join("\n",
                bundled.lines().filter(l -> !l.trim().toLowerCase().startsWith("config_version=")).toList());
            ETTestHelper.assertTrue(helper, !noVersion.contains("config_version="),
                "fixture should have no config_version line");
            Files.writeString(tmp, noVersion);

            ADConfig cfg = new ADConfig(EnchantTweaker.MOD_NAME, tmp.getFileName().toString(), REAL_BUNDLED);

            ETTestHelper.assertTrue(helper, cfg.getOrDefault("config_version", -1) == 1,
                "a config missing config_version should be bumped to the bundled version 1");
            String fileText = Files.readString(tmp);
            ETTestHelper.assertTrue(helper, fileText.contains("config_version=1"),
                "the bump should be persisted to disk even though the line was absent (append path)");
        } catch (IOException e) {
            throw new RuntimeException("migrationMissingVersionAppends I/O failed", e);
        } finally {
            ETTestHelper.deleteConfigFixture(tmp);
        }
        helper.succeed();
    }

    @GameTest
    public void migrationInsertsMissingKeysBeforeFooter(GameTestHelper helper) {
        Path tmp = ETTestHelper.createConfigFixture("et-migplace-test-");
        try {
            String bundled = readResourceText(REAL_BUNDLED);
            ETTestHelper.assertTrue(helper, bundled != null, "bundled defaults resource must be present");
            Files.writeString(tmp,
                String.join("\n", bundled.lines().filter(l -> !l.trim().startsWith("max_level_tooltips=")).toList()));

            new ADConfig(EnchantTweaker.MOD_NAME, tmp.getFileName().toString(), REAL_BUNDLED);

            String fileText = Files.readString(tmp);
            int added = fileText.indexOf("max_level_tooltips=true");
            ETTestHelper.assertTrue(helper, added > fileText.indexOf("enforce_existing="),
                "a missing key should be added after the key before it in the bundled file");
            ETTestHelper.assertTrue(helper, added < fileText.indexOf("End of Enchant Tweaker Config"),
                "a missing key should be added above the footer");
            ETTestHelper.assertTrue(helper, fileText.endsWith("\n"), "the rewritten file should end with a newline");
        } catch (IOException e) {
            throw new RuntimeException("migrationInsertsMissingKeysBeforeFooter I/O failed", e);
        } finally {
            ETTestHelper.deleteConfigFixture(tmp);
        }
        helper.succeed();
    }

    private static final String REAL_BUNDLED = "assets/" + EnchantTweaker.MOD_ID + "/enchant-tweaker.properties";
    private static final String NOVER_BUNDLED = "enchanttweaker-test/defaults-no-version.properties";

    private static PathBackup isolatePath(Path path) throws IOException {
        if (!Files.exists(path, java.nio.file.LinkOption.NOFOLLOW_LINKS))
            return new PathBackup(false, null, null);
        if (Files.isSymbolicLink(path)) {
            Path target = Files.readSymbolicLink(path);
            Files.delete(path);
            return new PathBackup(true, target, null);
        }
        byte[] contents = Files.readAllBytes(path);
        Files.delete(path);
        return new PathBackup(true, null, contents);
    }

    private static void restorePath(Path path, PathBackup backup) throws IOException {
        Files.deleteIfExists(path);
        if (!backup.existed())
            return;
        if (backup.symbolicLinkTarget() != null) {
            Files.createSymbolicLink(path, backup.symbolicLinkTarget());
        } else {
            Files.write(path, backup.contents());
        }
    }

    private record PathBackup(boolean existed, Path symbolicLinkTarget, byte[] contents) {
    }

    private String readResourceText(String path) {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(path)) {
            if (is == null)
                return null;
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("failed to read resource " + path, e);
        }
    }
}
