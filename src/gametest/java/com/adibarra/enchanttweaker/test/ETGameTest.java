package com.adibarra.enchanttweaker.test;

import java.lang.reflect.Method;
import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.CustomTestMethodInvoker;
import net.minecraft.gametest.framework.GameTestHelper;

import com.adibarra.enchanttweaker.ETConfig;

/** restores every config value after each test, even when it fails */
interface ETGameTest extends CustomTestMethodInvoker {

    @Override
    default void invokeTestMethod(GameTestHelper context, Method method) throws ReflectiveOperationException {
        ETTestHelper.server = context.getLevel().getServer();
        Map<String, String> original = ETTestHelper.snapshotConfig(ETConfig.storage().getKeys().toArray(String[]::new));
        try {
            method.invoke(this, context);
        } finally {
            ETTestHelper.setConfig(original);
        }
    }
}
