package io.github.leejihoon1592.blacksmith.smelting;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

final class OreInletBlock extends Block {
    OreInletBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                               Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos controller = pos.below();
        BlockState controllerState = level.getBlockState(controller);
        if (controllerState.getBlock() instanceof SmeltingFurnaceBlock furnace) {
            return furnace.useItemOn(stack, controllerState, level, controller, player, hand, hit);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
}
