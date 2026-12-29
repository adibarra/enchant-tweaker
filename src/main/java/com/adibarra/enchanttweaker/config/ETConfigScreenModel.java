package com.adibarra.enchanttweaker.config;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

import net.minecraft.locale.Language;

import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.ETConfigSchema.Option;
import com.adibarra.enchanttweaker.ETConfigSchema.ValueType;

/**
 * local drafts beside a read-only effective view, without any client or runtime
 * classes
 */
public final class ETConfigScreenModel {

    /** row filters offered by the config screen */
    public enum Filter {
        ALL, NON_DEFAULT, ENABLED, PENDING
    }

    /**
     * one draft change produced by a patch
     *
     * @param key
     *            the option key
     * @param before
     *            the current draft value
     * @param after
     *            the normalized value the patch sets
     */
    public record Change(String key, String before, String after) {
    }

    private final Map<String, String> savedValues = new LinkedHashMap<>();
    private final Map<String, String> pendingValues = new LinkedHashMap<>();
    private final Deque<Map<String, String>> undo = new ArrayDeque<>();
    private final Map<String, Typed> typed = new HashMap<>();
    private String lastEdited;
    private final boolean remote;
    private Map<String, String> effectiveValues;
    private List<String> keys;
    private String category = "";
    private String searchQuery = "";
    private Filter filter = Filter.ALL;

    /**
     * create a model with separate saved and effective values
     *
     * @param savedValues
     *            the values stored in the local config file
     * @param effectiveValues
     *            the values currently in effect, possibly from a server
     * @param remote
     *            whether gameplay settings come from a remote server, which makes
     *            gameplay keys read-only for the life of the model
     */
    public ETConfigScreenModel(Map<String, String> savedValues, Map<String, String> effectiveValues, boolean remote) {
        this.remote = remote;
        refresh(savedValues, effectiveValues);
    }

    /**
     * reconcile untouched drafts with the latest local file, keeping dirty fields
     * and bulk undo history. the effective view never supplies local values
     *
     * @param saved
     *            the values stored in the local config file
     * @param effective
     *            the values currently in effect
     */
    public void refresh(Map<String, String> saved, Map<String, String> effective) {
        Map<String, String> replacement = new LinkedHashMap<>(ETConfigSchema.defaults());
        replacement.replaceAll(saved::getOrDefault);
        saved.forEach((key, value) -> {
            if (ETConfigSchema.isDynamicKey(key))
                replacement.put(key, value);
        });
        LinkedHashSet<String> localKeys = new LinkedHashSet<>(pendingValues.keySet());
        localKeys.addAll(replacement.keySet());
        for (String key : localKeys) {
            String next = replacement.getOrDefault(key, ETConfigSchema.defaultOf(key));
            if (!isPending(key) || equivalent(key, value(key), next)) {
                if (replacement.containsKey(key))
                    pendingValues.put(key, next);
                else
                    pendingValues.remove(key);
            }
        }
        savedValues.clear();
        savedValues.putAll(replacement);
        effectiveValues = Map.copyOf(effective);
        rebuildKeys();
    }

    /**
     * list draft keys first, then sorted dynamic keys known only to the effective
     * view
     */
    private void rebuildKeys() {
        LinkedHashSet<String> all = new LinkedHashSet<>(pendingValues.keySet());
        effectiveValues.keySet().stream().filter(ETConfigSchema::isDynamicKey).sorted().forEach(all::add);
        keys = List.copyOf(all);
    }

    /** selected category, empty for all categories */
    public String currentCategory() {
        return category;
    }

    /** select a category, or all categories when empty */
    public void selectCategory(String category) {
        this.category = category;
    }

    /** current search text */
    public String searchQuery() {
        return searchQuery;
    }

    /** replace the search text */
    public void setSearchQuery(String query) {
        searchQuery = query;
    }

    /** current row filter */
    public Filter filter() {
        return filter;
    }

    /** replace the row filter */
    public void setFilter(Filter filter) {
        this.filter = filter;
    }

    /**
     * keys matching the selected category, every search word and the filter
     *
     * @return an immutable list in display order
     */
    public List<String> visibleKeys() {
        String[] words = searchQuery.trim().toLowerCase(Locale.ROOT).split("\\s+");
        return keys.stream()
            .filter(key -> matches(key, category, filter) && Arrays.stream(words).allMatch(searchText(key)::contains))
            .toList();
    }

    /**
     * count rows, ignoring the search text
     *
     * @param category
     *            the category id, or empty for all categories
     * @param filter
     *            the filter rows must pass
     * @return the number of matching rows
     */
    public int count(String category, Filter filter) {
        return (int) keys.stream().filter(key -> matches(key, category, filter)).count();
    }

    /** whether a key is in a category, empty meaning all, and passes a filter */
    private boolean matches(String key, String category, Filter filter) {
        if (!category.isEmpty() && !category.equals(ETConfigSchema.categoryOf(key)))
            return false;
        return switch (filter) {
            case ALL -> true;
            case NON_DEFAULT -> isNonDefault(key);
            case ENABLED -> isEnabled(key);
            case PENDING -> isPending(key);
        };
    }

    /**
     * whether gameplay settings came from a remote server when the model was
     * created
     */
    public boolean remote() {
        return remote;
    }

    /**
     * whether a key can be edited locally
     *
     * @param key
     *            the option key
     * @return true for known non-reserved keys, limited to client-local keys on a
     *         remote server
     */
    public boolean canEdit(String key) {
        return ETConfigSchema.isKnown(key) && !ETConfigSchema.isReserved(key)
            && (!remote || ETConfigSchema.isClientLocal(key));
    }

    /** local draft, deliberately does not fall back to a remote value */
    public String value(String key) {
        return pendingValues.getOrDefault(key, ETConfigSchema.defaultOf(key));
    }

    /** value stored in the local file, or the default */
    public String savedValue(String key) {
        return savedValues.getOrDefault(key, ETConfigSchema.defaultOf(key));
    }

    /** value currently in effect, or the default */
    public String effectiveValue(String key) {
        return effectiveValues.getOrDefault(key, ETConfigSchema.defaultOf(key));
    }

    /** draft value for editable keys, effective value otherwise */
    public String displayedValue(String key) {
        return canEdit(key) ? value(key) : effectiveValue(key);
    }

    /**
     * the text for a setting's text field, keeping invalid text the player is still
     * typing until the displayed value changes
     *
     * @param key
     *            a setting key
     * @return the typed text, or the displayed value
     */
    public String typedText(String key) {
        String value = displayedValue(key);
        Typed entry = typed.get(key);
        if (entry == null)
            return value;
        if (entry.draft().equals(value))
            return entry.text();
        typed.remove(key);
        return value;
    }

    /**
     * remember text typed into a setting's text field
     *
     * @param key
     *            a setting key
     * @param text
     *            the invalid text, or null once the text is valid
     */
    public void setTyped(String key, String text) {
        if (text == null)
            typed.remove(key);
        else
            typed.put(key, new Typed(displayedValue(key), text));
    }

    /** invalid text typed over a displayed value */
    private record Typed(String draft, String text) {
    }

    /** whether the draft differs from the saved value */
    public boolean isPending(String key) {
        return !equivalent(key, value(key), savedValue(key));
    }

    /** whether the displayed value differs from the default */
    public boolean isNonDefault(String key) {
        return !equivalent(key, displayedValue(key), ETConfigSchema.defaultOf(key));
    }

    /**
     * enabled filter includes active feature switches and their active parameters
     *
     * @param key
     *            the option key
     * @return whether the key is active in the effective view
     */
    public boolean isEnabled(String key) {
        Option option = ETConfigSchema.option(key);
        if (option.type() == ValueType.BOOLEAN && !booleanValue(key, effectiveValue(key)))
            return false;
        if (ETConfigSchema.isClientLocal(key) && "mod_enabled".equals(option.parentKey()))
            return true;
        if (option.parentKey() != null && !isEnabled(option.parentKey()))
            return false;
        return option.type() != ValueType.BOOLEAN || option.overriddenBy() == null || !isEnabled(option.overriddenBy());
    }

    /**
     * store a normalized draft value as one undoable edit, merging back-to-back
     * edits of the same key such as typing or dragging a slider
     *
     * @param key
     *            the option key
     * @param value
     *            the raw input
     * @return false when the key is read-only or the value is invalid
     */
    public boolean setValue(String key, String value) {
        String before = value(key);
        if (!put(key, value))
            return false;
        if (!key.equals(lastEdited) && !equivalent(key, before, value(key))) {
            undo.push(Map.of(key, before));
            lastEdited = key;
        }
        return true;
    }

    /** store a normalized draft value without recording undo history */
    private boolean put(String key, String value) {
        if (!canEdit(key))
            return false;
        String normalized = ETConfigSchema.normalizeValue(key, value);
        if (normalized == null)
            return false;
        pendingValues.put(key, equivalent(key, normalized, savedValue(key)) ? savedValue(key) : normalized);
        if (!keys.contains(key))
            rebuildKeys();
        return true;
    }

    /**
     * flip a boolean draft value
     *
     * @param key
     *            the option key
     * @return false when the key is not boolean or cannot be edited
     */
    public boolean toggle(String key) {
        return ETConfigSchema.typeOf(key) == ValueType.BOOLEAN
            && setValue(key, Boolean.toString(!booleanValue(key, value(key))));
    }

    /**
     * set the draft value of a key back to its default
     *
     * @param key
     *            the option key
     * @return false when the key cannot be edited
     */
    public boolean resetKey(String key) {
        lastEdited = null;
        boolean reset = setValue(key, ETConfigSchema.defaultOf(key));
        lastEdited = null;
        return reset;
    }

    /**
     * defaults for editable keys only, search and filters do not narrow a reset
     *
     * @param category
     *            the category to reset, or empty for all categories
     * @return an unmodifiable patch of keys to default values
     */
    public Map<String, String> resetPatch(String category) {
        Map<String, String> patch = new LinkedHashMap<>();
        for (String key : keys) {
            if (canEdit(key) && (category.isEmpty() || category.equals(ETConfigSchema.categoryOf(key))))
                patch.put(key, ETConfigSchema.defaultOf(key));
        }
        return Collections.unmodifiableMap(patch);
    }

    /**
     * whether every key in a patch is editable and every value is valid
     *
     * @param patch
     *            the keys and raw values to check
     * @return true when the whole patch can be applied
     */
    public boolean canApplyPatch(Map<String, String> patch) {
        return patch.entrySet().stream().allMatch(entry -> canEdit(entry.getKey())
            && ETConfigSchema.normalizeValue(entry.getKey(), entry.getValue()) != null);
    }

    /**
     * pure preview, no draft or undo state changes until the user confirms
     *
     * @param patch
     *            the keys and raw values to preview
     * @return the changes that differ from the current draft
     * @throws IllegalArgumentException
     *             if the patch cannot be applied
     */
    public List<Change> previewPatch(Map<String, String> patch) {
        if (!canApplyPatch(patch))
            throw new IllegalArgumentException("Patch contains an invalid or read-only setting");
        List<Change> changes = new ArrayList<>();
        patch.forEach((key, value) -> {
            String after = ETConfigSchema.normalizeValue(key, value);
            if (!equivalent(key, value(key), after))
                changes.add(new Change(key, value(key), after));
        });
        return List.copyOf(changes);
    }

    /**
     * apply a patch to the draft as one undoable bulk edit
     *
     * @param patch
     *            the keys and raw values to apply
     * @return false when the patch cannot be applied
     */
    public boolean applyPatch(Map<String, String> patch) {
        if (!canApplyPatch(patch))
            return false;
        Map<String, String> before = new LinkedHashMap<>();
        for (Change change : previewPatch(patch)) {
            before.put(change.key(), change.before());
            put(change.key(), change.after());
        }
        if (!before.isEmpty())
            undo.push(before);
        lastEdited = null;
        return true;
    }

    /** whether an edit can be undone */
    public boolean canUndo() {
        return !undo.isEmpty();
    }

    /**
     * undo the last edit or bulk edit, without discarding edits to unrelated keys
     *
     * @return false when there is nothing to undo
     */
    public boolean undo() {
        if (undo.isEmpty())
            return false;
        lastEdited = null;
        pendingValues.putAll(undo.pop());
        rebuildKeys();
        return true;
    }

    /** whether any draft value differs from its saved value */
    public boolean isDirty() {
        return pendingValues.keySet().stream().anyMatch(this::isPending);
    }

    /**
     * whether a restart-only boolean draft differs from its startup state
     *
     * @param key
     *            the option key
     * @param startupEnabled
     *            the value that was active at startup
     * @return true when saving this draft needs a restart to take effect
     */
    public boolean isRestartRequired(String key, boolean startupEnabled) {
        return ETConfigSchema.needsRestart(key, value(key), startupEnabled);
    }

    /** unmodifiable map of pending keys to their draft values */
    public Map<String, String> changes() {
        Map<String, String> changes = new LinkedHashMap<>();
        pendingValues.forEach((key, value) -> {
            if (isPending(key))
                changes.put(key, value);
        });
        return Collections.unmodifiableMap(changes);
    }

    /**
     * failed persistence retains the draft and undo history for an explicit retry
     *
     * @param persist
     *            writes the pending changes and returns whether it succeeded
     * @return true when the changes were saved or there were none
     */
    public boolean save(Predicate<Map<String, String>> persist) {
        Map<String, String> changes = changes();
        if (!changes.isEmpty() && !persist.test(changes))
            return false;
        savedValues.putAll(changes);
        undo.clear();
        lastEdited = null;
        return true;
    }

    /** whether two raw values are equal or normalize to the same value */
    private static boolean equivalent(String key, String left, String right) {
        if (Objects.equals(left, right))
            return true;
        String normalized = ETConfigSchema.normalizeValue(key, left);
        return normalized != null && normalized.equals(ETConfigSchema.normalizeValue(key, right));
    }

    /**
     * lowercase text that search words are matched against, in the current language
     */
    private static String searchText(String key) {
        Option option = ETConfigSchema.option(key);
        Language language = Language.getInstance();
        return (key + " " + key.replace('_', ' ') + " " + option.name().resolve(language::getOrDefault) + " "
            + option.description().resolve(language::getOrDefault) + " " + option.category().replace('_', ' '))
            .toLowerCase(Locale.ROOT);
    }

    /** parse a boolean after applying schema defaults to bad input */
    private static boolean booleanValue(String key, String value) {
        return Boolean.parseBoolean(ETConfigSchema.effectiveValue(key, value));
    }
}
