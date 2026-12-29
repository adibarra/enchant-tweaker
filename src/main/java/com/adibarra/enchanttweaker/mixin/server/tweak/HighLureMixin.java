package com.adibarra.enchanttweaker.mixin.server.tweak;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.projectile.FishingHook;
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
    value = FishingHook.class)
public abstract class HighLureMixin {

    @Unique
    private static final int LONGEST_WAIT = 600;

    @Shadow
    private int timeUntilLured;

    @ModifyExpressionValue(
        method = "catchingFish(Lnet/minecraft/core/BlockPos;)V",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/world/entity/projectile/FishingHook;lureSpeed:I",
            opcode = Opcodes.GETFIELD))
    private int enchanttweaker$highLure$leaveOneTick(int lureSpeed) {
        if (lureSpeed < LONGEST_WAIT || !ETConfig.enabled("mod_enabled"))
            return lureSpeed;
        return this.timeUntilLured - 1;
    }
}
