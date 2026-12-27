package com.adibarra.enchanttweaker;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.EnchantmentEffectComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentEffectContext;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;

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
        EnchantmentEffectContext context = new EnchantmentEffectContext(stack, slot, entity);
        for (Object2IntMap.Entry<RegistryEntry<Enchantment>> entry : stack
            .getOrDefault(DataComponentTypes.ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT).getEnchantmentEntries()) {
            Enchantment enchantment = entry.getKey().value();
            int level = entry.getIntValue();
            if (!enchantment.slotMatches(slot))
                continue;
            enchantment.getEffect(EnchantmentEffectComponentTypes.ATTRIBUTES).forEach(effect -> {
                EntityAttributeInstance attribute = entity.getAttributeInstance(effect.attribute());
                if (attribute != null)
                    attribute.removeModifier(effect.createAttributeModifier(level, slot).id());
            });
            enchantment.removeLocationBasedEffects(level, context, entity);
        }
    }

    /** adds what an item's enchantments give in a slot at their enforced levels */
    public static void add(ServerWorld world, LivingEntity entity, EquipmentSlot slot, ItemStack stack) {
        EnchantmentHelper.applyAttributeModifiers(stack, slot, (type, modifier) -> {
            EntityAttributeInstance attribute = entity.getAttributeInstance(type);
            if (attribute != null)
                attribute.updateModifier(modifier);
        });
        EnchantmentHelper.applyLocationBasedEffects(world, stack, entity, slot);
    }
}
