package com.adibarra.enchanttweaker.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.ETConfigSchema.Label;
import com.adibarra.enchanttweaker.ETConfigSchema.Option;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel.Filter;

class ETConfigLangTest {
    private static final Pattern PLACEHOLDER = Pattern.compile("%(?:\\d+\\$)?s");

    @Test
    void everyGeneratedScreenKeyHasEnglishText() throws IOException {
        List<String> required = new ArrayList<>(List.of("category.all.tab", "file.title", "file.intro", "file.footer",
            "tooltip.expected", "tooltip.default", "value.empty"));
        ETConfigSchema.categories().forEach(category -> {
            required.add("category." + category);
            required.add("category." + category + ".tab");
            required.add("category." + category + ".description");
        });
        for (ETConfigPreset preset : ETConfigPreset.values()) {
            required.add("preset." + preset.id() + ".name");
            required.add("preset." + preset.id() + ".description");
        }
        for (Filter filter : Filter.values()) {
            String id = filter.name().toLowerCase(Locale.ROOT);
            required.add("filter." + id);
            required.add("filter.hint." + id);
        }
        for (String key : ETConfigSchema.options().keySet()) {
            ETConfigPreview.Hint hint = ETConfigPreview.effect(key, ETConfigSchema.defaults()::get);
            if (hint != null)
                required.add("preview." + hint.id());
        }

        Set<String> lang = english().keySet();
        assertEquals(List.of(),
            required.stream().map(key -> "config.enchanttweaker." + key).filter(key -> !lang.contains(key)).toList());
    }

    @Test
    void everyOptionNameAndDescriptionHasEnglishTextWithAllArguments() throws IOException {
        Map<String, String> english = english();
        List<Option> options = new ArrayList<>(ETConfigSchema.options().values());
        options.add(ETConfigSchema.option("config_version"));
        options.add(ETConfigSchema.option("trade_example:frost"));
        options.add(ETConfigSchema.option("trade_minecraft:sharpness"));
        List<String> missing = new ArrayList<>();
        List<String> unfilled = new ArrayList<>();
        for (Option option : options) {
            for (Label label : List.of(option.name(), option.description())) {
                missingKeys(label, english.keySet(), missing);
                if (PLACEHOLDER.matcher(label.resolve(key -> english.getOrDefault(key, key))).find())
                    unfilled.add(option.key());
            }
        }
        assertEquals(List.of(), missing);
        assertEquals(List.of(), unfilled);
    }

    /** the english text of the mod merged over the game's own english text */
    static Map<String, String> english() throws IOException {
        Map<String, String> english = read("/assets/minecraft/lang/en_us.json");
        english.putAll(read("/assets/enchanttweaker/lang/en_us.json"));
        return english;
    }

    private static Map<String, String> read(String path) throws IOException {
        Map<String, String> lang = new HashMap<>();
        try (Reader reader = new InputStreamReader(
            Objects.requireNonNull(ETConfigLangTest.class.getResourceAsStream(path)), StandardCharsets.UTF_8)) {
            JsonParser.parseReader(reader).getAsJsonObject().entrySet()
                .forEach(entry -> lang.put(entry.getKey(), entry.getValue().getAsString()));
        }
        return lang;
    }

    private static void missingKeys(Label label, Set<String> lang, List<String> missing) {
        if (!lang.contains(label.key()))
            missing.add(label.key());
        for (Object argument : label.arguments()) {
            if (argument instanceof Label nested)
                missingKeys(nested, lang, missing);
        }
    }
}
