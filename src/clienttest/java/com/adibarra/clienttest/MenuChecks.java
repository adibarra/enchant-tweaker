package com.adibarra.clienttest;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * uses a placed anvil and grindstone as a survival player with real clicks,
 * checking the cost the screen draws and what taking the result does
 */
final class MenuChecks {
    private static final int LEVELS = 100;
    private static final int OUTPUT = 2;
    private static final int HOTBAR = 30;

    private final MinecraftClient client;
    private final Script script;
    private final Input input;
    private final Consumer<String> console;

    /** check menus in a world whose server runs the console's commands */
    MenuChecks(MinecraftClient client, Script script, Input input, Consumer<String> console) {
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
        script.until("wait for creative mode", 1, () -> client.player.isInCreativeMode());
    }

    private void anvil() {
        String sword = "diamond_sword[enchantments={\"minecraft:sharpness\":1},repair_cost=60]";
        String book = "enchanted_book[stored_enchantments={\"minecraft:unbreaking\":1}]";
        String expensive = Text.translatable("container.repair.expensive").getString();
        run("et config not_too_expensive false");
        open("anvil", sword, book);
        script.step("read the vanilla anvil", 1, () -> {
            script.check("the anvil says Too Expensive while the setting is off",
                Input.shown.contains(expensive) && !output().hasStack(), evidence());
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
            ItemStack taken = client.player.currentScreenHandler.getCursorStack();
            script.check("the anvil gives the sword for the cost it showed",
                taken.isOf(Items.DIAMOND_SWORD)
                    && EnchantmentHelper.getLevel(ItemChecks.entry(Enchantments.UNBREAKING), taken) == 1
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
                shownNumber("container.enchanttweaker.level_cost") == 6 && output().hasStack(), evidence());
            script.shot("grindstone-cost");
        });
        take();
        script.step("check the taken book", 1, () -> {
            ItemStack taken = client.player.currentScreenHandler.getCursorStack();
            boolean kept = client.player.getInventory()
                .contains(stack -> stack.isOf(Items.DIAMOND_SWORD) && !stack.hasEnchantments());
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
            () -> !client.player.isInCreativeMode() && client.player.experienceLevel == LEVELS
                && !client.player.getInventory().getStack(0).isEmpty()
                && !client.player.getInventory().getStack(1).isEmpty());
        script.step("use the " + block, 1, () -> {
            BlockPos pos = client.player.getBlockPos().east();
            client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND,
                new BlockHitResult(pos.toCenterPos(), Direction.WEST, pos, false));
        });
        script.until("wait for the " + block + " screen", 5, () -> client.currentScreen instanceof HandledScreen<?>);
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
        script.step("close the menu", 5, () -> client.player.closeHandledScreen());
    }

    private Slot output() {
        return client.player.currentScreenHandler.getSlot(OUTPUT);
    }

    private void click(int index) {
        Slot slot = client.player.currentScreenHandler.getSlot(index);
        input.click((client.currentScreen.width - 176) / 2 + slot.x + 8,
            (client.currentScreen.height - 166) / 2 + slot.y + 8);
    }

    /** the number drawn with a translated label, or -1 when it isn't drawn */
    private static int shownNumber(String key) {
        String label = Text.translatable(key, "").getString();
        return Input.shown.stream().filter(text -> text.startsWith(label))
            .mapToInt(text -> Integer.parseInt(text.substring(label.length()))).findFirst().orElse(-1);
    }

    private String evidence() {
        List<String> drawn = Input.shown.stream().filter(text -> !text.startsWith("[")).toList();
        return "drawn " + drawn + " output " + output().getStack();
    }
}
