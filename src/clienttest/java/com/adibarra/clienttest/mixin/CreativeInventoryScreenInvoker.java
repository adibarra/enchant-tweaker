package com.adibarra.clienttest.mixin;

import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.item.ItemGroup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** reaches the creative tab switch that a tab click triggers */
@Mixin(CreativeInventoryScreen.class)
public interface CreativeInventoryScreenInvoker {

    /** switch to a creative tab */
    @Invoker("setSelectedTab")
    void clienttest$selectTab(ItemGroup group);
}
