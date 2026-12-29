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
import java.util.Optional;
import java.util.stream.Stream;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.Unit;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.ClientSideMerchant;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.GrindstoneDisenchantAccess;

public class ETTestHelper {
    static MinecraftServer server;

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

    /** fails the test with the message unless the condition holds */
    public static void assertTrue(GameTestHelper helper, boolean condition, String message) {
        helper.assertTrue(condition, Component.literal(message));
    }

    /** fails the test with the message when the condition holds */
    public static void assertFalse(GameTestHelper helper, boolean condition, String message) {
        helper.assertFalse(condition, Component.literal(message));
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

    private static final Map<GameTestHelper, List<ServerPlayer>> CREATED_SERVER_PLAYERS = new IdentityHashMap<>();

    @SuppressWarnings("removal")
    static ServerPlayer createServerPlayer(GameTestHelper helper, GameType mode) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        trackServerPlayer(helper, player);
        player.setGameMode(mode);
        return player;
    }

    private static void trackServerPlayer(GameTestHelper helper, ServerPlayer player) {
        synchronized (CREATED_SERVER_PLAYERS) {
            List<ServerPlayer> players = CREATED_SERVER_PLAYERS.get(helper);
            if (players != null) {
                players.add(player);
                return;
            }

            players = new ArrayList<>();
            List<ServerPlayer> trackedPlayers = players;
            try {
                helper.succeedIf(() -> {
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

    private static void removeServerPlayers(GameTestHelper helper, List<ServerPlayer> players) {
        PlayerList playerManager = helper.getLevel().getServer().getPlayerList();
        for (ServerPlayer player : players) {
            if (playerManager.getPlayer(player.getUUID()) == player) {
                playerManager.remove(player);
            } else {
                ServerLevel world = player.level();
                if (!player.isRemoved() && !world.getPlayers(entity -> entity == player).isEmpty()) {
                    world.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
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
    static ItemStack enchantedBook(Holder<Enchantment> enchantment, int level) {
        return EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, level));
    }

    /** combines two stacks through a real anvil and gets its output */
    static ItemStack anvilOutput(GameTestHelper helper, ItemStack first, ItemStack second) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        AnvilMenu handler = new AnvilMenu(0, player.getInventory());
        setAnvilInputs(handler, first, second);
        handler.createResult();
        return handler.getSlot(AnvilMenu.RESULT_SLOT).getItem();
    }

    static boolean containsEnchant(List<EnchantmentInstance> entries, Holder<Enchantment> enchantment) {
        for (EnchantmentInstance entry : entries) {
            if (entry.enchantment().equals(enchantment))
                return true;
        }
        return false;
    }

    /**
     * builds a merchant inventory offering the stack, with the payment already in
     * slot zero
     */
    static MerchantContainer buildMerchantInventory(Player player, ItemStack sellItem) {
        ClientSideMerchant merchant = new ClientSideMerchant(player);
        MerchantOffers offers = new MerchantOffers();
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 10), sellItem, 12, 1, 0.2f));
        merchant.overrideOffers(offers);
        MerchantContainer inv = new MerchantContainer(merchant);
        inv.setItem(0, new ItemStack(Items.EMERALD, 64));
        return inv;
    }

    /** equips a full set of diamond armor with the enchantment on every piece */
    static void equipArmorSet(LivingEntity entity, Holder<Enchantment> enchantment, int level) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        ItemStack[] armor = {new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE),
                new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS)};
        for (int i = 0; i < slots.length; i++) {
            armor[i].enchant(enchantment, level);
            entity.setItemSlot(slots[i], armor[i]);
        }
    }

    /** creates an experience orb two blocks above the test origin */
    static ExperienceOrb experienceOrb(GameTestHelper helper, int amount) {
        BlockPos pos = helper.absolutePos(new BlockPos(0, 2, 0));
        return new ExperienceOrb(helper.getLevel(), pos.getX(), pos.getY(), pos.getZ(), amount);
    }

    /**
     * sets the two input slots of an AnvilScreenHandler by directly writing to the
     * underlying SimpleContainer stacks list, bypassing the setChanged callback
     * chain that would otherwise NPE in broadcastChanges during tests
     */
    static void setAnvilInputs(AnvilMenu handler, ItemStack first, ItemStack second) {
        try {
            Field inputField = ItemCombinerMenu.class.getDeclaredField("inputSlots");
            inputField.setAccessible(true);
            Object inv = inputField.get(handler);
            Field stacksField = null;
            for (Class<?> type = inv.getClass(); type != null; type = type.getSuperclass()) {
                try {
                    stacksField = type.getDeclaredField("items");
                    break;
                } catch (NoSuchFieldException ignored) {
                }
            }
            if (stacksField == null)
                throw new NoSuchFieldException("items");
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
            Method m = AnvilMenu.class.getDeclaredMethod("calculateIncreasedRepairCost", int.class);
            m.setAccessible(true);
            return (int) m.invoke(null, cost);
        } catch (Exception e) {
            throw new RuntimeException("calculateIncreasedRepairCost reflection failed", e);
        }
    }

    /** calls the protected PersistentProjectileEntity.onEntityHit via reflection */
    static void hitEntity(AbstractArrow projectile, Entity target) {
        try {
            Method m = AbstractArrow.class.getDeclaredMethod("onHitEntity", EntityHitResult.class);
            m.setAccessible(true);
            m.invoke(projectile, new EntityHitResult(target));
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("onHitEntity reflection failed", e);
        }
    }

    /**
     * calls the private CrossbowItem.tryLoadProjectiles via reflection and gets the
     * projectiles it charged
     */
    static List<ItemStack> loadProjectiles(LivingEntity shooter, ItemStack crossbow) {
        try {
            Method m = CrossbowItem.class.getDeclaredMethod("tryLoadProjectiles", LivingEntity.class, ItemStack.class);
            m.setAccessible(true);
            m.invoke(null, shooter, crossbow);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("tryLoadProjectiles reflection failed", e);
        }
        ChargedProjectiles charged = crossbow.get(DataComponents.CHARGED_PROJECTILES);
        return charged != null ? charged.itemCopies() : List.of();
    }

    /**
     * calls the protected ProjectileWeaponItem.useAmmo for a single shot via
     * reflection
     */
    static ItemStack getProjectile(ItemStack weapon, ItemStack projectile, LivingEntity shooter) {
        try {
            Method m = ProjectileWeaponItem.class.getDeclaredMethod("useAmmo", ItemStack.class, ItemStack.class,
                LivingEntity.class, boolean.class);
            m.setAccessible(true);
            return (ItemStack) m.invoke(null, weapon, projectile, shooter, false);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("useAmmo reflection failed", e);
        }
    }

    /**
     * reads the private ThrownTrident.dealtDamage flag, which starts a loyalty
     * return
     */
    static boolean tridentDealtDamage(ThrownTrident trident) {
        try {
            Field f = ThrownTrident.class.getDeclaredField("dealtDamage");
            f.setAccessible(true);
            return (boolean) f.get(trident);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("dealtDamage reflection failed", e);
        }
    }

    /**
     * calls ExperienceOrb.repairPlayerItems(ServerPlayer, int) via reflection
     */
    static int repairPlayerGears(ExperienceOrb orb, ServerPlayer player, int amount) {
        try {
            Method m = ExperienceOrb.class.getDeclaredMethod("repairPlayerItems", ServerPlayer.class, int.class);
            m.setAccessible(true);
            return (int) m.invoke(orb, player, amount);
        } catch (Exception e) {
            throw new RuntimeException("repairPlayerItems reflection failed", e);
        }
    }

    /**
     * sets the itemName field on AnvilMenu via reflection (field is private)
     */
    static void setAnvilNewName(AnvilMenu handler, String name) {
        try {
            Field f = AnvilMenu.class.getDeclaredField("itemName");
            f.setAccessible(true);
            f.set(handler, name);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("setAnvilNewName reflection failed", e);
        }
    }

    /**
     * exposes the handler's shared input inventory via the duck interface
     */
    private static Container grindstoneInput(GrindstoneMenu handler) {
        return ((GrindstoneDisenchantAccess) handler).enchanttweaker$getInput();
    }

    /** places both grindstone inputs and recomputes the result */
    static void placeAndUpdate(GrindstoneMenu handler, ItemStack slot0, ItemStack slot1) {
        Container input = grindstoneInput(handler);
        input.setItem(0, slot0);
        input.setItem(1, slot1);
        handler.slotsChanged(input);
    }

    /** reads the real result from output slot two */
    static ItemStack resultStack(GrindstoneMenu handler) {
        return handler.getSlot(2).getItem();
    }

    /** takes the grindstone result and asserts the cursor got all of it */
    static void pickupResult(GameTestHelper helper, GrindstoneMenu handler, ServerPlayer player) {
        ItemStack expected = resultStack(handler).copy();
        handler.clicked(GrindstoneMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
        ETTestHelper.assertTrue(helper, !expected.isEmpty() && ItemStack.matches(expected, handler.getCarried()),
            "Taking the grindstone result must actually deliver the complete preview to the cursor");
        ETTestHelper.assertTrue(helper, resultStack(handler).isEmpty(),
            "Taking the result must not leave another output behind");
    }

    /** applies the attributes of newly equipped items right away */
    static void applyEquipment(LivingEntity entity) {
        try {
            Method m = LivingEntity.class.getDeclaredMethod("detectEquipmentUpdates");
            m.setAccessible(true);
            m.invoke(entity);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("detectEquipmentUpdates reflection failed", e);
        }
    }

    /** what an enchanting table can offer on an item at a power */
    static List<EnchantmentInstance> tableEntries(ItemStack stack, int power) {
        return EnchantmentHelper.getAvailableEnchantmentResults(power, stack,
            Enchants.registry().get(EnchantmentTags.IN_ENCHANTING_TABLE).orElseThrow().stream());
    }

    /** whether random enchanting can still pick an enchantment for a book */
    static boolean canBePicked(Holder<Enchantment> enchantment) {
        return containsEnchant(
            EnchantmentHelper.getAvailableEnchantmentResults(30, new ItemStack(Items.BOOK), Stream.of(enchantment)),
            enchantment);
    }

    /** counts distinct enchantments including curses */
    static int enchantCount(ItemStack stack) {
        return EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet().size();
    }

    /** finds the first matching player inventory stack */
    static ItemStack findInInventory(ServerPlayer player, Item item) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(item))
                return s;
        }
        return ItemStack.EMPTY;
    }

    /**
     * calls protected LivingEntity.getDamageAfterMagicAbsorb(DamageSource, float)
     * via reflection
     */
    static float modifyAppliedDamage(LivingEntity entity, DamageSource source, float damage) {
        try {
            Method m = LivingEntity.class.getDeclaredMethod("getDamageAfterMagicAbsorb", DamageSource.class,
                float.class);
            m.setAccessible(true);
            return (float) m.invoke(entity, source, damage);
        } catch (Exception e) {
            throw new RuntimeException("getDamageAfterMagicAbsorb reflection failed", e);
        }
    }

    static float[] snapshotRainGradient(ServerLevel world) {
        try {
            Field rg = Level.class.getDeclaredField("rainLevel");
            rg.setAccessible(true);
            Field rgp = Level.class.getDeclaredField("oRainLevel");
            rgp.setAccessible(true);
            return new float[]{rg.getFloat(world), rgp.getFloat(world)};
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("snapshotRainGradient reflection failed", e);
        }
    }

    static void restoreRainGradient(ServerLevel world, float[] gradients) {
        try {
            Field rg = Level.class.getDeclaredField("rainLevel");
            rg.setAccessible(true);
            rg.setFloat(world, gradients[0]);
            Field rgp = Level.class.getDeclaredField("oRainLevel");
            rgp.setAccessible(true);
            rgp.setFloat(world, gradients[1]);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("restoreRainGradient reflection failed", e);
        }
    }

    /**
     * forces Level.rainLevel so world.isRaining() immediately reflects the desired
     * state `setWeatherParameters()` sets the rain flag but the gradient updates
     * lazily one tick at a time
     */
    static void forceRainGradient(ServerLevel world, float gradient) {
        restoreRainGradient(world, new float[]{gradient, gradient});
    }

    /** the enchanted book a novice librarian would offer for a seed */
    static MerchantOffer librarianBook(GameTestHelper helper, long seed) {
        ServerLevel level = helper.getLevel();
        ResourceKey<VillagerTrade> trade = ResourceKey.create(Registries.VILLAGER_TRADE,
            Identifier.withDefaultNamespace("librarian/1/emerald_and_book_enchanted_book"));
        return offer(helper, level.registryAccess().lookupOrThrow(Registries.VILLAGER_TRADE).getOrThrow(trade).value(),
            librarian(level), seed);
    }

    static Villager librarian(ServerLevel level) {
        Villager villager = EntityType.VILLAGER.create(level, EntitySpawnReason.LOAD);
        villager.setVillagerData(
            villager.getVillagerData().withProfession(level.registryAccess(), VillagerProfession.LIBRARIAN));
        return villager;
    }

    /** what a trader would offer for a trade and seed */
    static @Nullable MerchantOffer offer(GameTestHelper helper, VillagerTrade trade, Entity trader, long seed) {
        ServerLevel level = helper.getLevel();
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
            .withParameter(LootContextParams.THIS_ENTITY, trader)
            .withParameter(LootContextParams.ADDITIONAL_COST_COMPONENT_ALLOWED, Unit.INSTANCE)
            .create(LootContextParamSets.VILLAGER_TRADE);
        return trade.getOffer(new LootContext.Builder(params).withOptionalRandomSeed(seed).create(Optional.empty()));
    }
}
