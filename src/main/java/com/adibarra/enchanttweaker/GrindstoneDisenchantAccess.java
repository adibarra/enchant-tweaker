package com.adibarra.enchanttweaker;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;

/**
 * lets the grindstone output slot and config refresh reach the handler's
 * disenchant and curse removal state without naming the mixin class
 */
public interface GrindstoneDisenchantAccess {
    /** gets the two-slot input inventory */
    Inventory enchanttweaker$getInput();

    /** recomputes only the preview, input items remain in their slots */
    void enchanttweaker$refreshResult();

    /**
     * rejects an outdated gameplay preview before transfer, never use to cancel a
     * completed transfer
     *
     * @return false if the preview was stale and has been rebuilt
     */
    boolean enchanttweaker$canTakeResult();

    /** gets how many curses the current preview removes */
    int enchanttweaker$cursesRemoved();

    /**
     * gets the levels the current preview costs for moved enchantments and removed
     * curses, nothing in creative mode
     *
     * @param player
     *            the player who would take the result
     * @return the level cost
     */
    int enchanttweaker$levelCost(PlayerEntity player);

    /**
     * commits a taken disenchant preview by returning the stripped item when kept
     * and consuming both inputs
     *
     * @param player
     *            the player who took the book
     * @return false when the preview was a vanilla grindstone result
     */
    boolean enchanttweaker$finishDisenchant(PlayerEntity player);
}
