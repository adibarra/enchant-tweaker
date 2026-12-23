package com.adibarra.enchanttweaker;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;

/** separates a protection enchantment from the attribute it changes */
public final class ProtectionScaling {
    private ProtectionScaling() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
    }

    /**
     * the attribute value an entity would have without one enchantment
     *
     * @param entity
     *            the entity wearing the enchantment
     * @param attribute
     *            the attribute to read
     * @param enchantment
     *            the enchantment to leave out
     * @return the value from every other source
     */
    public static double valueWithout(LivingEntity entity, RegistryEntry<EntityAttribute> attribute,
        RegistryKey<Enchantment> enchantment) {
        EntityAttributeInstance current = entity.getAttributeInstance(attribute);
        EntityAttributeInstance others = new EntityAttributeInstance(attribute, instance -> {
        });
        others.setBaseValue(current.getBaseValue());
        String prefix = "enchantment." + enchantment.getValue().getPath() + "/";
        for (EntityAttributeModifier modifier : current.getModifiers()) {
            if (!modifier.id().getPath().startsWith(prefix))
                others.addTemporaryModifier(modifier);
        }
        return others.getValue();
    }
}
