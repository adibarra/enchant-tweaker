package com.adibarra.enchanttweaker.test;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.world.GameMode;

public class XpScalingGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void xpScalingEnabled(TestContext helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "7");
        ETTestHelper.setConfigValue("xp_scaling_step", "2");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        player.experienceLevel = 35;
        int xp = player.getNextLevelExperience();
        helper.assertTrue(xp == 77, "XP scaling at level 35 should be 77 (got " + xp + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void xpScalingDisabled(TestContext helper) {
        ETTestHelper.setFeature("xp_scaling", false);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        player.experienceLevel = 35;
        int xp = player.getNextLevelExperience();
        helper.assertTrue(xp == 157, "Vanilla XP at level 35 should be 157 (got " + xp + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void xpScalingCustomValues(TestContext helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "10");
        ETTestHelper.setConfigValue("xp_scaling_step", "5");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        player.experienceLevel = 20;
        int xp = player.getNextLevelExperience();
        helper.assertTrue(xp == 110, "XP scaling with base=10, step=5 at level 20 should be 110 (got " + xp + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void xpScalingOverflowClamped(TestContext helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "7");
        ETTestHelper.setConfigValue("xp_scaling_step", "2000000000");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        player.experienceLevel = 2;
        int xp = player.getNextLevelExperience();
        helper.assertTrue(xp == Integer.MAX_VALUE,
            "XP scaling should clamp int overflow to exactly Integer.MAX_VALUE (got " + xp + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void xpScalingNegativeStepClamped(TestContext helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "7");
        ETTestHelper.setConfigValue("xp_scaling_step", "-10");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        player.experienceLevel = 5;
        int xp = player.getNextLevelExperience();
        helper.assertTrue(xp == 1, "Negative step should clamp getNextLevelExperience to 1 (got " + xp + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void xpScalingRealLeveling(TestContext helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "7");
        ETTestHelper.setConfigValue("xp_scaling_step", "2");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        player.experienceLevel = 0;
        player.experienceProgress = 0.0f;
        player.addExperience(7);
        helper.assertTrue(player.experienceLevel == 1,
            "Adding 7 XP at L0 (need 7) should reach L1 (got " + player.experienceLevel + ")");
        player.addExperience(9);
        helper.assertTrue(player.experienceLevel == 2,
            "Adding 9 XP at L1 (need 9) should reach L2 (got " + player.experienceLevel + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void xpScalingZeroBoundary(TestContext helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "0");
        ETTestHelper.setConfigValue("xp_scaling_step", "0");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        player.experienceLevel = 10;
        int xp = player.getNextLevelExperience();
        helper.assertTrue(xp == 1,
            "base=0,step=0 must clamp getNextLevelExperience to the lower bound 1 (got " + xp + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void xpScalingLevelZero(TestContext helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "7");
        ETTestHelper.setConfigValue("xp_scaling_step", "2");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        player.experienceLevel = 0;
        int xp = player.getNextLevelExperience();
        helper.assertTrue(xp == 7, "base=7,step=2 at L0 should be 7 (got " + xp + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void xpScalingDefaultFallback(TestContext helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "abc");
        ETTestHelper.setConfigValue("xp_scaling_step", "2");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        player.experienceLevel = 10;
        int xp = player.getNextLevelExperience();
        helper.assertTrue(xp == 27, "Non-numeric base should fall back to 7 -> 7 + 2*10 = 27 (got " + xp + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void xpScalingBeyondIntRange(TestContext helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "7");
        ETTestHelper.setConfigValue("xp_scaling_step", "9999999999");
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        player.experienceLevel = 2;
        int xp = player.getNextLevelExperience();
        helper.assertTrue(xp == 11,
            "Out-of-int-range step should fall back to default 2 -> 7 + 2*2 = 11 (got " + xp + ")");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void xpScalingOffGateMidTier(TestContext helper) {
        ETTestHelper.setFeature("xp_scaling", false);
        ServerPlayerEntity player = ETTestHelper.createServerPlayer(helper, GameMode.CREATIVE);
        player.experienceLevel = 20;
        int xp = player.getNextLevelExperience();
        helper.assertTrue(xp == 62, "Vanilla XP at L20 should be 62 (got " + xp + ")");
        helper.complete();
    }
}
