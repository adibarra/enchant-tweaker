package com.adibarra.enchanttweaker.mixin.server.enhanced;

import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description scales experience drops from kills using looting
 * @environment server
 */
@Mixin(
    value = LivingEntity.class)
public abstract class MoreLootingMixin {

    @Shadow
    public abstract PlayerEntity getAttackingPlayer();

    @ModifyArg(
        method = "dropExperience(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/entity/Entity;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/ExperienceOrbEntity;spawn(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/util/math/Vec3d;I)V"),
        index = 2)
    private int enchanttweaker$moreLooting$modifyXp(int xp) {
        if (!ETConfig.enabled("more_looting"))
            return xp;
        PlayerEntity attackingPlayer = getAttackingPlayer();
        if (attackingPlayer == null)
            return xp;
        int lootingLevel = ADUtils.equipmentLevel(Enchantments.LOOTING, attackingPlayer);
        double multiplier = ETConfig.getOrDefault("more_looting_multiplier", 0.5);
        return (int) (xp * (1.0 + lootingLevel * multiplier));
    }
}
