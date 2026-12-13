package com.adibarra.enchanttweaker.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel.Filter;

class ETConfigLangTest {

    @Test
    void everyGeneratedScreenKeyHasEnglishText() throws IOException {
        List<String> required = new ArrayList<>();
        required.add("category.all.tab");
        ETConfigSchema.categories().forEach(category -> {
            required.add("category." + category);
            required.add("category." + category + ".tab");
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

        Set<String> lang;
        try (Reader reader = new InputStreamReader(
            Objects.requireNonNull(getClass().getResourceAsStream("/assets/enchanttweaker/lang/en_us.json")),
            StandardCharsets.UTF_8)) {
            lang = JsonParser.parseReader(reader).getAsJsonObject().keySet();
        }
        assertEquals(List.of(),
            required.stream().map(key -> "config.enchanttweaker." + key).filter(key -> !lang.contains(key)).toList());
    }
}
