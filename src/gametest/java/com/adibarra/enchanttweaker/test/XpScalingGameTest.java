package com.adibarra.enchanttweaker.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

public class XpScalingGameTest implements ETGameTest {

    @GameTest
    public void xpScalingEnabled(GameTestHelper helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "7");
        ETTestHelper.setConfigValue("xp_scaling_step", "2");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        player.experienceLevel = 35;
        int xp = player.getXpNeededForNextLevel();
        ETTestHelper.assertTrue(helper, xp == 77, "XP scaling at level 35 should be 77 (got " + xp + ")");
        helper.succeed();
    }

    @GameTest
    public void xpScalingDisabled(GameTestHelper helper) {
        ETTestHelper.setFeature("xp_scaling", false);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        player.experienceLevel = 35;
        int xp = player.getXpNeededForNextLevel();
        ETTestHelper.assertTrue(helper, xp == 157, "Vanilla XP at level 35 should be 157 (got " + xp + ")");
        helper.succeed();
    }

    @GameTest
    public void xpScalingCustomValues(GameTestHelper helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "10");
        ETTestHelper.setConfigValue("xp_scaling_step", "5");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        player.experienceLevel = 20;
        int xp = player.getXpNeededForNextLevel();
        ETTestHelper.assertTrue(helper, xp == 110,
            "XP scaling with base=10, step=5 at level 20 should be 110 (got " + xp + ")");
        helper.succeed();
    }

    @GameTest
    public void xpScalingOverflowClamped(GameTestHelper helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "7");
        ETTestHelper.setConfigValue("xp_scaling_step", "2000000000");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        player.experienceLevel = 2;
        int xp = player.getXpNeededForNextLevel();
        ETTestHelper.assertTrue(helper, xp == Integer.MAX_VALUE,
            "XP scaling should clamp int overflow to exactly Integer.MAX_VALUE (got " + xp + ")");
        helper.succeed();
    }

    @GameTest
    public void xpScalingNegativeStepClamped(GameTestHelper helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "7");
        ETTestHelper.setConfigValue("xp_scaling_step", "-10");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        player.experienceLevel = 5;
        int xp = player.getXpNeededForNextLevel();
        ETTestHelper.assertTrue(helper, xp == 1,
            "Negative step should clamp getNextLevelExperience to 1 (got " + xp + ")");
        helper.succeed();
    }

    @GameTest
    public void xpScalingRealLeveling(GameTestHelper helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "7");
        ETTestHelper.setConfigValue("xp_scaling_step", "2");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        player.experienceLevel = 0;
        player.experienceProgress = 0.0f;
        player.giveExperiencePoints(7);
        ETTestHelper.assertTrue(helper, player.experienceLevel == 1,
            "Adding 7 XP at L0 (need 7) should reach L1 (got " + player.experienceLevel + ")");
        player.giveExperiencePoints(9);
        ETTestHelper.assertTrue(helper, player.experienceLevel == 2,
            "Adding 9 XP at L1 (need 9) should reach L2 (got " + player.experienceLevel + ")");
        helper.succeed();
    }

    @GameTest
    public void xpScalingZeroBoundary(GameTestHelper helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "0");
        ETTestHelper.setConfigValue("xp_scaling_step", "0");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        player.experienceLevel = 10;
        int xp = player.getXpNeededForNextLevel();
        ETTestHelper.assertTrue(helper, xp == 1,
            "base=0,step=0 must clamp getNextLevelExperience to the lower bound 1 (got " + xp + ")");
        helper.succeed();
    }

    @GameTest
    public void xpScalingLevelZero(GameTestHelper helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "7");
        ETTestHelper.setConfigValue("xp_scaling_step", "2");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        player.experienceLevel = 0;
        int xp = player.getXpNeededForNextLevel();
        ETTestHelper.assertTrue(helper, xp == 7, "base=7,step=2 at L0 should be 7 (got " + xp + ")");
        helper.succeed();
    }

    @GameTest
    public void xpScalingDefaultFallback(GameTestHelper helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "abc");
        ETTestHelper.setConfigValue("xp_scaling_step", "2");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        player.experienceLevel = 10;
        int xp = player.getXpNeededForNextLevel();
        ETTestHelper.assertTrue(helper, xp == 27,
            "Non-numeric base should fall back to 7 -> 7 + 2*10 = 27 (got " + xp + ")");
        helper.succeed();
    }

    @GameTest
    public void xpScalingBeyondIntRange(GameTestHelper helper) {
        ETTestHelper.setFeature("xp_scaling", true);
        ETTestHelper.setConfigValue("xp_scaling_base", "7");
        ETTestHelper.setConfigValue("xp_scaling_step", "9999999999");
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        player.experienceLevel = 2;
        int xp = player.getXpNeededForNextLevel();
        ETTestHelper.assertTrue(helper, xp == 11,
            "Out-of-int-range step should fall back to default 2 -> 7 + 2*2 = 11 (got " + xp + ")");
        helper.succeed();
    }

    @GameTest
    public void xpScalingOffGateMidTier(GameTestHelper helper) {
        ETTestHelper.setFeature("xp_scaling", false);
        ServerPlayer player = ETTestHelper.createServerPlayer(helper, GameType.CREATIVE);
        player.experienceLevel = 20;
        int xp = player.getXpNeededForNextLevel();
        ETTestHelper.assertTrue(helper, xp == 62, "Vanilla XP at L20 should be 62 (got " + xp + ")");
        helper.succeed();
    }
}
