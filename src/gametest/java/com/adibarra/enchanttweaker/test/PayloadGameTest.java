package com.adibarra.enchanttweaker.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.network.ConfigSyncLimits;
import com.adibarra.enchanttweaker.network.ConfigSyncPayload;

public class PayloadGameTest implements ETGameTest {

    /** creates a registry-aware buffer for CODEC operations */
    private static RegistryByteBuf newBuf(TestContext helper) {
        return new RegistryByteBuf(Unpooled.buffer(), helper.getWorld().getRegistryManager());
    }

    private static void release(RegistryByteBuf buf) {
        buf.release();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void acceptedConfigurationsRemainEncodableAcrossProtocolLimits(TestContext helper) {
        Path path = Path.of(ETConfig.storage().getConfigPath());
        StringBuilder defaults = new StringBuilder("config_version=").append(ETConfigSchema.defaultOf("config_version"))
            .append('\n');
        ETConfigSchema.defaults().forEach((key, value) -> defaults.append(key).append('=').append(value).append('\n'));
        String fixture = defaults.toString();
        try {
            byte[] original = Files.readAllBytes(path);
            try {
                Files.writeString(path, fixture);
                helper.assertTrue(ETConfig.reload(null), "isolated defaults must load");
                Map<String, String> additions = new HashMap<>();
                int available = ConfigSyncLimits.MAX_ENTRIES - ETConfig.serverValues().size();
                for (int i = 0; i < available; i++)
                    additions.put("trade_et_limits:entry_" + i, "1");
                helper.assertTrue(ETConfig.apply(additions, null), "the complete entry boundary must be accepted");
                assertCurrentConfigurationRoundTrips(helper);
                assertRejectedConfigurationUpdate(helper, Map.of("trade_et_limits:overflow", "1"));

                Map<String, String> accepted = ETConfig.serverValues();
                Files.writeString(path, Files.readString(path) + "\ntrade_et_limits:overflow=1\n");
                byte[] oversizedFile = Files.readAllBytes(path);
                helper.assertFalse(ETConfig.reload(null), "an oversized edited file must not replace active settings");
                helper.assertTrue(Arrays.equals(oversizedFile, Files.readAllBytes(path)),
                    "rejected loading must not rewrite the external file");
                helper.assertTrue(accepted.equals(ETConfig.serverValues()),
                    "failed loading must retain the encodable authoritative snapshot");
                assertRejectedConfigurationUpdate(helper, Map.of("cheap_names", "true"));

                Files.writeString(path, fixture);
                helper.assertTrue(ETConfig.reload(null), "the length scenario must start from clean defaults");
                String prefix = "trade_et_limits:";
                String longKey = prefix + "k".repeat(ConfigSyncLimits.MAX_STRING_LENGTH - prefix.length());
                String longList = "minecraft:" + "a".repeat(ConfigSyncLimits.MAX_STRING_LENGTH - 10);
                helper.assertTrue(ETConfig.apply(Map.of(longKey, "1", "disable_enchantments", longList), null),
                    "keys and list values at the character boundary must be accepted");
                assertCurrentConfigurationRoundTrips(helper);
                assertRejectedConfigurationUpdate(helper, Map.of(longKey + "k", "1"));
                assertRejectedConfigurationUpdate(helper, Map.of("disable_enchantments", longList + "a"));

                Files.writeString(path, fixture);
                helper.assertTrue(ETConfig.reload(null), "the encoded-size scenario must start from clean defaults");
                additions.clear();
                for (int i = 0; i < 30; i++)
                    additions.put("trade_et_limits:bytes_" + i + "_" + "b".repeat(32670), "1");
                helper.assertTrue(ETConfig.apply(additions, null),
                    "a large configuration below the total encoded-byte limit must be accepted");
                assertCurrentConfigurationRoundTrips(helper);
                assertRejectedConfigurationUpdate(helper,
                    Map.of("trade_et_limits:bytes_overflow_" + "b".repeat(32660), "1"));
            } finally {
                Files.write(path, original);
                helper.assertTrue(ETConfig.reload(null), "the original persisted configuration must be restored");
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        helper.complete();
    }

    private static void assertRejectedConfigurationUpdate(TestContext helper, Map<String, String> updates)
        throws IOException {
        Path path = Path.of(ETConfig.storage().getConfigPath());
        byte[] original = Files.readAllBytes(path);
        Map<String, String> authoritative = ETConfig.serverValues();
        helper.assertFalse(ETConfig.apply(updates, null),
            "a configuration exceeding a transport limit must be rejected");
        helper.assertTrue(Arrays.equals(original, Files.readAllBytes(path)),
            "rejected updates must not alter persisted bytes");
        helper.assertTrue(authoritative.equals(ETConfig.serverValues()),
            "rejected updates must not alter the authoritative snapshot");
    }

    private static void assertCurrentConfigurationRoundTrips(TestContext helper) {
        Map<String, String> authoritative = ETConfig.serverValues();
        RegistryByteBuf buf = newBuf(helper);
        try {
            ConfigSyncPayload.CODEC.encode(buf, new ConfigSyncPayload(authoritative));
            helper.assertTrue(ConfigSyncPayload.CODEC.decode(buf).configData().equals(authoritative),
                "every accepted authoritative setting must survive real payload encoding and decoding");
        } finally {
            release(buf);
        }
    }

    // round-trip encode/decode

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void payloadRoundTrip(TestContext helper) {
        Map<String, String> sample = Map.of("cheap_names", "true", "nte_max_cost", "100", "disable_enchantments",
            "sharpness,mending");

        RegistryByteBuf buf = newBuf(helper);
        try {
            ConfigSyncPayload.CODEC.encode(buf, new ConfigSyncPayload(sample));
            ConfigSyncPayload decoded = ConfigSyncPayload.CODEC.decode(buf);

            helper.assertTrue(decoded.version() == ConfigSyncPayload.PROTOCOL_VERSION,
                "decoded version should equal PROTOCOL_VERSION");
            helper.assertTrue(decoded.configData().equals(sample), "decoded map should equal the encoded map");
        } finally {
            release(buf);
        }
        helper.complete();
    }

    // version mismatch is consumed and ignored

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void payloadVersionMismatchGraceful(TestContext helper) {
        RegistryByteBuf buf = newBuf(helper);
        try {
            int mismatchedVersion = ConfigSyncPayload.PROTOCOL_VERSION + 1;
            buf.writeVarInt(mismatchedVersion);
            // a few junk bytes standing in for an unrecognized payload
            buf.writeVarInt(42);
            buf.writeString("junk");

            ConfigSyncPayload decoded = ConfigSyncPayload.CODEC.decode(buf);

            helper.assertTrue(decoded.version() == mismatchedVersion, "mismatched version should be preserved");
            helper.assertTrue(decoded.configData().isEmpty(), "mismatched payload should yield an empty map");
            helper.assertTrue(buf.readableBytes() == 0, "buffer must be fully consumed on version mismatch");
        } finally {
            release(buf);
        }
        helper.complete();
    }

    // convenience constructor stamps PROTOCOL_VERSION

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void payloadConvenienceConstructor(TestContext helper) {
        ConfigSyncPayload payload = new ConfigSyncPayload(Map.of("cheap_names", "true"));
        helper.assertTrue(payload.version() == ConfigSyncPayload.PROTOCOL_VERSION,
            "convenience constructor should stamp PROTOCOL_VERSION");
        helper.assertTrue(ConfigSyncPayload.ID.id().getPath().endsWith("_v" + ConfigSyncPayload.PROTOCOL_VERSION),
            "payload ID should encode the wire protocol version");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void payloadRejectsNullMap(TestContext helper) {
        boolean rejected = false;
        try {
            new ConfigSyncPayload((Map<String, String>) null);
        } catch (NullPointerException e) {
            rejected = true;
        }
        helper.assertTrue(rejected, "payload construction must reject a null config map");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void payloadRejectsNullEntries(TestContext helper) {
        Map<String, String> nullKey = new HashMap<>();
        nullKey.put(null, "true");
        Map<String, String> nullValue = new HashMap<>();
        nullValue.put("cheap_names", null);

        boolean nullKeyRejected = false;
        try {
            new ConfigSyncPayload(nullKey);
        } catch (NullPointerException e) {
            nullKeyRejected = true;
        }
        boolean nullValueRejected = false;
        try {
            new ConfigSyncPayload(nullValue);
        } catch (NullPointerException e) {
            nullValueRejected = true;
        }

        helper.assertTrue(nullKeyRejected, "payload construction must reject null config keys");
        helper.assertTrue(nullValueRejected, "payload construction must reject null config values");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void payloadSnapshotsConfigMap(TestContext helper) {
        Map<String, String> source = new HashMap<>();
        source.put("cheap_names", "true");

        ConfigSyncPayload payload = new ConfigSyncPayload(source);
        source.put("cheap_names", "false");
        source.put("new_key", "new_value");

        helper.assertTrue(payload.configData().size() == 1, "payload must retain the map size from construction");
        helper.assertTrue("true".equals(payload.configData().get("cheap_names")),
            "payload must retain values from construction");
        helper.assertFalse(payload.configData().containsKey("new_key"),
            "caller mutations must not add entries to the payload");

        boolean accessorRejected = false;
        try {
            payload.configData().put("another_key", "another_value");
        } catch (UnsupportedOperationException e) {
            accessorRejected = true;
        }
        helper.assertTrue(accessorRejected, "payload config data must be immutable");
        Map<String, String> oversized = new HashMap<>();
        for (int i = 0; i <= ConfigSyncLimits.MAX_ENTRIES; i++)
            oversized.put("key_" + i, "value_" + i);
        ConfigSyncPayload oversizedPayload = new ConfigSyncPayload(oversized);
        oversized.clear();

        RegistryByteBuf buf = newBuf(helper);
        try {
            boolean rejected = false;
            try {
                ConfigSyncPayload.CODEC.encode(buf, oversizedPayload);
            } catch (IllegalArgumentException e) {
                rejected = true;
            }
            helper.assertTrue(rejected, "snapshot must preserve entry limits after caller mutation");
            helper.assertTrue(buf.readableBytes() == 0,
                "oversized snapshot must be rejected before writing a partial payload");
        } finally {
            release(buf);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void getConfigMapStripsClientLocalKeys(TestContext helper) {
        Map<String, String> originalConfig = ETTestHelper.snapshotConfig("roman_numerals", "shiny_name", "cheap_names");
        try {
            ETTestHelper.setConfigValue("roman_numerals", "true");
            ETTestHelper.setConfigValue("shiny_name", "true");
            ETTestHelper.setConfigValue("cheap_names", "true");
            Map<String, String> map = ETConfig.serverValues();

            helper.assertFalse(map.containsKey("roman_numerals"),
                "getConfigMap must strip client-local key roman_numerals");
            helper.assertFalse(map.containsKey("shiny_name"), "getConfigMap must strip client-local key shiny_name");
            helper.assertTrue(map.containsKey("cheap_names"), "getConfigMap must retain server key cheap_names");
            helper.assertTrue("true".equals(map.get("cheap_names")),
                "cheap_names should carry the value we set (got " + map.get("cheap_names") + ")");
            helper.assertTrue(map.containsKey("mod_enabled"), "getConfigMap must retain server key mod_enabled");
        } finally {
            ETTestHelper.restoreConfig(originalConfig);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void remoteSnapshotsReplacePreviousServerValues(TestContext helper) {
        ETTestHelper.setConfig(Map.of("cheap_names", "true", "god_armor", "true"));
        try {
            ETConfig.beginConnection(false);
            helper.assertFalse(ETConfig.enabled("cheap_names"),
                "local gameplay preferences must not affect an unsynchronized server");
            ETConfig.syncConfigFrom(Map.of("mod_enabled", "true", "cheap_names", "true"));
            helper.assertTrue(ETConfig.enabled("cheap_names"), "a server snapshot should activate its feature");
            helper.assertFalse(ETConfig.enabled("god_armor"), "omitted settings must use vanilla defaults");
            ETConfig.syncConfigFrom(Map.of("mod_enabled", "true", "god_armor", "true"));
            helper.assertFalse(ETConfig.enabled("cheap_names"), "a new snapshot must not retain old server keys");
            helper.assertTrue(ETConfig.enabled("god_armor"), "the replacement feature should be active");
            ETConfig.syncConfigFrom(Map.of("mod_enabled", "invalid", "god_armor", "true"));
            helper.assertTrue(ETConfig.connectionState() == ETConfig.ConnectionState.UNSUPPORTED,
                "a malformed authoritative snapshot must use the explicit fallback state");
            helper.assertFalse(ETConfig.enabled("god_armor") || ETConfig.enabled("cheap_names"),
                "invalid snapshots must not retain or partially publish server features");
            helper.assertTrue("true".equals(ETConfig.savedValues().get("cheap_names")),
                "server state must not change the local preference");
        } finally {
            ETConfig.restoreLocalConfig();
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void syncPreservesClientLocalPreferences(TestContext helper) {
        ETTestHelper.setConfig(Map.of("roman_numerals", "false", "shiny_name", "false", "cheap_names", "false"));
        try {
            ETConfig.beginConnection(false);
            ETConfig.syncConfigFrom(
                Map.of("mod_enabled", "true", "ROMAN_NUMERALS", "true", "shiny_name", "true", "cheap_names", "true"));
            helper.assertFalse(ETConfig.enabled("roman_numerals"), "local Roman numeral preference must win");
            helper.assertFalse(ETConfig.enabled("shiny_name"), "local shiny-name preference must win");
            helper.assertTrue(ETConfig.enabled("cheap_names"), "server gameplay preference should apply");
            helper.assertFalse(ETConfig.storage().getOrDefault("cheap_names", true),
                "remote gameplay must never overwrite the local persistence object");
            helper.assertFalse(ETConfig.apply(Map.of("cheap_names", "false"), null),
                "local saving must reject server-owned changes during a remote session");
        } finally {
            ETConfig.restoreLocalConfig();
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void realWirePayloadRoundTrip(TestContext helper) {
        Map<String, String> originalConfig = ETTestHelper.snapshotConfig("roman_numerals", "shiny_name");
        try {
            ETTestHelper.setConfigValue("roman_numerals", "true");
            ETTestHelper.setConfigValue("shiny_name", "true");
            Map<String, String> real = ETConfig.serverValues();

            // real maps retain empty disable_enchantments values
            // client-local keys are excluded from transmitted configurations
            helper.assertTrue(real.containsKey("disable_enchantments"),
                "real config map should contain disable_enchantments");
            helper.assertTrue(real.get("disable_enchantments").isEmpty(),
                "disable_enchantments default is the empty string (got '" + real.get("disable_enchantments") + "')");

            RegistryByteBuf buf = newBuf(helper);
            try {
                ConfigSyncPayload.CODEC.encode(buf, new ConfigSyncPayload(real));
                ConfigSyncPayload decoded = ConfigSyncPayload.CODEC.decode(buf);

                helper.assertTrue(decoded.configData().equals(real),
                    "decoded ~140-entry map should equal the source map (incl. empty-string values)");
                helper.assertTrue(buf.readableBytes() == 0, "buffer must be fully consumed after the real round-trip");
                helper.assertFalse(decoded.configData().containsKey("roman_numerals"),
                    "wire payload must not carry client-local roman_numerals");
                helper.assertFalse(decoded.configData().containsKey("shiny_name"),
                    "wire payload must not carry client-local shiny_name");
            } finally {
                release(buf);
            }
        } finally {
            ETTestHelper.restoreConfig(originalConfig);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void encoderWritesRecordVersion(TestContext helper) {
        RegistryByteBuf buf = newBuf(helper);
        try {
            int mismatchedVersion = ConfigSyncPayload.PROTOCOL_VERSION + 1;
            ConfigSyncPayload.CODEC.encode(buf,
                new ConfigSyncPayload(mismatchedVersion, Map.of("cheap_names", "true")));
            ConfigSyncPayload decoded = ConfigSyncPayload.CODEC.decode(buf);

            helper.assertTrue(decoded.version() == mismatchedVersion,
                "encoder must write value.version() so decode reads the mismatched version (got " + decoded.version()
                    + ")");
            helper.assertTrue(decoded.configData().isEmpty(), "mismatched payload must yield an empty map");
            helper.assertTrue(buf.readableBytes() == 0, "the mismatch branch must fully consume the buffer");
        } finally {
            release(buf);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void remoteCapsUpdateMinecraftConsumers(TestContext helper) {
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "sharpness", "9"));
        try {
            ETConfig.beginConnection(false);
            helper.assertTrue(Enchantments.SHARPNESS.getMaxLevel() == 5,
                "an unknown server must use the vanilla enchantment maximum");
            ETConfig.syncConfigFrom(Map.of("mod_enabled", "true", "capmod_enabled", "true", "sharpness", "3"));
            helper.assertTrue(Enchantments.SHARPNESS.getMaxLevel() == 3, "Minecraft must observe the server's cap");
            ETConfig.beginConnection(false);
            ETConfig.markUnsupported();
            helper.assertTrue(Enchantments.SHARPNESS.getMaxLevel() == 5,
                "connecting to another unsupported server must discard the previous server's cap");
        } finally {
            ETConfig.restoreLocalConfig();
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void cosmeticSaveDoesNotPersistRemoteGameplay(TestContext helper) throws IOException {
        Path path = Path.of(ETConfig.storage().getConfigPath());
        String original = Files.readString(path);
        ETTestHelper.setConfig(Map.of("cheap_names", "false", "roman_numerals", "true"));
        try {
            ETConfig.beginConnection(false);
            ETConfig.syncConfigFrom(Map.of("mod_enabled", "true", "cheap_names", "true"));
            helper.assertTrue(ETConfig.apply(Map.of("roman_numerals", "false"), null),
                "a local cosmetic should remain writable while connected");
            helper.assertTrue(ETConfig.enabled("cheap_names"), "cosmetic saving must preserve server rules");
            helper.assertFalse(ETConfig.storage().getOrDefault("cheap_names", true),
                "saving cosmetics must not persist remote rules");
            ETConfig.restoreLocalConfig();
            helper.assertFalse(ETConfig.enabled("roman_numerals"), "the cosmetic edit should survive disconnect");
        } finally {
            Files.writeString(path, original);
            ETConfig.restoreLocalConfig();
        }
        helper.complete();
    }

    // empty-map round trip

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void emptyMapRoundTrip(TestContext helper) {
        RegistryByteBuf buf = newBuf(helper);
        try {
            ConfigSyncPayload.CODEC.encode(buf, new ConfigSyncPayload(Map.of()));
            ConfigSyncPayload decoded = ConfigSyncPayload.CODEC.decode(buf);

            helper.assertTrue(decoded.configData().isEmpty(), "empty-map payload should decode to an empty map");
            helper.assertTrue(decoded.version() == ConfigSyncPayload.PROTOCOL_VERSION,
                "empty-map payload uses the convenience ctor's PROTOCOL_VERSION");
            helper.assertTrue(buf.readableBytes() == 0, "buffer must be fully consumed for the empty map");
        } finally {
            release(buf);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void decodeRejectsTrailingBytes(TestContext helper) {
        RegistryByteBuf buf = newBuf(helper);
        try {
            buf.writeVarInt(ConfigSyncPayload.PROTOCOL_VERSION);
            buf.writeVarInt(1);
            buf.writeString("cheap_names");
            buf.writeString("true");
            buf.writeByte(0x7F);

            boolean rejected = false;
            try {
                ConfigSyncPayload.CODEC.decode(buf);
            } catch (DecoderException e) {
                rejected = true;
            }
            helper.assertTrue(rejected, "known-version payloads must reject trailing bytes");
        } finally {
            release(buf);
        }
        helper.complete();
    }

    // decode robustness: duplicate keys are rejected

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void decodeRejectsDuplicateKey(TestContext helper) {
        RegistryByteBuf buf = newBuf(helper);
        try {
            buf.writeVarInt(ConfigSyncPayload.PROTOCOL_VERSION);
            buf.writeVarInt(2); // two pairs use the same key
            buf.writeString("cheap_names");
            buf.writeString("false");
            buf.writeString("cheap_names");
            buf.writeString("true");

            boolean rejected = false;
            try {
                ConfigSyncPayload.CODEC.decode(buf);
            } catch (DecoderException e) {
                rejected = true;
            }

            helper.assertTrue(rejected, "known-version payloads must reject duplicate keys");
        } finally {
            release(buf);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void decodeTruncatedThrows(TestContext helper) {
        RegistryByteBuf buf = newBuf(helper);
        try {
            buf.writeVarInt(ConfigSyncPayload.PROTOCOL_VERSION);
            buf.writeVarInt(5); // claims five pairs
            buf.writeString("cheap_names"); // supplies one pair
            buf.writeString("true");

            boolean truncated = false;
            try {
                ConfigSyncPayload.CODEC.decode(buf);
            } catch (IndexOutOfBoundsException e) {
                truncated = true;
            }
            helper.assertTrue(truncated, "a truncated payload (size=5, one pair supplied) must throw EOF on decode");
        } finally {
            release(buf);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void decodeRejectsExcessiveEntryCount(TestContext helper) {
        RegistryByteBuf buf = newBuf(helper);
        try {
            buf.writeVarInt(ConfigSyncPayload.PROTOCOL_VERSION);
            buf.writeVarInt(ConfigSyncLimits.MAX_ENTRIES + 1);

            boolean rejected = false;
            try {
                ConfigSyncPayload.CODEC.decode(buf);
            } catch (DecoderException e) {
                rejected = true;
            }
            helper.assertTrue(rejected, "payload decoder must reject entry counts above the protocol maximum");
        } finally {
            release(buf);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void decodeRejectsNegativeEntryCount(TestContext helper) {
        RegistryByteBuf buf = newBuf(helper);
        try {
            buf.writeVarInt(ConfigSyncPayload.PROTOCOL_VERSION);
            buf.writeVarInt(-1);

            boolean rejected = false;
            try {
                ConfigSyncPayload.CODEC.decode(buf);
            } catch (DecoderException e) {
                rejected = true;
            }
            helper.assertTrue(rejected, "payload decoder must reject negative entry counts");
        } finally {
            release(buf);
        }
        helper.complete();
    }
    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void payloadUnicodeAndEmptyValues(TestContext helper) {
        Map<String, String> sample = new HashMap<>();
        sample.put("accented", "café");
        sample.put("cjk", "日本語");
        sample.put("emoji", "🗡️⚗️");
        sample.put("empty_value", "");
        sample.put("unicode_key_日", "value");

        RegistryByteBuf buf = newBuf(helper);
        try {
            ConfigSyncPayload.CODEC.encode(buf, new ConfigSyncPayload(sample));
            ConfigSyncPayload decoded = ConfigSyncPayload.CODEC.decode(buf);

            helper.assertTrue(decoded.version() == ConfigSyncPayload.PROTOCOL_VERSION,
                "decoded version should equal PROTOCOL_VERSION");
            helper.assertTrue(decoded.configData().equals(sample),
                "unicode/empty-string keys and values must round-trip exactly");
            helper.assertTrue("".equals(decoded.configData().get("empty_value")),
                "empty-string value must survive as the empty string");
            helper.assertTrue(buf.readableBytes() == 0, "buffer must be fully consumed");
        } finally {
            release(buf);
        }
        helper.complete();
    }

    // maximum-size map uses a multi-byte size varint
    // decoding preserves every entry and consumes all bytes

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void payloadMaximumMap(TestContext helper) {
        Map<String, String> big = new HashMap<>();
        for (int i = 0; i < ConfigSyncLimits.MAX_ENTRIES; i++) {
            big.put("key_" + i, "value_" + i);
        }

        RegistryByteBuf buf = newBuf(helper);
        try {
            ConfigSyncPayload.CODEC.encode(buf, new ConfigSyncPayload(big));
            ConfigSyncPayload decoded = ConfigSyncPayload.CODEC.decode(buf);

            helper.assertTrue(decoded.configData().size() == ConfigSyncLimits.MAX_ENTRIES,
                "maximum map should decode every entry (got " + decoded.configData().size() + ")");
            helper.assertTrue(decoded.configData().equals(big), "maximum map should round-trip exactly");
            helper.assertTrue(buf.readableBytes() == 0, "buffer must be fully consumed after the maximum round-trip");
        } finally {
            release(buf);
        }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void encoderRejectsExcessiveEntryCount(TestContext helper) {
        Map<String, String> oversized = new HashMap<>();
        for (int i = 0; i <= ConfigSyncLimits.MAX_ENTRIES; i++)
            oversized.put("key_" + i, "value_" + i);

        RegistryByteBuf buf = newBuf(helper);
        try {
            boolean rejected = false;
            try {
                ConfigSyncPayload.CODEC.encode(buf, new ConfigSyncPayload(oversized));
            } catch (IllegalArgumentException e) {
                rejected = true;
            }
            helper.assertTrue(rejected, "payload encoder must reject maps above the protocol maximum");
            helper.assertTrue(buf.readableBytes() == 0,
                "encoder must reject oversized maps before writing a partial payload");
        } finally {
            release(buf);
        }
        helper.complete();
    }
    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void payloadVersionMismatchEmptyBody(TestContext helper) {
        RegistryByteBuf buf = newBuf(helper);
        try {
            int mismatchedVersion = ConfigSyncPayload.PROTOCOL_VERSION + 1;
            buf.writeVarInt(mismatchedVersion); // bogus version, nothing after it

            ConfigSyncPayload decoded = ConfigSyncPayload.CODEC.decode(buf);

            helper.assertTrue(decoded.version() == mismatchedVersion, "mismatched version should be preserved");
            helper.assertTrue(decoded.configData().isEmpty(),
                "a mismatched version with no body must still yield an empty map");
            helper.assertTrue(buf.readableBytes() == 0, "buffer must be fully consumed even with an empty body");
        } finally {
            release(buf);
        }
        helper.complete();
    }
}
