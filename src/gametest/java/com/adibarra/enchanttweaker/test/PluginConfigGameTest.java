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
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundMerchantOffersPacket;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.npc.ClientSideMerchant;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.GameType;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.EnchantTweaker;
import com.adibarra.utils.ADConfig;

public class PluginConfigGameTest implements ETGameTest {

    @GameTest
    public void masterSwitchWaitsForRestart(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("mod_enabled", "true", "capmod_enabled", "true", "sharpness", "10"));
        ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() == 10,
            "the configured cap should be active");
        ETTestHelper.setConfigValue("mod_enabled", "false");
        ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() == 10,
            "a saved master switch change must not partially disable already-installed gameplay");
        ETTestHelper.assertTrue(helper, "false".equals(ETConfig.savedValues().get("mod_enabled")),
            "the saved preference should retain the requested next-startup value");
        ETTestHelper.assertTrue(helper, "true".equals(ETConfig.serverValues().get("mod_enabled")),
            "clients must receive the current runtime state, not the next-startup preference");
        helper.succeed();
    }

    @GameTest
    public void liveMerchantRefreshReplacesDisabledClientRecipes(GameTestHelper helper) {
        Path path = Path.of(ETConfig.storage().getConfigPath());
        try {
            byte[] original = Files.readAllBytes(path);
            var server = helper.getLevel().getServer();
            var player = ETTestHelper.createServerPlayer(helper, GameType.SURVIVAL);
            var originalNetwork = player.connection;
            var originalHandler = player.containerMenu;
            AtomicReference<ClientboundMerchantOffersPacket> clientRecipes = new AtomicReference<>();
            try {
                ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "true", "disable_enchantments", "mending",
                    "villager_trade_limits", "false"));
                player.connection = new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND),
                    player, CommonListenerCookie.createInitial(player.getGameProfile(), false)) {
                    @Override
                    public void send(Packet<?> packet) {
                        if (packet instanceof ClientboundMerchantOffersPacket offers) {
                            RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(),
                                helper.getLevel().registryAccess());
                            try {
                                ClientboundMerchantOffersPacket.STREAM_CODEC.encode(buf, offers);
                                clientRecipes.set(ClientboundMerchantOffersPacket.STREAM_CODEC.decode(buf));
                            } finally {
                                buf.release();
                            }
                        }
                    }
                };
                ClientSideMerchant merchant = new ClientSideMerchant(player) {
                    @Override
                    public boolean showProgressBar() {
                        return true;
                    }

                    @Override
                    public boolean canRestock() {
                        return true;
                    }
                };
                MerchantOffers offers = new MerchantOffers();
                offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 1),
                    ETTestHelper.enchantedBook(Enchants.MENDING, 1), 4, 1, 0.0f));
                merchant.overrideOffers(offers);
                merchant.overrideXp(37);
                merchant.openTradingScreen(player, net.minecraft.network.chat.Component.literal("Boundary Merchant"),
                    4);
                ClientboundMerchantOffersPacket initiallyDisabled = clientRecipes.get();
                ETTestHelper.assertTrue(helper,
                    initiallyDisabled != null && initiallyDisabled.getOffers().getFirst().isOutOfStock(),
                    "opening the merchant must deliver its disabled offer to the client");

                ETTestHelper.assertTrue(helper, ETConfig.apply(Map.of("disable_enchantments_enabled", "false"), server),
                    "lifting the restriction must succeed");
                ETTestHelper.assertTrue(helper, initiallyDisabled.getOffers().getFirst().isOutOfStock(),
                    "a previously decoded disabled offer remains sold out until its recipe is replaced");
                ClientboundMerchantOffersPacket refreshed = clientRecipes.get();
                ETTestHelper.assertFalse(helper, refreshed.getOffers().getFirst().isOutOfStock(),
                    "the open client merchant must become usable without closing and reopening it");
                ETTestHelper.assertTrue(helper,
                    refreshed.getVillagerLevel() == 4 && refreshed.getVillagerXp() == 37 && refreshed.showProgress()
                        && refreshed.canRestock(),
                    "refreshing recipes must preserve the merchant's rank, experience, and display capabilities");
            } finally {
                player.containerMenu = originalHandler;
                player.connection = originalNetwork;
                Files.write(path, original);
                ETTestHelper.assertTrue(helper, ETConfig.reload(null), "the persisted configuration must be restored");
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        helper.succeed();
    }

    @GameTest
    public void setAllAndPersistWritesToDisk(GameTestHelper helper) {
        String path = ETConfig.storage().getConfigPath();
        ETTestHelper.assertTrue(helper, path != null, "config path should be resolvable");
        ETTestHelper.assertTrue(helper, ETConfig.storage().getKeys().contains("cheap_names"),
            "precondition: loaded config should contain cheap_names");
        String originalCheapNames = ETConfig.storage().getOrDefault("cheap_names", "false");
        try {
            ETConfig.storage().setAllAndPersist(Map.of("cheap_names", "true"));
            ETConfig.refresh();

            String fileText = Files.readString(Path.of(path));
            ETTestHelper.assertTrue(helper, fileText.contains("cheap_names=true"),
                "the run-dir config file should contain the persisted value cheap_names=true");
            ETTestHelper.assertTrue(helper, ETConfig.storage().getOrDefault("cheap_names", false),
                "in-memory cheap_names should be true after setAllAndPersist");
        } catch (java.io.IOException e) {
            throw new RuntimeException("failed to read config file", e);
        } finally {
            ETConfig.storage().setAllAndPersist(Map.of("cheap_names", originalCheapNames));
            ETConfig.refresh();
        }
        helper.succeed();
    }

    @GameTest
    public void setAllAndPersistAppendsUnwrittenKey(GameTestHelper helper) {
        String path = ETConfig.storage().getConfigPath();
        ETTestHelper.assertTrue(helper, path != null, "config path should be resolvable");
        Path configPath = Path.of(path);
        String originalSturdyValue = ETConfig.storage().getOrDefault("sturdy_anvils", "false");

        String original;
        try {
            original = Files.readString(configPath);
        } catch (java.io.IOException e) {
            throw new RuntimeException("failed to read config file", e);
        }
        ETTestHelper.assertTrue(helper,
            original.lines().anyMatch(l -> l.trim().toLowerCase().startsWith("sturdy_anvils=")),
            "precondition: run-dir config should contain a sturdy_anvils= line");

        try {
            List<String> keptLines = original.lines().filter(l -> !l.trim().toLowerCase().startsWith("sturdy_anvils="))
                .toList();
            Files.writeString(configPath, String.join("\n", keptLines));
            ETTestHelper.assertFalse(helper,
                Files.readString(configPath).lines().anyMatch(l -> l.trim().toLowerCase().startsWith("sturdy_anvils=")),
                "the sturdy_anvils line should be gone before setAllAndPersist");

            ETConfig.storage().setAllAndPersist(Map.of("sturdy_anvils", "false"));
            ETConfig.refresh();

            String rewritten = Files.readString(configPath);
            ETTestHelper.assertTrue(helper, rewritten.lines().anyMatch(l -> l.trim().equals("sturdy_anvils=false")),
                "setAllAndPersist should append a fresh sturdy_anvils=false line when none exists");
            ETTestHelper.assertFalse(helper, ETConfig.storage().getOrDefault("sturdy_anvils", true),
                "in-memory sturdy_anvils should be false after setAllAndPersist");
        } catch (java.io.IOException e) {
            throw new RuntimeException("config file round-trip failed", e);
        } finally {
            try {
                Files.writeString(configPath, original);
            } catch (java.io.IOException e) {
                throw new RuntimeException("failed to restore config file", e);
            }
            ETConfig.storage().setAll(Map.of("sturdy_anvils", originalSturdyValue));
            ETConfig.refresh();
        }
        helper.succeed();
    }

    @GameTest
    public void reloadPublishesPersistedGameplayValues(GameTestHelper helper) throws IOException {
        Path path = Path.of(ETConfig.storage().getConfigPath());
        String disk = Files.readString(path);
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "sharpness", "5"));
        try {
            ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() == 5, "initial cap should apply");
            ETTestHelper.assertTrue(helper,
                ETConfig.storage().setAllAndPersist(Map.of("capmod_enabled", "true", "sharpness", "9")),
                "fixture changes should reach disk");
            ETTestHelper.assertTrue(helper, ETConfig.reload(helper.getLevel().getServer()), "reload should succeed");
            ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() == 9,
                "Minecraft consumers must observe the newly loaded cap");
        } finally {
            Files.writeString(path, disk);
            ETConfig.reload(null);
        }
        helper.succeed();
    }

    @GameTest
    public void setAllAndPersistEdgeCases(GameTestHelper helper) {
        Path tmp = null;
        try {
            tmp = ETTestHelper.createConfigFixture("et-persist-edge-test-");
            Files.writeString(tmp,
                "existing_key=orig\nspaced_key = OriginalCase\ncase_key=MiXeD\nduplicate_key=first\nduplicate_key=second\n");
            ADConfig cfg = new ADConfig(EnchantTweaker.MOD_NAME, tmp.getFileName().toString(), BOGUS_BUNDLED);
            ETTestHelper.assertTrue(helper, "MiXeD".equals(cfg.getOrDefault("case_key", "")),
                "config parsing should preserve case-sensitive values");
            ETTestHelper.assertTrue(helper, cfg.set("CASE_KEY", "ChangedCase"),
                "set should normalize mixed-case keys before updating");
            ETTestHelper.assertTrue(helper, "ChangedCase".equals(cfg.getOrDefault("case_key", "")),
                "set should update the normalized key");
            Map<String, String> mixedValues = new HashMap<>();
            mixedValues.put("BOOL_KEY", "true");
            mixedValues.put("INT_KEY", "42");
            mixedValues.put("DOUBLE_KEY", "2.5");
            mixedValues.put(null, "ignored");
            mixedValues.put("NULL_VALUE", null);
            cfg.setAll(mixedValues);
            ETTestHelper.assertTrue(helper, cfg.getOrDefault("bool_key", false),
                "setAll should normalize boolean keys");
            ETTestHelper.assertTrue(helper, cfg.getOrDefault("int_key", 0) == 42,
                "setAll should normalize integer keys");
            ETTestHelper.assertTrue(helper, cfg.getOrDefault("double_key", 0.0) == 2.5,
                "setAll should normalize decimal keys");
            cfg.setAll(null);
            ETTestHelper.assertTrue(helper, cfg.set("spaced_key", "UpdatedValue"),
                "set should recognize assignments with whitespace around the key");
            String spacedText = Files.readString(tmp);
            ETTestHelper.assertTrue(helper, spacedText.contains("spaced_key = UpdatedValue"),
                "set should replace a whitespace-spaced assignment in place");
            ETTestHelper.assertTrue(helper, spacedText.lines().filter(line -> line.contains("spaced_key")).count() == 1,
                "set should not append a duplicate whitespace-spaced assignment");
            ETTestHelper.assertTrue(helper, cfg.set("duplicate_key", "updated"),
                "set should update duplicate assignments");
            String duplicateText = Files.readString(tmp);
            ETTestHelper.assertTrue(helper,
                duplicateText.lines().filter(line -> line.equals("duplicate_key=updated")).count() == 2,
                "set should update every duplicate assignment");
            ADConfig reloaded = new ADConfig(EnchantTweaker.MOD_NAME, tmp.getFileName().toString(), BOGUS_BUNDLED);
            ETTestHelper.assertTrue(helper, "updated".equals(reloaded.getOrDefault("duplicate_key", "")),
                "duplicate assignments should retain the updated value after reload");

            String before = Files.readString(tmp);
            cfg.setAllAndPersist(Map.of());
            cfg.setAllAndPersist(null);
            ETTestHelper.assertTrue(helper, before.equals(Files.readString(tmp)),
                "empty-map and null setAllAndPersist must be no-ops (file unchanged)");

            cfg.setAllAndPersist(Map.of("existing_key", "changed"));
            ETTestHelper.assertTrue(helper, Files.readString(tmp).contains("existing_key=changed"),
                "setAllAndPersist should replace the existing_key value in place");
            ETTestHelper.assertTrue(helper, "changed".equals(cfg.getOrDefault("existing_key", "x")),
                "in-memory existing_key should be 'changed'");

            cfg.setAllAndPersist(Map.of("MixedKey", "v"));
            ETTestHelper.assertTrue(helper, Files.readString(tmp).lines().anyMatch(l -> l.trim().equals("mixedkey=v")),
                "mixed-case key should be lowercased and appended as mixedkey=v");
            ETTestHelper.assertTrue(helper, cfg.getKeys().contains("mixedkey"),
                "in-memory key should be the lowercased 'mixedkey'");
            ETTestHelper.assertFalse(helper, cfg.getKeys().contains("MixedKey"),
                "the raw mixed-case key must not be stored");

            cfg.setAllAndPersist(Map.of("uni_key", "café🗡️"));
            ETTestHelper.assertTrue(helper, Files.readString(tmp).contains("uni_key=café🗡️"),
                "unicode value should be written verbatim");
            ETTestHelper.assertTrue(helper, "café🗡️".equals(cfg.getOrDefault("uni_key", "x")),
                "in-memory unicode value should round-trip");

            Map<String, String> withNull = new HashMap<>();
            withNull.put("null_val_key", null);
            withNull.put("kept_key", "kept");
            String beforeRejectedBatch = Files.readString(tmp);
            ETTestHelper.assertFalse(helper, cfg.setAllAndPersist(withNull), "invalid batches must report failure");
            ETTestHelper.assertFalse(helper,
                cfg.getKeys().contains("null_val_key") || cfg.getKeys().contains("kept_key"),
                "rejected batches must not publish any sibling entry");
            ETTestHelper.assertTrue(helper, Files.readString(tmp).equals(beforeRejectedBatch),
                "rejected batches must leave the file unchanged");
        } catch (IOException e) {
            throw new RuntimeException("setAllAndPersistEdgeCases I/O failed", e);
        } finally {
            ETTestHelper.deleteConfigFixture(tmp);
        }
        helper.succeed();
    }

    @GameTest
    public void setAllAndPersistSerializesConcurrentUpdates(GameTestHelper helper) {
        Path tmp = null;
        Thread left = null;
        Thread right = null;
        try {
            tmp = ETTestHelper.createConfigFixture("et-persist-race-test-");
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
                ETTestHelper.assertTrue(helper,
                    persisted.contains("left=" + value) && persisted.contains("right=" + value),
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
            ETTestHelper.deleteConfigFixture(tmp);
        }
        helper.succeed();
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

    private static final String BOGUS_BUNDLED = "enchanttweaker-test/NONEXISTENT-defaults.properties";
}
