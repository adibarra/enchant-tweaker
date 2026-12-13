package com.adibarra.enchanttweaker.mixin.server.grindstone;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.GrindstoneScreenHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.GrindstoneDisenchantAccess;

/**
 * @description extract enchantments into books using a grindstone
 * @environment server
 */
@Mixin(
    value = GrindstoneScreenHandler.class)
public abstract class GrindstoneDisenchantMixin implements GrindstoneDisenchantAccess {

    @Shadow
    @Final
    private Inventory result;

    @Shadow
    @Final
    Inventory input;

    /**
     * input slot holding the book, or -1 when not disenchanting
     */
    @Unique
    private int enchanttweaker$bookSlot = -1;

    @Unique
    private long enchanttweaker$resultRevision = -1;

    @Unique
    private boolean enchanttweaker$resultReady;

    @Unique
    private boolean enchanttweaker$keepItem;

    @Inject(
        method = "updateResult()V",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$grindstoneDisenchant$updateResult(CallbackInfo ci) {
        enchanttweaker$bookSlot = -1;
        enchanttweaker$resultRevision = ETConfig.gameplayRevision();
        if (!ETConfig.enabled("grindstone_disenchant"))
            return;

        ItemStack stack0 = input.getStack(0);
        ItemStack stack1 = input.getStack(1);

        // reject stacked inputs because grindstones process one item
        if (stack0.getCount() > 1 || stack1.getCount() > 1)
            return;

        int bookSlot = -1;
        int enchantedSlot = -1;
        if (stack0.isOf(Items.BOOK) && !stack1.isEmpty() && EnchantmentHelper.hasEnchantments(stack1)) {
            bookSlot = 0;
            enchantedSlot = 1;
        } else if (stack1.isOf(Items.BOOK) && !stack0.isEmpty() && EnchantmentHelper.hasEnchantments(stack0)) {
            bookSlot = 1;
            enchantedSlot = 0;
        }

        if (bookSlot == -1)
            return;

        ItemStack enchantedItem = input.getStack(enchantedSlot);
        ItemEnchantmentsComponent enchants = EnchantmentHelper.getEnchantments(enchantedItem);

        List<Object2IntMap.Entry<RegistryEntry<Enchantment>>> nonCurse = new ArrayList<>();
        for (Object2IntMap.Entry<RegistryEntry<Enchantment>> entry : enchants.getEnchantmentsMap()) {
            if (!entry.getKey().value().isCursed()) {
                nonCurse.add(entry);
            }
        }

        if (nonCurse.isEmpty())
            return;

        ItemStack outputBook = new ItemStack(Items.ENCHANTED_BOOK);

        if (enchantedItem.isOf(Items.ENCHANTED_BOOK) && nonCurse.size() > 1) {
            Object2IntMap.Entry<RegistryEntry<Enchantment>> picked = nonCurse.getFirst();
            outputBook.addEnchantment(picked.getKey().value(), picked.getIntValue());
        } else {
            for (Object2IntMap.Entry<RegistryEntry<Enchantment>> entry : nonCurse) {
                outputBook.addEnchantment(entry.getKey().value(), entry.getIntValue());
            }
        }

        enchanttweaker$bookSlot = bookSlot;
        enchanttweaker$keepItem = ETConfig.getOrDefault("grindstone_disenchant_keep_item", true);
        enchanttweaker$resultReady = true;
        result.setStack(0, outputBook);
        ((GrindstoneScreenHandler) (Object) this).sendContentUpdates();
        ci.cancel();
    }

    @Inject(
        method = "updateResult()V",
        at = @At("RETURN"))
    private void enchanttweaker$grindstoneDisenchant$recordResult(CallbackInfo ci) {
        enchanttweaker$resultReady = !result.getStack(0).isEmpty();
    }

    @Inject(
        method = "quickMove(Lnet/minecraft/entity/player/PlayerEntity;I)Lnet/minecraft/item/ItemStack;",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$grindstoneDisenchant$guardQuickMove(PlayerEntity player, int slot,
        CallbackInfoReturnable<ItemStack> cir) {
        if (slot == GrindstoneScreenHandler.OUTPUT_ID && !enchanttweaker$canTakeResult())
            cir.setReturnValue(ItemStack.EMPTY);
    }

    @Override
    public void enchanttweaker$refreshResult() {
        ((GrindstoneScreenHandler) (Object) this).onContentChanged(input);
    }

    @Override
    public boolean enchanttweaker$canTakeResult() {
        if (enchanttweaker$resultRevision != ETConfig.gameplayRevision()) {
            enchanttweaker$refreshResult();
            return false;
        }
        return enchanttweaker$resultReady;
    }

    @Override
    public boolean enchanttweaker$keepItem() {
        return enchanttweaker$keepItem;
    }

    /**
     * returns the book input slot, or -1 when not disenchanting
     */
    @Unique
    public int enchanttweaker$getBookSlot() {
        return enchanttweaker$bookSlot;
    }

    /** exposes the input inventory for the output slot mixin */
    @Unique
    public Inventory enchanttweaker$getInput() {
        return input;
    }
}
