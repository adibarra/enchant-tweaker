package com.adibarra.enchanttweaker.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.ETConfigSchema.Label;
import com.adibarra.enchanttweaker.ETConfigSchema.Option;
import com.adibarra.enchanttweaker.ETConfigSchema.ValueType;

/**
 * renders the bundled enchant-tweaker.properties from the schema and the
 * english lang text and compares it with the committed file. to rewrite the
 * committed file, run the test with the ET_WRITE_PROPERTIES environment
 * variable set, for example ET_WRITE_PROPERTIES=1 ./gradlew test --tests
 * com.adibarra.enchanttweaker.config.ETConfigPropertiesTest --rerun
 */
class ETConfigPropertiesTest {
    private static final Path FILE = Path.of("src/main/resources/assets/enchanttweaker/enchant-tweaker.properties");
    private static final String PREFIX = "config.enchanttweaker.";
    private static final String TEMPLATE = PREFIX + "template.";
    private static final String RULE = "#".repeat(100);
    private static final String SECTION = "    " + "#".repeat(80);
    private static final String OUTER = "    ###";
    private static final String INNER = OUTER + "    ##";
    private static final String BOX = OUTER + "    " + "#".repeat(40);
    private static final int WIDTH = 100;
    private static final Map<String, String> HEADINGS = Map.of("aqua_affinity", "Armor Enchantments", "binding_curse",
        "Curse Enchantments", "bane_of_arthropods", "Melee Enchantments", "channeling", "Ranged Enchantments",
        "efficiency", "Tool Enchantments");

    @Test
    void committedPropertiesMatchSchemaAndEnglishText() throws IOException {
        String expected = render(ETConfigLangTest.english());
        if (System.getenv("ET_WRITE_PROPERTIES") != null)
            Files.writeString(FILE, expected);
        assertEquals(expected, Files.readString(FILE));
    }

    /**
     * the whole file, a banner, the version, then a section for each category
     */
    private static String render(Map<String, String> english) {
        List<String> lines = new ArrayList<>(List.of(RULE, "####  " + english.get(PREFIX + "file.title")));
        lines.addAll(wrap("####    ", english.get(PREFIX + "file.intro")));
        lines.add(RULE);
        lines.add("");
        Option version = ETConfigSchema.option("config_version");
        lines.addAll(wrap(OUTER + "  ", version.description().resolve(english::get)));
        lines.add(" ".repeat(11) + version.key() + "=" + version.defaultValue());
        for (String category : ETConfigSchema.categories())
            section(lines, category, english);
        lines.add("");
        lines.add(RULE);
        lines.add("####  " + english.get(PREFIX + "file.footer"));
        lines.add(RULE);
        return String.join("\n", lines) + "\n";
    }

    /**
     * a category with one box per setting, sharing the box with its sub-settings
     */
    private static void section(List<String> lines, String category, Map<String, String> english) {
        String label = PREFIX + "category." + category;
        lines.addAll(List.of("", SECTION, OUTER + "  " + english.get(label) + ":"));
        lines.addAll(wrap(OUTER + "    ", english.get(label + ".description")));
        lines.add(OUTER);
        String owner = "";
        String group = "";
        for (String key : ETConfigSchema.keysIn(category)) {
            Option option = ETConfigSchema.option(key);
            String template = option.name().key();
            if (template.startsWith(TEMPLATE)) {
                if (!template.equals(group)) {
                    lines.add(INNER);
                    String shared = PREFIX + "file." + template.substring(TEMPLATE.length());
                    lines.add(BOX);
                    notes(lines, option, english.get(shared), english.get(shared + ".description"), english);
                }
                String heading = HEADINGS.get(key.replaceFirst("^(trade|weight)_", ""));
                if (heading != null) {
                    if (template.equals(group))
                        lines.add(INNER);
                    lines.addAll(List.of(BOX, INNER + "  " + heading + ":", INNER));
                }
            } else {
                if (!owner.isEmpty())
                    lines.add(INNER);
                if (owner.isEmpty() || !owner.equals(option.parentKey())) {
                    lines.add(BOX);
                    owner = key;
                }
                notes(lines, option, option.name().resolve(english::get), option.description().resolve(english::get),
                    english);
            }
            group = template;
            lines.add(" ".repeat(17) + key + "=" + option.defaultValue());
        }
        lines.addAll(List.of(INNER, BOX, OUTER, SECTION));
    }

    /**
     * name and description, then allowed values and default unless it is a switch
     */
    private static void notes(List<String> lines, Option option, String name, String description,
        Map<String, String> english) {
        String value = option.defaultValue();
        String indent = INNER + "    ";
        lines.add(INNER + "  " + name + ":");
        lines.addAll(wrap(indent, description));
        if (option.type() != ValueType.BOOLEAN) {
            lines.addAll(
                wrap(indent, ui("tooltip.expected", ETConfigSchema.expected(option.key())).resolve(english::get)));
            lines.addAll(
                wrap(indent, ui("tooltip.default", value.isEmpty() ? english.get(PREFIX + "value.empty") : value)
                    .resolve(english::get)));
        }
        lines.add(INNER);
    }

    private static Label ui(String key, String argument) {
        return new Label(PREFIX + key, List.of(argument));
    }

    /** greedy word wrap so each line with its prefix fits the width */
    private static List<String> wrap(String prefix, String text) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder(prefix);
        for (String word : text.split(" ")) {
            if (line.length() > prefix.length() && line.length() + 1 + word.length() > WIDTH) {
                lines.add(line.toString());
                line = new StringBuilder(prefix);
            }
            if (line.length() > prefix.length())
                line.append(' ');
            line.append(word);
        }
        lines.add(line.toString());
        return lines;
    }
}
