package com.adibarra.enchanttweaker.mixin.server.enhanced;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.adibarra.enchanttweaker.MendingCost;

/**
 * @description scales mending efficiency based on enchantment level
 * @environment server
 */
@Mixin(
    value = ExperienceOrbEntity.class)
public abstract class MoreMendingMixin {

    /** the experience left after the repair, the fourth int in the method */
    @ModifyVariable(
        method = "repairPlayerGears(Lnet/minecraft/server/network/ServerPlayerEntity;I)I",
        at = @At("STORE"),
        ordinal = 3)
    private int enchanttweaker$moreMending$modifyRepairCost(int left, @Local(
        argsOnly = true) int amount, @Local ItemStack stack,
        @Local(
            ordinal = 2) int repaired) {
        return amount - MendingCost.of(stack, repaired, amount - left);
    }
}
