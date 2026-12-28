package com.adibarra.enchanttweaker.test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ChargedProjectilesComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.EnchantedBookItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.screen.ForgingScreenHandler;
import net.minecraft.screen.GrindstoneScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.village.MerchantInventory;
import net.minecraft.village.SimpleMerchant;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;
import net.minecraft.world.GameMode;
import net.minecraft.world.World;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.GrindstoneDisenchantAccess;

class ETTestHelper {

    static void setCapmod(boolean enabled) {
        setConfigValue("capmod_enabled", String.valueOf(enabled));
    }

    static void setEnchantCap(String key, int level) {
        setConfigValue(key, String.valueOf(level));
    }

    static void setFeature(String key, boolean on) {
        setConfigValue(key, String.valueOf(on));
    }

    static void setConfigValue(String key, String value) {
        setConfig(Map.of(key, value));
    }

    /** writes config values in memory only and republishes them to gameplay */
    static void setConfig(Map<String, String> values) {
        ETConfig.storage().setAll(values);
        ETConfig.refresh();
    }

    /** numbers every enchantment that has a setting with the prefix */
    static Map<String, Integer> numberedKeys(String prefix, int first) {
        Map<String, Integer> numbers = new LinkedHashMap<>();
        for (String key : ETConfigSchema.defaults().keySet()) {
            if (key.startsWith(prefix))
                numbers.put(key.substring(prefix.length()), first + numbers.size());
        }
        return numbers;
    }

    static Map<String, String> snapshotConfig(String... keys) {
        Map<String, String> values = new LinkedHashMap<>();
        for (String key : keys) {
            String value = ETConfig.storage().getOrDefault(key, null);
            if (value == null)
                throw new IllegalArgumentException("missing config key: " + key);
            values.put(key, value);
        }
        return values;
    }

    private static final Map<TestContext, List<ServerPlayerEntity>> CREATED_SERVER_PLAYERS = new IdentityHashMap<>();

    @SuppressWarnings("removal")
    static ServerPlayerEntity createServerPlayer(TestContext helper, GameMode mode) {
        ServerPlayerEntity player = helper.createMockCreativeServerPlayerInWorld();
        trackServerPlayer(helper, player);
        player.changeGameMode(mode);
        return player;
    }

    private static void trackServerPlayer(TestContext helper, ServerPlayerEntity player) {
        synchronized (CREATED_SERVER_PLAYERS) {
            List<ServerPlayerEntity> players = CREATED_SERVER_PLAYERS.get(helper);
            if (players != null) {
                players.add(player);
                return;
            }

            players = new ArrayList<>();
            List<ServerPlayerEntity> trackedPlayers = players;
            try {
                helper.addFinalTask(() -> {
                    try {
                        removeServerPlayers(helper, trackedPlayers);
                    } finally {
                        synchronized (CREATED_SERVER_PLAYERS) {
                            CREATED_SERVER_PLAYERS.remove(helper);
                        }
                    }
                });
                CREATED_SERVER_PLAYERS.put(helper, players);
                players.add(player);
                return;
            } catch (IllegalStateException exception) {
                if (!"This test already has final clause".equals(exception.getMessage()))
                    throw exception;
            }
        }

        removeServerPlayers(helper, List.of(player));
    }

    private static void removeServerPlayers(TestContext helper, List<ServerPlayerEntity> players) {
        PlayerManager playerManager = helper.getWorld().getServer().getPlayerManager();
        for (ServerPlayerEntity player : players) {
            if (playerManager.getPlayer(player.getUuid()) == player) {
                playerManager.remove(player);
            } else {
                ServerWorld world = player.getServerWorld();
                if (!player.isRemoved() && !world.getPlayers(entity -> entity == player).isEmpty()) {
                    world.removePlayer(player, Entity.RemovalReason.DISCARDED);
                }
            }
        }
    }

    static Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    /**
     * creates an empty properties file in the config directory, named with the
     * prefix
     */
    static Path createConfigFixture(String prefix) {
        try {
            return Files.createTempFile(configDir(), prefix, ".properties");
        } catch (IOException e) {
            throw new RuntimeException("failed to create config fixture", e);
        }
    }

    /**
     * deletes a fixture made by createConfigFixture, refusing any path outside the
     * config directory or without the et- prefix
     */
    static void deleteConfigFixture(Path path) {
        if (path == null || !configDir().equals(path.getParent()) || path.getFileName() == null
            || !path.getFileName().toString().startsWith("et-")) {
            return;
        }
        try {
            if (Files.exists(path, LinkOption.NOFOLLOW_LINKS))
                Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }

    /** creates an enchanted book with one stored enchantment */
    static ItemStack enchantedBook(Enchantment enchantment, int level) {
        return EnchantedBookItem.forEnchantment(new EnchantmentLevelEntry(enchantment, level));
    }

    /** combines two stacks through a real anvil and gets its output */
    static ItemStack anvilOutput(TestContext helper, ItemStack first, ItemStack second) {
        PlayerEntity player = helper.createMockPlayer(GameMode.SURVIVAL);
        AnvilScreenHandler handler = new AnvilScreenHandler(0, player.getInventory());
        setAnvilInputs(handler, first, second);
        handler.updateResult();
        return handler.getSlot(AnvilScreenHandler.OUTPUT_ID).getStack();
    }

    static boolean containsEnchant(List<EnchantmentLevelEntry> entries, Enchantment enchantment) {
        for (EnchantmentLevelEntry entry : entries) {
            if (entry.enchantment == enchantment)
                return true;
        }
        return false;
    }

    /**
     * builds a merchant inventory offering the stack, with the payment already in
     * slot zero
     */
    static MerchantInventory buildMerchantInventory(PlayerEntity player, ItemStack sellItem) {
        SimpleMerchant merchant = new SimpleMerchant(player);
        TradeOfferList offers = new TradeOfferList();
        offers.add(new TradeOffer(new TradedItem(Items.EMERALD, 10), sellItem, 12, 1, 0.2f));
        merchant.setOffersFromServer(offers);
        MerchantInventory inv = new MerchantInventory(merchant);
        inv.setStack(0, new ItemStack(Items.EMERALD, 64));
        return inv;
    }

    /** equips a full set of diamond armor with the enchantment on every piece */
    static void equipArmorSet(LivingEntity entity, Enchantment enchantment, int level) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        ItemStack[] armor = {new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE),
                new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS)};
        for (int i = 0; i < slots.length; i++) {
            armor[i].addEnchantment(enchantment, level);
            entity.equipStack(slots[i], armor[i]);
        }
    }

    /** creates an experience orb two blocks above the test origin */
    static ExperienceOrbEntity experienceOrb(TestContext helper, int amount) {
        BlockPos pos = helper.getAbsolutePos(new BlockPos(0, 2, 0));
        return new ExperienceOrbEntity(helper.getWorld(), pos.getX(), pos.getY(), pos.getZ(), amount);
    }

    /** calls the protected Enchantment.canAccept via reflection */
    static boolean canAccept(Enchantment enchantment, Enchantment other) {
        try {
            Method m = Enchantment.class.getDeclaredMethod("canAccept", Enchantment.class);
            m.setAccessible(true);
            return (boolean) m.invoke(enchantment, other);
        } catch (Exception e) {
            throw new RuntimeException("canAccept reflection failed", e);
        }
    }

    /** calls the protected Enchantment.isAcceptableItem via reflection */
    static boolean isAcceptableItem(Enchantment enchantment, ItemStack stack) {
        try {
            Method m = Enchantment.class.getDeclaredMethod("isAcceptableItem", ItemStack.class);
            m.setAccessible(true);
            return (boolean) m.invoke(enchantment, stack);
        } catch (Exception e) {
            throw new RuntimeException("isAcceptableItem reflection failed", e);
        }
    }

    /**
     * sets the two input slots of an AnvilScreenHandler by directly writing to the
     * underlying SimpleInventory stacks list, bypassing the markDirty callback
     * chain that would otherwise NPE in sendContentUpdates during tests
     */
    static void setAnvilInputs(AnvilScreenHandler handler, ItemStack first, ItemStack second) {
        try {
            Field inputField = ForgingScreenHandler.class.getDeclaredField("input");
            inputField.setAccessible(true);
            Object inv = inputField.get(handler);
            Field stacksField = null;
            for (Class<?> type = inv.getClass(); type != null; type = type.getSuperclass()) {
                try {
                    stacksField = type.getDeclaredField("heldStacks");
                    break;
                } catch (NoSuchFieldException ignored) {
                }
            }
            if (stacksField == null)
                throw new NoSuchFieldException("heldStacks");
            stacksField.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<ItemStack> stacks = (List<ItemStack>) stacksField.get(inv);
            stacks.set(0, first);
            stacks.set(1, second);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("setAnvilInputs reflection failed", e);
        }
    }

    /** calls static AnvilScreenHandler.getNextCost via reflection */
    static int getNextAnvilCost(int cost) {
        try {
            Method m = AnvilScreenHandler.class.getDeclaredMethod("getNextCost", int.class);
            m.setAccessible(true);
            return (int) m.invoke(null, cost);
        } catch (Exception e) {
            throw new RuntimeException("getNextCost reflection failed", e);
        }
    }

    /** calls the private ExperienceOrbEntity.getMendingRepairCost via reflection */
    static int getMendingRepairCost(ExperienceOrbEntity orb, int repairAmount) {
        try {
            Method m = ExperienceOrbEntity.class.getDeclaredMethod("getMendingRepairCost", int.class);
            m.setAccessible(true);
            return (int) m.invoke(orb, repairAmount);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("getMendingRepairCost reflection failed", e);
        }
    }

    /** calls the protected PersistentProjectileEntity.onEntityHit via reflection */
    static void hitEntity(PersistentProjectileEntity projectile, Entity target) {
        try {
            Method m = PersistentProjectileEntity.class.getDeclaredMethod("onEntityHit", EntityHitResult.class);
            m.setAccessible(true);
            m.invoke(projectile, new EntityHitResult(target));
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("onEntityHit reflection failed", e);
        }
    }

    /**
     * calls the private CrossbowItem.loadProjectiles via reflection and gets the
     * projectiles it charged
     */
    static List<ItemStack> loadProjectiles(LivingEntity shooter, ItemStack crossbow) {
        try {
            Method m = CrossbowItem.class.getDeclaredMethod("loadProjectiles", LivingEntity.class, ItemStack.class);
            m.setAccessible(true);
            m.invoke(null, shooter, crossbow);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("loadProjectiles reflection failed", e);
        }
        ChargedProjectilesComponent charged = crossbow.get(DataComponentTypes.CHARGED_PROJECTILES);
        return charged != null ? charged.getProjectiles() : List.of();
    }

    /**
     * calls the protected RangedWeaponItem.getProjectile for a single shot via
     * reflection
     */
    static ItemStack getProjectile(ItemStack weapon, ItemStack projectile, LivingEntity shooter) {
        try {
            Method m = RangedWeaponItem.class.getDeclaredMethod("getProjectile", ItemStack.class, ItemStack.class,
                LivingEntity.class, boolean.class);
            m.setAccessible(true);
            return (ItemStack) m.invoke(null, weapon, projectile, shooter, false);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("getProjectile reflection failed", e);
        }
    }

    /**
     * reads the private TridentEntity.dealtDamage flag, which starts a loyalty
     * return
     */
    static boolean tridentDealtDamage(TridentEntity trident) {
        try {
            Field f = TridentEntity.class.getDeclaredField("dealtDamage");
            f.setAccessible(true);
            return (boolean) f.get(trident);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("dealtDamage reflection failed", e);
        }
    }

    /**
     * reapplies the soul speed boost via reflection, which is where boots lose
     * durability
     */
    static void refreshSoulSpeedBoost(LivingEntity entity) {
        try {
            Method remove = LivingEntity.class.getDeclaredMethod("removeSoulSpeedBoost");
            remove.setAccessible(true);
            Method add = LivingEntity.class.getDeclaredMethod("addSoulSpeedBoostIfNeeded");
            add.setAccessible(true);
            remove.invoke(entity);
            add.invoke(entity);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("soul speed reflection failed", e);
        }
    }

    /**
     * calls ExperienceOrbEntity.repairPlayerGears(PlayerEntity, int) via reflection
     */
    static int repairPlayerGears(ExperienceOrbEntity orb, PlayerEntity player, int amount) {
        try {
            Method m = ExperienceOrbEntity.class.getDeclaredMethod("repairPlayerGears", PlayerEntity.class, int.class);
            m.setAccessible(true);
            return (int) m.invoke(orb, player, amount);
        } catch (Exception e) {
            throw new RuntimeException("repairPlayerGears reflection failed", e);
        }
    }

    /**
     * sets the newItemName field on AnvilScreenHandler via reflection (field is
     * private)
     */
    static void setAnvilNewName(AnvilScreenHandler handler, String name) {
        try {
            Field f = AnvilScreenHandler.class.getDeclaredField("newItemName");
            f.setAccessible(true);
            f.set(handler, name);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("setAnvilNewName reflection failed", e);
        }
    }

    /**
     * exposes the handler's shared input inventory via the duck interface
     */
    private static Inventory grindstoneInput(GrindstoneScreenHandler handler) {
        return ((GrindstoneDisenchantAccess) handler).enchanttweaker$getInput();
    }

    /** places both grindstone inputs and recomputes the result */
    static void placeAndUpdate(GrindstoneScreenHandler handler, ItemStack slot0, ItemStack slot1) {
        Inventory input = grindstoneInput(handler);
        input.setStack(0, slot0);
        input.setStack(1, slot1);
        handler.onContentChanged(input);
    }

    /** reads the real result from output slot two */
    static ItemStack resultStack(GrindstoneScreenHandler handler) {
        return handler.getSlot(2).getStack();
    }

    /** takes the grindstone result and asserts the cursor got all of it */
    static void pickupResult(TestContext helper, GrindstoneScreenHandler handler, ServerPlayerEntity player) {
        ItemStack expected = resultStack(handler).copy();
        handler.onSlotClick(GrindstoneScreenHandler.OUTPUT_ID, 0, SlotActionType.PICKUP, player);
        helper.assertTrue(!expected.isEmpty() && ItemStack.areEqual(expected, handler.getCursorStack()),
            "Taking the grindstone result must actually deliver the complete preview to the cursor");
        helper.assertTrue(resultStack(handler).isEmpty(), "Taking the result must not leave another output behind");
    }

    /** counts distinct enchantments including curses */
    static int enchantCount(ItemStack stack) {
        return EnchantmentHelper.getEnchantments(stack).getEnchantments().size();
    }

    /** finds the first matching player inventory stack */
    static ItemStack findInInventory(ServerPlayerEntity player, Item item) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (s.isOf(item))
                return s;
        }
        return ItemStack.EMPTY;
    }

    /**
     * calls protected LivingEntity.modifyAppliedDamage(DamageSource, float) via
     * reflection
     */
    static float modifyAppliedDamage(LivingEntity entity, DamageSource source, float damage) {
        try {
            Method m = LivingEntity.class.getDeclaredMethod("modifyAppliedDamage", DamageSource.class, float.class);
            m.setAccessible(true);
            return (float) m.invoke(entity, source, damage);
        } catch (Exception e) {
            throw new RuntimeException("modifyAppliedDamage reflection failed", e);
        }
    }

    static float[] snapshotRainGradient(ServerWorld world) {
        try {
            Field rg = World.class.getDeclaredField("rainGradient");
            rg.setAccessible(true);
            Field rgp = World.class.getDeclaredField("rainGradientPrev");
            rgp.setAccessible(true);
            return new float[]{rg.getFloat(world), rgp.getFloat(world)};
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("snapshotRainGradient reflection failed", e);
        }
    }

    static void restoreRainGradient(ServerWorld world, float[] gradients) {
        try {
            Field rg = World.class.getDeclaredField("rainGradient");
            rg.setAccessible(true);
            rg.setFloat(world, gradients[0]);
            Field rgp = World.class.getDeclaredField("rainGradientPrev");
            rgp.setAccessible(true);
            rgp.setFloat(world, gradients[1]);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("restoreRainGradient reflection failed", e);
        }
    }

    /**
     * forces world.rainGradient so world.isRaining() immediately reflects the
     * desired state `World.setWeather()` sets the rain flag but the gradient
     * updates lazily one tick at a time
     */
    static void forceRainGradient(ServerWorld world, float gradient) {
        restoreRainGradient(world, new float[]{gradient, gradient});
    }
}
