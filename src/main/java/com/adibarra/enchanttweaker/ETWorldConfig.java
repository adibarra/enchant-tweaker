package com.adibarra.enchanttweaker;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.adibarra.enchanttweaker.network.ConfigSyncLimits;
import com.adibarra.utils.ADConfig;

/**
 * the global config file and the optional settings file of the running world.
 * every method runs while the caller holds the ETConfig lock
 */
final class ETWorldConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger(EnchantTweaker.MOD_NAME);
    private static final String FILE_NAME = "enchant-tweaker.properties";
    private static ADConfig global;
    private static ADConfig world;
    private static Path worldFile;
    private static boolean failed;

    private ETWorldConfig() {
    }

    private static ADConfig load(Path file) {
        return new ADConfig(EnchantTweaker.MOD_NAME, file, "assets/enchanttweaker/enchant-tweaker.properties",
            ETConfigSchema::isDynamicKey, ConfigSyncLimits::fits);
    }

    private static ADConfig loadGlobal() {
        return load(FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME));
    }

    /** loads the global config file at startup */
    static void initialize() {
        global = loadGlobal();
    }

    /** gets the global config file */
    static ADConfig global() {
        return global;
    }

    /** gets the file gameplay settings are saved in, the world file when present */
    static ADConfig active() {
        return world == null ? global : world;
    }

    /** returns whether gameplay settings come from the world's own file */
    static boolean hasWorld() {
        return world != null;
    }

    /** returns whether the world's own file exists but could not be loaded */
    static boolean failed() {
        return failed;
    }

    /**
     * gets the world settings file of the running server, or null when none runs
     */
    static Path worldFile() {
        return worldFile;
    }

    /**
     * whether a key always follows the global file, even when a world file exists
     */
    static boolean globalOnly(String key) {
        return ETConfigSchema.isClientLocal(key) || ETConfigSchema.isReserved(key);
    }

    /**
     * switches to the world's own settings file when the starting server has one
     */
    static void enter(MinecraftServer server) {
        worldFile = server.getWorldPath(LevelResource.ROOT).resolve("serverconfig").resolve(FILE_NAME);
        world = null;
        failed = false;
        if (Files.exists(worldFile))
            loadWorld();
    }

    /** goes back to the global settings after the server stopped */
    static void leave() {
        worldFile = null;
        world = null;
        failed = false;
    }

    /**
     * reads the world file, keeping the current settings and marking the world as
     * failed when it cannot be loaded
     */
    private static boolean loadWorld() {
        ADConfig replacement = load(worldFile);
        failed = !replacement.isLoaded();
        if (failed) {
            LOGGER.warn("{}This world's config could not be loaded. The previous settings remain active.",
                EnchantTweaker.PREFIX);
            return false;
        }
        world = replacement;
        return true;
    }

    /**
     * reloads the world file when it exists, otherwise the global file, keeping the
     * previous settings if it fails
     *
     * @return true if the file was reloaded
     */
    static boolean reload() {
        if (worldFile != null && Files.exists(worldFile))
            return loadWorld();
        ADConfig replacement = loadGlobal();
        if (!replacement.isLoaded()) {
            LOGGER.warn("{}Config reload failed. The previous configuration remains active.", EnchantTweaker.PREFIX);
            return false;
        }
        global = replacement;
        world = null;
        failed = false;
        return true;
    }

    /**
     * rereads the global file after leaving a remote server, keeping it if that
     * fails
     */
    static void reloadGlobal() {
        ADConfig replacement = loadGlobal();
        if (replacement.isLoaded())
            global = replacement;
    }

    /**
     * the saved values gameplay reads, with defaults for missing keys and
     * global-only keys taken from the global file
     */
    static Map<String, String> saved() {
        Map<String, String> saved = new LinkedHashMap<>(ETConfigSchema.defaults());
        ADConfig active = active();
        if (active.isLoaded()) {
            for (Map.Entry<String, String> entry : active.getEntries()) {
                if (world == null || !globalOnly(entry.getKey()))
                    saved.put(entry.getKey(), entry.getValue());
            }
        }
        if (world != null && global.isLoaded()) {
            for (Map.Entry<String, String> entry : global.getEntries()) {
                if (globalOnly(entry.getKey()))
                    saved.put(entry.getKey(), entry.getValue());
            }
        }
        return saved;
    }

    /**
     * saves normalized updates, checking both files first and writing the gameplay
     * part before the global-only part
     *
     * @param updates
     *            the normalized keys and values
     * @return true if every update was saved
     */
    static boolean save(Map<String, String> updates) {
        Map<String, String> gameplay = new LinkedHashMap<>();
        Map<String, String> shared = new LinkedHashMap<>();
        updates.forEach((key, value) -> (world != null && globalOnly(key) ? shared : gameplay).put(key, value));
        if (failed && !gameplay.isEmpty())
            return false;
        ADConfig target = active();
        return target.canPersist(gameplay) && global.canPersist(shared) && target.setAllAndPersist(gameplay)
            && global.setAllAndPersist(shared);
    }

    /**
     * copies the global settings into a new world file and switches to it
     *
     * @return false when the file already exists or could not be written
     */
    static boolean create() {
        if (Files.exists(worldFile))
            return false;
        try {
            Files.createDirectories(worldFile.getParent());
        } catch (IOException e) {
            LOGGER.warn("{}Could not create the world config folder.", EnchantTweaker.PREFIX, e);
            return false;
        }
        ADConfig created = load(worldFile);
        Map<String, String> values = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : global.getEntries()) {
            if (!ETConfigSchema.isReserved(entry.getKey()))
                values.put(entry.getKey(), entry.getValue());
        }
        if (!created.isLoaded() || !created.setAllAndPersist(values)) {
            delete();
            return false;
        }
        world = created;
        failed = false;
        return true;
    }

    /**
     * deletes the world file and switches back to the global settings
     *
     * @return false when the file could not be deleted
     */
    static boolean remove() {
        if (!delete())
            return false;
        world = null;
        failed = false;
        return true;
    }

    private static boolean delete() {
        try {
            Files.deleteIfExists(worldFile);
            return true;
        } catch (IOException e) {
            LOGGER.warn("{}Could not delete the world config file.", EnchantTweaker.PREFIX, e);
            return false;
        }
    }
}
