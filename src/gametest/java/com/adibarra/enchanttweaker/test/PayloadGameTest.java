package com.adibarra.enchanttweaker.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.network.ConfigSyncLimits;
import com.adibarra.enchanttweaker.network.ConfigSyncPayload;

public class PayloadGameTest implements ETGameTest {

    /** creates a registry-aware buffer for CODEC operations */
    private static RegistryFriendlyByteBuf newBuf(GameTestHelper helper) {
        return new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
    }

    @GameTest
    public void acceptedConfigurationsRemainEncodableAcrossProtocolLimits(GameTestHelper helper) {
        Path path = Path.of(ETConfig.storage().getConfigPath());
        StringBuilder defaults = new StringBuilder("config_version=").append(ETConfigSchema.defaultOf("config_version"))
            .append('\n');
        ETConfigSchema.defaults().forEach((key, value) -> defaults.append(key).append('=').append(value).append('\n'));
        String fixture = defaults.toString();
        try {
            byte[] original = Files.readAllBytes(path);
            try {
                Files.writeString(path, fixture);
                ETTestHelper.assertTrue(helper, ETConfig.reload(null), "isolated defaults must load");
                Map<String, String> additions = new HashMap<>();
                int available = ConfigSyncLimits.MAX_ENTRIES - ETConfig.serverValues().size();
                for (int i = 0; i < available; i++)
                    additions.put("trade_et_limits:entry_" + i, "1");
                ETTestHelper.assertTrue(helper, ETConfig.apply(additions, null),
                    "the complete entry boundary must be accepted");
                assertCurrentConfigurationRoundTrips(helper);
                assertRejectedConfigurationUpdate(helper, Map.of("trade_et_limits:overflow", "1"));

                Map<String, String> accepted = ETConfig.serverValues();
                Files.writeString(path, Files.readString(path) + "\ntrade_et_limits:overflow=1\n");
                byte[] oversizedFile = Files.readAllBytes(path);
                ETTestHelper.assertFalse(helper, ETConfig.reload(null),
                    "an oversized edited file must not replace active settings");
                ETTestHelper.assertTrue(helper, Arrays.equals(oversizedFile, Files.readAllBytes(path)),
                    "rejected loading must not rewrite the external file");
                ETTestHelper.assertTrue(helper, accepted.equals(ETConfig.serverValues()),
                    "failed loading must retain the encodable authoritative snapshot");
                assertRejectedConfigurationUpdate(helper, Map.of("cheap_names", "true"));

                Files.writeString(path, fixture);
                ETTestHelper.assertTrue(helper, ETConfig.reload(null),
                    "the length scenario must start from clean defaults");
                String prefix = "trade_et_limits:";
                String longKey = prefix + "k".repeat(ConfigSyncLimits.MAX_STRING_LENGTH - prefix.length());
                String longList = "minecraft:" + "a".repeat(ConfigSyncLimits.MAX_STRING_LENGTH - 10);
                ETTestHelper.assertTrue(helper,
                    ETConfig.apply(Map.of(longKey, "1", "disable_enchantments", longList), null),
                    "keys and list values at the character boundary must be accepted");
                assertCurrentConfigurationRoundTrips(helper);
                assertRejectedConfigurationUpdate(helper, Map.of(longKey + "k", "1"));
                assertRejectedConfigurationUpdate(helper, Map.of("disable_enchantments", longList + "a"));

                Files.writeString(path, fixture);
                ETTestHelper.assertTrue(helper, ETConfig.reload(null),
                    "the encoded-size scenario must start from clean defaults");
                additions.clear();
                for (int i = 0; i < 30; i++)
                    additions.put("trade_et_limits:bytes_" + i + "_" + "b".repeat(32670), "1");
                ETTestHelper.assertTrue(helper, ETConfig.apply(additions, null),
                    "a large configuration below the total encoded-byte limit must be accepted");
                assertCurrentConfigurationRoundTrips(helper);
                assertRejectedConfigurationUpdate(helper,
                    Map.of("trade_et_limits:bytes_overflow_" + "b".repeat(32660), "1"));
            } finally {
                Files.write(path, original);
                ETTestHelper.assertTrue(helper, ETConfig.reload(null),
                    "the original persisted configuration must be restored");
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        helper.succeed();
    }

    private static void assertRejectedConfigurationUpdate(GameTestHelper helper, Map<String, String> updates)
        throws IOException {
        Path path = Path.of(ETConfig.storage().getConfigPath());
        byte[] original = Files.readAllBytes(path);
        Map<String, String> authoritative = ETConfig.serverValues();
        ETTestHelper.assertFalse(helper, ETConfig.apply(updates, null),
            "a configuration exceeding a transport limit must be rejected");
        ETTestHelper.assertTrue(helper, Arrays.equals(original, Files.readAllBytes(path)),
            "rejected updates must not alter persisted bytes");
        ETTestHelper.assertTrue(helper, authoritative.equals(ETConfig.serverValues()),
            "rejected updates must not alter the authoritative snapshot");
    }

    private static void assertCurrentConfigurationRoundTrips(GameTestHelper helper) {
        Map<String, String> authoritative = ETConfig.serverValues();
        RegistryFriendlyByteBuf buf = newBuf(helper);
        try {
            ConfigSyncPayload.CODEC.encode(buf, new ConfigSyncPayload(authoritative));
            ETTestHelper.assertTrue(helper, ConfigSyncPayload.CODEC.decode(buf).configData().equals(authoritative),
                "every accepted authoritative setting must survive real payload encoding and decoding");
        } finally {
            buf.release();
        }
    }

    @GameTest
    public void payloadVersionMismatchGraceful(GameTestHelper helper) {
        RegistryFriendlyByteBuf buf = newBuf(helper);
        try {
            int mismatchedVersion = ConfigSyncPayload.PROTOCOL_VERSION + 1;
            buf.writeVarInt(mismatchedVersion);
            buf.writeVarInt(42);
            buf.writeUtf("junk");

            ConfigSyncPayload decoded = ConfigSyncPayload.CODEC.decode(buf);

            ETTestHelper.assertTrue(helper, decoded.version() == mismatchedVersion,
                "mismatched version should be preserved");
            ETTestHelper.assertTrue(helper, decoded.configData().isEmpty(),
                "mismatched payload should yield an empty map");
            ETTestHelper.assertTrue(helper, buf.readableBytes() == 0,
                "buffer must be fully consumed on version mismatch");
        } finally {
            buf.release();
        }
        helper.succeed();
    }

    @GameTest
    public void payloadConvenienceConstructor(GameTestHelper helper) {
        ConfigSyncPayload payload = new ConfigSyncPayload(Map.of("cheap_names", "true"));
        ETTestHelper.assertTrue(helper, payload.version() == ConfigSyncPayload.PROTOCOL_VERSION,
            "convenience constructor should stamp PROTOCOL_VERSION");
        ETTestHelper.assertTrue(helper,
            ConfigSyncPayload.ID.id().getPath().endsWith("_v" + ConfigSyncPayload.PROTOCOL_VERSION),
            "payload ID should encode the wire protocol version");
        helper.succeed();
    }

    @GameTest
    public void payloadRejectsNullMap(GameTestHelper helper) {
        boolean rejected = false;
        try {
            new ConfigSyncPayload((Map<String, String>) null);
        } catch (NullPointerException e) {
            rejected = true;
        }
        ETTestHelper.assertTrue(helper, rejected, "payload construction must reject a null config map");
        helper.succeed();
    }

    @GameTest
    public void payloadRejectsNullEntries(GameTestHelper helper) {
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

        ETTestHelper.assertTrue(helper, nullKeyRejected, "payload construction must reject null config keys");
        ETTestHelper.assertTrue(helper, nullValueRejected, "payload construction must reject null config values");
        helper.succeed();
    }

    @GameTest
    public void payloadSnapshotsConfigMap(GameTestHelper helper) {
        Map<String, String> source = new HashMap<>();
        source.put("cheap_names", "true");

        ConfigSyncPayload payload = new ConfigSyncPayload(source);
        source.put("cheap_names", "false");
        source.put("new_key", "new_value");

        ETTestHelper.assertTrue(helper, payload.configData().size() == 1,
            "payload must retain the map size from construction");
        ETTestHelper.assertTrue(helper, "true".equals(payload.configData().get("cheap_names")),
            "payload must retain values from construction");
        ETTestHelper.assertFalse(helper, payload.configData().containsKey("new_key"),
            "caller mutations must not add entries to the payload");

        boolean accessorRejected = false;
        try {
            payload.configData().put("another_key", "another_value");
        } catch (UnsupportedOperationException e) {
            accessorRejected = true;
        }
        ETTestHelper.assertTrue(helper, accessorRejected, "payload config data must be immutable");
        Map<String, String> oversized = new HashMap<>();
        for (int i = 0; i <= ConfigSyncLimits.MAX_ENTRIES; i++)
            oversized.put("key_" + i, "value_" + i);
        ConfigSyncPayload oversizedPayload = new ConfigSyncPayload(oversized);
        oversized.clear();

        RegistryFriendlyByteBuf buf = newBuf(helper);
        try {
            boolean rejected = false;
            try {
                ConfigSyncPayload.CODEC.encode(buf, oversizedPayload);
            } catch (IllegalArgumentException e) {
                rejected = true;
            }
            ETTestHelper.assertTrue(helper, rejected, "snapshot must preserve entry limits after caller mutation");
            ETTestHelper.assertTrue(helper, buf.readableBytes() == 0,
                "oversized snapshot must be rejected before writing a partial payload");
        } finally {
            buf.release();
        }
        helper.succeed();
    }

    @GameTest
    public void getConfigMapStripsClientLocalKeys(GameTestHelper helper) {
        ETTestHelper.setConfigValue("roman_numerals", "true");
        ETTestHelper.setConfigValue("shiny_name", "true");
        ETTestHelper.setConfigValue("cheap_names", "true");
        Map<String, String> map = ETConfig.serverValues();

        ETTestHelper.assertFalse(helper, map.containsKey("roman_numerals"),
            "getConfigMap must strip client-local key roman_numerals");
        ETTestHelper.assertFalse(helper, map.containsKey("shiny_name"),
            "getConfigMap must strip client-local key shiny_name");
        ETTestHelper.assertTrue(helper, map.containsKey("cheap_names"),
            "getConfigMap must retain server key cheap_names");
        ETTestHelper.assertTrue(helper, "true".equals(map.get("cheap_names")),
            "cheap_names should carry the value we set (got " + map.get("cheap_names") + ")");
        ETTestHelper.assertTrue(helper, map.containsKey("mod_enabled"),
            "getConfigMap must retain server key mod_enabled");
        helper.succeed();
    }

    @GameTest
    public void remoteSnapshotsReplacePreviousServerValues(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("cheap_names", "true", "god_armor", "true"));
        try {
            ETConfig.beginConnection(false);
            ETTestHelper.assertFalse(helper, ETConfig.enabled("cheap_names"),
                "local gameplay preferences must not affect an unsynchronized server");
            ETConfig.syncConfigFrom(Map.of("mod_enabled", "true", "cheap_names", "true"));
            ETTestHelper.assertTrue(helper, ETConfig.enabled("cheap_names"),
                "a server snapshot should activate its feature");
            ETTestHelper.assertFalse(helper, ETConfig.enabled("god_armor"),
                "omitted settings must use vanilla defaults");
            ETConfig.syncConfigFrom(Map.of("mod_enabled", "true", "god_armor", "true"));
            ETTestHelper.assertFalse(helper, ETConfig.enabled("cheap_names"),
                "a new snapshot must not retain old server keys");
            ETTestHelper.assertTrue(helper, ETConfig.enabled("god_armor"), "the replacement feature should be active");
            ETConfig.syncConfigFrom(Map.of("mod_enabled", "invalid", "god_armor", "true"));
            ETTestHelper.assertTrue(helper, ETConfig.connectionState() == ETConfig.ConnectionState.UNSUPPORTED,
                "a malformed authoritative snapshot must use the explicit fallback state");
            ETTestHelper.assertFalse(helper, ETConfig.enabled("god_armor") || ETConfig.enabled("cheap_names"),
                "invalid snapshots must not retain or partially publish server features");
            ETTestHelper.assertTrue(helper, "true".equals(ETConfig.savedValues().get("cheap_names")),
                "server state must not change the local preference");
        } finally {
            ETConfig.restoreLocalConfig();
        }
        helper.succeed();
    }

    @GameTest
    public void syncPreservesClientLocalPreferences(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("roman_numerals", "false", "shiny_name", "false", "cheap_names", "false"));
        try {
            ETConfig.beginConnection(false);
            ETConfig.syncConfigFrom(
                Map.of("mod_enabled", "true", "ROMAN_NUMERALS", "true", "shiny_name", "true", "cheap_names", "true"));
            ETTestHelper.assertFalse(helper, ETConfig.enabled("roman_numerals"),
                "local Roman numeral preference must win");
            ETTestHelper.assertFalse(helper, ETConfig.enabled("shiny_name"), "local shiny-name preference must win");
            ETTestHelper.assertTrue(helper, ETConfig.enabled("cheap_names"), "server gameplay preference should apply");
            ETTestHelper.assertFalse(helper, ETConfig.storage().getOrDefault("cheap_names", true),
                "remote gameplay must never overwrite the local persistence object");
            ETTestHelper.assertFalse(helper, ETConfig.apply(Map.of("cheap_names", "false"), null),
                "local saving must reject server-owned changes during a remote session");
        } finally {
            ETConfig.restoreLocalConfig();
        }
        helper.succeed();
    }

    @GameTest
    public void realWirePayloadRoundTrip(GameTestHelper helper) {
        ETTestHelper.setConfigValue("roman_numerals", "true");
        ETTestHelper.setConfigValue("shiny_name", "true");
        Map<String, String> real = ETConfig.serverValues();

        ETTestHelper.assertTrue(helper, real.containsKey("disable_enchantments"),
            "real config map should contain disable_enchantments");
        ETTestHelper.assertTrue(helper, real.get("disable_enchantments").isEmpty(),
            "disable_enchantments default is the empty string (got '" + real.get("disable_enchantments") + "')");

        RegistryFriendlyByteBuf buf = newBuf(helper);
        try {
            ConfigSyncPayload.CODEC.encode(buf, new ConfigSyncPayload(real));
            ConfigSyncPayload decoded = ConfigSyncPayload.CODEC.decode(buf);

            ETTestHelper.assertTrue(helper, decoded.configData().equals(real),
                "decoded ~140-entry map should equal the source map (incl. empty-string values)");
            ETTestHelper.assertTrue(helper, buf.readableBytes() == 0,
                "buffer must be fully consumed after the real round-trip");
            ETTestHelper.assertFalse(helper, decoded.configData().containsKey("roman_numerals"),
                "wire payload must not carry client-local roman_numerals");
            ETTestHelper.assertFalse(helper, decoded.configData().containsKey("shiny_name"),
                "wire payload must not carry client-local shiny_name");
        } finally {
            buf.release();
        }
        helper.succeed();
    }

    @GameTest
    public void encoderWritesRecordVersion(GameTestHelper helper) {
        RegistryFriendlyByteBuf buf = newBuf(helper);
        try {
            int mismatchedVersion = ConfigSyncPayload.PROTOCOL_VERSION + 1;
            ConfigSyncPayload.CODEC.encode(buf,
                new ConfigSyncPayload(mismatchedVersion, Map.of("cheap_names", "true")));
            ConfigSyncPayload decoded = ConfigSyncPayload.CODEC.decode(buf);

            ETTestHelper.assertTrue(helper, decoded.version() == mismatchedVersion,
                "encoder must write value.version() so decode reads the mismatched version (got " + decoded.version()
                    + ")");
            ETTestHelper.assertTrue(helper, decoded.configData().isEmpty(),
                "mismatched payload must yield an empty map");
            ETTestHelper.assertTrue(helper, buf.readableBytes() == 0,
                "the mismatch branch must fully consume the buffer");
        } finally {
            buf.release();
        }
        helper.succeed();
    }

    @GameTest
    public void remoteCapsUpdateMinecraftConsumers(GameTestHelper helper) {
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "sharpness", "9"));
        try {
            ETConfig.beginConnection(false);
            ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() == 5,
                "an unknown server must use the vanilla enchantment maximum");
            ETConfig.syncConfigFrom(Map.of("mod_enabled", "true", "capmod_enabled", "true", "sharpness", "3"));
            ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() == 3,
                "Minecraft must observe the server's cap");
            ETConfig.beginConnection(false);
            ETConfig.markUnsupported();
            ETTestHelper.assertTrue(helper, Enchants.SHARPNESS.value().getMaxLevel() == 5,
                "connecting to another unsupported server must discard the previous server's cap");
        } finally {
            ETConfig.restoreLocalConfig();
        }
        helper.succeed();
    }

    @GameTest
    public void cosmeticSaveDoesNotPersistRemoteGameplay(GameTestHelper helper) throws IOException {
        Path path = Path.of(ETConfig.storage().getConfigPath());
        String original = Files.readString(path);
        ETTestHelper.setConfig(Map.of("cheap_names", "false", "roman_numerals", "true"));
        try {
            ETConfig.beginConnection(false);
            ETConfig.syncConfigFrom(Map.of("mod_enabled", "true", "cheap_names", "true"));
            ETTestHelper.assertTrue(helper, ETConfig.apply(Map.of("roman_numerals", "false"), null),
                "a local cosmetic should remain writable while connected");
            ETTestHelper.assertTrue(helper, ETConfig.enabled("cheap_names"),
                "cosmetic saving must preserve server rules");
            ETTestHelper.assertFalse(helper, ETConfig.storage().getOrDefault("cheap_names", true),
                "saving cosmetics must not persist remote rules");
            ETConfig.restoreLocalConfig();
            ETTestHelper.assertFalse(helper, ETConfig.enabled("roman_numerals"),
                "the cosmetic edit should survive disconnect");
        } finally {
            Files.writeString(path, original);
            ETConfig.restoreLocalConfig();
        }
        helper.succeed();
    }

    @GameTest
    public void emptyMapRoundTrip(GameTestHelper helper) {
        RegistryFriendlyByteBuf buf = newBuf(helper);
        try {
            ConfigSyncPayload.CODEC.encode(buf, new ConfigSyncPayload(Map.of()));
            ConfigSyncPayload decoded = ConfigSyncPayload.CODEC.decode(buf);

            ETTestHelper.assertTrue(helper, decoded.configData().isEmpty(),
                "empty-map payload should decode to an empty map");
            ETTestHelper.assertTrue(helper, decoded.version() == ConfigSyncPayload.PROTOCOL_VERSION,
                "empty-map payload uses the convenience ctor's PROTOCOL_VERSION");
            ETTestHelper.assertTrue(helper, buf.readableBytes() == 0,
                "buffer must be fully consumed for the empty map");
        } finally {
            buf.release();
        }
        helper.succeed();
    }

    @GameTest
    public void decodeRejectsTrailingBytes(GameTestHelper helper) {
        RegistryFriendlyByteBuf buf = newBuf(helper);
        try {
            buf.writeVarInt(ConfigSyncPayload.PROTOCOL_VERSION);
            buf.writeVarInt(1);
            buf.writeUtf("cheap_names");
            buf.writeUtf("true");
            buf.writeByte(0x7F);

            boolean rejected = false;
            try {
                ConfigSyncPayload.CODEC.decode(buf);
            } catch (DecoderException e) {
                rejected = true;
            }
            ETTestHelper.assertTrue(helper, rejected, "known-version payloads must reject trailing bytes");
        } finally {
            buf.release();
        }
        helper.succeed();
    }

    @GameTest
    public void decodeRejectsDuplicateKey(GameTestHelper helper) {
        RegistryFriendlyByteBuf buf = newBuf(helper);
        try {
            buf.writeVarInt(ConfigSyncPayload.PROTOCOL_VERSION);
            buf.writeVarInt(2);
            buf.writeUtf("cheap_names");
            buf.writeUtf("false");
            buf.writeUtf("cheap_names");
            buf.writeUtf("true");

            boolean rejected = false;
            try {
                ConfigSyncPayload.CODEC.decode(buf);
            } catch (DecoderException e) {
                rejected = true;
            }

            ETTestHelper.assertTrue(helper, rejected, "known-version payloads must reject duplicate keys");
        } finally {
            buf.release();
        }
        helper.succeed();
    }

    @GameTest
    public void decodeTruncatedThrows(GameTestHelper helper) {
        RegistryFriendlyByteBuf buf = newBuf(helper);
        try {
            buf.writeVarInt(ConfigSyncPayload.PROTOCOL_VERSION);
            buf.writeVarInt(5);
            buf.writeUtf("cheap_names");
            buf.writeUtf("true");

            boolean truncated = false;
            try {
                ConfigSyncPayload.CODEC.decode(buf);
            } catch (IndexOutOfBoundsException e) {
                truncated = true;
            }
            ETTestHelper.assertTrue(helper, truncated,
                "a truncated payload (size=5, one pair supplied) must throw EOF on decode");
        } finally {
            buf.release();
        }
        helper.succeed();
    }

    @GameTest
    public void decodeRejectsExcessiveEntryCount(GameTestHelper helper) {
        RegistryFriendlyByteBuf buf = newBuf(helper);
        try {
            buf.writeVarInt(ConfigSyncPayload.PROTOCOL_VERSION);
            buf.writeVarInt(ConfigSyncLimits.MAX_ENTRIES + 1);

            boolean rejected = false;
            try {
                ConfigSyncPayload.CODEC.decode(buf);
            } catch (DecoderException e) {
                rejected = true;
            }
            ETTestHelper.assertTrue(helper, rejected,
                "payload decoder must reject entry counts above the protocol maximum");
        } finally {
            buf.release();
        }
        helper.succeed();
    }

    @GameTest
    public void decodeRejectsNegativeEntryCount(GameTestHelper helper) {
        RegistryFriendlyByteBuf buf = newBuf(helper);
        try {
            buf.writeVarInt(ConfigSyncPayload.PROTOCOL_VERSION);
            buf.writeVarInt(-1);

            boolean rejected = false;
            try {
                ConfigSyncPayload.CODEC.decode(buf);
            } catch (DecoderException e) {
                rejected = true;
            }
            ETTestHelper.assertTrue(helper, rejected, "payload decoder must reject negative entry counts");
        } finally {
            buf.release();
        }
        helper.succeed();
    }
    @GameTest
    public void payloadUnicodeAndEmptyValues(GameTestHelper helper) {
        Map<String, String> sample = new HashMap<>();
        sample.put("accented", "café");
        sample.put("cjk", "日本語");
        sample.put("emoji", "🗡️⚗️");
        sample.put("empty_value", "");
        sample.put("unicode_key_日", "value");

        RegistryFriendlyByteBuf buf = newBuf(helper);
        try {
            ConfigSyncPayload.CODEC.encode(buf, new ConfigSyncPayload(sample));
            ConfigSyncPayload decoded = ConfigSyncPayload.CODEC.decode(buf);

            ETTestHelper.assertTrue(helper, decoded.version() == ConfigSyncPayload.PROTOCOL_VERSION,
                "decoded version should equal PROTOCOL_VERSION");
            ETTestHelper.assertTrue(helper, decoded.configData().equals(sample),
                "unicode/empty-string keys and values must round-trip exactly");
            ETTestHelper.assertTrue(helper, "".equals(decoded.configData().get("empty_value")),
                "empty-string value must survive as the empty string");
            ETTestHelper.assertTrue(helper, buf.readableBytes() == 0, "buffer must be fully consumed");
        } finally {
            buf.release();
        }
        helper.succeed();
    }

    @GameTest
    public void payloadMaximumMap(GameTestHelper helper) {
        Map<String, String> big = new HashMap<>();
        for (int i = 0; i < ConfigSyncLimits.MAX_ENTRIES; i++) {
            big.put("key_" + i, "value_" + i);
        }

        RegistryFriendlyByteBuf buf = newBuf(helper);
        try {
            ConfigSyncPayload.CODEC.encode(buf, new ConfigSyncPayload(big));
            ConfigSyncPayload decoded = ConfigSyncPayload.CODEC.decode(buf);

            ETTestHelper.assertTrue(helper, decoded.configData().size() == ConfigSyncLimits.MAX_ENTRIES,
                "maximum map should decode every entry (got " + decoded.configData().size() + ")");
            ETTestHelper.assertTrue(helper, decoded.configData().equals(big), "maximum map should round-trip exactly");
            ETTestHelper.assertTrue(helper, buf.readableBytes() == 0,
                "buffer must be fully consumed after the maximum round-trip");
        } finally {
            buf.release();
        }
        helper.succeed();
    }
    @GameTest
    public void payloadVersionMismatchEmptyBody(GameTestHelper helper) {
        RegistryFriendlyByteBuf buf = newBuf(helper);
        try {
            int mismatchedVersion = ConfigSyncPayload.PROTOCOL_VERSION + 1;
            buf.writeVarInt(mismatchedVersion);

            ConfigSyncPayload decoded = ConfigSyncPayload.CODEC.decode(buf);

            ETTestHelper.assertTrue(helper, decoded.version() == mismatchedVersion,
                "mismatched version should be preserved");
            ETTestHelper.assertTrue(helper, decoded.configData().isEmpty(),
                "a mismatched version with no body must still yield an empty map");
            ETTestHelper.assertTrue(helper, buf.readableBytes() == 0,
                "buffer must be fully consumed even with an empty body");
        } finally {
            buf.release();
        }
        helper.succeed();
    }
}
