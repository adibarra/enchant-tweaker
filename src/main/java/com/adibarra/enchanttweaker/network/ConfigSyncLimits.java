package com.adibarra.enchanttweaker.network;

import java.util.Map;

import io.netty.buffer.ByteBufUtil;

/** size limits shared by the saved config and the sync payload */
public final class ConfigSyncLimits {
    public static final int MAX_ENTRIES = 256;
    public static final int MAX_STRING_LENGTH = 32767;
    // leaves room for the payload id under minecraft's 1 mib limit
    public static final int MAX_ENCODED_BYTES = 1_000_000;

    private ConfigSyncLimits() {
    }

    /** returns an error message, or null when the snapshot fits */
    public static String validationError(Map<String, String> values) {
        if (values == null)
            return "Configuration snapshot is missing";
        if (values.size() > MAX_ENTRIES)
            return "Configuration snapshot exceeds " + MAX_ENTRIES + " server settings";
        // any protocol version int fits in five varint bytes
        int bytes = 5 + varIntSize(values.size());
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            if (key == null || value == null)
                return "Configuration snapshot contains a null key or value";
            if (key.length() > MAX_STRING_LENGTH || value.length() > MAX_STRING_LENGTH)
                return "Configuration keys and values must not exceed " + MAX_STRING_LENGTH + " characters";
            int keyBytes = ByteBufUtil.utf8Bytes(key);
            int valueBytes = ByteBufUtil.utf8Bytes(value);
            bytes += varIntSize(keyBytes) + keyBytes + varIntSize(valueBytes) + valueBytes;
            if (bytes > MAX_ENCODED_BYTES)
                return "Configuration snapshot exceeds " + MAX_ENCODED_BYTES + " encoded bytes";
        }
        return null;
    }

    private static int varIntSize(int value) {
        return value < 128 ? 1 : value < 16384 ? 2 : 3;
    }
}
