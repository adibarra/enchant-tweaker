package com.adibarra.utils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * a key=value config file, usually in the fabric config directory. loading adds
 * missing bundled options and drops unknown ones, unless the file is from a
 * newer version, while keeping the user's comments, spelling and spacing.
 * saving rewrites only the changed lines
 */
public class ADConfig {
    public static final String VERSION_KEY = "config_version";

    /** a single config schema migration */
    public record Migration(int toVersion, Consumer<Map<String, String>> transform) {
    }

    private final Map<String, String> config = new ConcurrentHashMap<>();
    private final Logger logger;
    private final String logPrefix;
    private final Path configFile;
    private final List<Migration> migrations;
    private final Predicate<String> extraKey;
    private final Predicate<Map<String, String>> validator;
    private final Set<String> bundledKeys;
    private final boolean loaded;

    /**
     * loads a config file, creating it from the bundled defaults when missing
     *
     * @param name
     *            the mod name used in log messages
     * @param configPath
     *            the config file name inside the fabric config directory
     * @param internalDefaultConfigPath
     *            the bundled defaults resource, relative to the jar root
     */
    public ADConfig(String name, String configPath, String internalDefaultConfigPath) {
        this(name, inConfigDir(configPath), internalDefaultConfigPath, List.of(), null, null);
    }

    /**
     * like the base constructor, also keeping non-bundled keys that extraKey
     * accepts
     *
     * @param extraKey
     *            tests each trimmed key before lowercasing, so only exact spellings
     *            are accepted
     */
    public ADConfig(String name, String configPath, String internalDefaultConfigPath, Predicate<String> extraKey) {
        this(name, inConfigDir(configPath), internalDefaultConfigPath, List.of(), Objects.requireNonNull(extraKey),
            null);
    }

    /**
     * like the extraKey constructor, also requiring the complete stored map to pass
     * a validator before it is loaded or saved. rejection or an exception leaves
     * the file and the map unchanged
     *
     * @param validator
     *            receives a read-only view of the prospective stored map
     */
    public ADConfig(String name, String configPath, String internalDefaultConfigPath, Predicate<String> extraKey,
        Predicate<Map<String, String>> validator) {
        this(name, inConfigDir(configPath), internalDefaultConfigPath, List.of(), Objects.requireNonNull(extraKey),
            Objects.requireNonNull(validator));
    }

    /**
     * like the validator constructor, with the file at any path whose parent
     * directory exists
     *
     * @param configFile
     *            the config file to load or create
     */
    public ADConfig(String name, Path configFile, String internalDefaultConfigPath, Predicate<String> extraKey,
        Predicate<Map<String, String>> validator) {
        this(name, configFile, internalDefaultConfigPath, List.of(), Objects.requireNonNull(extraKey),
            Objects.requireNonNull(validator));
    }

    ADConfig(String name, String configPath, String internalDefaultConfigPath, List<Migration> migrations) {
        this(name, inConfigDir(configPath), internalDefaultConfigPath, migrations, null, null);
    }

    private ADConfig(String name, Path configFile, String internalDefaultConfigPath, List<Migration> migrations,
        Predicate<String> extraKey, Predicate<Map<String, String>> validator) {
        this.logger = LoggerFactory.getLogger(name);
        this.logPrefix = "[" + name + "] [ADConfig] ";
        this.configFile = configFile;
        this.migrations = List.copyOf(migrations);
        this.extraKey = extraKey;
        this.validator = validator;
        List<String> defaultLines = readResource(internalDefaultConfigPath);
        Map<String, String> defaults = defaultLines == null
            ? Map.of()
            : parse(defaultLines, internalDefaultConfigPath, false);
        this.bundledKeys = Set.copyOf(defaults.keySet());
        this.loaded = load(defaultLines, defaults, internalDefaultConfigPath);
    }

    /**
     * resolves the file name of a config path inside the fabric config directory
     */
    private static Path inConfigDir(String configPath) {
        return FabricLoader.getInstance().getConfigDir().resolve(configPath.substring(configPath.lastIndexOf('/') + 1));
    }

    /**
     * fills the map from disk and reports whether loading and any rewrite
     * succeeded. a failed load may still expose the unmigrated stored values
     */
    private boolean load(List<String> defaultLines, Map<String, String> defaults, String defaultsPath) {
        String fileName = configFile.getFileName().toString();
        if (Files.notExists(configFile, LinkOption.NOFOLLOW_LINKS)) {
            if (defaultLines == null) {
                logger.error(logPrefix + "Cannot create '{}' because the bundled defaults could not be read.",
                    fileName);
                return false;
            }
            if (!accepts(defaults) || !write(defaultLines))
                return false;
            logger.info(logPrefix + "Generated new '{}'!", fileName);
            config.putAll(defaults);
            return true;
        }

        List<String> lines = readFile();
        if (lines == null)
            return false;
        Map<String, String> stored = parse(lines, fileName, extraKey != null);
        if (defaultLines == null) {
            logger.error(logPrefix + "Defaults '{}' could not be read, so the config was not migrated.", defaultsPath);
            if (accepts(stored))
                config.putAll(stored);
            return false;
        }

        int currentVersion = parseVersion(defaults.get(VERSION_KEY));
        int storedVersion = parseVersion(stored.get(VERSION_KEY));
        if (storedVersion > currentVersion) {
            logger.warn(logPrefix + "Stored config version {} is newer than supported version {}. Keeping it as is.",
                storedVersion, currentVersion);
            if (!accepts(stored))
                return false;
            config.putAll(stored);
            return true;
        }

        try {
            Map<String, String> transformed = new LinkedHashMap<>(stored);
            if (currentVersion > 0 && storedVersion < currentVersion)
                applyMigrations(transformed, migrations, storedVersion, currentVersion);
            Map<String, String> migrated = new LinkedHashMap<>();
            for (Map.Entry<String, String> entry : defaults.entrySet())
                migrated.put(entry.getKey(), transformed.getOrDefault(entry.getKey(), entry.getValue()));
            if (extraKey != null) {
                for (Map.Entry<String, String> entry : transformed.entrySet()) {
                    if (extraKey.test(entry.getKey()))
                        migrated.put(entry.getKey(), entry.getValue());
                }
            }
            if (!accepts(migrated))
                return false;
            if (rewrite(defaultLines, lines, migrated, stored))
                return true;
        } catch (RuntimeException e) {
            logger.error(logPrefix + "Config migration failed. Keeping the existing config file.", e);
        }
        if (accepts(stored))
            config.putAll(stored);
        return false;
    }

    private boolean accepts(Map<String, String> values) {
        if (validator == null)
            return true;
        try {
            if (validator.test(Collections.unmodifiableMap(values)))
                return true;
            logger.warn(logPrefix + "Config validation rejected the configuration. Keeping the existing state.");
        } catch (RuntimeException e) {
            logger.error(logPrefix + "Config validation failed. Keeping the existing state.", e);
        }
        return false;
    }

    /**
     * applies the migrations between two versions in ascending order and stamps the
     * current version. a stored version newer than the current one is kept with no
     * migration
     *
     * @param config
     *            the stored values to transform in place
     * @param migrations
     *            the migrations to choose from, in any order
     * @param storedVersion
     *            the version the values were saved with
     * @param currentVersion
     *            the version of the bundled defaults
     */
    public static void applyMigrations(Map<String, String> config, List<Migration> migrations, int storedVersion,
        int currentVersion) {
        if (storedVersion > currentVersion) {
            config.putIfAbsent(VERSION_KEY, String.valueOf(storedVersion));
            return;
        }
        migrations.stream().filter(m -> storedVersion < m.toVersion() && m.toVersion() <= currentVersion)
            .sorted(Comparator.comparingInt(Migration::toVersion)).forEach(m -> m.transform().accept(config));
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

    /** lowercases a key, or returns null for keys a file line could not hold */
    private static String normalizeKey(String key) {
        if (key == null)
            return null;
        String normalized = key.trim().toLowerCase(Locale.ROOT);
        return normalized.isEmpty() || normalized.charAt(0) == '#' || normalized.indexOf('=') >= 0
            || containsLineBreak(normalized) ? null : normalized;
    }

    /** normalizes a bundled key or an exactly spelled extra key */
    private String persistentKey(String key) {
        String normalized = normalizeKey(key);
        if (normalized == null)
            return null;
        return bundledKeys.contains(normalized) || extraKey != null && extraKey.test(key.trim()) ? normalized : null;
    }

    /** without extraKey any well-formed key may be written */
    private String writableKey(String key) {
        return extraKey == null ? normalizeKey(key) : persistentKey(key);
    }

    /** returns the stored value for a normalized public key lookup */
    private String lookup(String key) {
        String normalized = normalizeKey(key);
        return normalized == null ? null : config.get(normalized);
    }

    /**
     * writes migrated values while keeping user comments, key spelling, spacing and
     * unchanged value text. only missing options take the bundled layout and the
     * bundled comments above them
     */
    private boolean rewrite(List<String> defaultLines, List<String> originalLines, Map<String, String> migrated,
        Map<String, String> stored) {
        List<String> newLines = new ArrayList<>(originalLines.size());
        Set<String> written = new HashSet<>();
        for (String rawLine : originalLines) {
            int equals = assignment(rawLine);
            if (equals < 0) {
                newLines.add(rawLine);
                continue;
            }
            String key = persistentKey(rawLine.substring(0, equals));
            if (key == null || !migrated.containsKey(key))
                continue;
            String value = migrated.get(key);
            newLines.add(Objects.equals(value, stored.get(key)) ? rawLine : withValue(rawLine, equals, value));
            written.add(key);
        }

        List<String> documentation = new ArrayList<>();
        int insertAt = newLines.size();
        for (String rawLine : defaultLines) {
            int equals = assignment(rawLine);
            if (equals < 0) {
                documentation.add(rawLine);
                continue;
            }
            String key = normalizeKey(rawLine.substring(0, equals));
            if (key != null && written.add(key)) {
                newLines.addAll(insertAt, documentation);
                insertAt += documentation.size();
                newLines.add(insertAt++, withValue(rawLine, equals, migrated.get(key)));
            } else if (key != null) {
                insertAt = keyLine(newLines, key) + 1;
            }
            documentation.clear();
        }
        for (Map.Entry<String, String> entry : migrated.entrySet()) {
            if (written.add(entry.getKey()))
                newLines.add(entry.getKey() + "=" + entry.getValue());
        }
        if (!newLines.equals(originalLines)) {
            if (!write(newLines)) {
                logger.error(logPrefix + "Config migration could not be written. Keeping the existing config file.");
                return false;
            }
            logger.info(logPrefix + "Config migration complete!");
        }
        config.putAll(migrated);
        return true;
    }

    /** finds the line holding a key, or the last line when no line holds it */
    private int keyLine(List<String> lines, String key) {
        for (int i = 0; i < lines.size(); i++) {
            int equals = assignment(lines.get(i));
            if (equals >= 0 && key.equals(persistentKey(lines.get(i).substring(0, equals))))
                return i;
        }
        return lines.size() - 1;
    }

    /** finds the '=' of a key=value line, or -1 for blank and comment lines */
    private static int assignment(String line) {
        String trimmed = line.trim();
        return trimmed.isEmpty() || trimmed.startsWith("#") ? -1 : line.indexOf('=');
    }

    private static String withValue(String line, int equals, String value) {
        int start = equals + 1;
        while (start < line.length() && Character.isWhitespace(line.charAt(start)))
            start++;
        return line.substring(0, start) + value;
    }

    private static boolean containsLineBreak(String value) {
        return value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0;
    }

    private boolean write(List<String> lines) {
        if (lines.stream().anyMatch(ADConfig::containsLineBreak))
            return false;
        try {
            ADFiles.replace(configFile, lines);
            return true;
        } catch (IOException | UnsupportedOperationException | SecurityException e) {
            logger.error(logPrefix + "Failed to write '{}'!", configFile.getFileName(), e);
            return false;
        }
    }

    private List<String> readFile() {
        try {
            return Files.readAllLines(configFile, StandardCharsets.UTF_8);
        } catch (IOException e) {
            logger.error(logPrefix + "Failed to load '{}'. Leaving the existing file untouched.",
                configFile.getFileName(), e);
            return null;
        }
    }

    private List<String> readResource(String path) {
        try (InputStream stream = ADConfig.class.getClassLoader().getResourceAsStream(path)) {
            return stream == null ? null : new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        } catch (IOException e) {
            logger.error(logPrefix + "Failed to load internal file '{}'!", path, e);
            return null;
        }
    }

    /**
     * parses key=value lines. keys are trimmed and lowercased, and values are
     * trimmed. with preserveExtraSpelling, unknown keys keep their written spelling
     * so a malformed spelling never replaces a valid extra key
     */
    private Map<String, String> parse(List<String> lines, String source, boolean preserveExtraSpelling) {
        Map<String, String> values = new LinkedHashMap<>();
        int lineNum = 0;
        for (String line : lines) {
            lineNum++;
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#"))
                continue;
            String[] keyPair = trimmed.split("=", 2);
            if (keyPair.length != 2) {
                logger.warn(logPrefix + "Skipping line {} of '{}' because it has no '='.", lineNum, source);
                continue;
            }
            String key = normalizeKey(keyPair[0]);
            if (key == null) {
                logger.warn(logPrefix + "Skipping line {} of '{}' because its key is malformed.", lineNum, source);
                continue;
            }
            if (preserveExtraSpelling && persistentKey(keyPair[0]) == null)
                key = keyPair[0].trim();
            values.put(key, keyPair[1].trim());
        }
        return values;
    }

    /**
     * saves one value, rewriting its line in the file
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
     * overwrites entries in memory only, skipping malformed keys and values
     *
     * @param data
     *            the entries to set, or null for none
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

    /** gets the absolute path of the config file */
    public String getConfigPath() {
        return configFile.toAbsolutePath().toString();
    }

    /** reports whether loading and any required rewrite completed */
    public boolean isLoaded() {
        return loaded;
    }

    /**
     * saves a batch of entries with one file write. lines are rewritten in place
     * and keys with no line are appended. an invalid entry or a rejected final file
     * rejects the whole batch
     *
     * @param data
     *            the entries to save, or null for none
     * @return true when every entry was saved
     */
    public synchronized boolean setAllAndPersist(Map<String, String> data) {
        if (data == null)
            return true;
        Map<String, String> updates = updates(data);
        if (updates == null)
            return false;
        if (updates.isEmpty())
            return true;
        Map<String, String> prospective = null;
        if (validator != null) {
            prospective = new LinkedHashMap<>(config);
            prospective.putAll(updates);
            if (!accepts(prospective))
                return false;
        }

        List<String> lines = readFile();
        if (lines == null)
            return false;
        lines = new ArrayList<>(lines);
        Set<String> unwritten = new LinkedHashSet<>(updates.keySet());
        for (int i = 0; i < lines.size(); i++) {
            String rawLine = lines.get(i);
            int equals = assignment(rawLine);
            if (equals < 0)
                continue;
            String key = writableKey(rawLine.substring(0, equals));
            if (key != null && updates.containsKey(key)) {
                lines.set(i, withValue(rawLine, equals, updates.get(key)));
                unwritten.remove(key);
            }
        }
        for (String key : unwritten)
            lines.add(key + "=" + updates.get(key));
        if (prospective != null) {
            Map<String, String> persisted = parse(lines, configFile.getFileName().toString(), extraKey != null);
            if (!prospective.equals(persisted) && !accepts(persisted))
                return false;
        }
        if (!write(lines))
            return false;
        config.putAll(updates);
        return true;
    }

    /**
     * checks whether setAllAndPersist would accept a batch, without writing
     * anything
     *
     * @param data
     *            the entries to check
     * @return true when every key and value is writable and the validator accepts
     *         the result
     */
    public synchronized boolean canPersist(Map<String, String> data) {
        Map<String, String> updates = updates(data);
        if (updates == null)
            return false;
        if (updates.isEmpty() || validator == null)
            return true;
        Map<String, String> prospective = new LinkedHashMap<>(config);
        prospective.putAll(updates);
        return accepts(prospective);
    }

    /**
     * normalizes the keys of a batch, or returns null when an entry can't be
     * written
     */
    private Map<String, String> updates(Map<String, String> data) {
        Map<String, String> updates = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : data.entrySet()) {
            String key = writableKey(entry.getKey());
            if (key == null || entry.getValue() == null || containsLineBreak(entry.getValue()))
                return null;
            updates.put(key, entry.getValue());
        }
        return updates;
    }

    /** gets a copy of the loaded key value pairs */
    public List<Map.Entry<String, String>> getEntries() {
        return new ArrayList<>(config.entrySet());
    }

    /** gets a copy of the loaded keys */
    public List<String> getKeys() {
        return new ArrayList<>(config.keySet());
    }

    /** gets a raw value by trimmed lowercased key, or def when missing */
    public String getOrDefault(String key, String def) {
        String val = lookup(key);
        return val == null ? def : val;
    }

    /** gets a case-insensitive boolean, or def when missing or not a boolean */
    public boolean getOrDefault(String key, boolean def) {
        String val = lookup(key);
        if ("true".equalsIgnoreCase(val))
            return true;
        if ("false".equalsIgnoreCase(val))
            return false;
        return def;
    }

    /** gets an integer, or def when missing or not an integer */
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

    /** gets a finite double, or def when missing or not a finite number */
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

    /** gets a finite float, or def when missing or not a finite float */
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
