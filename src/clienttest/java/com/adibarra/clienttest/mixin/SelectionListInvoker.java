package com.adibarra.clienttest.mixin;

import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** reaches where a list draws each row */
@Mixin(AbstractSelectionList.class)
public interface SelectionListInvoker {

    /** top edge of a row in screen coordinates */
    @Invoker("getRowTop")
    int clienttest$rowTop(int index);
}
