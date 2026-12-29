package com.adibarra.enchanttweaker;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

import com.adibarra.utils.ADUtils;

/** the experience mending spends on a repair */
public final class MendingCost {
    private MendingCost() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
    }

    /**
     * the experience a repair uses up, scaled by the mending level when more
     * mending is on
     *
     * @param stack
     *            the repaired item
     * @param repaired
     *            the durability that was restored
     * @param orig
     *            the cost without more mending
     * @return the experience to take from the orb
     */
    public static int of(ItemStack stack, int repaired, int orig) {
        int level = ADUtils.level(Enchantments.MENDING, stack);
        if (level == 0 || !ETConfig.enabled("more_mending"))
            return orig;
        double step = ETConfig.getOrDefault("more_mending_step", 0.05);
        double floor = ETConfig.getOrDefault("more_mending_floor", 0.1);
        double scaledCost = repaired * Math.clamp(0.6 - step * level, floor, 0.6);
        double nearestInteger = Math.rint(scaledCost);
        if (Math.abs(scaledCost - nearestInteger) <= Math.ulp(scaledCost) * 4)
            scaledCost = nearestInteger;
        return (int) Math.floor(scaledCost);
    }
}
