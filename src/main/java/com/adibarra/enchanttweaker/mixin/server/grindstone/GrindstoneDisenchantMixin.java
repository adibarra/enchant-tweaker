package com.adibarra.enchanttweaker.mixin.server.grindstone;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.component.DataComponentTypes;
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

    @Unique
    private int enchanttweaker$bookSlot = -1;

    @Unique
    private ItemStack enchanttweaker$keptItem = ItemStack.EMPTY;

    @Unique
    private long enchanttweaker$previewRevision = -1;

    @Inject(
        method = "updateResult()V",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$grindstoneDisenchant$updateResult(CallbackInfo ci) {
        enchanttweaker$previewRevision = ETConfig.gameplayRevision();
        enchanttweaker$bookSlot = -1;
        if (!ETConfig.enabled("grindstone_disenchant"))
            return;

        ItemStack first = input.getStack(0);
        ItemStack second = input.getStack(1);
        if (first.getCount() > 1 || second.getCount() > 1)
            return;
        int bookSlot;
        if (first.isOf(Items.BOOK) && EnchantmentHelper.hasEnchantments(second))
            bookSlot = 0;
        else if (second.isOf(Items.BOOK) && EnchantmentHelper.hasEnchantments(first))
            bookSlot = 1;
        else
            return;

        ItemStack source = input.getStack(1 - bookSlot);
        boolean splitBook = source.isOf(Items.ENCHANTED_BOOK);
        ItemEnchantmentsComponent.Builder builder = new ItemEnchantmentsComponent.Builder(
            ItemEnchantmentsComponent.DEFAULT);
        for (Object2IntMap.Entry<RegistryEntry<Enchantment>> entry : EnchantmentHelper.getEnchantments(source)
            .getEnchantmentsMap()) {
            if (entry.getKey().value().isCursed())
                continue;
            builder.add(entry.getKey().value(), entry.getIntValue());
            if (splitBook)
                break;
        }
        ItemEnchantmentsComponent moved = builder.build();
        if (moved.isEmpty())
            return;

        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        EnchantmentHelper.set(book, moved);
        enchanttweaker$bookSlot = bookSlot;
        enchanttweaker$keptItem = ETConfig.getOrDefault("grindstone_disenchant_keep_item", true)
            ? enchanttweaker$strip(source, moved)
            : ItemStack.EMPTY;
        result.setStack(0, book);
        ((GrindstoneScreenHandler) (Object) this).sendContentUpdates();
        ci.cancel();
    }

    @Unique
    private static ItemStack enchanttweaker$strip(ItemStack source, ItemEnchantmentsComponent moved) {
        ItemEnchantmentsComponent.Builder builder = new ItemEnchantmentsComponent.Builder(
            EnchantmentHelper.getEnchantments(source));
        builder.remove(enchantment -> moved.getLevel(enchantment.value()) > 0);
        ItemEnchantmentsComponent remaining = builder.build();
        boolean book = source.isOf(Items.ENCHANTED_BOOK);
        if (book && remaining.isEmpty()) {
            ItemStack plain = source.copyComponentsToNewStack(Items.BOOK, source.getCount());
            plain.remove(DataComponentTypes.REPAIR_COST);
            plain.remove(DataComponentTypes.STORED_ENCHANTMENTS);
            plain.remove(DataComponentTypes.ENCHANTMENTS);
            return plain;
        }
        ItemStack kept = source.copy();
        if (!book)
            kept.remove(DataComponentTypes.REPAIR_COST);
        EnchantmentHelper.set(kept, remaining);
        return kept;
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
    public Inventory enchanttweaker$getInput() {
        return input;
    }

    @Override
    public void enchanttweaker$refreshResult() {
        ((GrindstoneScreenHandler) (Object) this).onContentChanged(input);
    }

    @Override
    public boolean enchanttweaker$canTakeResult() {
        if (enchanttweaker$previewRevision == ETConfig.gameplayRevision())
            return true;
        enchanttweaker$refreshResult();
        return false;
    }

    @Override
    public boolean enchanttweaker$finishDisenchant(PlayerEntity player) {
        int bookSlot = enchanttweaker$bookSlot;
        ItemStack kept = enchanttweaker$keptItem;
        if (bookSlot < 0)
            return false;
        if (!kept.isEmpty() && !player.getInventory().insertStack(kept))
            player.dropItem(kept, false);
        input.removeStack(bookSlot, 1);
        input.setStack(1 - bookSlot, ItemStack.EMPTY);
        return true;
    }
}
