package com.adibarra.enchanttweaker.test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameType;

import com.adibarra.enchanttweaker.ETConfig;

public class LureGameTest implements ETGameTest {

    @GameTest
    public void highLureAlwaysGetsABite(GameTestHelper helper) {
        for (int level : new int[]{6, 7, 10, 255})
            for (int cast = 0; cast < 20; cast++) {
                int ticks = ticksUntilBite(hook(helper, level), 600);
                ETTestHelper.assertTrue(helper, ticks > 20 && ticks < 600,
                    "Lure " + level + " should get a bite soon after casting (got " + ticks + " ticks)");
            }
        helper.succeed();
    }

    @GameTest
    public void highLureKeepsVanillaWhenModIsOff(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        try {
            ETTestHelper.assertTrue(helper,
                ETConfig.createWorldSettings(server) && ETConfig.apply(Map.of("mod_enabled", "false"), server),
                "The mod should turn off for this world");
            ETTestHelper.assertTrue(helper, ticksUntilBite(hook(helper, 6), 3000) == 3000,
                "Lure VI should keep vanilla's behavior while the mod is off for a world");
        } finally {
            ETConfig.removeWorldSettings(server);
        }
        helper.succeed();
    }

    /** the wait is 100 to 600 ticks, less 100 for each level */
    @GameTest
    public void lureUpToFiveKeepsVanillaWaits(GameTestHelper helper) {
        for (int level = 0; level <= 5; level++) {
            int shortest = Integer.MAX_VALUE;
            int longest = Integer.MIN_VALUE;
            for (int cast = 0; cast < 400; cast++) {
                FishingHook hook = hook(helper, level);
                fish(hook);
                int wait = get(hook, "timeUntilLured");
                shortest = Math.min(shortest, wait);
                longest = Math.max(longest, wait);
            }
            int less = 100 * level;
            ETTestHelper.assertTrue(helper,
                shortest >= 100 - less && shortest < 150 - less && longest <= 600 - less && longest > 550 - less,
                "Lure " + level + " should keep vanilla waits (got " + shortest + " to " + longest + ")");
        }
        helper.succeed();
    }

    /** a hook cast with a real rod, so the level goes through the enchantment */
    private static FishingHook hook(GameTestHelper helper, int level) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack rod = new ItemStack(Items.FISHING_ROD);
        if (level > 0)
            rod.enchant(Enchants.LURE, level);
        int lureSpeed = (int) (EnchantmentHelper.getFishingTimeReduction(helper.getLevel(), rod, player) * 20.0F);
        return new FishingHook(player, helper.getLevel(), 0, lureSpeed);
    }

    private static int ticksUntilBite(FishingHook hook, int limit) {
        for (int tick = 0; tick < limit; tick++) {
            fish(hook);
            if (get(hook, "nibble") > 0)
                return tick;
        }
        return limit;
    }

    private static void fish(FishingHook hook) {
        try {
            Method method = FishingHook.class.getDeclaredMethod("catchingFish", BlockPos.class);
            method.setAccessible(true);
            method.invoke(hook, hook.blockPosition());
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("catchingFish reflection failed", e);
        }
    }

    private static int get(FishingHook hook, String name) {
        try {
            Field field = FishingHook.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.getInt(hook);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(name + " reflection failed", e);
        }
    }
}
