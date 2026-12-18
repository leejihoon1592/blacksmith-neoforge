package io.github.leejihoon1592.blacksmith.smelting;

import io.github.leejihoon1592.blacksmith.alloy.AlloyFurnaceEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

final class FaucetBlock extends HorizontalDirectionalBlock {
    private static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    FaucetBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
    }

    @Override protected MapCodec<FaucetBlock> codec() { return simpleCodec(FaucetBlock::new); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        if (!face.getAxis().isHorizontal() || context.replacingClickedOnBlock()) return null;
        BlockState tap = defaultBlockState().setValue(FACING, face);
        return canSurvive(tap, context.getLevel(), context.getClickedPos()) ? tap : null;
    }

    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction face = state.getValue(FACING);
        var support = level.getBlockState(pos.relative(face.getOpposite()));
        return SmeltingBlocks.isOutlet(support, face);
    }

    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour,
            LevelAccessor level, BlockPos pos, BlockPos other) {
        return side == state.getValue(FACING).getOpposite() && !canSurvive(state, level, pos)
                ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction d = state.getValue(FACING);
        return Shapes.or(BellowsBlock.boxFacing(d, 4.6, 2.7, 13.4, 11.4, 9, 16),
                BellowsBlock.boxFacing(d, 6.5, 3.45, 9.5, 9.5, 6.5, 13.4),
                BellowsBlock.boxFacing(d, 6.5, 1.25, 9.5, 9.5, 3.45, 12.5),
                BellowsBlock.boxFacing(d, 5, 8, 13.5, 11, state.getValue(OPEN) ? 15 : 10, 16));
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        if (!canSurvive(state, level, pos)) return InteractionResult.FAIL;
        if (!level.isClientSide) {
            boolean open = !state.getValue(OPEN);
            level.setBlockAndUpdate(pos, state.setValue(OPEN, open));
            if (open) level.scheduleTick(pos, this, 10);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(OPEN) || !canSurvive(state, level, pos)) return;
        BlockPos target = pos.below();
        int capacity = AlloyCasting.emptyPlacedMouldCapacity(level, target);
        if (capacity > 0 && level.getBlockEntity(target) instanceof PlacedMouldEntity mould) {
            var spout = pos.relative(state.getValue(FACING).getOpposite());
            var furnace = SmeltingFurnaceBlock.forOutlet(level, spout);
            if (furnace != null) {
                if (furnace.pourAlloy(pos, state.getValue(FACING))) return;
                var poured = furnace.pour(capacity, false);
                if (poured != null) {
                    mould.setContents(poured.metal(), poured.volume());
                    level.setBlockAndUpdate(pos, state.setValue(OPEN, false));
                    return;
                }
            } else if (AlloyFurnaceEntity.pourFromFaucet(level, pos, state.getValue(FACING))) {
                return;
            }
        }
        level.scheduleTick(pos, this, 10);
    }
}
