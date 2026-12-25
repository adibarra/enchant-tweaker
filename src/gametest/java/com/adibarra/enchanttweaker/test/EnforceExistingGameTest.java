package com.adibarra.enchanttweaker.test;

import java.util.Map;

import net.minecraft.block.Blocks;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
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

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void enforceExistingUpdatesWornAttributes(TestContext helper) {
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.addEnchantment(Enchants.RESPIRATION, 3);
        ZombieEntity wearer = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        wearer.equipStack(EquipmentSlot.HEAD, helmet);
        ETTestHelper.setConfig(Map.of("capmod_enabled", "true", "respiration", "1", "disable_enchantments_enabled",
            "false", "disable_enchantments", "respiration", "enforce_existing", "false"));
        assertOxygenBonus(helper, wearer, 3, "without enforcement");
        ETTestHelper.setConfigValue("enforce_existing", "true");
        assertOxygenBonus(helper, wearer, 1, "after enforcing a cap of 1");
        ETTestHelper.setConfigValue("disable_enchantments_enabled", "true");
        assertOxygenBonus(helper, wearer, 0, "after disabling it");
        ETTestHelper.setConfigValue("enforce_existing", "false");
        assertOxygenBonus(helper, wearer, 3, "after turning enforcement off");
        ETTestHelper.setConfigValue("enforce_existing", "true");
        wearer.equipStack(EquipmentSlot.HEAD, ItemStack.EMPTY);
        assertOxygenBonus(helper, wearer, 0, "after taking the helmet off in the same tick");
        helper.complete();
    }

    private static void assertOxygenBonus(TestContext helper, ZombieEntity wearer, double expected, String when) {
        ETTestHelper.applyEquipment(wearer);
        double bonus = wearer.getAttributeValue(EntityAttributes.GENERIC_OXYGEN_BONUS);
        helper.assertTrue(bonus == expected,
            when + ", worn Respiration III should act as level " + expected + " (got " + bonus + ")");
        helper.assertTrue(wearer.getAttributeValue(EntityAttributes.GENERIC_ARMOR) == wearer.getArmor(),
            "the armor itself must keep protecting " + when);
    }

    @GameTest(
        templateName = EMPTY_STRUCTURE)
    public void enforceExistingUpdatesSoulSpeedWhileWalking(TestContext helper) {
        helper.setBlockState(new BlockPos(0, 1, 0), Blocks.SOUL_SAND.getDefaultState());
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        boots.addEnchantment(Enchants.SOUL_SPEED, 3);
        ZombieEntity wearer = helper.spawnMob(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        double walking = wearer.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        wearer.setOnGround(true);
        wearer.equipStack(EquipmentSlot.FEET, boots);
        ETTestHelper.setConfig(Map.of("disable_enchantments_enabled", "true", "disable_enchantments", "soul_speed",
            "enforce_existing", "false"));
        ETTestHelper.applyEquipment(wearer);
        EnchantmentHelper.applyLocationBasedEffects(helper.getWorld(), wearer);
        helper.assertTrue(wearer.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED) > walking,
            "without enforcement Soul Speed must still speed up walking on soul sand");

        ETTestHelper.setConfigValue("enforce_existing", "true");
        ETTestHelper.applyEquipment(wearer);
        helper.assertTrue(wearer.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED) == walking,
            "with enforcement a disabled Soul Speed must stop at once");
        helper.complete();
    }
}
