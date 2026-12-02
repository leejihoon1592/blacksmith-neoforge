package io.github.leejihoon1592.blacksmith.smelting;

import io.github.leejihoon1592.blacksmith.alloy.AlloyFurnaceEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class BellowsBlock extends HorizontalDirectionalBlock {
    static final int MAX_COMPRESSION = 4;
    static final IntegerProperty COMPRESSION = IntegerProperty.create("compression", 0, MAX_COMPRESSION);
    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            SHAPES[direction.get2DDataValue()] = Shapes.or(
                    boxFacing(direction, 5.8, 2.9, 0, 10.2, 6.9, 3.2),
                    boxFacing(direction, 3, 0, 3.2, 13, 7, 6.4),
                    boxFacing(direction, 3, 0, 6.4, 13, 9.7, 12.8),
                    boxFacing(direction, 1.6, 0, 12.8, 14.4, 12, 16));
        }
    }

    private static VoxelShape boxFacing(Direction direction, double x0, double y0, double z0,
                                         double x1, double y1, double z1) {
        return switch (direction) {
            case EAST -> box(16 - z1, y0, x0, 16 - z0, y1, x1);
            case SOUTH -> box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
            case WEST -> box(z0, y0, 16 - x1, z1, y1, 16 - x0);
            default -> box(x0, y0, z0, x1, y1, z1);
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).get2DDataValue()];
    }

    BellowsBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(COMPRESSION, 0));
    }

    @Override
    protected com.mojang.serialization.MapCodec<BellowsBlock> codec() {
        return simpleCodec(BellowsBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COMPRESSION);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        for (Direction direction : new Direction[]{facing, facing.getClockWise(),
                facing.getCounterClockWise(), facing.getOpposite()}) {
            BlockState target = context.getLevel().getBlockState(context.getClickedPos().relative(direction));
            if (target.is(SmeltingBlocks.BELLOWS_INLET.get()) || target.is(SmeltingBlocks.FORGE_HEARTH.get())) {
                return defaultBlockState().setValue(FACING, direction);
            }
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                              Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return BellowsClient.begin() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        } else if (player instanceof ServerPlayer serverPlayer) {
            BellowsUse.begin(serverPlayer, pos);
        }
        return InteractionResult.CONSUME;
    }

    static void deliverAir(BlockState state, Level level, BlockPos pos, int heat) {
        Direction towardInlet = state.getValue(FACING);
        BlockPos inlet = pos.relative(towardInlet);
        if (level.getBlockEntity(inlet) instanceof ForgeHearthEntity hearth) {
            hearth.pumpBellows(heat);
            return;
        }
        BlockPos alloyController = inlet.above().relative(towardInlet.getClockWise());
        if (level.getBlockState(inlet).is(SmeltingBlocks.BELLOWS_INLET.get())
                && level.hasChunkAt(alloyController)
                && level.getBlockEntity(alloyController) instanceof AlloyFurnaceEntity alloy && alloy.pumpFrom(pos, heat)) {
            return;
        }
        if (level.getBlockState(inlet).is(SmeltingBlocks.BELLOWS_INLET.get())) {
            SmeltingFurnaceEntity furnace = SmeltingFurnaceBlock.findFromSpoutNeighbour(level, inlet);
            if (furnace != null) furnace.pumpBellows(heat);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (BellowsUse.isMoving(level, pos)) {
            level.scheduleTick(pos, this, 5);
        } else if (state.getValue(COMPRESSION) != 0) {
            level.setBlock(pos, state.setValue(COMPRESSION, 0), Block.UPDATE_CLIENTS);
        }
    }
}
