package com.adibarra.enchanttweaker.mixin.server.enhanced;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantments;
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
    public abstract Player getLastHurtByPlayer();

    @ModifyArg(
        method = "dropExperience(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"),
        index = 2)
    private int enchanttweaker$moreLooting$modifyXp(int xp) {
        if (!ETConfig.enabled("more_looting"))
            return xp;
        Player attackingPlayer = getLastHurtByPlayer();
        if (attackingPlayer == null)
            return xp;
        int lootingLevel = ADUtils.equipmentLevel(Enchantments.LOOTING, attackingPlayer);
        double multiplier = ETConfig.getOrDefault("more_looting_multiplier", 0.5);
        return (int) (xp * (1.0 + lootingLevel * multiplier));
    }
}
