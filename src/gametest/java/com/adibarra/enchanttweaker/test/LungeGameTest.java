package com.adibarra.enchanttweaker.test;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

public class LungeGameTest implements ETGameTest {

    private static final int FOOD_NEEDED = 7;

    /** every mix of both settings, food around the limit, and spear level */
    @GameTest
    public void lungeSettingsCoverEveryCombination(GameTestHelper helper) {
        ServerPlayer player = survivalPlayer(helper);
        for (boolean noWear : new boolean[]{false, true})
            for (boolean free : new boolean[]{false, true})
                for (int food : new int[]{0, FOOD_NEEDED - 1, FOOD_NEEDED, 20})
                    for (int level : new int[]{1, 3, 10}) {
                        settings(noWear, free);
                        Lunge lunge = lunge(player, food, level);
                        String when = " (no_lunge_backlash=" + noWear + ", free_lunge=" + free + ", food " + food
                            + ", Lunge " + level + ", got " + lunge + ")";
                        boolean works = free || food >= FOOD_NEEDED;
                        ETTestHelper.assertTrue(helper, lunge.speed() > 0 == works,
                            "Lunge should " + (works ? "" : "not ") + "launch the player" + when);
                        ETTestHelper.assertTrue(helper, lunge.wear() == (works && !noWear ? 1 : 0),
                            "The spear should only wear down when Lunge works and backlash is on" + when);
                        ETTestHelper.assertTrue(helper, lunge.exhaustion() == (works && !free ? 4f * level : 0f),
                            "Lunge should only cost hunger when it works and isn't free" + when);
                        ETTestHelper.assertTrue(helper, player.getFoodData().getFoodLevel() == food,
                            "The player's food must stay the same" + when);
                    }
        helper.succeed();
    }

    @GameTest
    public void lungeSettingsKeepLaunchStrength(GameTestHelper helper) {
        ServerPlayer player = survivalPlayer(helper);
        for (int level : new int[]{1, 3, 10}) {
            settings(false, false);
            double vanilla = lunge(player, 20, level).speed();
            settings(true, true);
            ETTestHelper.assertTrue(helper, lunge(player, 20, level).speed() == vanilla,
                "Neither setting should change how far Lunge " + level + " launches you");
        }
        helper.succeed();
    }

    @GameTest
    public void lungeSettingsChangeNothingInCreative(GameTestHelper helper) {
        ServerPlayer player = survivalPlayer(helper);
        player.setGameMode(GameType.CREATIVE);
        settings(false, false);
        Lunge vanilla = lunge(player, 0, 3);
        ETTestHelper.assertTrue(helper, vanilla.speed() > 0 && vanilla.wear() == 0 && vanilla.exhaustion() == 0,
            "Lunge should already be free in creative (got " + vanilla + ")");
        settings(true, true);
        ETTestHelper.assertTrue(helper, lunge(player, 0, 3).equals(vanilla),
            "The settings should change nothing in creative");
        helper.succeed();
    }

    /** food is the only requirement free lunge lifts */
    @GameTest
    public void freeLungeStillFailsWhileRiding(GameTestHelper helper) {
        ServerPlayer player = survivalPlayer(helper);
        Entity horse = helper.spawn(EntityType.HORSE, 1, 2, 1);
        player.startRiding(horse, true, false);
        settings(true, true);
        ETTestHelper.assertTrue(helper, player.isPassenger() && lunge(player, 20, 3).speed() == 0,
            "Lunge should still do nothing while riding");
        player.stopRiding();
        horse.discard();
        helper.succeed();
    }

    private record Lunge(double speed, int wear, float exhaustion) {
    }

    /** a connected player whose game mode is real, unlike the game's mock player */
    private static ServerPlayer survivalPlayer(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CommonListenerCookie cookie = CommonListenerCookie
            .createInitial(new GameProfile(UUID.randomUUID(), "test-lunge-player"), false);
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(),
            cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        ETTestHelper.trackServerPlayer(helper, player);
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    private static void settings(boolean noWear, boolean free) {
        ETTestHelper
            .setConfig(Map.of("no_lunge_backlash", Boolean.toString(noWear), "free_lunge", Boolean.toString(free)));
    }

    private static Lunge lunge(ServerPlayer player, int food, int level) {
        ItemStack spear = new ItemStack(Items.DIAMOND_SPEAR);
        spear.enchant(Enchants.of("lunge"), level);
        player.setItemSlot(EquipmentSlot.MAINHAND, spear);
        player.setDeltaMovement(Vec3.ZERO);
        player.getFoodData().setFoodLevel(food);
        exhaustion(player, 0f);
        EnchantmentHelper.doPostPiercingAttackEffects(player.level(), player);
        return new Lunge(player.getDeltaMovement().horizontalDistance(), spear.getDamageValue(),
            exhaustion(player, 0f));
    }

    /** gets the private exhaustion value and replaces it */
    private static float exhaustion(ServerPlayer player, float replacement) {
        try {
            Field field = FoodData.class.getDeclaredField("exhaustionLevel");
            field.setAccessible(true);
            float current = field.getFloat(player.getFoodData());
            field.setFloat(player.getFoodData(), replacement);
            return current;
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("exhaustionLevel reflection failed", e);
        }
    }
}
