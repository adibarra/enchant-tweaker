package com.adibarra.enchanttweaker;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * reapplies enchantment attributes of worn items, which the game otherwise only
 * does when an item changes
 */
public final class EnforcedAttributes {
    private static volatile long tagReloads;

    private EnforcedAttributes() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
    }

    /** marks the disabled enchantments tag as possibly changed */
    public static void tagsReloaded() {
        tagReloads++;
    }

    /** a counter that changes whenever enforced levels may have changed */
    public static long revision() {
        return ETConfig.gameplayRevision() + tagReloads;
    }

    /** takes off what an item's stored enchantments added in a slot */
    public static void remove(LivingEntity entity, EquipmentSlot slot, ItemStack stack) {
        EnchantedItemInUse context = new EnchantedItemInUse(stack, slot, entity);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : stack
            .getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
            Enchantment enchantment = entry.getKey().value();
            int level = entry.getIntValue();
            if (!enchantment.matchingSlot(slot))
                continue;
            enchantment.getEffects(EnchantmentEffectComponents.ATTRIBUTES).forEach(effect -> {
                AttributeInstance attribute = entity.getAttribute(effect.attribute());
                if (attribute != null)
                    attribute.removeModifier(effect.getModifier(level, slot).id());
            });
            enchantment.stopLocationBasedEffects(level, context, entity);
        }
    }

    /** adds what an item's enchantments give in a slot at their enforced levels */
    public static void add(ServerLevel world, LivingEntity entity, EquipmentSlot slot, ItemStack stack) {
        EnchantmentHelper.forEachModifier(stack, slot, (type, modifier) -> {
            AttributeInstance attribute = entity.getAttribute(type);
            if (attribute != null)
                attribute.addOrUpdateTransientModifier(modifier);
        });
        EnchantmentHelper.runLocationChangedEffects(world, stack, entity, slot);
    }
}
