package com.adibarra.enchanttweaker;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.screen.MerchantScreenHandler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.adibarra.enchanttweaker.ETConfigSchema.Option;
import com.adibarra.enchanttweaker.ETConfigSchema.ValueType;
import com.adibarra.enchanttweaker.network.ConfigSyncLimits;
import com.adibarra.enchanttweaker.network.ConfigSyncPayload;
import com.adibarra.utils.ADConfig;

/** owns the saved config and the published effective snapshot */
public final class ETConfig {
    /** where gameplay settings come from for the current session */
    public enum ConnectionState {
        LOCAL, WAITING, SYNCED, UNSUPPORTED
    }

    private record Snapshot(Map<String, String> saved, Map<String, String> values, Map<String, String> server,
        ConnectionState connection, long revision, long gameplayRevision) {
    }

    private static final Logger LOGGER = LoggerFactory.getLogger(EnchantTweaker.MOD_NAME);
    private static boolean startupEnabled;
    private static Map<String, String> compatibility = Map.of();
    private static ADConfig storage;
    private static Map<String, String> remoteValues = Map.of();
    private static volatile Snapshot snapshot = new Snapshot(Map.of(), Map.of(), Map.of(), ConnectionState.LOCAL, 0, 0);

    private ETConfig() {
    }

    /** loads the config file and records which features other mods block */
    public static synchronized void initialize() {
        storage = load();
        startupEnabled = storage.isLoaded() && storage.getOrDefault("mod_enabled", false);
        Map<String, String> blockers = new LinkedHashMap<>();
        FabricLoader loader = FabricLoader.getInstance();
        if (loader.isModLoaded("axesareweapons"))
            blockers.put("axes_not_tools", "AxesAreWeapons provides this behavior");
        if (loader.isModLoaded("fabrication"))
            blockers.put("not_too_expensive", "Fabrication controls the anvil limit");
        compatibility = Map.copyOf(blockers);
        publish(ConnectionState.LOCAL);
        if (!storage.isLoaded())
            LOGGER.error("{}Configuration could not be loaded. Gameplay changes are disabled until restart.",
                EnchantTweaker.PREFIX);
    }

    private static ADConfig load() {
        return new ADConfig(EnchantTweaker.MOD_NAME, "enchant-tweaker.properties",
            "assets/enchanttweaker/enchant-tweaker.properties", ETConfigSchema::isDynamicKey, ETConfig::fitsSyncLimits);
    }

    /**
     * keeps saved and received settings within the sync payload limits, so any
     * published snapshot can be sent to clients
     */
    private static boolean fitsSyncLimits(Map<String, String> values) {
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
        String error = ConfigSyncLimits.validationError(server);
        if (error != null)
            LOGGER.warn("{}Configuration rejected. {}.", EnchantTweaker.PREFIX, error);
        return error == null;
    }

    /** returns whether mod_enabled was true when the game started */
    public static boolean startupEnabled() {
        return startupEnabled;
    }

    /** gets the backing config file */
    public static synchronized ADConfig storage() {
        return storage;
    }

    /** gets the values saved on disk, with defaults for missing keys */
    public static Map<String, String> savedValues() {
        return snapshot.saved();
    }

    /** gets the values gameplay currently uses */
    public static Map<String, String> effectiveValues() {
        return snapshot.values();
    }

    /** gets the effective values that are synced to clients */
    public static Map<String, String> serverValues() {
        return snapshot.server();
    }

    /** gets the features blocked by other mods, mapped to the reason */
    public static Map<String, String> compatOverrides() {
        return compatibility;
    }

    /** gets where gameplay settings currently come from */
    public static ConnectionState connectionState() {
        return snapshot.connection();
    }

    /** gets a counter that changes whenever saved or effective values change */
    public static long revision() {
        return snapshot.revision();
    }

    /** gets a counter that changes whenever synced gameplay values change */
    public static long gameplayRevision() {
        return snapshot.gameplayRevision();
    }

    /**
     * checks if a feature is active
     *
     * @param key
     *            the boolean config key
     * @return true if the effective value is true
     */
    public static boolean enabled(String key) {
        return getOrDefault(key, false);
    }

    /** gets an effective string value, or the fallback when the key is missing */
    public static String getOrDefault(String key, String fallback) {
        return snapshot.values().getOrDefault(key, fallback);
    }

    /** gets an effective boolean, or the fallback when it is not a boolean */
    public static boolean getOrDefault(String key, boolean fallback) {
        String value = snapshot.values().get(key);
        if ("true".equals(value))
            return true;
        if ("false".equals(value))
            return false;
        return fallback;
    }

    /** gets an effective integer, or the fallback when it is not an integer */
    public static int getOrDefault(String key, int fallback) {
        String value = snapshot.values().get(key);
        try {
            return value == null ? fallback : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** gets an effective decimal, or the fallback when it is not a number */
    public static double getOrDefault(String key, double fallback) {
        String value = snapshot.values().get(key);
        try {
            return value == null ? fallback : Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** gets an effective decimal as a float, or the fallback when not a number */
    public static float getOrDefault(String key, float fallback) {
        return (float) getOrDefault(key, (double) fallback);
    }

    /**
     * gets the configured max level for a vanilla enchantment
     *
     * @param id
     *            the enchantment id, or null for an unregistered enchantment
     * @param vanillaLevel
     *            the vanilla max level
     * @return the capped level, or the vanilla level when no cap applies
     */
    public static int getCapmodLevel(@Nullable Identifier id, int vanillaLevel) {
        if (id == null || !Identifier.DEFAULT_NAMESPACE.equals(id.getNamespace()))
            return vanillaLevel;
        int cap = getOrDefault(id.getPath(), -1);
        return cap < 0 ? vanillaLevel : Math.clamp(cap, 0, 255);
    }

    /**
     * validates and saves a batch of updates, then publishes them to gameplay and
     * clients
     *
     * @param updates
     *            the keys and values to save
     * @param server
     *            the running server, or null when none is running
     * @return true if every update was saved
     */
    public static boolean apply(Map<String, String> updates, @Nullable MinecraftServer server) {
        return onServerThread(server, () -> applyNow(updates, server));
    }

    private static synchronized boolean applyNow(Map<String, String> updates, @Nullable MinecraftServer server) {
        if (!storage.isLoaded())
            return false;
        Map<String, String> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : updates.entrySet()) {
            Option option = ETConfigSchema.option(entry.getKey());
            if (option == null || ETConfigSchema.isReserved(option.key())
                || (snapshot.connection() != ConnectionState.LOCAL && !ETConfigSchema.isClientLocal(option.key())))
                return false;
            String value = ETConfigSchema.normalizeValue(option.key(), entry.getValue());
            if (value == null || normalized.putIfAbsent(option.key(), value) != null)
                return false;
        }
        if (!storage.setAllAndPersist(normalized))
            return false;
        republish(server);
        return true;
    }

    /**
     * reloads the config file, keeping the previous settings if it fails
     *
     * @param server
     *            the running server, or null when none is running
     * @return true if the file was reloaded
     */
    public static boolean reload(@Nullable MinecraftServer server) {
        return onServerThread(server, () -> reloadNow(server));
    }

    private static synchronized boolean reloadNow(@Nullable MinecraftServer server) {
        ADConfig replacement = load();
        if (!replacement.isLoaded()) {
            LOGGER.warn("{}Config reload failed. The previous configuration remains active.", EnchantTweaker.PREFIX);
            return false;
        }
        storage = replacement;
        republish(server);
        return true;
    }

    /** screen handlers and the player list belong to the server thread */
    private static boolean onServerThread(@Nullable MinecraftServer server, BooleanSupplier action) {
        if (server == null || server.isOnThread())
            return action.getAsBoolean();
        return server.submit(action::getAsBoolean).join();
    }

    /** republishes after in-memory storage edits */
    public static synchronized void refresh() {
        publish(snapshot.connection());
    }

    /**
     * starts a session, waiting for server settings unless the server is integrated
     */
    public static synchronized void beginConnection(boolean integrated) {
        remoteValues = Map.of();
        publish(integrated ? ConnectionState.LOCAL : ConnectionState.WAITING);
    }

    /**
     * switches to vanilla-safe behavior when the server sends no usable settings
     */
    public static synchronized void markUnsupported() {
        if (snapshot.connection() == ConnectionState.LOCAL)
            return;
        remoteValues = Map.of();
        publish(ConnectionState.UNSUPPORTED);
    }

    /** applies settings received from a remote server */
    public static synchronized void syncConfigFrom(Map<String, String> data) {
        if (snapshot.connection() == ConnectionState.LOCAL)
            return;
        Map<String, String> replacement = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : data.entrySet()) {
            Option option = ETConfigSchema.option(entry.getKey());
            if (option == null || ETConfigSchema.isClientLocal(option.key()) || ETConfigSchema.isReserved(option.key()))
                continue;
            String value = ETConfigSchema.normalizeValue(option.key(), entry.getValue());
            if (value == null || replacement.putIfAbsent(option.key(), value) != null) {
                markUnsupported();
                return;
            }
        }
        replacement.putIfAbsent("mod_enabled", "false");
        if (!fitsSyncLimits(replacement)) {
            markUnsupported();
            return;
        }
        remoteValues = Map.copyOf(replacement);
        publish(ConnectionState.SYNCED);
    }

    /** drops server settings and reloads the local file after disconnecting */
    public static synchronized void restoreLocalConfig() {
        remoteValues = Map.of();
        ADConfig replacement = load();
        if (replacement.isLoaded())
            storage = replacement;
        publish(ConnectionState.LOCAL);
    }

    /**
     * explains why a setting's effective value differs from what was saved
     *
     * @param key
     *            the config key
     * @return the reason, or an empty string when nothing overrides it
     */
    public static String reason(String key) {
        Snapshot current = snapshot;
        Option option = ETConfigSchema.option(key);
        if (option == null)
            return "";
        if (ETConfigSchema.needsRestart(option.key(), current.saved().get(option.key()), startupEnabled))
            return "Saved for the next restart";
        String blocker = compatibility.get(key);
        if (blocker != null)
            return blocker;
        if (!ETConfigSchema.isClientLocal(key) && current.connection() != ConnectionState.LOCAL) {
            if (current.connection() != ConnectionState.SYNCED)
                return "No compatible server configuration. Vanilla behavior is active";
            return "Controlled by the connected server";
        }
        if (!startupEnabled)
            return "The mod was disabled at startup";
        if (option.overriddenBy() != null && Boolean.parseBoolean(current.values().get(option.overriddenBy()))) {
            if (option.overriddenBy().equals("disable_enchantments_enabled"))
                return "Disabled enchantment IDs take precedence when they match";
            return "Overridden by " + ETConfigSchema.option(option.overriddenBy()).name();
        }
        if (option.parentKey() != null
            && !(ETConfigSchema.isClientLocal(key) && option.parentKey().equals("mod_enabled"))
            && !Boolean.parseBoolean(current.values().get(option.parentKey())))
            return "Requires " + ETConfigSchema.option(option.parentKey()).name();
        if (!Objects.equals(current.saved().get(key), current.values().get(key)))
            return "The saved value is normalized to its supported range";
        return "";
    }

    private static void republish(@Nullable MinecraftServer server) {
        long previousGameplayRevision = snapshot.gameplayRevision();
        publish(snapshot.connection());
        if (snapshot.gameplayRevision() != previousGameplayRevision)
            notifyServer(server);
    }

    private static void publish(ConnectionState connection) {
        boolean local = connection == ConnectionState.LOCAL;
        Map<String, String> saved = new LinkedHashMap<>(ETConfigSchema.defaults());
        if (storage.isLoaded()) {
            for (Map.Entry<String, String> entry : storage.getEntries())
                saved.put(entry.getKey(), entry.getValue());
        }
        Map<String, String> effective = new LinkedHashMap<>();
        saved.forEach((key, value) -> {
            if (ETConfigSchema.isKnown(key) && (local || ETConfigSchema.isClientLocal(key)))
                effective.put(key, ETConfigSchema.effectiveValue(key, value));
        });
        if (!local) {
            ETConfigSchema.defaults().forEach(effective::putIfAbsent);
            effective.putAll(remoteValues);
        }
        boolean active = local ? startupEnabled : Boolean.parseBoolean(remoteValues.get("mod_enabled"));
        effective.put("mod_enabled", Boolean.toString(active));
        for (Map.Entry<String, String> entry : effective.entrySet()) {
            String key = entry.getKey();
            if (key.equals("mod_enabled") || ETConfigSchema.typeOf(key) != ValueType.BOOLEAN)
                continue;
            boolean master = ETConfigSchema.isClientLocal(key) ? startupEnabled : active;
            if (!master || compatibility.containsKey(key))
                entry.setValue("false");
        }
        for (Option option : ETConfigSchema.options().values()) {
            String override = option.overriddenBy();
            if (option.type() == ValueType.BOOLEAN && override != null && Boolean.parseBoolean(effective.get(override)))
                effective.put(option.key(), "false");
        }
        Map<String, String> server = new LinkedHashMap<>();
        effective.forEach((key, value) -> {
            if (!ETConfigSchema.isClientLocal(key) && !ETConfigSchema.isReserved(key))
                server.put(key, value);
        });
        Snapshot previous = snapshot;
        boolean changed = !previous.saved().equals(saved) || !previous.values().equals(effective)
            || previous.connection() != connection;
        snapshot = new Snapshot(Collections.unmodifiableMap(saved), Collections.unmodifiableMap(effective),
            Collections.unmodifiableMap(server), connection, previous.revision() + (changed ? 1 : 0),
            previous.gameplayRevision() + (previous.server().equals(server) ? 0 : 1));
    }

    private static void notifyServer(@Nullable MinecraftServer server) {
        if (server == null || !startupEnabled)
            return;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            var handler = player.currentScreenHandler;
            if (handler instanceof AnvilScreenHandler anvil)
                anvil.updateResult();
            else if (handler instanceof GrindstoneDisenchantAccess grindstone)
                grindstone.enchanttweaker$refreshResult();
            else if (handler instanceof MerchantScreenHandler merchant) {
                merchant.getSlot(0).inventory.markDirty();
                player.sendTradeOffers(merchant.syncId, merchant.getRecipes(), merchant.getLevelProgress(),
                    merchant.getExperience(), merchant.isLeveled(), merchant.canRefreshTrades());
            }
            handler.sendContentUpdates();
        }
        ConfigSyncPayload payload = new ConfigSyncPayload(serverValues());
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (ServerPlayNetworking.canSend(player, ConfigSyncPayload.ID))
                ServerPlayNetworking.send(player, payload);
        }
    }
}
