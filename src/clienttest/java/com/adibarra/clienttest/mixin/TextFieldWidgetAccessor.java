package com.adibarra.clienttest.mixin;

import net.minecraft.client.gui.widget.TextFieldWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** reaches the colour a text field draws its text in */
@Mixin(TextFieldWidget.class)
public interface TextFieldWidgetAccessor {

    /** text colour while the field is editable */
    @Accessor("editableColor")
    int clienttest$editableColor();
}
