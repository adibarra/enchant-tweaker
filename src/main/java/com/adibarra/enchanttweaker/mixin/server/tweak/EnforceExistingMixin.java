package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.LinkedHashSet;
import java.util.Set;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import it.unimi.dsi.fastutil.objects.AbstractObject2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description existing items act as if disabled enchantments are gone and
 *              levels above the cap are at the cap, without changing the items
 * @environment server
 */
@Mixin(EnchantmentHelper.class)
public abstract class EnforceExistingMixin {

    /** single-enchantment lookups such as Unbreaking, Looting and Mending */
    @ModifyReturnValue(
        method = "getItemEnchantmentLevel(Lnet/minecraft/core/Holder;Lnet/minecraft/world/item/ItemInstance;)I",
        at = @At("RETURN"))
    private static int enchanttweaker$enforceExisting$getLevel(int level, Holder<Enchantment> enchantment,
        ItemInstance stack) {
        return ADUtils.enforcedLevel(enchantment.value(), level);
    }

    /** summed effects such as protection and attack damage, and on-hit effects */
    @ModifyExpressionValue(
        method = {
                "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentVisitor;)V",
                "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;)V",
                "getRandomItemWith", "hasTag"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/ItemEnchantments;entrySet()Ljava/util/Set;"))
    private static Set<Object2IntMap.Entry<Holder<Enchantment>>> enchanttweaker$enforceExisting$entries(
        Set<Object2IntMap.Entry<Holder<Enchantment>>> entries) {
        if (!ETConfig.enabled("enforce_existing"))
            return entries;
        return enchanttweaker$enforced(entries);
    }

    /** the entries at their enforced levels, dropping those at level 0 */
    @Unique
    private static Set<Object2IntMap.Entry<Holder<Enchantment>>> enchanttweaker$enforced(
        Set<Object2IntMap.Entry<Holder<Enchantment>>> entries) {
        Set<Object2IntMap.Entry<Holder<Enchantment>>> enforced = new LinkedHashSet<>();
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : entries) {
            int level = ADUtils.enforcedLevel(entry.getKey().value(), entry.getIntValue());
            if (level > 0)
                enforced.add(new AbstractObject2IntMap.BasicEntry<>(entry.getKey(), level));
        }
        return enforced;
    }
}
