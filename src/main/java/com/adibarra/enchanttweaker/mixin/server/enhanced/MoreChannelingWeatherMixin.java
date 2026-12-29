package com.adibarra.enchanttweaker.mixin.server.enhanced;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.WeatherCheck;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ChannelingWeather;

/**
 * @description lets the thunder check of higher channeling levels pass in rain
 * @environment server
 */
@Mixin(
    value = WeatherCheck.class)
public abstract class MoreChannelingWeatherMixin {

    @ModifyReturnValue(
        method = "test(Lnet/minecraft/world/level/storage/loot/LootContext;)Z",
        at = @At("RETURN"))
    private boolean enchanttweaker$moreChanneling$acceptRain(boolean original, LootContext context) {
        return original || ChannelingWeather.rainCounts() && context.getLevel()
            .isRainingAt(BlockPos.containing(context.getOptionalParameter(LootContextParams.ORIGIN)));
    }
}
