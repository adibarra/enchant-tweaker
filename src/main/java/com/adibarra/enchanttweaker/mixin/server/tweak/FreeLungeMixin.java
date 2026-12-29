package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.enchantment.ConditionalEffect;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.effects.ApplyExhaustion;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.EnchantmentEffects;
import com.adibarra.utils.ADUtils;

/**
 * @description let lunge work without using or needing food
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class FreeLungeMixin {

    @ModifyExpressionValue(
        method = "doPostPiercingAttack(Lnet/minecraft/server/level/ServerLevel;ILnet/minecraft/world/item/enchantment/EnchantedItemInUse;Lnet/minecraft/world/entity/Entity;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;getEffects(Lnet/minecraft/core/component/DataComponentType;)Ljava/util/List;"))
    private List<ConditionalEffect<EnchantmentEntityEffect>> enchanttweaker$freeLunge$noHunger(
        List<ConditionalEffect<EnchantmentEntityEffect>> effects) {
        return enchanttweaker$isFreeLunge() ? EnchantmentEffects.without(effects, ApplyExhaustion.class) : effects;
    }

    /** the food requirement is checked against a full food bar */
    @WrapMethod(
        method = "doPostPiercingAttack(Lnet/minecraft/server/level/ServerLevel;ILnet/minecraft/world/item/enchantment/EnchantedItemInUse;Lnet/minecraft/world/entity/Entity;)V")
    private void enchanttweaker$freeLunge$ignoreFood(ServerLevel world, int level, EnchantedItemInUse context,
        Entity user, Operation<Void> original) {
        if (!(user instanceof Player player) || !enchanttweaker$isFreeLunge()) {
            original.call(world, level, context, user);
            return;
        }
        FoodData food = player.getFoodData();
        int foodLevel = food.getFoodLevel();
        food.setFoodLevel(FoodConstants.MAX_FOOD);
        try {
            original.call(world, level, context, user);
        } finally {
            food.setFoodLevel(foodLevel);
        }
    }

    @Unique
    private boolean enchanttweaker$isFreeLunge() {
        return ETConfig.enabled("free_lunge") && ADUtils.is((Enchantment) (Object) this, Enchantments.LUNGE);
    }
}
