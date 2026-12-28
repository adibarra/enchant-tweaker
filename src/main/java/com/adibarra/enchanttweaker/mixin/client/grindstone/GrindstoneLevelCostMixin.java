package com.adibarra.enchanttweaker.mixin.client.grindstone;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.GrindstoneScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.GrindstoneScreenHandler;
import net.minecraft.text.Text;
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
public abstract class GrindstoneLevelCostMixin extends HandledScreen<GrindstoneScreenHandler> {
    protected GrindstoneLevelCostMixin(GrindstoneScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Inject(
        method = "drawBackground(Lnet/minecraft/client/gui/DrawContext;FII)V",
        at = @At("TAIL"))
    private void enchanttweaker$grindstoneDisenchant$drawCost(DrawContext context, float delta, int mouseX, int mouseY,
        CallbackInfo ci) {
        PlayerEntity player = client.player;
        GrindstoneDisenchantAccess grindstone = (GrindstoneDisenchantAccess) handler;
        if (!grindstone.enchanttweaker$canTakeResult())
            return;
        int cost = grindstone.enchanttweaker$levelCost(player);
        if (cost <= 0)
            return;
        Text text = Text.translatable("container.enchanttweaker.level_cost", cost);
        int right = x + backgroundWidth - 8;
        int left = right - textRenderer.getWidth(text) - 4;
        context.fill(left, y + 67, right, y + 79, 0x4F000000);
        context.drawTextWithShadow(textRenderer, text, left + 2, y + 69,
            player.experienceLevel >= cost ? 0xFF80FF20 : 0xFFFF6060);
    }
}
