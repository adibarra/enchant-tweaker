package com.adibarra.enchanttweaker;

/** stores the flame level captured when a projectile is created */
public interface FlameLevelAccess {
    /** gets the captured flame level, 0 when none was captured */
    int enchanttweaker$getFlameLevel();

    /** records the flame level of the weapon that fired this projectile */
    void enchanttweaker$setFlameLevel(int level);
}
