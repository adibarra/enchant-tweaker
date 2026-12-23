package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.MendingLevelAccess;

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
    protected abstract int getMendingRepairAmount(int i);

    @Shadow
    protected abstract int getMendingRepairCost(int i);

    @Shadow
    protected abstract int repairPlayerGears(PlayerEntity player, int amount);

    @Inject(
        method = "repairPlayerGears(Lnet/minecraft/entity/player/PlayerEntity;I)I",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$betterMending$modifyRepairPlayerGears(PlayerEntity player, int amount,
        CallbackInfoReturnable<Integer> cir) {
        if (!ETConfig.enabled("better_mending"))
            return;
        ItemStack repairItem = enchanttweaker$findDamagedMendingItem(player.getInventory());
        if (repairItem == null) {
            cir.setReturnValue(amount);
            return;
        }

        int repaired = Math.min(this.getMendingRepairAmount(amount), repairItem.getDamage());
        repairItem.setDamage(repairItem.getDamage() - repaired);
        ((MendingLevelAccess) this)
            .enchanttweaker$setMendingLevel(EnchantmentHelper.getLevel(Enchantments.MENDING, repairItem));
        int experience = amount - this.getMendingRepairCost(repaired);
        cir.setReturnValue(experience > 0 ? this.repairPlayerGears(player, experience) : 0);
    }

    /** picks a random damaged mending item from the first tier that has one */
    @Unique
    private static @Nullable ItemStack enchanttweaker$findDamagedMendingItem(PlayerInventory inventory) {
        ItemStack mainHand = inventory.getMainHandStack();
        if (enchanttweaker$needsMending(mainHand))
            return mainHand;
        int hotbar = PlayerInventory.getHotbarSize();
        ItemStack selected = enchanttweaker$pickRandom(inventory.offHand, 0, inventory.offHand.size());
        if (selected == null)
            selected = enchanttweaker$pickRandom(inventory.armor, 0, inventory.armor.size());
        if (selected == null)
            selected = enchanttweaker$pickRandom(inventory.main, 0, hotbar);
        if (selected == null)
            selected = enchanttweaker$pickRandom(inventory.main, hotbar, inventory.main.size());
        return selected;
    }

    /**
     * reservoir-samples one matching stack from slots start inclusive to end
     * exclusive
     */
    @Unique
    private static @Nullable ItemStack enchanttweaker$pickRandom(List<ItemStack> slots, int start, int end) {
        ItemStack selected = null;
        int matches = 0;
        for (int slot = start; slot < end; slot++) {
            ItemStack stack = slots.get(slot);
            if (enchanttweaker$needsMending(stack) && ThreadLocalRandom.current().nextInt(++matches) == 0)
                selected = stack;
        }
        return selected;
    }

    @Unique
    private static boolean enchanttweaker$needsMending(ItemStack stack) {
        return stack.isDamaged() && EnchantmentHelper.getLevel(Enchantments.MENDING, stack) > 0;
    }
}
