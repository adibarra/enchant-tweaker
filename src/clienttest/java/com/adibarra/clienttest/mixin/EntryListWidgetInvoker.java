package com.adibarra.clienttest.mixin;

import net.minecraft.client.gui.widget.EntryListWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** reaches where a list draws each row */
@Mixin(EntryListWidget.class)
public interface EntryListWidgetInvoker {

    /** top edge of a row in screen coordinates */
    @Invoker("getRowTop")
    int clienttest$rowTop(int index);
}
