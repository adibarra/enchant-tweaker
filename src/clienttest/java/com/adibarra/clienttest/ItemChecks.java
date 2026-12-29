package com.adibarra.clienttest;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.lwjgl.glfw.GLFW;

import com.adibarra.clienttest.mixin.CreativeInventoryScreenInvoker;
import com.adibarra.enchanttweaker.ETConfig;

/**
 * checks item tooltips, creative search tab books and recipe viewers before and
 * after the sharpness cap changes and mending is disabled mid session
 */
final class ItemChecks {
    private static final String CAP = "sharpness";

    private final Minecraft client;
    private final Script script;
    private final Input input;
    private final ConfigScreenDriver config;

    /** check items with the shared input and screen driver */
    ItemChecks(Minecraft client, Script script, Input input, ConfigScreenDriver config) {
        this.client = client;
        this.script = script;
        this.input = input;
        this.config = config;
    }

    /** an enchantment as the open world has it */
    static Holder<Enchantment> entry(ResourceKey<Enchantment> enchantment) {
        return Minecraft.getInstance().level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(enchantment);
    }

    /** the stored book levels of an enchantment among some stacks */
    static Set<Integer> bookLevels(Collection<ItemStack> stacks, ResourceKey<Enchantment> enchantment) {
        return stacks.stream().filter(stack -> stack.is(Items.ENCHANTED_BOOK))
            .map(stack -> stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY)
                .getLevel(entry(enchantment)))
            .filter(level -> level > 0).collect(Collectors.toCollection(TreeSet::new));
    }

    /** queue every item check */
    void plan() {
        script.section("items");
        script.step("resize to wide", 20, () -> Layout.WIDE.apply(client));
        creative("sharpness", Enchantments.SHARPNESS, 5);
        creative("mending", Enchantments.MENDING, 1);
        tooltip(Enchantments.SHARPNESS, 7, "Sharpness VII / V");
        raiseCap();
        tooltip(Enchantments.SHARPNESS, 7, "Sharpness VII / X");
        creative("sharpness", Enchantments.SHARPNESS, 10);
        RecipeViewers.plan(script, 10);
        script.step("disable mending", 4, () -> {
            Map<String, String> updates = Map.of("disable_enchantments_enabled", "true", "disable_enchantments",
                "minecraft:mending");
            script.check("mending can be disabled", ETConfig.apply(updates, client.getSingleplayerServer()),
                "updates " + updates);
        });
        tooltip(Enchantments.MENDING, 1, "Mending I (unobtainable)");
        creative("mending", Enchantments.MENDING, 0);
    }

    /** queue searching the creative inventory for books up to a level */
    void creative(String query, ResourceKey<Enchantment> enchantment, int max) {
        script.step("open the creative inventory", 10,
            () -> client.setScreen(new CreativeModeInventoryScreen(client.player,
                client.player.connection.enabledFeatures(), client.options.operatorItemsTab().get())));
        script.step("search for " + query, 5, () -> {
            ((CreativeInventoryScreenInvoker) client.screen).clienttest$selectTab(CreativeModeTabs.searchTab());
            input.type(query);
        });
        script.step("check " + query + " books", 1, () -> {
            CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) client.screen;
            Set<Integer> levels = bookLevels(screen.getMenu().items, enchantment);
            Set<Integer> expected = IntStream.rangeClosed(1, max).boxed().collect(Collectors.toSet());
            String name = "creative search shows " + query + " books up to level " + max;
            script.check(name, levels.equals(expected), "levels " + levels);
            script.shot("creative-" + query + "-" + max);
            client.setScreen(null);
        });
    }

    /** queue reading a sword's tooltip for an exact line */
    void tooltip(ResourceKey<Enchantment> enchantment, int level, String expected) {
        script.step("check tooltip " + expected, 1, () -> {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.enchant(entry(enchantment), level);
            List<String> lines = Screen.getTooltipFromItem(client, sword).stream().map(Component::getString).toList();
            script.check("tooltip shows '" + expected + "'", lines.contains(expected), "tooltip " + lines);
        });
    }

    private void raiseCap() {
        config.open();
        config.clickTab(ConfigScreenDriver.tabIndex("modify_max_enchantment_levels"));
        config.turnOn("capmod_enabled");
        config.reveal(CAP);
        script.step("focus the " + CAP + " slider", 2,
            () -> input.click(config.editorX(CAP) + 2, config.rowTop(CAP) + 10));
        script.until("step the " + CAP + " slider to 10", 2, () -> {
            int level = Integer.parseInt(config.value(CAP));
            if (level == 10)
                return true;
            input.key(level < 10 ? GLFW.GLFW_KEY_RIGHT : GLFW.GLFW_KEY_LEFT);
            return false;
        });
        script.step("press ctrl+s", 4, () -> input.ctrl(GLFW.GLFW_KEY_S));
        script.step("check the saved cap", 1, () -> {
            boolean saved = ConfigScreenDriver.fileHas(CAP, "10")
                && ConfigScreenDriver.fileHas("capmod_enabled", "true");
            int max = entry(Enchantments.SHARPNESS).value().getMaxLevel();
            script.check("ctrl+s saves a sharpness cap of 10", client.screen == null && saved && max == 10,
                "screen " + ConfigScreenDriver.describe(client.screen) + " file " + CAP + "="
                    + ConfigScreenDriver.fileValue(CAP) + " max level " + max);
        });
    }
}
