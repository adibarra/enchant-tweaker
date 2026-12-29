package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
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
    value = ExperienceOrb.class)
public abstract class BetterMendingMixin {

    @Shadow
    protected abstract int repairPlayerItems(ServerPlayer player, int amount);

    @Inject(
        method = "repairPlayerItems(Lnet/minecraft/server/level/ServerPlayer;I)I",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$betterMending$modifyRepairPlayerGears(ServerPlayer player, int amount,
        CallbackInfoReturnable<Integer> cir) {
        if (!ETConfig.enabled("better_mending"))
            return;
        ItemStack repairItem = enchanttweaker$findDamagedMendingItem(player.getInventory());
        if (repairItem == null) {
            cir.setReturnValue(amount);
            return;
        }

        int repairable = EnchantmentHelper.modifyDurabilityToRepairFromXp(player.level(), repairItem, amount);
        int repaired = Math.min(repairable, repairItem.getDamageValue());
        if (repaired <= 0) {
            cir.setReturnValue(0);
            return;
        }
        repairItem.setDamageValue(repairItem.getDamageValue() - repaired);
        int left = amount - MendingCost.of(repairItem, repaired, repaired * amount / repairable);
        cir.setReturnValue(left > 0 ? this.repairPlayerItems(player, left) : 0);
    }

    /** picks a random damaged mending item from the first tier that has one */
    @Unique
    private static @Nullable ItemStack enchanttweaker$findDamagedMendingItem(Inventory inventory) {
        ItemStack mainHand = inventory.getSelectedItem();
        if (enchanttweaker$needsMending(mainHand))
            return mainHand;
        int hotbar = Inventory.getSelectionSize();
        int offHand = Inventory.SLOT_OFFHAND;
        ItemStack selected = enchanttweaker$pickRandom(inventory, offHand, offHand + 1);
        if (selected == null)
            selected = enchanttweaker$pickRandom(inventory, Inventory.INVENTORY_SIZE, offHand);
        if (selected == null)
            selected = enchanttweaker$pickRandom(inventory, 0, hotbar);
        if (selected == null)
            selected = enchanttweaker$pickRandom(inventory, hotbar, Inventory.INVENTORY_SIZE);
        return selected;
    }

    /**
     * reservoir-samples one matching stack from slots start inclusive to end
     * exclusive
     */
    @Unique
    private static @Nullable ItemStack enchanttweaker$pickRandom(Inventory inventory, int start, int end) {
        ItemStack selected = null;
        int matches = 0;
        for (int slot = start; slot < end; slot++) {
            ItemStack stack = inventory.getItem(slot);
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
