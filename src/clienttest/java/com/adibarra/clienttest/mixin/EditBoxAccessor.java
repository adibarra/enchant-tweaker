package com.adibarra.clienttest.mixin;

import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** reaches the colour a text field draws its text in */
@Mixin(EditBox.class)
public interface EditBoxAccessor {

    /** text colour while the field is editable */
    @Accessor("textColor")
    int clienttest$editableColor();
}
