package com.adibarra.enchanttweaker.mixin.server.tweak;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.entity.projectile.FishingBobberEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description let fish bite when lure takes off the whole wait, which the game
 *              otherwise rolls again forever
 * @environment server
 */
@Mixin(
    value = FishingBobberEntity.class)
public abstract class HighLureMixin {

    @Unique
    private static final int LONGEST_WAIT = 600;

    @Shadow
    private int waitCountdown;

    @ModifyExpressionValue(
        method = "tickFishingLogic(Lnet/minecraft/util/math/BlockPos;)V",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/entity/projectile/FishingBobberEntity;waitTimeReductionTicks:I",
            opcode = Opcodes.GETFIELD))
    private int enchanttweaker$highLure$leaveOneTick(int waitTimeReduction) {
        if (waitTimeReduction < LONGEST_WAIT || !ETConfig.enabled("mod_enabled"))
            return waitTimeReduction;
        return this.waitCountdown - 1;
    }
}
