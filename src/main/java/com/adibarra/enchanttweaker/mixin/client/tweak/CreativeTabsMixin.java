package com.adibarra.enchanttweaker.mixin.client.tweak;

import java.util.stream.Stream;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.entry.RegistryEntry;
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
    value = ItemGroups.class)
public abstract class CreativeTabsMixin {

    @Shadow
    private static ItemGroup.DisplayContext displayContext;

    @Unique
    private static long enchanttweaker$builtRevision = -1;

    @Inject(
        method = "updateDisplayContext(Lnet/minecraft/resource/featuretoggle/FeatureSet;ZLnet/minecraft/registry/RegistryWrapper$WrapperLookup;)Z",
        at = @At("HEAD"))
    private static void enchanttweaker$creativeTabs$rebuildOnChange(CallbackInfoReturnable<Boolean> cir) {
        long revision = ETConfig.gameplayRevision();
        if (revision == enchanttweaker$builtRevision)
            return;
        enchanttweaker$builtRevision = revision;
        displayContext = null;
    }

    @ModifyExpressionValue(
        method = "addMaxLevelEnchantedBooks(Lnet/minecraft/item/ItemGroup$Entries;Lnet/minecraft/registry/RegistryWrapper;Ljava/util/Set;Lnet/minecraft/item/ItemGroup$StackVisibility;Lnet/minecraft/resource/featuretoggle/FeatureSet;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/registry/RegistryWrapper;streamEntries()Ljava/util/stream/Stream;"))
    private static Stream<RegistryEntry.Reference<Enchantment>> enchanttweaker$creativeTabs$skipDisabledBooks(
        Stream<RegistryEntry.Reference<Enchantment>> entries) {
        return entries.filter(entry -> !ADUtils.isDisabled(entry.value()));
    }
}
