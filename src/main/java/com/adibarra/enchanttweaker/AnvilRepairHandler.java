package com.adibarra.enchanttweaker;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** repairs damaged anvils with iron while sneaking */
public final class AnvilRepairHandler {
    private AnvilRepairHandler() {
    }

    /** hooks anvil repair into block use, call once during mod init */
    public static void register() {
        UseBlockCallback.EVENT.register(AnvilRepairHandler::onUseBlock);
    }

    private static InteractionResult onUseBlock(Player player, Level world, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || player.isSpectator()
            || !ETConfig.enabled("anvil_repair"))
            return InteractionResult.PASS;

        BlockPos pos = hit.getBlockPos();
        BlockState state = world.getBlockState(pos);
        if (!state.is(Blocks.DAMAGED_ANVIL) && !state.is(Blocks.CHIPPED_ANVIL))
            return InteractionResult.PASS;
        if (!world.mayInteract(player, pos))
            return InteractionResult.PASS;

        int ingotCost = ETConfig.getOrDefault("anvil_repair_ingot_cost", 9);
        if (ingotCost == 0)
            return InteractionResult.PASS;

        ItemStack held = player.getMainHandItem();
        int consumeCount;
        if (held.is(Items.IRON_INGOT) && held.getCount() >= ingotCost) {
            consumeCount = ingotCost;
        } else if (held.is(Items.IRON_BLOCK) && ingotCost % 9 == 0 && held.getCount() >= ingotCost / 9) {
            consumeCount = ingotCost / 9;
        } else {
            return InteractionResult.PASS;
        }

        if (world.isClientSide())
            return InteractionResult.SUCCESS;

        Block repaired = state.is(Blocks.DAMAGED_ANVIL) ? Blocks.CHIPPED_ANVIL : Blocks.ANVIL;
        world.setBlock(pos, repaired.defaultBlockState().setValue(AnvilBlock.FACING, state.getValue(AnvilBlock.FACING)),
            Block.UPDATE_ALL);
        world.levelEvent(LevelEvent.SOUND_ANVIL_USED, pos, 0);

        if (!player.hasInfiniteMaterials()) {
            held.shrink(consumeCount);
        }

        return InteractionResult.SUCCESS;
    }
}
