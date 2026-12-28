package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.MendingCost;
import com.adibarra.utils.ADUtils;

/**
 * @description lets mending effect activate on any item in the inventory
 *              priority order: main-hand -> off-hand -> armor -> hotbar ->
 *              inventory
 * @environment server
 */
@Mixin(
    value = ExperienceOrbEntity.class)
public abstract class BetterMendingMixin {

    @Shadow
    protected abstract int repairPlayerGears(ServerPlayerEntity player, int amount);

    @Inject(
        method = "repairPlayerGears(Lnet/minecraft/server/network/ServerPlayerEntity;I)I",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$betterMending$modifyRepairPlayerGears(ServerPlayerEntity player, int amount,
        CallbackInfoReturnable<Integer> cir) {
        if (!ETConfig.enabled("better_mending"))
            return;
        ItemStack repairItem = enchanttweaker$findDamagedMendingItem(player.getInventory());
        if (repairItem == null) {
            cir.setReturnValue(amount);
            return;
        }

        int repairable = EnchantmentHelper.getRepairWithExperience(player.getEntityWorld(), repairItem, amount);
        int repaired = Math.min(repairable, repairItem.getDamage());
        if (repaired <= 0) {
            cir.setReturnValue(0);
            return;
        }
        repairItem.setDamage(repairItem.getDamage() - repaired);
        int left = amount - MendingCost.of(repairItem, repaired, repaired * amount / repairable);
        cir.setReturnValue(left > 0 ? this.repairPlayerGears(player, left) : 0);
    }

    /** picks a random damaged mending item from the first tier that has one */
    @Unique
    private static @Nullable ItemStack enchanttweaker$findDamagedMendingItem(PlayerInventory inventory) {
        ItemStack mainHand = inventory.getSelectedStack();
        if (enchanttweaker$needsMending(mainHand))
            return mainHand;
        int hotbar = PlayerInventory.getHotbarSize();
        int offHand = PlayerInventory.OFF_HAND_SLOT;
        ItemStack selected = enchanttweaker$pickRandom(inventory, offHand, offHand + 1);
        if (selected == null)
            selected = enchanttweaker$pickRandom(inventory, PlayerInventory.MAIN_SIZE, offHand);
        if (selected == null)
            selected = enchanttweaker$pickRandom(inventory, 0, hotbar);
        if (selected == null)
            selected = enchanttweaker$pickRandom(inventory, hotbar, PlayerInventory.MAIN_SIZE);
        return selected;
    }

    /**
     * reservoir-samples one matching stack from slots start inclusive to end
     * exclusive
     */
    @Unique
    private static @Nullable ItemStack enchanttweaker$pickRandom(PlayerInventory inventory, int start, int end) {
        ItemStack selected = null;
        int matches = 0;
        for (int slot = start; slot < end; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (enchanttweaker$needsMending(stack) && ThreadLocalRandom.current().nextInt(++matches) == 0)
                selected = stack;
        }
        return selected;
    }

    @Unique
    private static boolean enchanttweaker$needsMending(ItemStack stack) {
        return stack.isDamaged() && ADUtils.level(Enchantments.MENDING, stack) > 0;
    }
}
