package com.adibarra.enchanttweaker;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** startup-only adapter, runtime configuration belongs to ETConfig */
public final class ETMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LoggerFactory.getLogger(EnchantTweaker.MOD_NAME);
    private static final Map<String, String> COMPAT_KEYS = Map.of("AxesNotToolsMixin", "axes_not_tools",
        "NotTooExpensiveMixin", "not_too_expensive");
    private static volatile int numMixins;

    @Override
    public void onLoad(String mixinPackage) {
        ETConfig.initialize();
        LOGGER.info("{}Mod {} at startup.", EnchantTweaker.PREFIX, ETConfig.startupEnabled() ? "enabled" : "disabled");
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (!ETConfig.startupEnabled())
            return false;
        String name = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        String key = COMPAT_KEYS.get(name);
        String reason = key == null ? null : ETConfig.compatOverrides().get(key);
        if (reason != null) {
            LOGGER.info("{}[COMPAT] {} disabled. {}", EnchantTweaker.PREFIX, name, reason);
            return false;
        }
        return true;
    }

    /** gets how many mixins were applied, for startup logs and diagnostics */
    public static int getNumMixins() {
        return numMixins;
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        numMixins++;
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
