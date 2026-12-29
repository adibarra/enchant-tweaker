package com.adibarra.utils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFileAttributes;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTestHelper;
import org.slf4j.LoggerFactory;

import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.test.ETTestHelper;

public class ADConfigGameTest {

    private static final String DEFAULTS = "enchanttweaker-test/defaults-value-migration.properties";
    private static final ADConfig.Migration TO_AFTER = new ADConfig.Migration(1,
        values -> values.put("transformed_value", "after"));

    @GameTest
    public void valueMigrationPersistsAcrossReload(GameTestHelper helper) {
        Path configPath = createFixture("et-migvalue-test-");
        try {
            Files.writeString(configPath, "config_version=0\ntransformed_value=before\n");
            ADConfig migrated = load(configPath, TO_AFTER);

            ETTestHelper.assertTrue(helper, "after".equals(migrated.getOrDefault("transformed_value", "missing")),
                "migration should transform the in-memory value");
            String persisted = Files.readString(configPath);
            ETTestHelper.assertTrue(helper, persisted.contains("config_version=1"),
                "migration should persist the current version");
            ETTestHelper.assertTrue(helper, persisted.contains("transformed_value=after"),
                "migration should persist transformed values");

            ADConfig reloaded = load(configPath);
            ETTestHelper.assertTrue(helper, "after".equals(reloaded.getOrDefault("transformed_value", "missing")),
                "transformed value should survive reload");
        } catch (IOException e) {
            throw new RuntimeException("value migration persistence test failed", e);
        } finally {
            deleteQuietly(configPath);
        }
        helper.succeed();
    }

    @GameTest
    public void namespacedOverridesSurviveMigrationAndReload(GameTestHelper helper) {
        Path path = createFixture("et-dynamic-migration-");
        String cheapNames = "# My trading policy\n  cheap_names = TRUE  \n";
        String tradeOverride = "# Preserve this modded enchantment override\n  trade_example:sharpness = 0007  \n";
        String customized = cheapNames + tradeOverride;
        try {
            Files.writeString(path, "config_version=0\n" + customized
                + "trade_example:Sharpness=0\ntrade_:broken=0\nobsolete_key=remove\n");
            ADConfig config = schemaConfig(path);
            ETTestHelper.assertTrue(helper, config.isLoaded(), "dynamic-key migration must complete successfully");
            ETTestHelper.assertTrue(helper, config.getOrDefault("trade_example:sharpness", -1) == 7,
                "an invalid differently cased ID must not overwrite the legitimate namespaced limit");
            ETTestHelper.assertTrue(helper, "0007".equals(config.getOrDefault("trade_example:sharpness", "")),
                "migration must not canonicalize the user's saved number");
            String migrated = Files.readString(path);
            ETTestHelper.assertTrue(helper, migrated.contains(cheapNames) && migrated.contains(tradeOverride),
                "migration must preserve user comments, spacing, capitalization and unchanged value text");
            ETTestHelper.assertFalse(helper, Files.readString(path).contains("trade_example:Sharpness="),
                "malformed extra-key spelling must not remain in a supported-schema file");
            ETTestHelper.assertFalse(helper, config.getKeys().contains("trade_:broken"),
                "malformed namespaces must be rejected");
            ETTestHelper.assertTrue(helper, config.set("trade_other:magic/frost", "0"),
                "a valid dynamic key may be added without a bundled placeholder");
            ETTestHelper.assertTrue(helper, config.setAllAndPersist(Map.of("trade_minecraft:mending", "4")),
                "explicit default-namespace overrides must be writable");

            ADConfig reloaded = schemaConfig(path);
            ETTestHelper.assertTrue(helper, reloaded.isLoaded(), "reloading dynamic overrides must succeed");
            ETTestHelper.assertTrue(helper, reloaded.getOrDefault("trade_example:sharpness", -1) == 7,
                "the migrated custom trade limit must survive reload");
            ETTestHelper.assertTrue(helper, reloaded.getOrDefault("trade_other:magic/frost", -1) == 0,
                "a newly added modded trade prohibition must survive reload");
            ETTestHelper.assertTrue(helper, reloaded.getOrDefault("trade_minecraft:mending", -1) == 4,
                "a namespaced vanilla trade override must survive reload");
            ETTestHelper.assertTrue(helper,
                ETConfigSchema.isKnown("trade_other:magic/frost") && ETConfigSchema.isValid("trade_other:magic/frost",
                    reloaded.getOrDefault("trade_other:magic/frost", "")),
                "persisted dynamic overrides must remain discoverable and editable through the schema");
        } catch (IOException e) {
            throw new RuntimeException("dynamic trade migration failed", e);
        } finally {
            deleteQuietly(path);
        }
        helper.succeed();
    }

    @GameTest
    public void malformedExtraKeyRejectsEntireBatch(GameTestHelper helper) {
        Path path = createFixture("et-dynamic-rejection-");
        try {
            ADConfig config = schemaConfig(path);
            String before = Files.readString(path);
            ETTestHelper.assertFalse(helper,
                config.setAllAndPersist(Map.of("cheap_names", "true", "trade_Bad:power", "0")),
                "a malformed identifier must reject the entire update rather than partially save other options");
            ETTestHelper.assertFalse(helper, config.getOrDefault("cheap_names", false),
                "rejected updates must not publish partial in-memory changes");
            ETTestHelper.assertTrue(helper, before.equals(Files.readString(path)),
                "rejected updates must not rewrite the file");
        } catch (IOException e) {
            throw new RuntimeException("dynamic trade rejection failed", e);
        } finally {
            deleteQuietly(path);
        }
        helper.succeed();
    }

    @GameTest
    public void failedMigrationPreservesOriginalState(GameTestHelper helper) {
        Path path = createFixture("et-migration-failure-");
        String before = "# Original value\nconfig_version=0\ntransformed_value=before\n";
        try {
            Files.writeString(path, before);
            ADConfig.Migration migration = new ADConfig.Migration(1, values -> {
                values.put("transformed_value", "partial");
                throw new IllegalStateException("migration cannot finish");
            });
            ADConfig config = load(path, migration);
            ETTestHelper.assertFalse(helper, config.isLoaded(), "a failed migration must not report a successful load");
            ETTestHelper.assertTrue(helper, "before".equals(config.getOrDefault("transformed_value", "")),
                "failed migrations must not expose transformed values");
            ETTestHelper.assertTrue(helper, config.getOrDefault("config_version", -1) == 0,
                "failed migrations must not publish an updated version");
            ETTestHelper.assertTrue(helper, before.equals(Files.readString(path)),
                "failed migrations must leave the original file untouched");
        } catch (IOException e) {
            throw new RuntimeException("migration failure preservation failed", e);
        } finally {
            deleteQuietly(path);
        }
        helper.succeed();
    }

    @GameTest
    public void missingDefaultsDoNotCreateAnEmptyConfiguration(GameTestHelper helper) {
        Path path = createFixture("et-missing-defaults-");
        try {
            Files.delete(path);
            ADConfig config = new ADConfig("ADConfigGameTest", path.getFileName().toString(),
                "enchanttweaker-test/NONEXISTENT-defaults.properties");
            ETTestHelper.assertFalse(helper, config.isLoaded(), "missing defaults must be reported as a load failure");
            ETTestHelper.assertFalse(helper, Files.exists(path),
                "failed creation must not leave an empty configuration behind");
        } catch (IOException e) {
            throw new RuntimeException("missing-default creation failure failed", e);
        } finally {
            deleteQuietly(path);
        }
        helper.succeed();
    }

    @GameTest
    public void validatorRejectsDefaultCreation(GameTestHelper helper) {
        Path path = createFixture("et-validator-creation-");
        try {
            Files.delete(path);
            ADConfig config = load(path, key -> false, values -> !"default".equals(values.get("transformed_value")));

            ETTestHelper.assertFalse(helper, config.isLoaded(), "rejected defaults must not report a successful load");
            ETTestHelper.assertTrue(helper, config.getEntries().isEmpty(),
                "rejected defaults must not publish any stored value");
            ETTestHelper.assertFalse(helper, Files.exists(path),
                "rejected defaults must not create a configuration file");
        } catch (IOException e) {
            throw new RuntimeException("default validation rejection failed", e);
        } finally {
            deleteQuietly(path);
        }
        helper.succeed();
    }

    @GameTest
    public void validatorRejectsMigrationBeforeReplacement(GameTestHelper helper) {
        Path path = createFixture("et-validator-migration-");
        byte[] original = "# Original policy\r\nconfig_version=0\r\ntransformed_value=before"
            .getBytes(StandardCharsets.UTF_8);
        try {
            Files.write(path, original);
            ADConfig config = load(path, key -> false, values -> !"1".equals(values.get(ADConfig.VERSION_KEY)));

            ETTestHelper.assertFalse(helper, config.isLoaded(),
                "the validator must inspect the migrated version, not the raw map");
            ETTestHelper.assertTrue(helper, config.getEntries().isEmpty(),
                "rejected migration candidates must not enter the map");
            ETTestHelper.assertTrue(helper, Arrays.equals(original, Files.readAllBytes(path)),
                "a rejected migration must preserve the original version, values and file bytes");
        } catch (IOException e) {
            throw new RuntimeException("migration validation rejection failed", e);
        } finally {
            deleteQuietly(path);
        }
        helper.succeed();
    }

    @GameTest
    public void validatorRejectsLoadsWithoutRewriting(GameTestHelper helper) {
        Path path = createFixture("et-validator-load-");
        try {
            for (int version : new int[]{1, 999}) {
                byte[] original = ("# Stored policy\r\nconfig_version=" + version + "\r\ntransformed_value=blocked")
                    .getBytes(StandardCharsets.UTF_8);
                Files.write(path, original);
                ADConfig config = load(path, key -> false,
                    values -> !"blocked".equals(values.get("transformed_value")));

                ETTestHelper.assertFalse(helper, config.isLoaded(),
                    "a rejected version " + version + " load must fail");
                ETTestHelper.assertTrue(helper, config.getEntries().isEmpty(),
                    "a rejected version " + version + " load must retain the initial empty map");
                ETTestHelper.assertTrue(helper, Arrays.equals(original, Files.readAllBytes(path)),
                    "a rejected version " + version + " load must preserve every original file byte");
            }
        } catch (IOException e) {
            throw new RuntimeException("stored-map validation rejection failed", e);
        } finally {
            deleteQuietly(path);
        }
        helper.succeed();
    }

    @GameTest
    public void validatorRejectsFullProspectiveMap(GameTestHelper helper) {
        Path path = createFixture("et-validator-batch-");
        Predicate<String> extraKeys = key -> key.equals("left") || key.equals("right");
        Predicate<Map<String, String>> withinLimit = values -> Integer.parseInt(values.getOrDefault("left", "0"))
            + Integer.parseInt(values.getOrDefault("right", "0")) <= 10;
        try {
            Files.writeString(path,
                "# Aggregate limit\r\nconfig_version=1\r\ntransformed_value=default\r\nleft=4\r\nright=4");
            ADConfig config = load(path, extraKeys, withinLimit);
            ETTestHelper.assertTrue(helper, config.isLoaded(), "a complete map within the aggregate limit must load");
            byte[] original = Files.readAllBytes(path);
            Map<String, String> beforeValues = new HashMap<>();
            config.getEntries().forEach(entry -> beforeValues.put(entry.getKey(), entry.getValue()));

            ETTestHelper.assertFalse(helper, config.setAllAndPersist(Map.of("left", "7")),
                "an individually valid update must fail when unchanged stored values exceed the aggregate limit");
            Map<String, String> afterValues = new HashMap<>();
            config.getEntries().forEach(entry -> afterValues.put(entry.getKey(), entry.getValue()));
            ETTestHelper.assertTrue(helper, beforeValues.equals(afterValues),
                "a rejected batch must retain the entire prior map");
            ETTestHelper.assertTrue(helper, Arrays.equals(original, Files.readAllBytes(path)),
                "a rejected batch must retain every original file byte");

            ETTestHelper.assertTrue(helper, config.setAllAndPersist(Map.of("left", "7", "right", "3")),
                "the whole batch must be accepted when its final aggregate reaches the limit exactly");
            ETTestHelper.assertTrue(helper,
                config.getOrDefault("left", -1) == 7 && config.getOrDefault("right", -1) == 3,
                "an accepted batch must publish both values together");
            ADConfig reloaded = load(path, extraKeys, withinLimit);
            ETTestHelper.assertTrue(helper,
                reloaded.isLoaded() && reloaded.getOrDefault("left", -1) == 7
                    && reloaded.getOrDefault("right", -1) == 3,
                "an accepted complete map must survive persistence and reload");
        } catch (IOException e) {
            throw new RuntimeException("full-map persistence validation failed", e);
        } finally {
            deleteQuietly(path);
        }
        helper.succeed();
    }

    @GameTest
    public void validatorRejectsExternallyExpandedFile(GameTestHelper helper) {
        Path path = createFixture("et-validator-external-");
        Predicate<Map<String, String>> withinLimit = values -> Integer
            .parseInt(values.getOrDefault("trade_example:existing", "0"))
            + Integer.parseInt(values.getOrDefault("trade_example:external", "0")) <= 10;
        try {
            Files.writeString(path,
                "# Aggregate limit\r\nconfig_version=1\r\ntransformed_value=before\r\ntrade_example:existing=4");
            ADConfig config = load(path, ETConfigSchema::isDynamicKey, withinLimit);
            ETTestHelper.assertTrue(helper, config.isLoaded(),
                "the original complete map must satisfy the aggregate limit");
            Map<String, String> beforeValues = new HashMap<>();
            config.getEntries().forEach(entry -> beforeValues.put(entry.getKey(), entry.getValue()));
            Files.writeString(path, "\r\ntrade_example:external=7", StandardOpenOption.APPEND);
            byte[] original = Files.readAllBytes(path);

            ETTestHelper.assertFalse(helper, config.set("transformed_value", "after"),
                "an unrelated update must reject a preserved external assignment that exceeds the aggregate limit");
            Map<String, String> afterValues = new HashMap<>();
            config.getEntries().forEach(entry -> afterValues.put(entry.getKey(), entry.getValue()));
            ETTestHelper.assertTrue(helper, beforeValues.equals(afterValues),
                "disk-candidate rejection must retain the prior map");
            ETTestHelper.assertTrue(helper, Arrays.equals(original, Files.readAllBytes(path)),
                "disk-candidate rejection must preserve the externally edited file byte for byte");

            ETTestHelper.assertTrue(helper,
                config.setAllAndPersist(Map.of("trade_example:existing", "3", "transformed_value", "after")),
                "validation must inspect the final rendered file so a compensating update can make it acceptable");
            ETTestHelper.assertTrue(helper,
                config.getOrDefault("trade_example:existing", -1) == 3
                    && "after".equals(config.getOrDefault("transformed_value", "")),
                "an accepted update must publish the explicitly changed values");
            ETTestHelper.assertTrue(helper, config.getOrDefault("trade_example:external", null) == null,
                "preserving an external assignment must not activate it before a reload");
            ADConfig reloaded = load(path, ETConfigSchema::isDynamicKey, withinLimit);
            ETTestHelper.assertTrue(helper,
                reloaded.isLoaded() && reloaded.getOrDefault("trade_example:existing", -1) == 3
                    && reloaded.getOrDefault("trade_example:external", -1) == 7
                    && "after".equals(reloaded.getOrDefault("transformed_value", "")),
                "the accepted final file must preserve external edits and explicit updates through reload");
        } catch (IOException e) {
            throw new RuntimeException("external-file validation failed", e);
        } finally {
            deleteQuietly(path);
        }
        helper.succeed();
    }

    @GameTest
    public void validatorExceptionPreservesStoredState(GameTestHelper helper) {
        Path path = createFixture("et-validator-exception-");
        try {
            Files.writeString(path, "# Original policy\r\nconfig_version=1\r\ntransformed_value=before");
            ADConfig config = load(path, key -> false, values -> {
                if ("blocked".equals(values.get("transformed_value")))
                    throw new IllegalStateException("configuration cannot be accepted");
                return true;
            });
            ETTestHelper.assertTrue(helper, config.isLoaded(),
                "the original map must be accepted before testing a failed update");
            byte[] original = Files.readAllBytes(path);

            ETTestHelper.assertFalse(helper, config.set("transformed_value", "blocked"),
                "validator exceptions must be reported as failed persistence");
            ETTestHelper.assertTrue(helper, "before".equals(config.getOrDefault("transformed_value", "")),
                "validator exceptions must not publish the rejected value");
            ETTestHelper.assertTrue(helper, Arrays.equals(original, Files.readAllBytes(path)),
                "validator exceptions must not replace the existing file");
        } catch (IOException e) {
            throw new RuntimeException("validator exception preservation failed", e);
        } finally {
            deleteQuietly(path);
        }
        helper.succeed();
    }

    @GameTest
    public void relativeSymlinkChainSurvivesMigrationAndSave(GameTestHelper helper) {
        Path path = createFixture("et-linked-config-");
        Path intermediate = createFixture("et-linked-chain-");
        Path target = createFixture("et-linked-target-");
        Path firstHop = intermediate.getFileName();
        Path secondHop = Path.of(".").resolve(target.getFileName());
        try {
            Files.writeString(target, "config_version=0\ntransformed_value=before\n");
            PosixFileAttributes original = configurePosixFixture(target, "rw-r-----");
            Files.delete(path);
            Files.delete(intermediate);
            if (!createSymbolicLink(helper, intermediate, secondHop) || !createSymbolicLink(helper, path, firstHop))
                return;
            ADConfig config = load(path, TO_AFTER);

            ETTestHelper.assertTrue(helper, config.isLoaded(), "migration through a relative link chain must succeed");
            assertSymbolicLink(helper, path, firstHop);
            assertSymbolicLink(helper, intermediate, secondHop);
            String migrated = Files.readString(target);
            ETTestHelper.assertTrue(helper,
                migrated.contains("config_version=1") && migrated.contains("transformed_value=after"),
                "migration must update the shared target rather than a detached config file");
            assertPosixIdentity(helper, target, original);

            ETTestHelper.assertTrue(helper, config.set("transformed_value", "saved"),
                "saving through the link chain must succeed");
            assertSymbolicLink(helper, path, firstHop);
            assertSymbolicLink(helper, intermediate, secondHop);
            ETTestHelper.assertTrue(helper, Files.readString(target).contains("transformed_value=saved"),
                "a successful save must be visible to readers of the shared target");
            assertPosixIdentity(helper, target, original);
            ADConfig reloaded = load(path);
            ETTestHelper.assertTrue(helper,
                reloaded.isLoaded() && "saved".equals(reloaded.getOrDefault("transformed_value", "")),
                "the linked configuration must reload the saved target value");
        } catch (IOException e) {
            throw new RuntimeException("linked config persistence failed", e);
        } finally {
            deleteQuietly(path);
            deleteQuietly(intermediate);
            deleteQuietly(target);
        }
        helper.succeed();
    }

    @GameTest
    public void regularFilePreservesPosixIdentityAndMode(GameTestHelper helper) {
        Path path = createFixture("et-posix-config-");
        try {
            Files.writeString(path, "config_version=0\ntransformed_value=before\n");
            PosixFileAttributes original = configurePosixFixture(path, "rw-r-----");
            if (original == null) {
                helper.succeed();
                return;
            }
            ADConfig config = load(path, TO_AFTER);
            ETTestHelper.assertTrue(helper,
                config.isLoaded() && Files.readString(path).contains("transformed_value=after"),
                "migration must still persist values when preserving regular-file metadata");
            assertPosixIdentity(helper, path, original);
            ETTestHelper.assertTrue(helper, config.set("transformed_value", "saved"),
                "regular-file saves must still succeed");
            ETTestHelper.assertTrue(helper, Files.readString(path).contains("transformed_value=saved"),
                "the saved value must reach the regular file");
            assertPosixIdentity(helper, path, original);
        } catch (IOException e) {
            throw new RuntimeException("POSIX config preservation failed", e);
        } finally {
            deleteQuietly(path);
        }
        helper.succeed();
    }

    @GameTest
    public void brokenAndCyclicLinksNeverBecomeDefaultFiles(GameTestHelper helper) {
        Path path = createFixture("et-invalid-link-");
        Path target = createFixture("et-invalid-target-");
        try {
            Files.delete(path);
            Files.delete(target);
            if (!createSymbolicLink(helper, path, target.getFileName()))
                return;
            ADConfig broken = load(path);
            ETTestHelper.assertFalse(helper, broken.isLoaded(),
                "a dangling config link must be a load failure, not a missing file");
            ETTestHelper.assertTrue(helper, broken.getEntries().isEmpty(),
                "a dangling link must not activate unpersisted defaults");
            assertSymbolicLink(helper, path, target.getFileName());
            ETTestHelper.assertFalse(helper, Files.exists(target, LinkOption.NOFOLLOW_LINKS),
                "loading a dangling config link must not create its missing target");

            if (!createSymbolicLink(helper, target, path.getFileName()))
                return;
            ADConfig cyclic = load(path);
            ETTestHelper.assertFalse(helper, cyclic.isLoaded(),
                "a cyclic config link must fail without creating a replacement");
            ETTestHelper.assertTrue(helper, cyclic.getEntries().isEmpty(), "a cyclic link must not activate defaults");
            assertSymbolicLink(helper, path, target.getFileName());
            assertSymbolicLink(helper, target, path.getFileName());
        } catch (IOException e) {
            throw new RuntimeException("invalid config link preservation failed", e);
        } finally {
            deleteQuietly(path);
            deleteQuietly(target);
        }
        helper.succeed();
    }

    @GameTest
    public void unwritableLinkTargetRejectsSaveAndMigration(GameTestHelper helper) {
        Path path = createFixture("et-denied-link-");
        Path directory = null;
        try {
            directory = Files.createTempDirectory(FabricLoader.getInstance().getConfigDir(), "et-denied-target-");
            Path target = directory.resolve("shared.properties");
            byte[] original = "# Shared policy\r\nconfig_version=1\r\ntransformed_value=before"
                .getBytes(StandardCharsets.UTF_8);
            Files.write(target, original);
            Files.delete(path);
            Path linkTarget = directory.getFileName().resolve(target.getFileName());
            if (!createSymbolicLink(helper, path, linkTarget))
                return;
            ADConfig config = load(path);
            ETTestHelper.assertTrue(helper, config.isLoaded(),
                "the shared configuration must load before write access is removed");
            if (configurePosixFixture(directory, "r-xr-xr-x") == null) {
                helper.succeed();
                return;
            }
            if (Files.isWritable(directory)) {
                skipFilesystemTest(helper, "this process can write to a directory with no POSIX write bits");
                return;
            }

            ETTestHelper.assertFalse(helper, config.set("transformed_value", "saved"),
                "a writable link directory must not bypass an unwritable target directory");
            ETTestHelper.assertTrue(helper, "before".equals(config.getOrDefault("transformed_value", "")),
                "a failed target write must keep the active value");
            ETTestHelper.assertTrue(helper, Arrays.equals(original, Files.readAllBytes(target)),
                "a failed target write must keep every original target byte");
            assertSymbolicLink(helper, path, linkTarget);

            original = "config_version=0\r\ntransformed_value=before".getBytes(StandardCharsets.UTF_8);
            Files.write(target, original);
            ADConfig migrated = load(path, TO_AFTER);
            ETTestHelper.assertFalse(helper, migrated.isLoaded(),
                "an unwritable target must prevent migration from succeeding");
            ETTestHelper.assertTrue(helper,
                "before".equals(migrated.getOrDefault("transformed_value", ""))
                    && migrated.getOrDefault("config_version", -1) == 0,
                "a failed target replacement must not publish the migrated value or version");
            ETTestHelper.assertTrue(helper, Arrays.equals(original, Files.readAllBytes(target)),
                "failed migration must preserve the original target file");
            assertSymbolicLink(helper, path, linkTarget);
        } catch (IOException e) {
            throw new RuntimeException("unwritable linked config preservation failed", e);
        } finally {
            deleteQuietly(path);
            if (directory != null) {
                try {
                    Files.setPosixFilePermissions(directory, PosixFilePermissions.fromString("rwx------"));
                } catch (IOException | UnsupportedOperationException | SecurityException ignored) {
                }
                try {
                    Files.deleteIfExists(directory.resolve("shared.properties"));
                } catch (IOException ignored) {
                }
                deleteQuietly(directory);
            }
        }
        helper.succeed();
    }

    @GameTest
    public void missingConfigurationCreatesAndPersistsDefaults(GameTestHelper helper) {
        Path path = createFixture("et-new-config-");
        try {
            Files.delete(path);
            ADConfig config = load(path);
            ETTestHelper.assertTrue(helper,
                config.isLoaded() && "default".equals(config.getOrDefault("transformed_value", "")),
                "an absent regular config path must still generate and activate complete defaults");
            ETTestHelper.assertTrue(helper, config.set("transformed_value", "saved"),
                "the generated config must remain writable");
            ADConfig reloaded = load(path);
            ETTestHelper.assertTrue(helper,
                reloaded.isLoaded() && "saved".equals(reloaded.getOrDefault("transformed_value", "")),
                "a newly generated config must persist updates across reload");
        } catch (IOException e) {
            throw new RuntimeException("new config persistence failed", e);
        } finally {
            deleteQuietly(path);
        }
        helper.succeed();
    }

    private static boolean createSymbolicLink(GameTestHelper helper, Path path, Path target) {
        try {
            Files.createSymbolicLink(path, target);
            return true;
        } catch (IOException | UnsupportedOperationException | SecurityException e) {
            skipFilesystemTest(helper, "symbolic links are unavailable: " + e.getMessage());
            return false;
        }
    }

    private static void skipFilesystemTest(GameTestHelper helper, String reason) {
        LoggerFactory.getLogger(ADConfigGameTest.class).warn("Skipping filesystem-dependent ADConfig test: {}", reason);
        helper.succeed();
    }

    private static PosixFileAttributes configurePosixFixture(Path path, String permissions) {
        try {
            if (Files.getFileAttributeView(path, PosixFileAttributeView.class) != null) {
                var expected = PosixFilePermissions.fromString(permissions);
                Files.setPosixFilePermissions(path, expected);
                PosixFileAttributes attributes = Files.readAttributes(path, PosixFileAttributes.class);
                if (attributes.permissions().equals(expected))
                    return attributes;
            }
        } catch (IOException | UnsupportedOperationException | SecurityException e) {
            LoggerFactory.getLogger(ADConfigGameTest.class).warn("POSIX fixture permissions unavailable for '{}': {}",
                path, e.getMessage());
        }
        LoggerFactory.getLogger(ADConfigGameTest.class).warn("Skipping POSIX permission assertions for '{}'.", path);
        return null;
    }

    private static void assertSymbolicLink(GameTestHelper helper, Path path, Path target) throws IOException {
        ETTestHelper.assertTrue(helper, Files.isSymbolicLink(path) && target.equals(Files.readSymbolicLink(path)),
            "persistence must preserve the existing symbolic link and its exact relative target");
    }

    private static void assertPosixIdentity(GameTestHelper helper, Path path, PosixFileAttributes original)
        throws IOException {
        if (original == null)
            return;
        PosixFileAttributes current = Files.readAttributes(path, PosixFileAttributes.class);
        ETTestHelper.assertTrue(helper,
            original.owner().equals(current.owner()) && original.group().equals(current.group())
                && original.permissions().equals(current.permissions()),
            "persistence must preserve the target's POSIX owner, group and mode");
    }

    private static ADConfig load(Path path) {
        return new ADConfig("ADConfigGameTest", path.getFileName().toString(), DEFAULTS);
    }

    private static ADConfig load(Path path, ADConfig.Migration migration) {
        return new ADConfig("ADConfigGameTest", path.getFileName().toString(), DEFAULTS, List.of(migration));
    }

    private static ADConfig load(Path path, Predicate<String> extraKeys, Predicate<Map<String, String>> validator) {
        return new ADConfig("ADConfigGameTest", path.getFileName().toString(), DEFAULTS, extraKeys, validator);
    }

    private static ADConfig schemaConfig(Path path) {
        return new ADConfig("ADConfigGameTest", path.getFileName().toString(),
            "assets/enchanttweaker/enchant-tweaker.properties", ETConfigSchema::isDynamicKey);
    }

    private static Path createFixture(String prefix) {
        try {
            return Files.createTempFile(FabricLoader.getInstance().getConfigDir(), prefix, ".properties");
        } catch (IOException e) {
            throw new RuntimeException("failed to create isolated config fixture", e);
        }
    }

    private static void deleteQuietly(Path path) {
        if (path == null || !FabricLoader.getInstance().getConfigDir().equals(path.getParent())
            || path.getFileName() == null || !path.getFileName().toString().startsWith("et-")) {
            return;
        }
        try {
            if (Files.exists(path, java.nio.file.LinkOption.NOFOLLOW_LINKS))
                Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }
}
