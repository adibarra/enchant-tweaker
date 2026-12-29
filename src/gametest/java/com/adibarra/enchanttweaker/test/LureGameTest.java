package com.adibarra.enchanttweaker.test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;

import com.adibarra.enchanttweaker.ETConfig;

public class LureGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void highLureAlwaysGetsABite(TestContext helper) {
        for (int level : new int[]{6, 7, 10, 255})
            for (int cast = 0; cast < 20; cast++) {
                int ticks = ticksUntilBite(hook(helper, level), 600);
                helper.assertTrue(ticks > 20 && ticks < 600,
                    "Lure " + level + " should get a bite soon after casting (got " + ticks + " ticks)");
            }
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void highLureKeepsVanillaWhenModIsOff(TestContext helper) {
        MinecraftServer server = helper.getWorld().getServer();
        try {
            helper.assertTrue(
                ETConfig.createWorldSettings(server) && ETConfig.apply(Map.of("mod_enabled", "false"), server),
                "The mod should turn off for this world");
            helper.assertTrue(ticksUntilBite(hook(helper, 6), 3000) == 3000,
                "Lure VI should keep vanilla's behavior while the mod is off for a world");
        } finally {
            ETConfig.removeWorldSettings(server);
        }
        helper.complete();
    }

    /** the wait is 100 to 600 ticks, less 100 for each level */
    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void lureUpToFiveKeepsVanillaWaits(TestContext helper) {
        for (int level = 0; level <= 5; level++) {
            int shortest = Integer.MAX_VALUE;
            int longest = Integer.MIN_VALUE;
            for (int cast = 0; cast < 400; cast++) {
                FishingBobberEntity hook = hook(helper, level);
                fish(hook);
                int wait = get(hook, "waitCountdown");
                shortest = Math.min(shortest, wait);
                longest = Math.max(longest, wait);
            }
            int less = 100 * level;
            helper.assertTrue(
                shortest >= 100 - less && shortest < 150 - less && longest <= 600 - less && longest > 550 - less,
                "Lure " + level + " should keep vanilla waits (got " + shortest + " to " + longest + ")");
        }
        helper.complete();
    }

    /** a hook cast with a real rod, so the level goes through the enchantment */
    private static FishingBobberEntity hook(TestContext helper, int level) {
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        ItemStack rod = new ItemStack(Items.FISHING_ROD);
        if (level > 0)
            rod.addEnchantment(Enchants.LURE, level);
        int lureSpeed = (int) (EnchantmentHelper.getFishingTimeReduction(helper.getWorld(), rod, player) * 20.0F);
        return new FishingBobberEntity(player, helper.getWorld(), 0, lureSpeed, rod);
    }

    private static int ticksUntilBite(FishingBobberEntity hook, int limit) {
        for (int tick = 0; tick < limit; tick++) {
            fish(hook);
            if (get(hook, "hookCountdown") > 0)
                return tick;
        }
        return limit;
    }

    private static void fish(FishingBobberEntity hook) {
        try {
            Method method = FishingBobberEntity.class.getDeclaredMethod("tickFishingLogic", BlockPos.class);
            method.setAccessible(true);
            method.invoke(hook, hook.getBlockPos());
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("tickFishingLogic reflection failed", e);
        }
    }

    private static int get(FishingBobberEntity hook, String name) {
        try {
            Field field = FishingBobberEntity.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.getInt(hook);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(name + " reflection failed", e);
        }
    }
}
