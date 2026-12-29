package com.adibarra.enchanttweaker.mixin.server.grindstone;

import java.util.function.Consumer;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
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
    value = GrindstoneMenu.class)
public abstract class GrindstoneDisenchantMixin implements GrindstoneDisenchantAccess {

    @Shadow
    @Final
    private Container resultSlots;

    @Shadow
    @Final
    Container repairSlots;

    @Unique
    private RegistryAccess enchanttweaker$registries;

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
        method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
        at = @At("TAIL"))
    private void enchanttweaker$grindstoneDisenchant$rememberRegistries(int syncId, Inventory inventory,
        ContainerLevelAccess context, CallbackInfo ci) {
        enchanttweaker$registries = inventory.player.registryAccess();
    }

    @Inject(
        method = "createResult()V",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$grindstoneDisenchant$updateResult(CallbackInfo ci) {
        enchanttweaker$previewRevision = ETConfig.gameplayRevision();
        enchanttweaker$bookSlot = -1;
        enchanttweaker$curses = 0;
        enchanttweaker$moved = 0;
        if (!ETConfig.enabled("grindstone_disenchant"))
            return;

        ItemStack first = repairSlots.getItem(0);
        ItemStack second = repairSlots.getItem(1);
        if (first.getCount() > 1 || second.getCount() > 1)
            return;
        int bookSlot;
        if (first.is(Items.BOOK) && EnchantmentHelper.hasAnyEnchantments(second))
            bookSlot = 0;
        else if (second.is(Items.BOOK) && EnchantmentHelper.hasAnyEnchantments(first))
            bookSlot = 1;
        else
            return;

        ItemStack source = repairSlots.getItem(1 - bookSlot);
        boolean splitBook = source.is(Items.ENCHANTED_BOOK);
        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(source);
        Holder<Enchantment> split = splitBook ? enchanttweaker$topOfTooltip(enchantments) : null;
        ItemEnchantments.Mutable builder = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            if (splitBook ? enchantment.equals(split) : !enchantment.is(EnchantmentTags.CURSE))
                builder.upgrade(enchantment, entry.getIntValue());
        }
        ItemEnchantments moved = builder.toImmutable();
        if (moved.isEmpty())
            return;

        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        EnchantmentHelper.setEnchantments(book, moved);
        enchanttweaker$bookSlot = bookSlot;
        enchanttweaker$moved = moved.size();
        boolean keep = ETConfig.getOrDefault("grindstone_disenchant_keep_item", true);
        boolean removeCurses = keep && !splitBook && ETConfig.enabled("grindstone_remove_curses");
        if (removeCurses)
            enchanttweaker$curses = enchanttweaker$countCurses(source);
        enchanttweaker$keptItem = keep ? enchanttweaker$strip(source, moved, removeCurses) : ItemStack.EMPTY;
        resultSlots.setItem(0, book);
        ((GrindstoneMenu) (Object) this).broadcastChanges();
        ci.cancel();
    }

    /** the enchantment the game lists first in the tooltip */
    @Unique
    private Holder<Enchantment> enchanttweaker$topOfTooltip(ItemEnchantments enchantments) {
        return enchanttweaker$registries.lookupOrThrow(Registries.ENCHANTMENT).get(EnchantmentTags.TOOLTIP_ORDER)
            .stream().flatMap(HolderSet::stream).filter(enchantments.keySet()::contains).findFirst()
            .orElseGet(() -> enchantments.keySet().iterator().next());
    }

    @Unique
    private static ItemStack enchanttweaker$strip(ItemStack source, ItemEnchantments moved, boolean removeCurses) {
        ItemEnchantments.Mutable builder = new ItemEnchantments.Mutable(
            EnchantmentHelper.getEnchantmentsForCrafting(source));
        builder.removeIf(
            enchantment -> moved.getLevel(enchantment) > 0 || removeCurses && enchantment.is(EnchantmentTags.CURSE));
        ItemEnchantments remaining = builder.toImmutable();
        boolean book = source.is(Items.ENCHANTED_BOOK);
        if (book && remaining.isEmpty()) {
            ItemStack plain = source.transmuteCopy(Items.BOOK, source.getCount());
            plain.remove(DataComponents.REPAIR_COST);
            plain.remove(DataComponents.STORED_ENCHANTMENTS);
            plain.remove(DataComponents.ENCHANTMENTS);
            return plain;
        }
        ItemStack kept = source.copy();
        if (!book)
            kept.remove(DataComponents.REPAIR_COST);
        EnchantmentHelper.setEnchantments(kept, remaining);
        return kept;
    }

    @Unique
    private static int enchanttweaker$countCurses(ItemStack stack) {
        return (int) EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet().stream()
            .filter(enchantment -> enchantment.is(EnchantmentTags.CURSE)).count();
    }

    @WrapOperation(
        method = "removeNonCursesFrom(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;updateEnchantments(Lnet/minecraft/world/item/ItemStack;Ljava/util/function/Consumer;)Lnet/minecraft/world/item/enchantment/ItemEnchantments;"))
    private ItemEnchantments enchanttweaker$grindstoneRemoveCurses$grind(ItemStack stack,
        Consumer<ItemEnchantments.Mutable> applier, Operation<ItemEnchantments> original) {
        if (!ETConfig.enabled("grindstone_remove_curses"))
            return original.call(stack, applier);
        enchanttweaker$curses = enchanttweaker$countCurses(stack);
        return original.call(stack,
            applier.andThen(builder -> builder.removeIf(enchantment -> enchantment.is(EnchantmentTags.CURSE))));
    }

    @Inject(
        method = "quickMoveStack(Lnet/minecraft/world/entity/player/Player;I)Lnet/minecraft/world/item/ItemStack;",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$grindstoneDisenchant$guardQuickMove(Player player, int slot,
        CallbackInfoReturnable<ItemStack> cir) {
        if (slot == GrindstoneMenu.RESULT_SLOT && !((GrindstoneMenu) (Object) this).getSlot(slot).mayPickup(player))
            cir.setReturnValue(ItemStack.EMPTY);
    }

    @Override
    public Container enchanttweaker$getInput() {
        return repairSlots;
    }

    @Override
    public void enchanttweaker$refreshResult() {
        ((GrindstoneMenu) (Object) this).slotsChanged(repairSlots);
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
    public int enchanttweaker$levelCost(Player player) {
        return player.hasInfiniteMaterials()
            ? 0
            : enchanttweaker$curses * ETConfig.getOrDefault("grindstone_curse_cost", 5)
                + enchanttweaker$moved * ETConfig.getOrDefault("grindstone_disenchant_cost", 0);
    }

    @Override
    public boolean enchanttweaker$finishDisenchant(Player player) {
        int bookSlot = enchanttweaker$bookSlot;
        ItemStack kept = enchanttweaker$keptItem;
        if (bookSlot < 0)
            return false;
        if (!kept.isEmpty() && !player.getInventory().add(kept))
            player.drop(kept, false);
        repairSlots.removeItem(bookSlot, 1);
        repairSlots.setItem(1 - bookSlot, ItemStack.EMPTY);
        return true;
    }
}
