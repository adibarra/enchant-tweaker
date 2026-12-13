package com.adibarra.enchanttweaker.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/** registers the config screen with mod menu */
@Environment(EnvType.CLIENT)
public final class ETModMenuIntegration implements ModMenuApi {
    /** open the enchant tweaker config screen from mod menu */

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ETConfigScreen::new;
    }
}
