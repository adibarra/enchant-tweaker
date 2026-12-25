package com.adibarra.enchanttweaker.client;

import static com.adibarra.enchanttweaker.client.ETConfigText.optionName;
import static com.adibarra.enchanttweaker.client.ETConfigText.uiText;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CheckboxWidget;
import net.minecraft.client.gui.widget.ElementListWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.registry.BuiltinRegistries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import com.adibarra.enchanttweaker.ETConfigSchema;

/**
 * checkbox picker for enchantment and damage type ID lists, with a field for
 * unlisted IDs
 */
@Environment(EnvType.CLIENT)
final class ETConfigListScreen extends Screen {
    private static List<Choice> damageTypes;

    private final ETConfigScreen root;
    private final String key;
    private final Set<String> selected = new LinkedHashSet<>();
    private final List<Choice> choices;
    private IdList list;
    private TextFieldWidget search;
    private TextFieldWidget custom;
    private ButtonWidget add;

    /**
     * open the picker on the current draft
     *
     * @param root
     *            the config screen to return to
     * @param key
     *            a list option key
     */
    ETConfigListScreen(ETConfigScreen root, String key) {
        super(optionName(key));
        this.root = root;
        this.key = key;
        ids(root.model.value(key)).stream().map(ETConfigListScreen::canonical).forEach(selected::add);
        choices = key.equals("protection_bypass_types") ? damageTypes() : enchantments();
    }

    /** one pickable ID with its display label */
    private record Choice(String id, Text label) {
    }

    /**
     * split a raw list value
     *
     * @param value
     *            comma separated IDs
     * @return the trimmed, non-empty IDs in order
     */
    static List<String> ids(String value) {
        return Arrays.stream(value.split(",")).map(String::trim).filter(id -> !id.isEmpty()).toList();
    }

    /**
     * a list value as enchantment names where the game knows them, and as IDs
     * otherwise
     *
     * @param key
     *            a list option key
     * @param value
     *            comma separated IDs
     * @return the names joined with commas
     */
    static Text summary(String key, String value) {
        if (key.equals("protection_bypass_types"))
            return Text.literal(String.join(", ", ids(value)));
        return Text.literal(ids(value).stream().map(id -> {
            RegistryKey<Enchantment> enchantment = RegistryKey.of(RegistryKeys.ENCHANTMENT,
                Identifier.of(canonical(id)));
            return registry().getOptional(enchantment).map(entry -> entry.value().description().getString()).orElse(id);
        }).collect(Collectors.joining(", ")));
    }

    /** vanilla enchantments for the title screen, where no world is loaded */
    private static final class Vanilla {
        static final RegistryWrapper<Enchantment> ENCHANTMENTS = BuiltinRegistries.createWrapperLookup()
            .getWrapperOrThrow(RegistryKeys.ENCHANTMENT);
    }

    /** the enchantments of the current world, or the vanilla ones without one */
    private static RegistryWrapper<Enchantment> registry() {
        ClientWorld world = MinecraftClient.getInstance().world;
        return world == null
            ? Vanilla.ENCHANTMENTS
            : world.getRegistryManager().getWrapperOrThrow(RegistryKeys.ENCHANTMENT);
    }

    /** add the minecraft namespace to bare IDs */
    private static String canonical(String id) {
        return id.contains(":") ? id : "minecraft:" + id;
    }

    /** drop the minecraft namespace for a shorter saved value */
    private static String shortId(String id) {
        return id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
    }

    /**
     * the enchantments sorted by translated name, each with the items it goes on
     */
    private static List<Choice> enchantments() {
        return registry().streamEntries()
            .map(entry -> new Choice(entry.registryKey().getValue().toString(),
                Text.empty().append(entry.value().description()).append("  ")
                    .append(items(entry.value().getApplicableItems()).formatted(Formatting.GRAY))))
            .sorted(Comparator.comparing(choice -> choice.label().getString())).toList();
    }

    /**
     * what an enchantment goes on, from its item tag, with a readable fallback for
     * modded tags and the item names when there is no tag
     */
    private static MutableText items(RegistryEntryList<Item> items) {
        return items.getTagKey().map(tag -> {
            String path = tag.id().getPath().replace("enchantable/", "");
            return Text.translatableWithFallback("enchanttweaker.items." + path, path.replace('_', ' '));
        }).orElseGet(() -> Text
            .literal(items.stream().map(item -> item.value().getName().getString()).collect(Collectors.joining(", "))));
    }

    /** vanilla damage types, built once from the bundled registries */
    private static List<Choice> damageTypes() {
        if (damageTypes == null) {
            damageTypes = BuiltinRegistries.createWrapperLookup().getWrapperOrThrow(RegistryKeys.DAMAGE_TYPE)
                .streamKeys().map(RegistryKey::getValue)
                .map(id -> new Choice(id.toString(), Text.literal(shortId(id.toString()))))
                .sorted(Comparator.comparing(Choice::id)).toList();
        }
        return damageTypes;
    }

    /**
     * build the search field, the checkbox list, the custom ID field and the
     * buttons
     */
    @Override
    protected void init() {
        int contentWidth = ETConfigScreen.boundedContentWidth(width);
        int left = (width - contentWidth) / 2;
        search = addDrawableChild(new TextFieldWidget(textRenderer, left, 22, contentWidth, 20, uiText("list.search")));
        search.setPlaceholder(uiText("list.search").formatted(Formatting.DARK_GRAY));
        search.setChangedListener(query -> refreshRows());
        list = addDrawableChild(new IdList(left, 46, contentWidth, Math.max(24, height - 106)));
        custom = addDrawableChild(
            new TextFieldWidget(textRenderer, left, height - 54, contentWidth - 64, 20, uiText("list.add.hint")));
        custom.setPlaceholder(uiText("list.add.placeholder").formatted(Formatting.DARK_GRAY));
        custom.setChangedListener(text -> add.active = validCustom(text));
        add = addDrawableChild(ButtonWidget.builder(uiText("list.add"), button -> addCustom())
            .dimensions(left + contentWidth - 60, height - 54, 60, 20).tooltip(Tooltip.of(uiText("list.add.hint")))
            .build());
        add.active = false;
        int half = (contentWidth - 4) / 2;
        addDrawableChild(ButtonWidget.builder(ScreenTexts.CANCEL, button -> close())
            .dimensions(left, height - 28, half, 20).build());
        addDrawableChild(ButtonWidget.builder(ScreenTexts.DONE, button -> done())
            .dimensions(left + half + 4, height - 28, half, 20).build());
        refreshRows();
    }

    /** start in the search field */
    @Override
    protected void setInitialFocus() {
        setInitialFocus(search);
    }

    /** whether the custom field holds one valid ID */
    private boolean validCustom(String text) {
        String id = text.trim();
        return !id.isEmpty() && !id.contains(",") && ETConfigSchema.normalizeValue(key, id) != null;
    }

    /** select the typed ID and clear the field */
    private void addCustom() {
        if (!validCustom(custom.getText()))
            return;
        selected.add(canonical(custom.getText().trim()));
        custom.setText("");
        refreshRows();
    }

    /**
     * selected IDs without a registry entry first, then every choice, filtered by
     * the search
     */
    private void refreshRows() {
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        Set<String> known = new LinkedHashSet<>();
        choices.forEach(choice -> known.add(choice.id()));
        Stream<Choice> unknown = selected.stream().filter(id -> !known.contains(id))
            .map(id -> new Choice(id, Text.literal(id)));
        list.setRows(
            Stream.concat(unknown, choices.stream()).filter(choice -> query.isEmpty() || choice.id().contains(query)
                || choice.label().getString().toLowerCase(Locale.ROOT).contains(query)).map(Row::new).toList());
    }

    /** store the selection in the draft and return */
    private void done() {
        root.model.setValue(key, String.join(",", selected.stream().map(ETConfigListScreen::shortId).toList()));
        root.requestRefresh();
        client.setScreen(root);
    }

    /** return without changing the draft */
    @Override
    public void close() {
        client.setScreen(root);
    }

    /** draw the title */
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 8, 0xFFFFFF);
    }

    /** scrolling list of checkboxes */
    private final class IdList extends ElementListWidget<Row> {
        /** create an empty list */
        IdList(int x, int y, int width, int height) {
            super(ETConfigListScreen.this.client, width, height, y, 22);
            setX(x);
        }

        /** replace all rows */
        void setRows(List<Row> rows) {
            setFocused((Element) null);
            replaceEntries(rows);
            setScrollAmount(getScrollAmount());
        }

        /** list width minus room for the scrollbar */
        @Override
        public int getRowWidth() {
            return Math.max(30, getWidth() - 16);
        }

        /** small inset from the left edge */
        @Override
        public int getRowLeft() {
            return getX() + 4;
        }

        /** scrollbar along the right edge */
        @Override
        protected int getScrollbarX() {
            return getRight() - 6;
        }
    }

    /** one checkbox for an ID */
    private final class Row extends ElementListWidget.Entry<Row> {
        private final CheckboxWidget checkbox;
        private final String id;

        /** checked when the ID is selected */
        Row(Choice choice) {
            String shown = shortId(choice.id());
            id = shown.equals(choice.label().getString()) ? "" : shown;
            checkbox = CheckboxWidget.builder(choice.label(), textRenderer).checked(selected.contains(choice.id()))
                .callback((box, checked) -> {
                    if (checked)
                        selected.add(choice.id());
                    else
                        selected.remove(choice.id());
                }).build();
        }

        /** position and draw the checkbox */
        @Override
        public void render(DrawContext context, int index, int y, int x, int rowWidth, int rowHeight, int mouseX,
            int mouseY, boolean hovered, float delta) {
            checkbox.setPosition(x, y);
            checkbox.render(context, mouseX, mouseY, delta);
            context.drawTextWithShadow(textRenderer, id, x + rowWidth - textRenderer.getWidth(id) - 4, y + 6, 0x707070);
        }

        /** the checkbox */
        @Override
        public List<? extends Element> children() {
            return List.of(checkbox);
        }

        /** the checkbox */
        @Override
        public List<? extends Selectable> selectableChildren() {
            return List.of(checkbox);
        }
    }
}
