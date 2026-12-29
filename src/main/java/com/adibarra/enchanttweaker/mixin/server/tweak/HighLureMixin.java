package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.util.math.BlockPos;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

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
    private static final int LEVEL_WITHOUT_WAIT = 6;

    @Shadow
    @Final
    private int lureLevel;

    @Shadow
    private int waitCountdown;

    @Inject(
        method = "tickFishingLogic(Lnet/minecraft/util/math/BlockPos;)V",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/entity/projectile/FishingBobberEntity;waitCountdown:I",
            opcode = Opcodes.PUTFIELD,
            ordinal = 3,
            shift = At.Shift.AFTER))
    private void enchanttweaker$highLure$leaveOneTick(BlockPos pos, CallbackInfo ci) {
        if (this.lureLevel >= LEVEL_WITHOUT_WAIT && ETConfig.enabled("mod_enabled"))
            this.waitCountdown = 1;
    }
}
