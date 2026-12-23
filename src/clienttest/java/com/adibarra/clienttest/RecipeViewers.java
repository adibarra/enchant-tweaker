package com.adibarra.clienttest;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;

/**
 * checks that each installed recipe viewer lists the sharpness books the cap
 * allows. a viewer is installed by putting its jar in run/clienttest/mods
 */
final class RecipeViewers {
    private static final List<String> MODS = List.of("emi", "roughlyenoughitems", "jei");

    private RecipeViewers() {
    }

    /** queue a check per installed viewer, or a skip when there is none */
    static void plan(Script script, int max) {
        List<String> installed = MODS.stream().filter(FabricLoader.getInstance()::isModLoaded).toList();
        if (installed.isEmpty())
            script.step("look for recipe viewers", 0, () -> script.skip("recipe viewers", "none installed"));
        Set<Integer> expected = IntStream.rangeClosed(1, max).boxed().collect(Collectors.toSet());
        for (String mod : installed) {
            script.until("wait for " + mod + " to list the new books", 0, () -> levels(mod).equals(expected));
            script.step("check " + mod, 1, () -> script.check(mod + " lists sharpness books up to level " + max,
                levels(mod).equals(expected), "levels " + levels(mod)));
        }
    }

    private static Set<Integer> levels(String mod) {
        return ItemChecks.bookLevels(stacks(mod), Enchantments.SHARPNESS);
    }

    private static Collection<ItemStack> stacks(String mod) {
        return switch (mod) {
            case "emi" -> EmiIndex.stacks();
            case "roughlyenoughitems" -> ReiIndex.stacks();
            default -> JeiIndex.stacks();
        };
    }
}
