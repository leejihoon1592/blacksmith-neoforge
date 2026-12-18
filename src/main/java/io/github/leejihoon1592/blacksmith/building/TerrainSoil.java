package io.github.leejihoon1592.blacksmith.building;

import java.util.Locale;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.common.util.TriState;

public final class TerrainSoil {
    private TerrainSoil() {}

    public enum Surface implements StringRepresentable {
        DIRT(Blocks.DIRT), GRASS(Blocks.GRASS_BLOCK), PODZOL(Blocks.PODZOL),
        MYCELIUM(Blocks.MYCELIUM), PATH(Blocks.DIRT_PATH);
        final Block vanilla;
        Surface(Block vanilla) { this.vanilla = vanilla; }
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    // A visual continuation of the log above, never a second harvestable log.
    public enum Root implements StringRepresentable {
        NONE(Blocks.AIR), OAK(Blocks.OAK_LOG), SPRUCE(Blocks.SPRUCE_LOG), BIRCH(Blocks.BIRCH_LOG),
        JUNGLE(Blocks.JUNGLE_LOG), ACACIA(Blocks.ACACIA_LOG), DARK_OAK(Blocks.DARK_OAK_LOG),
        CHERRY(Blocks.CHERRY_LOG), MANGROVE(Blocks.MANGROVE_LOG);
        final Block log;
        Root(Block log) { this.log = log; }
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
        static Root from(BlockState above) {
            if (above.hasProperty(BlockStateProperties.AXIS) && above.getValue(BlockStateProperties.AXIS) == Direction.Axis.Y)
                for (Root root : values()) if (above.is(root.log)) return root;
            return NONE;
        }
    }

    static final EnumProperty<Surface> SURFACE = EnumProperty.create("surface", Surface.class);
    static final EnumProperty<Root> ROOT = EnumProperty.create("root", Root.class);
    private static final BooleanProperty WATER = BlockStateProperties.WATERLOGGED;

    private static BlockBehaviour.Properties soil() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).randomTicks();
    }

    private static boolean covered(BlockGetter level, BlockPos pos) {
        BlockPos up = pos.above();
        BlockState cover = level.getBlockState(up);
        return cover.isFaceSturdy(level, up, Direction.DOWN) || cover.getFluidState().getAmount() == 8;
    }

    private static Surface source(BlockState state) {
        if (state.hasProperty(SURFACE)) return state.getValue(SURFACE);
        if (state.is(Blocks.GRASS_BLOCK)) return Surface.GRASS;
        if (state.is(Blocks.MYCELIUM)) return Surface.MYCELIUM;
        if (state.is(Blocks.PODZOL)) return Surface.PODZOL;
        return Surface.DIRT;
    }

    private static void spread(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Surface here = state.getValue(SURFACE);
        if (here == Surface.PATH || here == Surface.PODZOL) return;
        if (state.getValue(WATER) || covered(level, pos)) {
            if (here != Surface.DIRT) level.setBlockAndUpdate(pos, state.setValue(SURFACE, Surface.DIRT));
            return;
        }
        if (here != Surface.DIRT && level.getMaxLocalRawBrightness(pos.above()) < 9) return;
        int start = random.nextInt(8);
        for (int i = 0; i < 8; i++) {
            int index = (start + i) % 8;
            int cell = index < 4 ? index : index + 1;
            BlockPos next = pos.offset(cell % 3 - 1, random.nextInt(3) - 1, cell / 3 - 1);
            if (!level.hasChunkAt(next)) continue;
            BlockState neighbor = level.getBlockState(next);
            if (here == Surface.DIRT) {
                Surface incoming = source(neighbor);
                if (incoming == Surface.DIRT || incoming == Surface.PATH || covered(level, next)) continue;
                if (incoming != Surface.PODZOL && level.getMaxLocalRawBrightness(next.above()) < 9) continue;
                level.setBlockAndUpdate(pos, state.setValue(SURFACE, incoming));
                return;
            }
            // Vanilla dirt does not tick. Shaped dirt handles its own incoming spread.
            if (neighbor.is(Blocks.DIRT) && !covered(level, next)) {
                level.setBlockAndUpdate(next, here.vanilla.defaultBlockState());
                return;
            }
        }
    }

    private static BlockState flatten(BlockState state, UseOnContext context, ItemAbility action) {
        if (action != ItemAbilities.SHOVEL_FLATTEN || !context.getItemInHand().canPerformAction(action)
                || state.getValue(SURFACE) == Surface.PATH || state.getValue(WATER)) return null;
        return state.setValue(SURFACE, Surface.PATH);
    }

    private static VoxelShape surfaceShape(BlockState state, VoxelShape shape) {
        if (state.getValue(SURFACE) != Surface.PATH) return shape;
        return Shapes.join(shape, shape.move(0, -1.0 / 16, 0), BooleanOp.AND);
    }

    static final class Slab extends SlabBlock implements BonemealableBlock {
        Slab() {
            super(soil());
            registerDefaultState(defaultBlockState().setValue(SURFACE, Surface.DIRT).setValue(ROOT, Root.NONE));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(SURFACE, ROOT);
        }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
            if (state.getValue(ROOT) != Root.NONE) return Shapes.block();
            return surfaceShape(state, super.getShape(state, world, pos, context));
        }
        @Override public TriState canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction face, BlockState crop) {
            return face == Direction.UP && TerrainPlants.plant(crop) && !state.getValue(WATER)
                    && state.getValue(SURFACE) != Surface.PATH ? TriState.TRUE : TriState.FALSE;
        }
        @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
            return state.getValue(SURFACE) == Surface.GRASS && !state.getValue(WATER)
                    && state.getValue(ROOT) == Root.NONE && level.getBlockState(pos.above()).isAir();
        }
        @Override public boolean isBonemealSuccess(net.minecraft.world.level.Level level, RandomSource random,
                BlockPos pos, BlockState state) {
            return true;
        }
        @Override public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            if (isValidBonemealTarget(level, pos, state)) {
                level.setBlockAndUpdate(pos.above(), Blocks.SHORT_GRASS.defaultBlockState());
            }
        }
        @Override protected boolean canBeReplaced(BlockState state, net.minecraft.world.item.context.BlockPlaceContext context) {
            return state.getValue(ROOT) == Root.NONE && super.canBeReplaced(state, context);
        }
        @Override public boolean canPlaceLiquid(net.minecraft.world.entity.player.Player player, BlockGetter level,
                BlockPos pos, BlockState state, net.minecraft.world.level.material.Fluid fluid) {
            return state.getValue(ROOT) == Root.NONE && super.canPlaceLiquid(player, level, pos, state, fluid);
        }
        @Override public boolean onTreeGrow(BlockState state, LevelReader level, BiConsumer<BlockPos, BlockState> place,
                RandomSource random, BlockPos pos, TreeConfiguration config) {
            // Tree generation may suppress neighbor updates until the entire crown is placed.
            if (level instanceof ServerLevel server) server.scheduleTick(pos, this, 1);
            return true;
        }
        private BlockState withRoot(BlockState state, BlockState above) {
            Root root = state.getValue(TYPE) == SlabType.BOTTOM && !state.getValue(WATER)
                    && state.getValue(SURFACE) != Surface.PATH ? Root.from(above) : Root.NONE;
            return state.setValue(ROOT, root);
        }
        @Override protected BlockState updateShape(BlockState state, Direction side, BlockState other,
                LevelAccessor level, BlockPos pos, BlockPos neighbor) {
            BlockState changed = super.updateShape(state, side, other, level, pos, neighbor);
            return side == Direction.UP ? withRoot(changed, other) : changed;
        }
        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            BlockState updated = withRoot(state, level.getBlockState(pos.above()));
            if (updated != state) level.setBlockAndUpdate(pos, updated);
        }
        @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            spread(state, level, pos, random);
        }
        @Override public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility action, boolean simulate) {
            return flatten(state, context, action);
        }
    }

    static final class Stairs extends StairBlock {
        Stairs() {
            super(Blocks.DIRT.defaultBlockState(), soil());
            registerDefaultState(defaultBlockState().setValue(SURFACE, Surface.DIRT));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(SURFACE);
        }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return surfaceShape(state, super.getShape(state, level, pos, context));
        }
        @Override public TriState canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction face, BlockState crop) {
            return TriState.FALSE;
        }
        @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            spread(state, level, pos, random);
        }
        @Override public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility action, boolean simulate) {
            return flatten(state, context, action);
        }
    }
}
