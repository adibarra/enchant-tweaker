package com.adibarra.enchanttweaker.mixin.server.enhanced;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.loot.condition.WeatherCheckLootCondition;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ChannelingWeather;

/**
 * @description lets the thunder check of higher channeling levels pass in rain
 * @environment server
 */
@Mixin(
    value = WeatherCheckLootCondition.class)
public abstract class MoreChannelingWeatherMixin {

    @ModifyReturnValue(
        method = "test(Lnet/minecraft/loot/context/LootContext;)Z",
        at = @At("RETURN"))
    private boolean enchanttweaker$moreChanneling$acceptRain(boolean original, LootContext context) {
        return original || ChannelingWeather.rainCounts()
            && context.getWorld().hasRain(BlockPos.ofFloored(context.get(LootContextParameters.ORIGIN)));
    }
}
