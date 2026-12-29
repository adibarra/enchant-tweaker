package com.adibarra.enchanttweaker.mixin.client.tweak;

import java.util.stream.Stream;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.Holder;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description keep the creative tab enchanted books in step with the effective
 *              settings, rebuilding the tabs after a gameplay change and
 *              leaving out disabled enchantments
 * @environment client
 */
@Environment(EnvType.CLIENT)
@Mixin(
    value = CreativeModeTabs.class)
public abstract class CreativeTabsMixin {

    @Shadow
    private static CreativeModeTab.ItemDisplayParameters CACHED_PARAMETERS;

    @Unique
    private static long enchanttweaker$builtRevision = -1;

    @Inject(
        method = "tryRebuildTabContents(Lnet/minecraft/world/flag/FeatureFlagSet;ZLnet/minecraft/core/HolderLookup$Provider;)Z",
        at = @At("HEAD"))
    private static void enchanttweaker$creativeTabs$rebuildOnChange(CallbackInfoReturnable<Boolean> cir) {
        long revision = ETConfig.gameplayRevision();
        if (revision == enchanttweaker$builtRevision)
            return;
        enchanttweaker$builtRevision = revision;
        CACHED_PARAMETERS = null;
    }

    @ModifyExpressionValue(
        method = "generateEnchantmentBookTypesOnlyMaxLevel(Lnet/minecraft/world/item/CreativeModeTab$Output;Lnet/minecraft/core/HolderLookup;Lnet/minecraft/world/item/CreativeModeTab$TabVisibility;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/core/HolderLookup;listElements()Ljava/util/stream/Stream;"))
    private static Stream<Holder.Reference<Enchantment>> enchanttweaker$creativeTabs$skipDisabledBooks(
        Stream<Holder.Reference<Enchantment>> entries) {
        return entries.filter(entry -> !ADUtils.isDisabled(entry.value()));
    }
}
