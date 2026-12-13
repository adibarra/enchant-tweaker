package com.adibarra.utils;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFileAttributes;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@SuppressWarnings("unused")
public class ADConfig {

    // config is read and written from multiple game threads
    private final Map<String, String> config = new ConcurrentHashMap<>();
    private final List<Migration> migrations;
    private final Predicate<String> extraKey;
    private final Predicate<Map<String, String>> validator;
    private Set<String> bundledKeys = Set.of();
    private final Logger LOGGER;
    private final String PREFIX;
    private File configFile;
    private boolean loaded;

    /**
     * config schema version from bundled defaults and migrations
     */
    public static final String VERSION_KEY = "config_version";

    private static final Logger STATIC_LOGGER = LoggerFactory.getLogger(ADConfig.class);

    /** a single config schema migration */
    public record Migration(int toVersion, java.util.function.Consumer<Map<String, String>> transform) {
    }

    // applied when storedVersion < toVersion <= currentVersion
    /**
     * add migrations in ascending toVersion order apply when storedVersion &lt;
     * toVersion &lt;= currentVersion
     */
    private static final List<Migration> MIGRATIONS = List.of();

    /**
     * get an ADConfig instance
     *
     * @param name
     *            the name of the mod
     * @param configPath
     *            the path to the config file
     */
    public ADConfig(String name, String configPath, String internalDefaultConfigPath) {
        this(name, configPath, internalDefaultConfigPath, MIGRATIONS, null, null);
    }

    /**
     * loads bundled options plus keys accepted by extraKey. the predicate receives
     * trimmed keys before case normalization so identifier validation is lossless
     */
    public ADConfig(String name, String configPath, String internalDefaultConfigPath, Predicate<String> extraKey) {
        this(name, configPath, internalDefaultConfigPath, MIGRATIONS, Objects.requireNonNull(extraKey), null);
    }

    /**
     * validates the complete prospective stored map before loading or persisting
     * it. the validator receives a read-only view, and rejection or an exception
     * leaves the existing file and map unchanged
     */
    public ADConfig(String name, String configPath, String internalDefaultConfigPath, Predicate<String> extraKey,
        Predicate<Map<String, String>> validator) {
        this(name, configPath, internalDefaultConfigPath, MIGRATIONS, Objects.requireNonNull(extraKey),
            Objects.requireNonNull(validator));
    }

    ADConfig(String name, String configPath, String internalDefaultConfigPath, List<Migration> migrations) {
        this(name, configPath, internalDefaultConfigPath, migrations, null, null);
    }

    private ADConfig(String name, String configPath, String internalDefaultConfigPath, List<Migration> migrations,
        Predicate<String> extraKey, Predicate<Map<String, String>> validator) {
        LOGGER = LoggerFactory.getLogger(name);
        PREFIX = "[" + name + "] [ADConfig] ";
        this.migrations = List.copyOf(migrations);
        this.extraKey = extraKey;
        this.validator = validator;
        request(configPath, internalDefaultConfigPath);
    }

    /**
     * loads or generates a config file
     *
     * @param configPath
     *            the path to the config file
     * @param internalDefaultConfigPath
     *            the path to the default config file (relative to jar base)
     */
    private void request(String configPath, String internalDefaultConfigPath) {
        String filename = configPath.substring(configPath.lastIndexOf('/') + 1);
        configFile = FabricLoader.getInstance().getConfigDir().resolve(filename).toFile();
        List<String> defaultLines = loadInternalFile(internalDefaultConfigPath);
        Map<String, String> defaults = defaultLines == null
            ? Map.of()
            : parseConfig(defaultLines, internalDefaultConfigPath, false);
        bundledKeys = Set.copyOf(defaults.keySet());
        if (Files.notExists(configFile.toPath(), LinkOption.NOFOLLOW_LINKS)) {
            if (defaultLines != null && !accepts(defaults))
                return;
            loaded = createConfig(configFile, defaultLines);
            if (loaded)
                config.putAll(defaults);
            return;
        }

        List<String> configLines = loadFile(configFile);
        if (configLines == null) {
            LOGGER.warn(PREFIX + "Config '{}' could not be read; leaving the existing file untouched.",
                configFile.getName());
            return;
        }
        Map<String, String> originalConfig = parseConfig(configLines, configFile.getName(), extraKey != null);
        if (defaultLines == null) {
            LOGGER.error(PREFIX + "Defaults '{}' could not be read; config migration was not completed.",
                internalDefaultConfigPath);
            if (accepts(originalConfig))
                config.putAll(originalConfig);
            return;
        }

        int currentVersion = parseVersion(defaults.get(VERSION_KEY));
        int storedVersion = parseVersion(originalConfig.get(VERSION_KEY));
        if (storedVersion > currentVersion) {
            LOGGER.warn(PREFIX + "Stored config version {} is newer than supported version {}; preserving it.",
                storedVersion, currentVersion);
            if (accepts(originalConfig)) {
                config.putAll(originalConfig);
                loaded = true;
            }
            return;
        }

        try {
            Map<String, String> transformed = new LinkedHashMap<>(originalConfig);
            if (currentVersion > 0 && storedVersion < currentVersion)
                applyMigrations(transformed, migrations, storedVersion, currentVersion);
            Map<String, String> migratedValues = new LinkedHashMap<>();
            for (Map.Entry<String, String> entry : defaults.entrySet())
                migratedValues.put(entry.getKey(), transformed.getOrDefault(entry.getKey(), entry.getValue()));
            if (extraKey != null) {
                for (Map.Entry<String, String> entry : transformed.entrySet()) {
                    if (extraKey.test(entry.getKey()))
                        migratedValues.put(entry.getKey(), entry.getValue());
                }
            }
            if (!accepts(migratedValues))
                return;
            loaded = migrateConfig(defaultLines, configLines, migratedValues, originalConfig);
        } catch (RuntimeException e) {
            LOGGER.error(PREFIX + "Config migration failed; keeping the existing config file.", e);
        }
        if (!loaded && accepts(originalConfig))
            config.putAll(originalConfig);
    }

    private boolean accepts(Map<String, String> values) {
        if (validator == null)
            return true;
        try {
            if (validator.test(Collections.unmodifiableMap(values)))
                return true;
            LOGGER.warn(PREFIX + "Config validation rejected the complete configuration; keeping the existing state.");
        } catch (RuntimeException e) {
            LOGGER.error(PREFIX + "Config validation failed; keeping the existing state.", e);
        }
        return false;
    }

    /** applies version migrations to a config map */
    public static void applyMigrations(Map<String, String> config, List<Migration> migrations, int storedVersion,
        int currentVersion) {
        if (storedVersion > currentVersion) {
            STATIC_LOGGER.warn(
                "[ADConfig] Stored config version {} is newer than the supported version {}; keeping existing values.",
                storedVersion, currentVersion);
            config.putIfAbsent(VERSION_KEY, String.valueOf(storedVersion));
            return;
        }
        if (storedVersion < currentVersion) {
            migrations.stream().filter(m -> storedVersion < m.toVersion() && m.toVersion() <= currentVersion)
                .sorted(Comparator.comparingInt(Migration::toVersion)).forEach(m -> m.transform().accept(config));
        }
        config.put(VERSION_KEY, String.valueOf(currentVersion));
    }

    /** parses a version string, defaulting to 0 when null or non-numeric */
    private static int parseVersion(String value) {
        if (value == null)
            return 0;
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** normalizes a config key or returns null for malformed keys */
    private static String normalizeKey(String key) {
        if (key == null)
            return null;
        String normalized = key.trim().toLowerCase(Locale.ROOT);
        return normalized.isEmpty() || normalized.charAt(0) == '#' || normalized.indexOf('=') >= 0
            || containsLineBreak(normalized) ? null : normalized;
    }

    /** resolves a persisted key without accepting malformed extra-key spelling */
    private String persistentKey(String key) {
        String normalized = normalizeKey(key);
        if (normalized == null)
            return null;
        return bundledKeys.contains(normalized) || extraKey != null && extraKey.test(key.trim()) ? normalized : null;
    }

    private String writableKey(String key) {
        return extraKey == null ? normalizeKey(key) : persistentKey(key);
    }

    /** returns the stored value for a normalized public key lookup */
    private String lookup(String key) {
        String normalized = normalizeKey(key);
        return normalized == null ? null : config.get(normalized);
    }

    /**
     * migrates values transactionally while retaining user comments, key spelling,
     * spacing and unmodified value text. only missing options use bundled layout
     */
    private boolean migrateConfig(List<String> defaultLines, List<String> originalLines,
        Map<String, String> migratedValues, Map<String, String> beforeMigration) {

        List<String> newLines = new ArrayList<>(originalLines.size());
        Set<String> written = new HashSet<>();
        for (String rawLine : originalLines) {
            String trimmed = rawLine.trim();
            int equals = rawLine.indexOf('=');
            if (trimmed.isEmpty() || trimmed.startsWith("#") || equals < 0) {
                newLines.add(rawLine);
                continue;
            }
            String key = persistentKey(rawLine.substring(0, equals));
            if (key == null || !migratedValues.containsKey(key))
                continue;
            String value = migratedValues.get(key);
            newLines.add(Objects.equals(value, beforeMigration.get(key)) ? rawLine : withValue(rawLine, equals, value));
            written.add(key);
        }

        // copy the bundled comments above each newly added key
        List<String> documentation = new ArrayList<>();
        for (String rawLine : defaultLines) {
            String trimmed = rawLine.trim();
            int equals = rawLine.indexOf('=');
            if (trimmed.isEmpty() || trimmed.startsWith("#") || equals < 0) {
                documentation.add(rawLine);
                continue;
            }
            String key = normalizeKey(rawLine.substring(0, equals));
            if (key != null && written.add(key)) {
                newLines.addAll(documentation);
                newLines.add(withValue(rawLine, equals, migratedValues.get(key)));
            }
            documentation.clear();
        }
        for (Map.Entry<String, String> entry : migratedValues.entrySet()) {
            if (written.add(entry.getKey()))
                newLines.add(entry.getKey() + "=" + entry.getValue());
        }
        if (!newLines.equals(originalLines)) {
            if (!writeFile(configFile, newLines)) {
                LOGGER.error(PREFIX + "Config migration could not be written; keeping the existing config file.");
                return false;
            }
            LOGGER.info(PREFIX + "Config migration complete!");
        }
        config.clear();
        config.putAll(migratedValues);
        return true;
    }

    private static String withValue(String line, int equals, String value) {
        int start = equals + 1;
        while (start < line.length() && Character.isWhitespace(line.charAt(start)))
            start++;
        return line.substring(0, start) + value;
    }

    /**
     * attempts to create a new config file, never leaving an empty placeholder on
     * failure
     *
     * @param file
     *            the config file to create
     * @param defaultLines
     *            the bundled default config lines
     * @return true if the file was written
     */
    private boolean createConfig(File file, List<String> defaultLines) {
        if (defaultLines == null) {
            LOGGER.error(PREFIX + "Cannot create '{}': bundled defaults could not be read.", file.getName());
            return false;
        }
        try {
            Files.createDirectories(file.toPath().toAbsolutePath().getParent());
        } catch (IOException e) {
            LOGGER.error(PREFIX + "Failed to create the configuration directory for '{}'!", file.getName(), e);
            return false;
        }
        if (!writeFile(file, defaultLines))
            return false;
        LOGGER.info(PREFIX + "Generated new '{}'!", file.getName());
        return true;
    }

    private static boolean containsLineBreak(String value) {
        return value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0;
    }

    /**
     * attempts to write a list of lines to a file
     *
     * @param file
     *            the file to write to
     * @param lines
     *            the lines to write
     * @return true if successful, false otherwise
     */
    private boolean writeFile(File file, List<String> lines) {
        if (file == null || lines == null || lines.stream().anyMatch(line -> line == null || containsLineBreak(line)))
            return false;
        Path temporary = null;
        try {
            Path path = file.toPath().toAbsolutePath();
            boolean existing = !Files.notExists(path, LinkOption.NOFOLLOW_LINKS);
            // resolve symlinks first so a dangling or cyclic link fails instead of being
            // replaced
            Path target = existing ? path.toRealPath() : path.getParent().toRealPath().resolve(path.getFileName());
            if (existing && !Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS))
                throw new IOException("Configuration target is not a regular file: " + target);
            String prefix = file.getName() + ".";
            if (prefix.length() < 3)
                prefix = "cfg-" + prefix;
            temporary = Files.createTempFile(target.getParent(), prefix, ".tmp");
            Files.writeString(temporary, String.join("\n", lines), StandardCharsets.UTF_8);
            if (existing)
                preservePosixAttributes(target, temporary);
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                LOGGER.error(PREFIX + "Atomic replacement is unavailable for '{}'; leaving it untouched.",
                    file.getName(), e);
                return false;
            }
            return true;
        } catch (IOException | UnsupportedOperationException | SecurityException e) {
            LOGGER.error(PREFIX + "Failed to write '{}'!", file.getName(), e);
            return false;
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException | SecurityException e) {
                    LOGGER.warn(PREFIX + "Failed to remove temporary config file '{}'.", temporary, e);
                }
            }
        }
    }

    /** prepares and verifies metadata before the atomic replacement can commit */
    private static void preservePosixAttributes(Path target, Path temporary) throws IOException {
        PosixFileAttributeView source = Files.getFileAttributeView(target, PosixFileAttributeView.class,
            LinkOption.NOFOLLOW_LINKS);
        if (source == null)
            return;
        PosixFileAttributes original = source.readAttributes();
        PosixFileAttributeView replacement = Files.getFileAttributeView(temporary, PosixFileAttributeView.class,
            LinkOption.NOFOLLOW_LINKS);
        if (replacement == null)
            throw new IOException("Cannot preserve POSIX attributes for " + target);
        PosixFileAttributes created = replacement.readAttributes();
        if (!original.owner().equals(created.owner()))
            replacement.setOwner(original.owner());
        if (!original.group().equals(created.group()))
            replacement.setGroup(original.group());
        // chown can clear special bits, so set the mode last
        // the posix view drops setuid, setgid and sticky, so use unix:mode when
        // available
        int mode = target.getFileSystem().supportedFileAttributeViews().contains("unix")
            ? (Integer) Files.getAttribute(target, "unix:mode", LinkOption.NOFOLLOW_LINKS) & 07777
            : -1;
        if (mode < 0)
            replacement.setPermissions(original.permissions());
        else
            Files.setAttribute(temporary, "unix:mode", mode, LinkOption.NOFOLLOW_LINKS);
        PosixFileAttributes preserved = replacement.readAttributes();
        if (!original.owner().equals(preserved.owner()) || !original.group().equals(preserved.group())
            || !original.permissions().equals(preserved.permissions()) || mode >= 0
                && ((Integer) Files.getAttribute(temporary, "unix:mode", LinkOption.NOFOLLOW_LINKS) & 07777) != mode)
            throw new IOException("Could not preserve POSIX ownership and permissions for " + target);
    }

    /**
     * attempts to load a file from the filesystem
     *
     * @param file
     *            the file to load
     * @return the file's contents, or null if it cannot be read
     */
    private List<String> loadFile(File file) {
        try {
            return Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.error(PREFIX + "Failed to load '{}'!", file.getName(), e);
            return null;
        }
    }

    /**
     * attempts to load a file from the jar
     *
     * @param path
     *            path to the file (relative to jar base)
     * @return the file's contents as a list, or null if the file doesn't exist
     */
    private List<String> loadInternalFile(String path) {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(path)) {
            if (is == null)
                return null;
            return new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8)).lines().toList();
        } catch (IOException | UncheckedIOException e) {
            LOGGER.error(PREFIX + "Failed to load internal file '{}'!", path, e);
            return null;
        }
    }

    /** attempts to parse config from a list of lines */
    private Map<String, String> parseConfig(List<String> lines, String filename, boolean preserveExtraSpelling) {
        Map<String, String> values = new LinkedHashMap<>();
        int lineNum = 0;
        for (String line : lines) {
            lineNum++;
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#"))
                continue;

            String[] keyPair = trimmed.split("=", 2);
            if (keyPair.length != 2) {
                LOGGER.warn(PREFIX + "'{}' line {}: Found a syntax error! Skipping line...", filename, lineNum);
                continue;
            }
            String key = normalizeKey(keyPair[0]);
            if (key == null) {
                LOGGER.warn(PREFIX + "'{}' line {}: Unknown or malformed key; skipping line.", filename, lineNum);
                continue;
            }
            // keep unknown keys as written for migrations, never fold them into a valid
            // override
            if (preserveExtraSpelling && persistentKey(keyPair[0]) == null)
                key = keyPair[0].trim();
            values.put(key, keyPair[1].trim());
        }
        return values;
    }

    /**
     * sets a key's config value and updates the config file
     *
     * @param key
     *            the key to set
     * @param value
     *            the value to set
     * @return true when an existing key or an accepted extra key was persisted
     */
    public synchronized boolean set(String key, String value) {
        String normalizedKey = writableKey(key);
        if (normalizedKey == null || value == null || !config.containsKey(normalizedKey) && extraKey == null)
            return false;
        return setAllAndPersist(Map.of(key, value));
    }

    /**
     * overwrites config entries in-memory without writing to disk
     *
     * @param data
     *            the entries to set
     */
    public synchronized void setAll(Map<String, String> data) {
        if (data == null)
            return;
        for (Map.Entry<String, String> entry : data.entrySet()) {
            String key = writableKey(entry.getKey());
            if (key != null && entry.getValue() != null && !containsLineBreak(entry.getValue()))
                config.put(key, entry.getValue());
        }
    }

    /** gets the absolute path of the loaded config file */
    public String getConfigPath() {
        return configFile == null ? null : configFile.getAbsolutePath();
    }

    /**
     * returns whether both loading and any required migration completed
     * successfully
     */
    public boolean isLoaded() {
        return loaded;
    }

    /**
     * overwrites config entries in-memory and persists them to disk in a single
     * batched write
     *
     * @return true when every update was persisted, invalid input rejects the whole
     *         batch
     */
    public synchronized boolean setAllAndPersist(Map<String, String> data) {
        if (data == null)
            return true;
        Map<String, String> updates = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : data.entrySet()) {
            String key = writableKey(entry.getKey());
            if (key == null || entry.getValue() == null || containsLineBreak(entry.getValue()))
                return false;
            updates.put(key, entry.getValue());
        }
        if (updates.isEmpty())
            return true;
        Map<String, String> prospective = validator == null ? null : new LinkedHashMap<>(config);
        if (prospective != null) {
            prospective.putAll(updates);
            if (!accepts(prospective))
                return false;
        }

        List<String> loadedLines = loadFile(configFile);
        if (loadedLines == null)
            return false;
        List<String> lines = new ArrayList<>(loadedLines);
        Set<String> unwritten = new LinkedHashSet<>(updates.keySet());
        for (int i = 0; i < lines.size(); i++) {
            String rawLine = lines.get(i);
            String trimmed = rawLine.trim();
            int eq = rawLine.indexOf('=');
            if (trimmed.isEmpty() || trimmed.startsWith("#") || eq < 0)
                continue;
            String key = writableKey(rawLine.substring(0, eq));
            if (key == null)
                continue;
            if (updates.containsKey(key)) {
                lines.set(i, withValue(rawLine, eq, updates.get(key)));
                unwritten.remove(key);
            }
        }
        // append keys with no matching line, e.g. removed by hand
        for (String key : unwritten) {
            lines.add(key + "=" + updates.get(key));
        }
        if (prospective != null) {
            // unreloaded disk edits get kept too, so they must also pass validation
            Map<String, String> persistedValues = parseConfig(lines, configFile.getName(), extraKey != null);
            if (!prospective.equals(persistedValues) && !accepts(persistedValues))
                return false;
        }
        if (!writeFile(configFile, lines))
            return false;
        config.putAll(updates);
        return true;
    }

    /**
     * gets a list of key value pairs in the config file
     *
     * @return a list of key value pairs
     */
    public List<Map.Entry<String, String>> getEntries() {
        return new ArrayList<>(config.entrySet());
    }

    /**
     * gets a list of all keys in the config file
     *
     * @return a list of all keys
     */
    public List<String> getKeys() {
        return new ArrayList<>(config.keySet());
    }

    /**
     * attempt to get a key value from the config file
     *
     * @return the key value, or def if the key is missing
     */
    public String getOrDefault(String key, String def) {
        String val = lookup(key);
        return val == null ? def : val;
    }

    /**
     * attempt to get a key value from the config file
     *
     * @return the key value, or def if the key is missing
     */
    public boolean getOrDefault(String key, boolean def) {
        String val = lookup(key);
        if (val == null)
            return def;
        if (val.equalsIgnoreCase("true"))
            return true;
        if (val.equalsIgnoreCase("false"))
            return false;
        return def;
    }

    /**
     * attempt to get a key value from the config file
     *
     * @return the key value, or def if the key is missing
     */
    public int getOrDefault(String key, int def) {
        String val = lookup(key);
        if (val == null)
            return def;
        try {
            return Integer.parseInt(val);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    /**
     * attempt to get a key value from the config file
     *
     * @return the key value, or def if the key is missing
     */
    public double getOrDefault(String key, double def) {
        String val = lookup(key);
        if (val == null)
            return def;
        try {
            double parsed = Double.parseDouble(val);
            return Double.isFinite(parsed) ? parsed : def;
        } catch (NumberFormatException e) {
            return def;
        }
    }

    /**
     * attempt to get a key value from the config file
     *
     * @return the key value, or def if the key is missing
     */
    public float getOrDefault(String key, float def) {
        String val = lookup(key);
        if (val == null)
            return def;
        try {
            float parsed = Float.parseFloat(val);
            return Float.isFinite(parsed) ? parsed : def;
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
