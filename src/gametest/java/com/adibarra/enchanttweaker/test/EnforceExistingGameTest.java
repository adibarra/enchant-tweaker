package com.adibarra.enchanttweaker.test;

import java.util.Map;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public class EnforceExistingGameTest implements ETGameTest {

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void enforceExistingCapsLevelsWithoutChangingItems(TestContext helper) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(Enchants.SHARPNESS, 7);
        ServerWorld world = helper.getWorld();
        ZombieEntity target = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        DamageSource source = world.getDamageSources().generic();
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "sharpness", "5", "enforce_existing", "false"));
        helper.assertTrue(EnchantmentHelper.getLevel(Enchants.SHARPNESS, sword) == 7,
            "without enforcement the stored Sharpness VII must count as VII");
        helper.assertTrue(EnchantmentHelper.getDamage(world, sword, target, source, 0) == 4.0f,
            "without enforcement Sharpness VII must add 4 damage");

        ETTestHelper.setConfigValue("enforce_existing", "true");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchants.SHARPNESS, sword) == 5,
            "with enforcement Sharpness VII must act as the Sharpness V cap");
        helper.assertTrue(EnchantmentHelper.getDamage(world, sword, target, source, 0) == 3.0f,
            "with enforcement Sharpness VII must add Sharpness V damage");
        helper.assertTrue(EnchantmentHelper.getEnchantments(sword).getLevel(Enchants.SHARPNESS) == 7,
            "enforcement must not rewrite the stored level");

        ETTestHelper.setConfigValue("capmod_enabled", "false");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchants.SHARPNESS, sword) == 7,
            "caps must not apply while maximum levels are not modified");
        helper.complete();
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void enforceExistingIgnoresDisabledEnchantments(TestContext helper) {
        ItemStack chestplate = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chestplate.addEnchantment(Enchants.PROTECTION, 4);
        chestplate.addEnchantment(Enchants.MENDING, 1);
        ZombieEntity wearer = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        wearer.equipStack(EquipmentSlot.CHEST, chestplate);
        DamageSource source = helper.getWorld().getDamageSources().generic();
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "true", "disable_enchantments",
            "mending,protection", "enforce_existing", "false"));
        helper.assertTrue(EnchantmentHelper.getLevel(Enchants.MENDING, chestplate) == 1,
            "without enforcement an existing disabled Mending must still work");
        helper.assertTrue(EnchantmentHelper.getProtectionAmount(helper.getWorld(), wearer, source) == 4,
            "without enforcement an existing disabled Protection IV must still protect");

        ETTestHelper.setConfigValue("enforce_existing", "true");
        helper.assertTrue(EnchantmentHelper.getLevel(Enchants.MENDING, chestplate) == 0,
            "with enforcement a disabled Mending must act as missing");
        helper.assertTrue(EnchantmentHelper.getProtectionAmount(helper.getWorld(), wearer, source) == 0,
            "with enforcement a disabled Protection must not protect");
        helper.assertTrue(EnchantmentHelper.getEnchantments(chestplate).getLevel(Enchants.MENDING) == 1,
            "enforcement must not remove the stored enchantment");
        helper.complete();
    }
}
