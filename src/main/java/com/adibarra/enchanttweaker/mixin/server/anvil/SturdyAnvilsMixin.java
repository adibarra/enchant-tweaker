package com.adibarra.enchanttweaker.mixin.server.anvil;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description customize the chance of an anvil breaking when used
 * @environment server
 */
@Mixin(
    value = AnvilMenu.class)
public abstract class SturdyAnvilsMixin {

    @ModifyExpressionValue(
        method = "lambda$onTake$0(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V",
        at = @At(
            ordinal = 0,
            value = "CONSTANT",
            args = "floatValue=0.12"))
    private static float enchanttweaker$sturdyAnvils$modifyDamageChance(float orig) {
        if (!ETConfig.enabled("sturdy_anvils"))
            return orig;
        return ETConfig.getOrDefault("anvil_damage_chance", orig);
    }
}
