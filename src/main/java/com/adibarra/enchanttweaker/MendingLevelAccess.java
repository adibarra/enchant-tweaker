package com.adibarra.enchanttweaker;

/**
 * lets better mending tell more mending which item level an orb is repairing
 */
public interface MendingLevelAccess {
    /** records the mending level used for the next repair cost */
    void enchanttweaker$setMendingLevel(int level);
}
