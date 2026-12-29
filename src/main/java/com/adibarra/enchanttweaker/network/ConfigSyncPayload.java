package com.adibarra.enchanttweaker.network;

import java.util.HashMap;
import java.util.Map;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * the server's gameplay settings, sent to each client that joins and after
 * every change
 */
public record ConfigSyncPayload(int version, Map<String, String> configData) implements CustomPacketPayload {
    /** copies the map, rejecting null keys and values */
    public ConfigSyncPayload {
        configData = Map.copyOf(configData);
    }

    public static final int PROTOCOL_VERSION = 2;

    public static final CustomPacketPayload.Type<ConfigSyncPayload> ID = new CustomPacketPayload.Type<>(
        Identifier.fromNamespaceAndPath("enchanttweaker", "config_sync_v" + PROTOCOL_VERSION));

    /** stamps payloads with the protocol version */
    public ConfigSyncPayload(Map<String, String> configData) {
        this(PROTOCOL_VERSION, configData);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigSyncPayload> CODEC = StreamCodec
        .ofMember((value, buf) -> {
            String error = ConfigSyncLimits.validationError(value.configData());
            if (error != null)
                throw new IllegalArgumentException(error);
            buf.writeVarInt(value.version());
            buf.writeVarInt(value.configData().size());
            value.configData().forEach((key, val) -> {
                buf.writeUtf(key);
                buf.writeUtf(val);
            });
        }, buf -> {
            int payloadBytes = buf.readableBytes();
            int version = buf.readVarInt();
            if (version != PROTOCOL_VERSION) {
                buf.skipBytes(buf.readableBytes());
                return new ConfigSyncPayload(version, Map.of());
            }
            if (payloadBytes > ConfigSyncLimits.MAX_ENCODED_BYTES)
                throw new DecoderException("Config sync payload exceeds its encoded-byte limit");
            int size = buf.readVarInt();
            if (size < 0 || size > ConfigSyncLimits.MAX_ENTRIES || size > buf.readableBytes() / 2)
                throw new DecoderException("Invalid config sync entry count " + size);
            Map<String, String> map = new HashMap<>(size);
            for (int i = 0; i < size; i++) {
                String key = buf.readUtf();
                if (map.put(key, buf.readUtf()) != null)
                    throw new DecoderException("Duplicate config sync key " + key);
            }
            if (buf.readableBytes() != 0)
                throw new DecoderException("Trailing bytes in config sync payload " + buf.readableBytes());
            return new ConfigSyncPayload(version, map);
        });

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
