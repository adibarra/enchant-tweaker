package com.adibarra.enchanttweaker.mixin.client.grindstone;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.GrindstoneScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.GrindstoneMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.adibarra.enchanttweaker.GrindstoneDisenchantAccess;

/**
 * @description show the level cost of a grindstone result like the anvil does
 * @environment client
 */
@Environment(EnvType.CLIENT)
@Mixin(
    value = GrindstoneScreen.class)
public abstract class GrindstoneLevelCostMixin extends AbstractContainerScreen<GrindstoneMenu> {
    protected GrindstoneLevelCostMixin(GrindstoneMenu handler, Inventory inventory, Component title) {
        super(handler, inventory, title);
    }

    @Inject(
        method = "extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
        at = @At("TAIL"))
    private void enchanttweaker$grindstoneDisenchant$drawCost(GuiGraphicsExtractor context, int mouseX, int mouseY,
        float delta, CallbackInfo ci) {
        Player player = minecraft.player;
        GrindstoneDisenchantAccess grindstone = (GrindstoneDisenchantAccess) menu;
        if (!grindstone.enchanttweaker$canTakeResult())
            return;
        int cost = grindstone.enchanttweaker$levelCost(player);
        if (cost <= 0)
            return;
        Component text = Component.translatable("container.enchanttweaker.level_cost", cost);
        int right = leftPos + imageWidth - 8;
        int left = right - font.width(text) - 4;
        context.fill(left, topPos + 67, right, topPos + 79, 0x4F000000);
        context.text(font, text, left + 2, topPos + 69, player.experienceLevel >= cost ? 0xFF80FF20 : 0xFFFF6060);
    }
}
