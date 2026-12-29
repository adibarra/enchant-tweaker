package com.adibarra.clienttest;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.BlockHitResult;

/**
 * uses a placed anvil and grindstone as a survival player with real clicks,
 * checking the cost the screen draws and what taking the result does
 */
final class MenuChecks {
    private static final int LEVELS = 100;
    private static final int OUTPUT = 2;
    private static final int HOTBAR = 30;

    private final Minecraft client;
    private final Script script;
    private final Input input;
    private final Consumer<String> console;

    /** check menus in a world whose server runs the console's commands */
    MenuChecks(Minecraft client, Script script, Input input, Consumer<String> console) {
        this.client = client;
        this.script = script;
        this.input = input;
        this.console = console;
    }

    /** queue every menu check and put the player and settings back */
    void plan(String where) {
        script.section(where + " menus");
        script.step("resize to wide", 20, () -> Layout.WIDE.apply(client));
        anvil();
        grindstone();
        run("et config reset not_too_expensive", "et config reset grindstone_disenchant",
            "et config reset grindstone_disenchant_cost", "clear @a", "gamemode creative @a");
        script.until("wait for creative mode", 1, () -> client.player.hasInfiniteMaterials());
    }

    private void anvil() {
        String sword = "diamond_sword[enchantments={\"minecraft:sharpness\":1},repair_cost=60]";
        String book = "enchanted_book[stored_enchantments={\"minecraft:unbreaking\":1}]";
        String expensive = Component.translatable("container.repair.expensive").getString();
        run("et config not_too_expensive false");
        open("anvil", sword, book);
        script.step("read the vanilla anvil", 1, () -> {
            script.check("the anvil says Too Expensive while the setting is off",
                Input.shown.contains(expensive) && !output().hasItem(), evidence());
            script.shot("anvil-vanilla");
        });
        close();
        run("et config not_too_expensive true");
        open("anvil", sword, book);
        int[] cost = {0};
        script.step("read the anvil", 1, () -> {
            cost[0] = shownNumber("container.repair.cost");
            script.check("the anvil shows its cost while the setting is on",
                cost[0] >= 60 && !Input.shown.contains(expensive), evidence());
            script.shot("anvil-cost");
        });
        take();
        script.step("check the taken sword", 1, () -> {
            ItemStack taken = client.player.containerMenu.getCarried();
            script.check("the anvil gives the sword for the cost it showed",
                taken.is(Items.DIAMOND_SWORD)
                    && EnchantmentHelper.getItemEnchantmentLevel(ItemChecks.entry(Enchantments.UNBREAKING), taken) == 1
                    && client.player.experienceLevel == LEVELS - cost[0],
                "took " + taken + " cost " + cost[0] + " levels left " + client.player.experienceLevel);
        });
        close();
    }

    private void grindstone() {
        run("et config grindstone_disenchant true", "et config grindstone_disenchant_cost 3");
        open("grindstone", "diamond_sword[enchantments={\"minecraft:sharpness\":2,\"minecraft:unbreaking\":1}]",
            "book");
        script.step("read the grindstone", 1, () -> {
            script.check("the grindstone shows the level cost",
                shownNumber("container.enchanttweaker.level_cost") == 6 && output().hasItem(), evidence());
            script.shot("grindstone-cost");
        });
        take();
        script.step("check the taken book", 1, () -> {
            ItemStack taken = client.player.containerMenu.getCarried();
            boolean kept = client.player.getInventory()
                .contains(stack -> stack.is(Items.DIAMOND_SWORD) && !stack.isEnchanted());
            script.check("the grindstone gives the book, keeps the sword and charges the levels",
                ItemChecks.bookLevels(List.of(taken), Enchantments.SHARPNESS).contains(2) && kept
                    && client.player.experienceLevel == LEVELS - 6,
                "took " + taken + " kept sword " + kept + " levels left " + client.player.experienceLevel);
        });
        close();
    }

    private void run(String... commands) {
        script.step("run " + List.of(commands), 10, () -> List.of(commands).forEach(console));
    }

    /** right click a fresh block and put both items in with the mouse */
    private void open(String block, String first, String second) {
        run("gamemode survival @a", "clear @a", "experience set @a " + LEVELS + " levels",
            "execute at @a run setblock ~1 ~-1 ~ stone", "execute at @a run setblock ~1 ~ ~ air",
            "execute at @a run setblock ~1 ~ ~ " + block, "item replace entity @a hotbar.0 with " + first,
            "item replace entity @a hotbar.1 with " + second);
        script.until("wait for the items", 5,
            () -> !client.player.hasInfiniteMaterials() && client.player.experienceLevel == LEVELS
                && !client.player.getInventory().getItem(0).isEmpty()
                && !client.player.getInventory().getItem(1).isEmpty());
        script.step("use the " + block, 1, () -> {
            BlockPos pos = client.player.blockPosition().east();
            client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter(), Direction.WEST, pos, false));
        });
        script.until("wait for the " + block + " screen", 5, () -> client.screen instanceof AbstractContainerScreen<?>);
        for (int slot = 0; slot < 2; slot++) {
            int target = slot;
            script.step("pick up item " + slot, 3, () -> click(HOTBAR + target));
            script.step("put down item " + slot, 10, () -> click(target));
        }
    }

    private void take() {
        script.step("take the result", 20, () -> click(OUTPUT));
    }

    private void close() {
        script.step("close the menu", 5, () -> client.player.closeContainer());
    }

    private Slot output() {
        return client.player.containerMenu.getSlot(OUTPUT);
    }

    private void click(int index) {
        Slot slot = client.player.containerMenu.getSlot(index);
        input.click((client.screen.width - 176) / 2 + slot.x + 8, (client.screen.height - 166) / 2 + slot.y + 8);
    }

    /** the number drawn with a translated label, or -1 when it isn't drawn */
    private static int shownNumber(String key) {
        String label = Component.translatable(key, "").getString();
        return Input.shown.stream().filter(text -> text.startsWith(label))
            .mapToInt(text -> Integer.parseInt(text.substring(label.length()))).findFirst().orElse(-1);
    }

    private String evidence() {
        List<String> drawn = Input.shown.stream().filter(text -> !text.startsWith("[")).toList();
        return "drawn " + drawn + " output " + output().getItem();
    }
}
