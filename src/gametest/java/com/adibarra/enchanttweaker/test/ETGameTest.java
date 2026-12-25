package com.adibarra.enchanttweaker.test;

import java.lang.reflect.Method;
import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.TestContext;

import com.adibarra.enchanttweaker.ETConfig;

/** restores every config value after each test, even when it fails */
interface ETGameTest extends FabricGameTest {

    @Override
    default void invokeTestMethod(TestContext context, Method method) {
        ETTestHelper.server = context.getWorld().getServer();
        Map<String, String> original = ETTestHelper.snapshotConfig(ETConfig.storage().getKeys().toArray(String[]::new));
        try {
            FabricGameTest.super.invokeTestMethod(context, method);
        } finally {
            ETTestHelper.setConfig(original);
        }
    }
}
