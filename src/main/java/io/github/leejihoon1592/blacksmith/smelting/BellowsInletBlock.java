package io.github.leejihoon1592.blacksmith.smelting;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class BellowsInletBlock extends Block {
    private static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final VoxelShape Z = inlet(false);
    private static final VoxelShape X = inlet(true);

    // Same stepped bore as bellows_inlet.json, centered at (8, 5).
    private static VoxelShape inlet(boolean alongX) {
        VoxelShape hole = Shapes.or(
                slot(alongX, 0.5, 1.25),
                slot(alongX, 0.875, 1),
                slot(alongX, 1, 0.875),
                slot(alongX, 1.25, 0.5));
        return Shapes.join(Shapes.block(), hole, net.minecraft.world.phys.shapes.BooleanOp.ONLY_FIRST);
    }

    private static VoxelShape slot(boolean alongX, double width, double height) {
        return alongX ? box(0, 5-height, 8-width, 16, 5+height, 8+width)
                : box(8-width, 5-height, 0, 8+width, 5+height, 16);
    }

    BellowsInletBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Z));
    }

    static boolean accepts(BlockState state, Direction direction) {
        return state.getBlock() instanceof BellowsInletBlock && state.getValue(AXIS) == direction.getAxis();
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        return defaultBlockState().setValue(AXIS, face.getAxis().isHorizontal()
                ? face.getAxis() : context.getHorizontalDirection().getAxis());
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> state.cycle(AXIS);
            default -> state;
        };
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.Z ? Z : X;
    }
}
