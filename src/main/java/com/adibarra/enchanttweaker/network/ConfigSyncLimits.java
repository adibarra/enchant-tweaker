package com.adibarra.enchanttweaker.network;

import java.util.LinkedHashMap;
import java.util.Map;

import io.netty.buffer.ByteBufUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.ETConfigSchema.Option;
import com.adibarra.enchanttweaker.ETConfigSchema.ValueType;
import com.adibarra.enchanttweaker.EnchantTweaker;

/** size limits shared by the saved config and the sync payload */
public final class ConfigSyncLimits {
    public static final int MAX_ENTRIES = 512;
    public static final int MAX_STRING_LENGTH = 32767;
    public static final int MAX_ENCODED_BYTES = 1_000_000;
    private static final Logger LOGGER = LoggerFactory.getLogger(EnchantTweaker.MOD_NAME);

    private ConfigSyncLimits() {
    }

    /**
     * keeps saved and received settings within the sync payload limits, so any
     * published snapshot can be sent to clients
     *
     * @param values
     *            the saved or received settings
     * @return true when the server part of the settings fits, logging why when not
     */
    public static boolean fits(Map<String, String> values) {
        Map<String, String> server = new LinkedHashMap<>();
        for (Option option : ETConfigSchema.options().values()) {
            if (option.scope() == ETConfigSchema.Scope.SERVER) {
                server.put(option.key(),
                    option.type() == ValueType.BOOLEAN
                        ? "false"
                        : ETConfigSchema.effectiveValue(option.key(),
                            values.getOrDefault(option.key(), option.defaultValue())));
            }
        }
        for (Map.Entry<String, String> entry : values.entrySet()) {
            if (ETConfigSchema.isDynamicKey(entry.getKey()))
                server.put(entry.getKey(), ETConfigSchema.effectiveValue(entry.getKey(), entry.getValue()));
        }
        String error = validationError(server);
        if (error != null)
            LOGGER.warn("{}Configuration rejected. {}.", EnchantTweaker.PREFIX, error);
        return error == null;
    }

    /** returns an error message, or null when the snapshot fits */
    public static String validationError(Map<String, String> values) {
        if (values.size() > MAX_ENTRIES)
            return "Configuration snapshot exceeds " + MAX_ENTRIES + " server settings";
        int bytes = 5 + varIntSize(values.size());
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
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
