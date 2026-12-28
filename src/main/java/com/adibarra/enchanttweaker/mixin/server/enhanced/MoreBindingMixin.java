package com.adibarra.enchanttweaker.mixin.server.enhanced;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EntityEquipment;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description scales binding curse to avoid dropping items on death
 * @environment server
 */
@Mixin(
    value = PlayerInventory.class)
public abstract class MoreBindingMixin {
    @Unique
    private static final Map<UUID, Map<EquipmentSlot, ItemStack>> BOUND_ARMOR = new HashMap<>();

    @Unique
    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST,
            EquipmentSlot.HEAD};

    static {
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            Map<EquipmentSlot, ItemStack> armorMap = BOUND_ARMOR.remove(oldPlayer.getUuid());
            if (armorMap == null)
                return;
            armorMap.forEach(newPlayer::equipStack);
            newPlayer.getInventory().markDirty();
            newPlayer.currentScreenHandler.sendContentUpdates();
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            BOUND_ARMOR.remove(handler.getPlayer().getUuid());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> BOUND_ARMOR.clear());
    }

    /** hides the armor binding keeps while the rest of the equipment drops */
    @WrapOperation(
        method = "dropAll()V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/EntityEquipment;dropAll(Lnet/minecraft/entity/LivingEntity;)V"))
    private void enchanttweaker$moreBinding$modifyDropAll(EntityEquipment equipment, LivingEntity owner,
        Operation<Void> original) {
        Map<EquipmentSlot, ItemStack> kept = new EnumMap<>(EquipmentSlot.class);
        if (ETConfig.enabled("more_binding")) {
            for (EquipmentSlot slot : ARMOR_SLOTS) {
                if (enchanttweaker$bindingKeeps(equipment.get(slot)))
                    kept.put(slot, equipment.put(slot, ItemStack.EMPTY));
            }
        }
        original.call(equipment, owner);
        kept.forEach((slot, stack) -> {
            equipment.put(slot, stack);
            if (owner instanceof ServerPlayerEntity)
                BOUND_ARMOR.computeIfAbsent(owner.getUuid(), k -> new EnumMap<>(EquipmentSlot.class)).put(slot,
                    stack.copy());
        });
    }

    @Unique
    private static boolean enchanttweaker$bindingKeeps(ItemStack stack) {
        int bindingLevel = ADUtils.level(Enchantments.BINDING_CURSE, stack);
        if (bindingLevel < 2)
            return false;
        double step = ETConfig.getOrDefault("more_binding_step", 0.1);
        return ADUtils.bindingKeepsItem(bindingLevel, step, ThreadLocalRandom.current().nextFloat());
    }
}
