package com.adibarra.enchanttweaker.mixin.server.grindstone;

import java.util.function.Consumer;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.registry.tag.EnchantmentTags;
import net.minecraft.screen.GrindstoneScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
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
 * @description extract enchantments into books and remove curses using a
 *              grindstone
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
    private DynamicRegistryManager enchanttweaker$registries;

    @Unique
    private int enchanttweaker$bookSlot = -1;

    @Unique
    private ItemStack enchanttweaker$keptItem = ItemStack.EMPTY;

    @Unique
    private long enchanttweaker$previewRevision = -1;

    @Unique
    private int enchanttweaker$curses;

    @Unique
    private int enchanttweaker$moved;

    @Inject(
        method = "<init>(ILnet/minecraft/entity/player/PlayerInventory;Lnet/minecraft/screen/ScreenHandlerContext;)V",
        at = @At("TAIL"))
    private void enchanttweaker$grindstoneDisenchant$rememberRegistries(int syncId, PlayerInventory inventory,
        ScreenHandlerContext context, CallbackInfo ci) {
        enchanttweaker$registries = inventory.player.getRegistryManager();
    }

    @Inject(
        method = "updateResult()V",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$grindstoneDisenchant$updateResult(CallbackInfo ci) {
        enchanttweaker$previewRevision = ETConfig.gameplayRevision();
        enchanttweaker$bookSlot = -1;
        enchanttweaker$curses = 0;
        enchanttweaker$moved = 0;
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
        ItemEnchantmentsComponent enchantments = EnchantmentHelper.getEnchantments(source);
        RegistryEntry<Enchantment> split = splitBook ? enchanttweaker$topOfTooltip(enchantments) : null;
        ItemEnchantmentsComponent.Builder builder = new ItemEnchantmentsComponent.Builder(
            ItemEnchantmentsComponent.DEFAULT);
        for (Object2IntMap.Entry<RegistryEntry<Enchantment>> entry : enchantments.getEnchantmentEntries()) {
            RegistryEntry<Enchantment> enchantment = entry.getKey();
            if (splitBook ? enchantment.equals(split) : !enchantment.isIn(EnchantmentTags.CURSE))
                builder.add(enchantment, entry.getIntValue());
        }
        ItemEnchantmentsComponent moved = builder.build();
        if (moved.isEmpty())
            return;

        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        EnchantmentHelper.set(book, moved);
        enchanttweaker$bookSlot = bookSlot;
        enchanttweaker$moved = moved.getSize();
        boolean keep = ETConfig.getOrDefault("grindstone_disenchant_keep_item", true);
        boolean removeCurses = keep && !splitBook && ETConfig.enabled("grindstone_remove_curses");
        if (removeCurses)
            enchanttweaker$curses = enchanttweaker$countCurses(source);
        enchanttweaker$keptItem = keep ? enchanttweaker$strip(source, moved, removeCurses) : ItemStack.EMPTY;
        result.setStack(0, book);
        ((GrindstoneScreenHandler) (Object) this).sendContentUpdates();
        ci.cancel();
    }

    /** the enchantment the game lists first in the tooltip */
    @Unique
    private RegistryEntry<Enchantment> enchanttweaker$topOfTooltip(ItemEnchantmentsComponent enchantments) {
        return enchanttweaker$registries.getOrThrow(RegistryKeys.ENCHANTMENT).getOptional(EnchantmentTags.TOOLTIP_ORDER)
            .stream().flatMap(RegistryEntryList::stream).filter(enchantments.getEnchantments()::contains).findFirst()
            .orElseGet(() -> enchantments.getEnchantments().iterator().next());
    }

    @Unique
    private static ItemStack enchanttweaker$strip(ItemStack source, ItemEnchantmentsComponent moved,
        boolean removeCurses) {
        ItemEnchantmentsComponent.Builder builder = new ItemEnchantmentsComponent.Builder(
            EnchantmentHelper.getEnchantments(source));
        builder.remove(
            enchantment -> moved.getLevel(enchantment) > 0 || removeCurses && enchantment.isIn(EnchantmentTags.CURSE));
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

    @Unique
    private static int enchanttweaker$countCurses(ItemStack stack) {
        return (int) EnchantmentHelper.getEnchantments(stack).getEnchantments().stream()
            .filter(enchantment -> enchantment.isIn(EnchantmentTags.CURSE)).count();
    }

    @WrapOperation(
        method = "grind(Lnet/minecraft/item/ItemStack;)Lnet/minecraft/item/ItemStack;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/enchantment/EnchantmentHelper;apply(Lnet/minecraft/item/ItemStack;Ljava/util/function/Consumer;)Lnet/minecraft/component/type/ItemEnchantmentsComponent;"))
    private ItemEnchantmentsComponent enchanttweaker$grindstoneRemoveCurses$grind(ItemStack stack,
        Consumer<ItemEnchantmentsComponent.Builder> applier, Operation<ItemEnchantmentsComponent> original) {
        if (!ETConfig.enabled("grindstone_remove_curses"))
            return original.call(stack, applier);
        enchanttweaker$curses = enchanttweaker$countCurses(stack);
        return original.call(stack,
            applier.andThen(builder -> builder.remove(enchantment -> enchantment.isIn(EnchantmentTags.CURSE))));
    }

    @Inject(
        method = "quickMove(Lnet/minecraft/entity/player/PlayerEntity;I)Lnet/minecraft/item/ItemStack;",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$grindstoneDisenchant$guardQuickMove(PlayerEntity player, int slot,
        CallbackInfoReturnable<ItemStack> cir) {
        if (slot == GrindstoneScreenHandler.OUTPUT_ID
            && !((GrindstoneScreenHandler) (Object) this).getSlot(slot).canTakeItems(player))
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
    public int enchanttweaker$cursesRemoved() {
        return enchanttweaker$curses;
    }

    @Override
    public int enchanttweaker$levelCost(PlayerEntity player) {
        return player.isInCreativeMode()
            ? 0
            : enchanttweaker$curses * ETConfig.getOrDefault("grindstone_curse_cost", 5)
                + enchanttweaker$moved * ETConfig.getOrDefault("grindstone_disenchant_cost", 0);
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
