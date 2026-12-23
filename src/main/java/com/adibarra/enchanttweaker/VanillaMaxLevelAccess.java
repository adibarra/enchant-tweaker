package com.adibarra.enchanttweaker;

/**
 * reads an enchantment's own maximum level, before any raised or lowered cap
 */
public interface VanillaMaxLevelAccess {
    /** gets the maximum level the enchantment was registered with */
    int enchanttweaker$getVanillaMaxLevel();
}
