package com.adibarra.enchanttweaker;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.enchantment.Enchantment;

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
    public static double valueWithout(LivingEntity entity, Holder<Attribute> attribute,
        ResourceKey<Enchantment> enchantment) {
        AttributeInstance current = entity.getAttribute(attribute);
        AttributeInstance others = new AttributeInstance(attribute, instance -> {
        });
        others.setBaseValue(current.getBaseValue());
        String prefix = "enchantment." + enchantment.identifier().getPath() + "/";
        for (AttributeModifier modifier : current.getModifiers()) {
            if (!modifier.id().getPath().startsWith(prefix))
                others.addTransientModifier(modifier);
        }
        return others.getValue();
    }
}
