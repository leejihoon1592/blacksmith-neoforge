package io.github.leejihoon1592.blacksmith.smelting;

import io.github.leejihoon1592.blacksmith.alloy.AlloyFurnaceEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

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
    static final BooleanProperty REAR = BooleanProperty.create("rear");
    static final int MAX_COMPRESSION = 4;
    static final IntegerProperty COMPRESSION = IntegerProperty.create("compression", 0, MAX_COMPRESSION);
    private record Profile(VoxelShape front, VoxelShape rear, VoxelShape outline, VoxelShape rearOutline) {}
    private static final Profile[][] PROFILES = new Profile[4][MAX_COMPRESSION + 1];

    static {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int step = 0; step <= MAX_COMPRESSION; step++) {
                // Model coordinates in sixteenths, measured from the nozzle.
                double t = (double) step / MAX_COMPRESSION;
                VoxelShape front = Shapes.or(
                        boxFacing(d, 6.6, 3.3, 0, 9.4, 6.3, 3.6),
                        boxFacing(d, 5.3, 2.9, 3.6, 10.7, 6.9, 5.6),
                        boxFacing(d, 4.5, 2.2, 5.6, 11.5, 7.6 - t, 9.5),
                        boxFacing(d, 3.7, 2.2, 9.5, 12.3, 8.6 - 2*t, 13),
                        boxFacing(d, 2.9, 2.2, 13, 13.1, 9.7 - 3.1*t, 16),
                        boxFacing(d, 3, 0, 7.75, 13, 2.4, 10.45));
                // Keep both rear sections selectable down to the compressed lower board.
                double bottom = 2 - t;
                VoxelShape rear = Shapes.or(
                        boxFacing(d, 1.9, bottom, 0, 14.1, 10.8 - 4.2*t, 3),
                        boxFacing(d, 1.4, bottom, 3, 14.6, 12 - 5.8*t, 8),
                        boxFacing(d, 3, 0, 1, 13, 2.4, 3.75));
                VoxelShape whole = Shapes.or(front, rear.move(-d.getStepX(), 0, -d.getStepZ()));
                PROFILES[d.get2DDataValue()][step] = new Profile(front, rear, whole,
                        whole.move(d.getStepX(), 0, d.getStepZ()));
            }
        }
    }

    private static Profile profile(BlockState state) {
        return PROFILES[state.getValue(FACING).get2DDataValue()][state.getValue(COMPRESSION)];
    }

    private void restoreRear(Level level, BlockPos pos, BlockState state) {
        if (state.getValue(REAR)) return;
        BlockPos rear = pos.relative(state.getValue(FACING).getOpposite());
        if (!level.hasChunkAt(rear) || !level.getWorldBorder().isWithinBounds(rear)) return;
        if (level.getBlockState(rear).isAir()) {
            level.setBlockAndUpdate(rear, state.setValue(REAR, true));
        }
    }

    static void setCompression(Level level, BlockPos pos, BlockState state, int step) {
        level.setBlock(pos, state.setValue(COMPRESSION, step), Block.UPDATE_CLIENTS);
        Direction facing = state.getValue(FACING);
        BlockPos rear = pos.relative(facing.getOpposite());
        BlockState tail = level.getBlockState(rear);
        if (tail.is(state.getBlock()) && tail.getValue(REAR) && tail.getValue(FACING) == facing) {
            level.setBlock(rear, tail.setValue(COMPRESSION, step), Block.UPDATE_CLIENTS);
        }
    }

    static VoxelShape boxFacing(Direction direction, double x0, double y0, double z0,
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
        return state.getValue(REAR) ? profile(state).rearOutline() : profile(state).outline();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(REAR) ? profile(state).rear() : profile(state).front();
    }

    BellowsBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(COMPRESSION, 0).setValue(REAR, false));
    }

    @Override
    protected com.mojang.serialization.MapCodec<BellowsBlock> codec() {
        return simpleCodec(BellowsBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COMPRESSION, REAR);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        for (Direction direction : new Direction[]{facing, facing.getClockWise(),
                facing.getCounterClockWise(), facing.getOpposite()}) {
            BlockState target = context.getLevel().getBlockState(context.getClickedPos().relative(direction));
            if (BellowsInletBlock.accepts(target, direction) || target.getBlock() instanceof ForgeHearthBlock) {
                return placement(context, direction);
            }
        }
        return placement(context, facing);
    }

    private BlockState placement(BlockPlaceContext context, Direction facing) {
        BlockPos rear = context.getClickedPos().relative(facing.getOpposite());
        Level level = context.getLevel();
        BlockState tail = defaultBlockState().setValue(FACING, facing).setValue(REAR, true);
        if (!level.getWorldBorder().isWithinBounds(rear) || !level.getBlockState(rear).isAir()
                || !level.isUnobstructed(tail, rear, CollisionContext.empty())) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide && !state.getValue(REAR)) {
            level.setBlockAndUpdate(pos.relative(state.getValue(FACING).getOpposite()), state.setValue(REAR, true));
        }
    }

    @Override protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(REAR) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moved) {
        if (!level.isClientSide && !replacement.is(this)) {
            Direction facing = state.getValue(FACING);
            boolean rear = state.getValue(REAR);
            BlockPos other = pos.relative(rear ? facing : facing.getOpposite());
            BlockState mate = level.getBlockState(other);
            if (mate.is(this) && mate.getValue(REAR) != rear && mate.getValue(FACING) == facing) {
                level.removeBlock(other, false);
            }
        }
        super.onRemove(state, level, pos, replacement, moved);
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
            BlockPos front = state.getValue(REAR) ? pos.relative(state.getValue(FACING)) : pos;
            BlockState head = level.getBlockState(front);
            if (head.is(this)) restoreRear(level, front, head);
            if (head.is(this) && !head.getValue(REAR)) BellowsUse.begin(serverPlayer, front);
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
        if (BellowsInletBlock.accepts(level.getBlockState(inlet), towardInlet)
                && level.hasChunkAt(alloyController)
                && level.getBlockEntity(alloyController) instanceof AlloyFurnaceEntity alloy && alloy.pumpFrom(pos, heat)) {
            return;
        }
        if (BellowsInletBlock.accepts(level.getBlockState(inlet), towardInlet)) {
            SmeltingFurnaceEntity furnace = SmeltingFurnaceBlock.forInlet(level, inlet);
            if (furnace != null) furnace.pumpBellows(heat);
            else if (level.getBlockState(inlet).is(SmeltingBlocks.CARBON_BELLOWS_INLET.get())
                    && level.getBlockEntity(inlet.relative(towardInlet)) instanceof ForgeHearthEntity hearth
                    && hearth.getBlockState().is(SmeltingBlocks.CARBON_FORGE_HEARTH.get())) hearth.pumpBellows(heat);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        restoreRear(level, pos, state);
        if (BellowsUse.isMoving(level, pos)) {
            level.scheduleTick(pos, this, 5);
        } else if (state.getValue(COMPRESSION) != 0) {
            setCompression(level, pos, state, 0);
        }
    }
}
