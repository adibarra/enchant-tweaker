package com.adibarra.enchanttweaker;

/** tells weather checks when rain should count as thunder for channeling */
public final class ChannelingWeather {
    private static final ThreadLocal<Boolean> RAIN_COUNTS = ThreadLocal.withInitial(() -> false);

    private ChannelingWeather() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
    }

    /** runs an effect whose thunder checks also pass in rain */
    public static void withRain(Runnable effect) {
        RAIN_COUNTS.set(true);
        try {
            effect.run();
        } finally {
            RAIN_COUNTS.set(false);
        }
    }

    /** whether the running effect accepts rain */
    public static boolean rainCounts() {
        return RAIN_COUNTS.get();
    }
}
