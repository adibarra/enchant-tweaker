package com.adibarra.enchanttweaker;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.AnvilBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldEvents;

/** repairs damaged anvils with iron while sneaking */
public final class AnvilRepairHandler {
    private static boolean registered;

    private AnvilRepairHandler() {
    }

    /** hooks anvil repair into block use, call once during mod init */
    public static void register() {
        UseBlockCallback.EVENT.register(AnvilRepairHandler::onUseBlock);
        registered = true;
    }

    /** reports whether register ran, for the diagnose command */
    public static boolean isRegistered() {
        return registered;
    }

    private static ActionResult onUseBlock(PlayerEntity player, World world, Hand hand, BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND || !player.isSneaking() || player.isSpectator() || !ETConfig.enabled("anvil_repair"))
            return ActionResult.PASS;

        BlockPos pos = hit.getBlockPos();
        BlockState state = world.getBlockState(pos);
        if (!state.isOf(Blocks.DAMAGED_ANVIL) && !state.isOf(Blocks.CHIPPED_ANVIL))
            return ActionResult.PASS;
        if (!world.canPlayerModifyAt(player, pos))
            return ActionResult.PASS;

        int ingotCost = ETConfig.getOrDefault("anvil_repair_ingot_cost", 9);
        if (ingotCost == 0)
            return ActionResult.PASS;

        ItemStack held = player.getMainHandStack();
        int consumeCount;
        if (held.isOf(Items.IRON_INGOT) && held.getCount() >= ingotCost) {
            consumeCount = ingotCost;
        } else if (held.isOf(Items.IRON_BLOCK) && ingotCost % 9 == 0 && held.getCount() >= ingotCost / 9) {
            consumeCount = ingotCost / 9;
        } else {
            return ActionResult.PASS;
        }

        if (world.isClient)
            return ActionResult.SUCCESS;

        Block repaired = state.isOf(Blocks.DAMAGED_ANVIL) ? Blocks.CHIPPED_ANVIL : Blocks.ANVIL;
        world.setBlockState(pos, repaired.getDefaultState().with(AnvilBlock.FACING, state.get(AnvilBlock.FACING)),
            Block.NOTIFY_ALL);
        world.syncWorldEvent(WorldEvents.ANVIL_USED, pos, 0);

        if (!player.isInCreativeMode()) {
            held.decrement(consumeCount);
        }

        return ActionResult.SUCCESS;
    }
}
