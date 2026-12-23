package com.adibarra.enchanttweaker;

/** shared anvil cost decisions for server and client display */
public final class AnvilCost {

    private AnvilCost() {
    }

    /**
     * gets the level cost at which the anvil refuses the operation
     *
     * @param vanillaThreshold
     *            the vanilla too expensive limit
     * @return the configured limit, or the vanilla one when the feature is off
     */
    public static int tooExpensiveThreshold(int vanillaThreshold) {
        if (!ETConfig.enabled("not_too_expensive"))
            return vanillaThreshold;
        return ETConfig.getOrDefault("nte_max_cost", vanillaThreshold);
    }
}
