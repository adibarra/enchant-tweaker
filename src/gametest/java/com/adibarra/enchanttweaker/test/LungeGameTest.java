package com.adibarra.enchanttweaker.test;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.HungerManager;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

public class LungeGameTest implements ETGameTest {

    /** every mix of both settings, food, and spear level */
    @GameTest
    public void lungeSettingsCoverEveryCombination(TestContext helper) {
        ServerPlayerEntity player = survivalPlayer(helper);
        for (boolean noWear : new boolean[]{false, true})
            for (boolean free : new boolean[]{false, true})
                for (int food : new int[]{0, 6, 20})
                    for (int level : new int[]{1, 3, 10}) {
                        settings(noWear, free);
                        Lunge lunge = lunge(helper, player, food, level);
                        String when = " (no_lunge_backlash=" + noWear + ", free_lunge=" + free + ", food " + food
                            + ", Lunge " + level + ", got " + lunge + ")";
                        ETTestHelper.assertTrue(helper, lunge.speed() > 0,
                            "Lunge should launch the player at any food level" + when);
                        ETTestHelper.assertTrue(helper, lunge.wear() == (noWear ? 0 : 1),
                            "The spear should only wear down while backlash is on" + when);
                        ETTestHelper.assertTrue(helper, lunge.exhaustion() == (free ? 0f : 4f * level),
                            "Lunge should only cost hunger when it isn't free" + when);
                        ETTestHelper.assertTrue(helper, player.getHungerManager().getFoodLevel() == food,
                            "The player's food must stay the same" + when);
                    }
        helper.complete();
    }

    @GameTest
    public void lungeSettingsKeepLaunchStrength(TestContext helper) {
        ServerPlayerEntity player = survivalPlayer(helper);
        for (int level : new int[]{1, 3, 10}) {
            settings(false, false);
            double vanilla = lunge(helper, player, 20, level).speed();
            settings(true, true);
            ETTestHelper.assertTrue(helper, lunge(helper, player, 20, level).speed() == vanilla,
                "Neither setting should change how far Lunge " + level + " launches you");
        }
        helper.complete();
    }

    @GameTest
    public void lungeSettingsChangeNothingInCreative(TestContext helper) {
        ServerPlayerEntity player = survivalPlayer(helper);
        player.changeGameMode(GameMode.CREATIVE);
        settings(false, false);
        Lunge vanilla = lunge(helper, player, 0, 3);
        ETTestHelper.assertTrue(helper, vanilla.speed() > 0 && vanilla.wear() == 0 && vanilla.exhaustion() == 0,
            "Lunge should already be free in creative (got " + vanilla + ")");
        settings(true, true);
        ETTestHelper.assertTrue(helper, lunge(helper, player, 0, 3).equals(vanilla),
            "The settings should change nothing in creative");
        helper.complete();
    }

    @GameTest
    public void freeLungeStillFailsWhileRiding(TestContext helper) {
        ServerPlayerEntity player = survivalPlayer(helper);
        Entity horse = helper.spawnEntity(EntityType.HORSE, 1, 2, 1);
        player.startRiding(horse, true, false);
        settings(true, true);
        ETTestHelper.assertTrue(helper, player.hasVehicle() && lunge(helper, player, 20, 3).speed() == 0,
            "Lunge should still do nothing while riding");
        player.stopRiding();
        horse.discard();
        helper.complete();
    }

    private record Lunge(double speed, int wear, float exhaustion) {
    }

    /** a connected player whose game mode is real, unlike the game's mock player */
    private static ServerPlayerEntity survivalPlayer(TestContext helper) {
        MinecraftServer server = helper.getWorld().getServer();
        ConnectedClientData cookie = ConnectedClientData
            .createDefault(new GameProfile(UUID.randomUUID(), "test-lunge-player"), false);
        ServerPlayerEntity player = new ServerPlayerEntity(server, helper.getWorld(), cookie.gameProfile(),
            cookie.syncedOptions());
        ClientConnection connection = new ClientConnection(NetworkSide.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerManager().onPlayerConnect(connection, player, cookie);
        ETTestHelper.trackServerPlayer(helper, player);
        player.changeGameMode(GameMode.SURVIVAL);
        return player;
    }

    private static void settings(boolean noWear, boolean free) {
        ETTestHelper
            .setConfig(Map.of("no_lunge_backlash", Boolean.toString(noWear), "free_lunge", Boolean.toString(free)));
    }

    private static Lunge lunge(TestContext helper, ServerPlayerEntity player, int food, int level) {
        ItemStack spear = new ItemStack(Items.DIAMOND_SPEAR);
        spear.addEnchantment(Enchants.of("lunge"), level);
        player.equipStack(EquipmentSlot.MAINHAND, spear);
        player.setVelocity(Vec3d.ZERO);
        player.getHungerManager().setFoodLevel(food);
        exhaustion(player, 0f);
        EnchantmentHelper.onAttack(helper.getWorld(), player);
        return new Lunge(player.getVelocity().horizontalLength(), spear.getDamage(), exhaustion(player, 0f));
    }

    /** gets the private exhaustion value and replaces it */
    private static float exhaustion(ServerPlayerEntity player, float replacement) {
        try {
            Field field = HungerManager.class.getDeclaredField("exhaustion");
            field.setAccessible(true);
            float current = field.getFloat(player.getHungerManager());
            field.setFloat(player.getHungerManager(), replacement);
            return current;
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("exhaustion reflection failed", e);
        }
    }
}
