package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.EnforcedAttributes;

/**
 * @description worn items follow changed limits without being put on again
 * @environment server
 */
@Mixin(LivingEntity.class)
public abstract class EnforceExistingAttributesMixin {

    @Unique
    private long enchanttweaker$enforcedRevision = -1;

    @Unique
    private boolean enchanttweaker$enforced;

    @Shadow
    private ItemStack syncedBodyArmorStack;

    @Shadow
    protected abstract ItemStack getSyncedHandStack(EquipmentSlot slot);

    @Shadow
    protected abstract ItemStack getSyncedArmorStack(EquipmentSlot slot);

    @Shadow
    public abstract ItemStack getEquippedStack(EquipmentSlot slot);

    /** runs before the game compares items, so it still sees the old ones */
    @Inject(
        method = "sendEquipmentChanges()V",
        at = @At("HEAD"))
    private void enchanttweaker$enforceExisting$refreshAttributes(CallbackInfo ci) {
        long revision = EnforcedAttributes.revision();
        if (enchanttweaker$enforcedRevision == revision)
            return;
        enchanttweaker$enforcedRevision = revision;
        boolean wasEnforced = enchanttweaker$enforced;
        enchanttweaker$enforced = ETConfig.enabled("enforce_existing");
        if (!wasEnforced && !enchanttweaker$enforced)
            return;
        LivingEntity self = (LivingEntity) (Object) this;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack applied = switch (slot.getType()) {
                case HAND -> getSyncedHandStack(slot);
                case HUMANOID_ARMOR -> getSyncedArmorStack(slot);
                case ANIMAL_ARMOR -> syncedBodyArmorStack;
            };
            if (applied.isEmpty())
                continue;
            EnforcedAttributes.remove(self, slot, applied);
            ItemStack worn = getEquippedStack(slot);
            if (ItemStack.areEqual(applied, worn) && self.getWorld() instanceof ServerWorld world)
                EnforcedAttributes.add(world, self, slot, worn);
        }
    }
}
