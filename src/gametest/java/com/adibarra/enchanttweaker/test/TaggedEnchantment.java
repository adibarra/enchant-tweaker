package com.adibarra.enchanttweaker.test;

import net.fabricmc.api.ModInitializer;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;

/** registers the enchantment that the test datapack's tag disables */
public class TaggedEnchantment implements ModInitializer {
    static final Enchantment TAGGED = Registry.register(Registries.ENCHANTMENT,
        new Identifier("enchanttweaker", "tagged"), new Enchantment(Enchantment.properties(ItemTags.MACE_ENCHANTABLE, 5,
            5, Enchantment.leveledCost(5, 8), Enchantment.leveledCost(25, 8), 2, EquipmentSlot.MAINHAND)));

    @Override
    public void onInitialize() {
    }
}
