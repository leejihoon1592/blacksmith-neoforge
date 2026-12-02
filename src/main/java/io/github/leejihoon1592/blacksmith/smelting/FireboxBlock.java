package io.github.leejihoon1592.blacksmith.smelting;

import io.github.leejihoon1592.blacksmith.WorkstationMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

final class FireboxBlock extends Block implements EntityBlock {
    FireboxBlock(Properties properties) { super(properties); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FireboxEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof FireboxEntity firebox) {
            player.openMenu(new SimpleMenuProvider(
                    (id, inventory, viewer) -> new FireboxMenu(id, inventory, firebox), getName()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moved) {
        if (!state.is(replacement.getBlock())) WorkstationMenus.closeInvalid(level);
        if (!level.isClientSide && !replacement.is(this)
                && level.getBlockEntity(pos) instanceof FireboxEntity firebox) firebox.dropFuel(level);
        super.onRemove(state, level, pos, replacement, moved);
    }
}
