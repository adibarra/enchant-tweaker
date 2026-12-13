package com.adibarra.enchanttweaker;

import net.minecraft.inventory.Inventory;

/**
 * duck interface for communication between grindstone mixins avoids referencing
 * mixin class types in lvt
 */
public interface GrindstoneDisenchantAccess {
    int enchanttweaker$getBookSlot();

    Inventory enchanttweaker$getInput();

    /** recomputes only the preview, input items remain in their slots */
    void enchanttweaker$refreshResult();

    /**
     * rejects an outdated gameplay preview before transfer, never use to cancel a
     * completed transfer
     */
    boolean enchanttweaker$canTakeResult();

    /** returns the keep_item setting captured when the preview was built */
    boolean enchanttweaker$keepItem();
}
