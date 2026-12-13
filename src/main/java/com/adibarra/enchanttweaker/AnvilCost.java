package com.adibarra.enchanttweaker;

/**
 * shared anvil cost decisions for server and client display
 */
public final class AnvilCost {

    private AnvilCost() {
    }

    public static int tooExpensiveThreshold(int vanillaThreshold) {
        if (!ETConfig.enabled("not_too_expensive"))
            return vanillaThreshold;
        int configured = ETConfig.getOrDefault("nte_max_cost", vanillaThreshold);
        return Math.clamp(configured, 0, Integer.MAX_VALUE);
    }
}
