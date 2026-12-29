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
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;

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
    private EditBox search;
    private EditBox custom;
    private Button add;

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
    private record Choice(String id, Component label) {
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
    static Component summary(String key, String value) {
        if (key.equals("protection_bypass_types"))
            return Component.literal(String.join(", ", ids(value)));
        return Component.literal(ids(value).stream().map(id -> {
            ResourceKey<Enchantment> enchantment = ResourceKey.create(Registries.ENCHANTMENT,
                Identifier.parse(canonical(id)));
            return registry().get(enchantment).map(entry -> entry.value().description().getString()).orElse(id);
        }).collect(Collectors.joining(", ")));
    }

    /** vanilla enchantments for the title screen, where no world is loaded */
    private static final class Vanilla {
        static final HolderLookup<Enchantment> ENCHANTMENTS = VanillaRegistries.createLookup()
            .lookupOrThrow(Registries.ENCHANTMENT);
    }

    /** the enchantments of the current world, or the vanilla ones without one */
    private static HolderLookup<Enchantment> registry() {
        ClientLevel world = Minecraft.getInstance().level;
        return world == null ? Vanilla.ENCHANTMENTS : world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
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
        return registry().listElements()
            .map(entry -> new Choice(entry.key().identifier().toString(),
                Component.empty().append(entry.value().description()).append("  ")
                    .append(items(entry.value().getSupportedItems()).withStyle(ChatFormatting.GRAY))))
            .sorted(Comparator.comparing(choice -> choice.label().getString())).toList();
    }

    /**
     * what an enchantment goes on, from its item tag, with a readable fallback for
     * modded tags and the item names when there is no tag
     */
    private static MutableComponent items(HolderSet<Item> items) {
        return items.unwrapKey().map(tag -> {
            String path = tag.location().getPath().replace("enchantable/", "");
            return Component.translatableWithFallback("enchanttweaker.items." + path, path.replace('_', ' '));
        }).orElseGet(() -> Component
            .literal(items.stream().map(item -> Component.translatable(item.value().getDescriptionId()).getString())
                .collect(Collectors.joining(", "))));
    }

    /** vanilla damage types, built once from the bundled registries */
    private static List<Choice> damageTypes() {
        if (damageTypes == null) {
            damageTypes = VanillaRegistries.createLookup().lookupOrThrow(Registries.DAMAGE_TYPE).listElementIds()
                .map(ResourceKey::identifier)
                .map(id -> new Choice(id.toString(), Component.literal(shortId(id.toString()))))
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
        search = addRenderableWidget(new EditBox(font, left, 22, contentWidth, 20, uiText("list.search")));
        search.setHint(uiText("list.search").withStyle(ChatFormatting.DARK_GRAY));
        search.setResponder(query -> refreshRows());
        list = addRenderableWidget(new IdList(left, 46, contentWidth, Math.max(24, height - 106)));
        custom = addRenderableWidget(
            new EditBox(font, left, height - 54, contentWidth - 64, 20, uiText("list.add.hint")));
        custom.setHint(uiText("list.add.placeholder").withStyle(ChatFormatting.DARK_GRAY));
        custom.setResponder(text -> add.active = validCustom(text));
        add = addRenderableWidget(Button.builder(uiText("list.add"), button -> addCustom())
            .bounds(left + contentWidth - 60, height - 54, 60, 20).tooltip(Tooltip.create(uiText("list.add.hint")))
            .build());
        add.active = false;
        int half = (contentWidth - 4) / 2;
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
            .bounds(left, height - 28, half, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> done())
            .bounds(left + half + 4, height - 28, half, 20).build());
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
        if (!validCustom(custom.getValue()))
            return;
        selected.add(canonical(custom.getValue().trim()));
        custom.setValue("");
        refreshRows();
    }

    /**
     * selected IDs without a registry entry first, then every choice, filtered by
     * the search
     */
    private void refreshRows() {
        String query = search.getValue().trim().toLowerCase(Locale.ROOT);
        Set<String> known = new LinkedHashSet<>();
        choices.forEach(choice -> known.add(choice.id()));
        Stream<Choice> unknown = selected.stream().filter(id -> !known.contains(id))
            .map(id -> new Choice(id, Component.literal(id)));
        list.setRows(
            Stream.concat(unknown, choices.stream()).filter(choice -> query.isEmpty() || choice.id().contains(query)
                || choice.label().getString().toLowerCase(Locale.ROOT).contains(query)).map(Row::new).toList());
    }

    /** store the selection in the draft and return */
    private void done() {
        root.model.setValue(key, String.join(",", selected.stream().map(ETConfigListScreen::shortId).toList()));
        root.requestRefresh();
        minecraft.setScreen(root);
    }

    /** return without changing the draft */
    @Override
    public void onClose() {
        minecraft.setScreen(root);
    }

    /** draw the title */
    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        context.centeredText(font, title, width / 2, 8, 0xFFFFFFFF);
    }

    /** scrolling list of checkboxes */
    private final class IdList extends ContainerObjectSelectionList<Row> {
        /** create an empty list */
        IdList(int x, int y, int width, int height) {
            super(ETConfigListScreen.this.minecraft, width, height, y, 22);
            setX(x);
        }

        /** replace all rows */
        void setRows(List<Row> rows) {
            setFocused((GuiEventListener) null);
            replaceEntries(rows);
            setScrollAmount(scrollAmount());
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
        protected int scrollBarX() {
            return getRight() - 6;
        }
    }

    /** one checkbox for an ID */
    private final class Row extends ContainerObjectSelectionList.Entry<Row> {
        private final Checkbox checkbox;
        private final String id;

        /** checked when the ID is selected */
        Row(Choice choice) {
            String shown = shortId(choice.id());
            id = shown.equals(choice.label().getString()) ? "" : shown;
            checkbox = Checkbox.builder(choice.label(), font).selected(selected.contains(choice.id()))
                .onValueChange((box, checked) -> {
                    if (checked)
                        selected.add(choice.id());
                    else
                        selected.remove(choice.id());
                }).build();
        }

        /** position and draw the checkbox */
        @Override
        public void extractContent(GuiGraphicsExtractor context, int mouseX, int mouseY, boolean hovered, float delta) {
            int x = getX();
            int y = getContentY();
            int rowWidth = getWidth();
            checkbox.setPosition(x, y);
            checkbox.extractRenderState(context, mouseX, mouseY, delta);
            context.text(font, id, x + rowWidth - font.width(id) - 4, y + 6, 0xFF707070);
        }

        /** the checkbox */
        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(checkbox);
        }

        /** the checkbox */
        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(checkbox);
        }
    }
}
