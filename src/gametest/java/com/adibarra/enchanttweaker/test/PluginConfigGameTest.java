package com.adibarra.enchanttweaker.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

import io.netty.buffer.Unpooled;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.EnchantedBookItem;
import net.minecraft.item.Items;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.SetTradeOffersS2CPacket;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.village.SimpleMerchant;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;
import net.minecraft.world.GameMode;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.EnchantTweaker;
import com.adibarra.utils.ADConfig;

public class PluginConfigGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void masterSwitchWaitsForRestart(TestContext helper) {
        ETTestHelper.setConfig(Map.of("mod_enabled", "true", "capmod_enabled", "true", "sharpness", "10"));
        helper.assertTrue(Enchantments.SHARPNESS.getMaxLevel() == 10, "the configured cap should be active");
        ETTestHelper.setConfigValue("mod_enabled", "false");
        helper.assertTrue(Enchantments.SHARPNESS.getMaxLevel() == 10,
            "a saved master switch change must not partially disable already-installed gameplay");
        helper.assertTrue("false".equals(ETConfig.savedValues().get("mod_enabled")),
            "the saved preference should retain the requested next-startup value");
        helper.assertTrue("true".equals(ETConfig.serverValues().get("mod_enabled")),
            "clients must receive the current runtime state, not the next-startup preference");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void liveMerchantRefreshReplacesDisabledClientRecipes(TestContext helper) {
        Path path = Path.of(ETConfig.storage().getConfigPath());
        try {
            byte[] original = Files.readAllBytes(path);
            var server = helper.getWorld().getServer();
            var player = ETTestHelper.createServerPlayer(helper, GameMode.SURVIVAL);
            var originalNetwork = player.networkHandler;
            var originalHandler = player.currentScreenHandler;
            AtomicReference<SetTradeOffersS2CPacket> clientRecipes = new AtomicReference<>();
            try {
                ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "true", "disable_enchantments", "mending",
                    "villager_trade_limits", "false"));
                player.networkHandler = new ServerPlayNetworkHandler(server,
                    new ClientConnection(NetworkSide.SERVERBOUND), player,
                    ConnectedClientData.createDefault(player.getGameProfile(), false)) {
                    @Override
                    public void sendPacket(Packet<?> packet) {
                        if (packet instanceof SetTradeOffersS2CPacket offers) {
                            RegistryByteBuf buf = new RegistryByteBuf(Unpooled.buffer(),
                                helper.getWorld().getRegistryManager());
                            try {
                                SetTradeOffersS2CPacket.CODEC.encode(buf, offers);
                                clientRecipes.set(SetTradeOffersS2CPacket.CODEC.decode(buf));
                            } finally {
                                buf.release();
                            }
                        }
                    }
                };
                SimpleMerchant merchant = new SimpleMerchant(player) {
                    @Override
                    public boolean isLeveledMerchant() {
                        return true;
                    }

                    @Override
                    public boolean canRefreshTrades() {
                        return true;
                    }
                };
                TradeOfferList offers = new TradeOfferList();
                offers.add(new TradeOffer(new TradedItem(Items.EMERALD, 1),
                    EnchantedBookItem.forEnchantment(new EnchantmentLevelEntry(Enchantments.MENDING, 1)), 4, 1, 0.0f));
                merchant.setOffersFromServer(offers);
                merchant.setExperienceFromServer(37);
                merchant.sendOffers(player, net.minecraft.text.Text.literal("Boundary Merchant"), 4);
                SetTradeOffersS2CPacket initiallyDisabled = clientRecipes.get();
                helper.assertTrue(initiallyDisabled != null && initiallyDisabled.getOffers().getFirst().isDisabled(),
                    "opening the merchant must deliver its disabled offer to the client");

                helper.assertTrue(ETConfig.apply(Map.of("disable_enchantments_enabled", "false"), server),
                    "lifting the restriction must succeed");
                helper.assertTrue(initiallyDisabled.getOffers().getFirst().isDisabled(),
                    "a previously decoded disabled offer remains sold out until its recipe is replaced");
                SetTradeOffersS2CPacket refreshed = clientRecipes.get();
                helper.assertFalse(refreshed.getOffers().getFirst().isDisabled(),
                    "the open client merchant must become usable without closing and reopening it");
                helper.assertTrue(
                    refreshed.getLevelProgress() == 4 && refreshed.getExperience() == 37 && refreshed.isLeveled()
                        && refreshed.isRefreshable(),
                    "refreshing recipes must preserve the merchant's rank, experience, and display capabilities");
            } finally {
                player.currentScreenHandler = originalHandler;
                player.networkHandler = originalNetwork;
                Files.write(path, original);
                helper.assertTrue(ETConfig.reload(null), "the persisted configuration must be restored");
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void setAllAndPersistWritesToDisk(TestContext helper) {
        String path = ETConfig.storage().getConfigPath();
        helper.assertTrue(path != null, "config path should be resolvable");
        helper.assertTrue(ETConfig.storage().getKeys().contains("cheap_names"),
            "precondition: loaded config should contain cheap_names");
        String originalCheapNames = ETConfig.storage().getOrDefault("cheap_names", "false");
        try {
            ETConfig.storage().setAllAndPersist(Map.of("cheap_names", "true"));
            ETConfig.refresh();

            String fileText = Files.readString(Path.of(path));
            helper.assertTrue(fileText.contains("cheap_names=true"),
                "the run-dir config file should contain the persisted value cheap_names=true");
            // in-memory state must agree with what was written
            helper.assertTrue(ETConfig.storage().getOrDefault("cheap_names", false),
                "in-memory cheap_names should be true after setAllAndPersist");
        } catch (java.io.IOException e) {
            throw new RuntimeException("failed to read config file", e);
        } finally {
            ETConfig.storage().setAllAndPersist(Map.of("cheap_names", originalCheapNames));
            ETConfig.refresh();
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void setAllAndPersistAppendsUnwrittenKey(TestContext helper) {
        String path = ETConfig.storage().getConfigPath();
        helper.assertTrue(path != null, "config path should be resolvable");
        Path configPath = Path.of(path);
        String originalSturdyValue = ETConfig.storage().getOrDefault("sturdy_anvils", "false");

        String original;
        try {
            original = Files.readString(configPath);
        } catch (java.io.IOException e) {
            throw new RuntimeException("failed to read config file", e);
        }
        // confirm the source file contains sturdy_anvils
        // otherwise append behavior cannot be tested
        helper.assertTrue(original.lines().anyMatch(l -> l.trim().toLowerCase().startsWith("sturdy_anvils=")),
            "precondition: run-dir config should contain a sturdy_anvils= line");

        try {
            // hand-remove the sturdy_anvils line (simulating a user-truncated config file)
            List<String> keptLines = original.lines().filter(l -> !l.trim().toLowerCase().startsWith("sturdy_anvils="))
                .toList();
            Files.writeString(configPath, String.join("\n", keptLines));
            helper.assertFalse(
                Files.readString(configPath).lines().anyMatch(l -> l.trim().toLowerCase().startsWith("sturdy_anvils=")),
                "the sturdy_anvils line should be gone before setAllAndPersist");

            // setAllAndPersist appends when no matching line exists
            ETConfig.storage().setAllAndPersist(Map.of("sturdy_anvils", "false"));
            ETConfig.refresh();

            String rewritten = Files.readString(configPath);
            // the append branch writes sturdy_anvils=false
            helper.assertTrue(rewritten.lines().anyMatch(l -> l.trim().equals("sturdy_anvils=false")),
                "setAllAndPersist should append a fresh sturdy_anvils=false line when none exists");
            // in-memory state must agree with what was written
            helper.assertFalse(ETConfig.storage().getOrDefault("sturdy_anvils", true),
                "in-memory sturdy_anvils should be false after setAllAndPersist");
        } catch (java.io.IOException e) {
            throw new RuntimeException("config file round-trip failed", e);
        } finally {
            // restore the original file verbatim and re-sync the in-memory value
            try {
                Files.writeString(configPath, original);
            } catch (java.io.IOException e) {
                throw new RuntimeException("failed to restore config file", e);
            }
            ETConfig.storage().setAll(Map.of("sturdy_anvils", originalSturdyValue));
            ETConfig.refresh();
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void reloadPublishesPersistedGameplayValues(TestContext helper) throws IOException {
        Path path = Path.of(ETConfig.storage().getConfigPath());
        String disk = Files.readString(path);
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "sharpness", "5"));
        try {
            helper.assertTrue(Enchantments.SHARPNESS.getMaxLevel() == 5, "initial cap should apply");
            helper.assertTrue(ETConfig.storage().setAllAndPersist(Map.of("capmod_enabled", "true", "sharpness", "9")),
                "fixture changes should reach disk");
            helper.assertTrue(ETConfig.reload(helper.getWorld().getServer()), "reload should succeed");
            helper.assertTrue(Enchantments.SHARPNESS.getMaxLevel() == 9,
                "Minecraft consumers must observe the newly loaded cap");
        } finally {
            Files.writeString(path, disk);
            ETConfig.reload(null);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void setAllAndPersistEdgeCases(TestContext helper) {
        Path tmp = null;
        try {
            tmp = Files.createTempFile(configDir(), "et-persist-edge-test-", ".properties");
            Files.writeString(tmp,
                "existing_key=orig\nspaced_key = OriginalCase\ncase_key=MiXeD\nduplicate_key=first\nduplicate_key=second\n");
            ADConfig cfg = new ADConfig(EnchantTweaker.MOD_NAME, tmp.getFileName().toString(), BOGUS_BUNDLED);
            helper.assertTrue("MiXeD".equals(cfg.getOrDefault("case_key", "")),
                "config parsing should preserve case-sensitive values");
            helper.assertTrue(cfg.set("CASE_KEY", "ChangedCase"),
                "set should normalize mixed-case keys before updating");
            helper.assertTrue("ChangedCase".equals(cfg.getOrDefault("case_key", "")),
                "set should update the normalized key");
            Map<String, String> mixedValues = new HashMap<>();
            mixedValues.put("BOOL_KEY", "true");
            mixedValues.put("INT_KEY", "42");
            mixedValues.put("DOUBLE_KEY", "2.5");
            mixedValues.put(null, "ignored");
            mixedValues.put("NULL_VALUE", null);
            cfg.setAll(mixedValues);
            helper.assertTrue(cfg.getOrDefault("bool_key", false), "setAll should normalize boolean keys");
            helper.assertTrue(cfg.getOrDefault("int_key", 0) == 42, "setAll should normalize integer keys");
            helper.assertTrue(cfg.getOrDefault("double_key", 0.0) == 2.5, "setAll should normalize decimal keys");
            cfg.setAll(null);
            helper.assertTrue(cfg.set("spaced_key", "UpdatedValue"),
                "set should recognize assignments with whitespace around the key");
            String spacedText = Files.readString(tmp);
            helper.assertTrue(spacedText.contains("spaced_key = UpdatedValue"),
                "set should replace a whitespace-spaced assignment in place");
            helper.assertTrue(spacedText.lines().filter(line -> line.contains("spaced_key")).count() == 1,
                "set should not append a duplicate whitespace-spaced assignment");
            helper.assertTrue(cfg.set("duplicate_key", "updated"), "set should update duplicate assignments");
            String duplicateText = Files.readString(tmp);
            helper.assertTrue(duplicateText.lines().filter(line -> line.equals("duplicate_key=updated")).count() == 2,
                "set should update every duplicate assignment");
            ADConfig reloaded = new ADConfig(EnchantTweaker.MOD_NAME, tmp.getFileName().toString(), BOGUS_BUNDLED);
            helper.assertTrue("updated".equals(reloaded.getOrDefault("duplicate_key", "")),
                "duplicate assignments should retain the updated value after reload");

            String before = Files.readString(tmp);
            cfg.setAllAndPersist(Map.of()); // empty map -> no-op
            cfg.setAllAndPersist(null); // null -> no-op
            helper.assertTrue(before.equals(Files.readString(tmp)),
                "empty-map and null setAllAndPersist must be no-ops (file unchanged)");

            // replace-in-place on the existing line
            cfg.setAllAndPersist(Map.of("existing_key", "changed"));
            helper.assertTrue(Files.readString(tmp).contains("existing_key=changed"),
                "setAllAndPersist should replace the existing_key value in place");
            helper.assertTrue("changed".equals(cfg.getOrDefault("existing_key", "x")),
                "in-memory existing_key should be 'changed'");

            // mixed-case key: lowercased before storage, appended (no matching line exists)
            cfg.setAllAndPersist(Map.of("MixedKey", "v"));
            helper.assertTrue(Files.readString(tmp).lines().anyMatch(l -> l.trim().equals("mixedkey=v")),
                "mixed-case key should be lowercased and appended as mixedkey=v");
            helper.assertTrue(cfg.getKeys().contains("mixedkey"), "in-memory key should be the lowercased 'mixedkey'");
            helper.assertFalse(cfg.getKeys().contains("MixedKey"), "the raw mixed-case key must not be stored");

            // unicode value written verbatim (utf-8) and round-tripped
            cfg.setAllAndPersist(Map.of("uni_key", "café🗡️"));
            helper.assertTrue(Files.readString(tmp).contains("uni_key=café🗡️"),
                "unicode value should be written verbatim");
            helper.assertTrue("café🗡️".equals(cfg.getOrDefault("uni_key", "x")),
                "in-memory unicode value should round-trip");

            Map<String, String> withNull = new HashMap<>();
            withNull.put("null_val_key", null);
            withNull.put("kept_key", "kept");
            String beforeRejectedBatch = Files.readString(tmp);
            helper.assertFalse(cfg.setAllAndPersist(withNull), "invalid batches must report failure");
            helper.assertFalse(cfg.getKeys().contains("null_val_key") || cfg.getKeys().contains("kept_key"),
                "rejected batches must not publish any sibling entry");
            helper.assertTrue(Files.readString(tmp).equals(beforeRejectedBatch),
                "rejected batches must leave the file unchanged");
        } catch (IOException e) {
            throw new RuntimeException("setAllAndPersistEdgeCases I/O failed", e);
        } finally {
            deleteQuietly(tmp);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void setAllAndPersistSerializesConcurrentUpdates(TestContext helper) {
        Path tmp = null;
        Thread left = null;
        Thread right = null;
        try {
            tmp = Files.createTempFile(configDir(), "et-persist-race-test-", ".properties");
            Files.writeString(tmp, "# pad\n".repeat(10000) + "left=0\nright=0\n");
            ADConfig cfg = new ADConfig(EnchantTweaker.MOD_NAME, tmp.getFileName().toString(), BOGUS_BUNDLED);

            for (int round = 1; round <= 64; round++) {
                cfg.setAllAndPersist(Map.of("left", "0", "right", "0"));
                String value = Integer.toString(round);
                CountDownLatch start = new CountDownLatch(1);
                AtomicReference<Throwable> failure = new AtomicReference<>();
                left = concurrentUpdate(start, failure, () -> cfg.setAllAndPersist(Map.of("left", value)));
                right = concurrentUpdate(start, failure, () -> cfg.setAllAndPersist(Map.of("right", value)));
                left.start();
                right.start();
                start.countDown();
                left.join(CONCURRENT_UPDATE_TIMEOUT_MILLIS);
                if (failure.get() != null)
                    throw new RuntimeException("concurrent persistence failed", failure.get());
                right.join(CONCURRENT_UPDATE_TIMEOUT_MILLIS);
                if (failure.get() != null)
                    throw new RuntimeException("concurrent persistence failed", failure.get());
                if (left.isAlive() || right.isAlive()) {
                    throw new RuntimeException("concurrent persistence worker timed out (left alive=" + left.isAlive()
                        + ", right alive=" + right.isAlive() + ")");
                }

                String persisted = Files.readString(tmp);
                helper.assertTrue(persisted.contains("left=" + value) && persisted.contains("right=" + value),
                    "concurrent updates should both persist in round " + round);
            }
        } catch (InterruptedException e) {
            interruptWorkers(left, right);
            Thread.currentThread().interrupt();
            throw new RuntimeException("concurrent persistence test interrupted", e);
        } catch (IOException e) {
            throw new RuntimeException("concurrent persistence test failed", e);
        } finally {
            cleanupWorkers(left, right);
            deleteQuietly(tmp);
        }
        helper.complete();
    }

    private static Thread concurrentUpdate(CountDownLatch start, AtomicReference<Throwable> failure, Runnable update) {
        return new Thread(() -> {
            try {
                start.await();
                update.run();
            } catch (Throwable throwable) {
                failure.compareAndSet(null, throwable);
            }
        });
    }

    private static void interruptWorkers(Thread... workers) {
        for (Thread worker : workers) {
            if (worker != null && worker.isAlive())
                worker.interrupt();
        }
    }

    private static void cleanupWorkers(Thread... workers) {
        interruptWorkers(workers);
        for (Thread worker : workers) {
            if (worker == null || !worker.isAlive())
                continue;
            try {
                worker.join(WORKER_CLEANUP_TIMEOUT_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private static final long CONCURRENT_UPDATE_TIMEOUT_MILLIS = 10_000L;
    private static final long WORKER_CLEANUP_TIMEOUT_MILLIS = 1_000L;

    // local test helpers

    private static final String BOGUS_BUNDLED = "enchanttweaker-test/NONEXISTENT-defaults.properties";

    private static Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    private static void deleteQuietly(Path path) {
        if (path == null || !configDir().equals(path.getParent()) || !path.getFileName().toString().startsWith("et-")) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // best-effort cleanup
        }
    }
}
