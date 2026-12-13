package com.adibarra.enchanttweaker.network;

import java.util.HashMap;
import java.util.Map;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * the server's gameplay settings, sent to each client that joins and after
 * every change
 */
public record ConfigSyncPayload(int version, Map<String, String> configData) implements CustomPayload {
    /** copies the map, rejecting null keys and values */
    public ConfigSyncPayload {
        configData = Map.copyOf(configData);
    }

    public static final int PROTOCOL_VERSION = 2;

    public static final CustomPayload.Id<ConfigSyncPayload> ID = new CustomPayload.Id<>(
        Identifier.of("enchanttweaker", "config_sync_v" + PROTOCOL_VERSION));

    /** stamps payloads with the protocol version */
    public ConfigSyncPayload(Map<String, String> configData) {
        this(PROTOCOL_VERSION, configData);
    }

    public static final PacketCodec<RegistryByteBuf, ConfigSyncPayload> CODEC = PacketCodec.of((value, buf) -> {
        String error = ConfigSyncLimits.validationError(value.configData());
        if (error != null)
            throw new IllegalArgumentException(error);
        buf.writeVarInt(value.version());
        buf.writeVarInt(value.configData().size());
        value.configData().forEach((key, val) -> {
            buf.writeString(key);
            buf.writeString(val);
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
            String key = buf.readString();
            if (map.put(key, buf.readString()) != null)
                throw new DecoderException("Duplicate config sync key " + key);
        }
        if (buf.readableBytes() != 0)
            throw new DecoderException("Trailing bytes in config sync payload " + buf.readableBytes());
        return new ConfigSyncPayload(version, map);
    });

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
