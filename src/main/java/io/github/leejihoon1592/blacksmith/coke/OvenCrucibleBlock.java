package io.github.leejihoon1592.blacksmith.coke;

import io.github.leejihoon1592.blacksmith.smelting.SmeltingCrucibleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.*;

public class OvenCrucibleBlock extends Block {
    static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);
    final boolean large;
    final boolean raw;

    OvenCrucibleBlock(Properties properties, boolean large, boolean raw) {
        super(properties);
        this.large = large;
        this.raw = raw;
        registerDefaultState(defaultBlockState().setValue(parts(), 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(parts());
    }

    private BlockPos corner(BlockPos origin, int part) {
        int width = this instanceof Alloy ? 3 : 2;
        return origin.offset(part % width, part / (width * width), part / width % width);
    }

    IntegerProperty parts() { return PART; }
    private int cells() { return parts().getPossibleValues().size(); }

    Block fired() {
        return this instanceof Alloy ? CokeOvenBlocks.ALLOY_CRUCIBLE.get() : CokeOvenBlocks.NETHER_CRUCIBLE.get();
    }

    static final class Alloy extends OvenCrucibleBlock {
        private static final IntegerProperty SECTION = IntegerProperty.create("part", 0, 17);
        private static final VoxelShape[] SHAPES = new VoxelShape[18];
        static {
            for (int i = 0; i < SHAPES.length; i++) SHAPES[i] = profile(i);
        }

        Alloy(Properties properties, boolean raw) { super(properties, true, raw); }
        @Override IntegerProperty parts() { return SECTION; }

        private static VoxelShape profile(int part) {
            VoxelShape shape = Shapes.empty();
            int dx = part % 3 * 16 - 24, dz = part / 3 % 3 * 16 - 24;
            for (int y = 0; y < 16; y += 2) {
                int h = y + part / 9 * 16;
                if (h >= 30) break;
                double outer = h < 18 ? 15 + h * .26 : 19.68 + (h - 18) * .19;
                double inner = h < 4 ? 0 : outer - 3.5;
                for (int x = 0; x < 16; x++) {
                    double r = x + dx + .5;
                    if (Math.abs(r) >= outer) continue;
                    int end = (int) Math.round(Math.sqrt(outer * outer - r * r));
                    int start = (int) Math.round(Math.sqrt(Math.max(0, inner * inner - r * r)));
                    for (int sign : new int[]{-1, 1}) {
                        int from = Math.max(0, (sign < 0 ? -end : start) - dz);
                        int to = Math.min(16, (sign < 0 ? -start : end) - dz);
                        if (to > from) shape = Shapes.or(shape, box(x, y, from, x + 1, y + 2, to));
                    }
                }
            }
            return shape;
        }

        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPES[state.getValue(SECTION)];
        }
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        if (raw) {
            if (ctx.getPlayer() == null) return null;
            var oven = CokeOvenStructure.findOvenForLoading(level, ctx.getPlayer().blockPosition(), pos, pos);
            if (oven == null || oven.isActive(level) || pos.getY() != oven.floor().getY() + 1) return null;
        }
        if (!large) return defaultBlockState();
        for (int p = 0; p < (this instanceof Alloy ? 9 : 4); p++) {
            BlockPos origin = pos.subtract(corner(BlockPos.ZERO, p));
            if (fits(level, origin)) return defaultBlockState().setValue(parts(), p);
        }
        return null;
    }

    private boolean fits(Level level, BlockPos origin) {
        for (int i = 0; i < cells(); i++) {
            BlockPos part = corner(origin, i);
            if (level.isOutsideBuildHeight(part) || !level.getWorldBorder().isWithinBounds(part) || !level.isEmptyBlock(part)
                    || !level.isUnobstructed(defaultBlockState().setValue(parts(), i), part, CollisionContext.empty())) return false;
        }
        return true;
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!large) return;
        BlockPos origin = pos.subtract(corner(BlockPos.ZERO, state.getValue(parts())));
        for (int i = 0; i < cells(); i++) {
            if (i != state.getValue(parts())) level.setBlockAndUpdate(corner(origin, i), state.setValue(parts(), i));
        }
    }

    public static boolean isCompleteAlloyCrucible(BlockGetter level, BlockPos origin) {
        BlockState state = level.getBlockState(origin);
        return state.is(CokeOvenBlocks.ALLOY_CRUCIBLE.get()) && state.getValue(Alloy.SECTION) == 0
                && ((OvenCrucibleBlock) state.getBlock()).intact(level, origin, state);
    }

    public static boolean isCompleteNetherCrucible(Level level, BlockPos origin) {
        BlockState state = level.getBlockState(origin);
        return state.is(CokeOvenBlocks.NETHER_CRUCIBLE.get()) && state.getValue(PART) == 0
                && ((OvenCrucibleBlock) state.getBlock()).intact(level, origin, state);
    }

    boolean intact(BlockGetter level, BlockPos pos, BlockState state) {
        if (!large) return true;
        BlockPos origin = pos.subtract(corner(BlockPos.ZERO, state.getValue(parts())));
        for (int i = 0; i < cells(); i++) {
            if (level.getBlockState(corner(origin, i)) != state.setValue(parts(), i)) return false;
        }
        return true;
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        super.onRemove(state, level, pos, next, moved);
        if (!large || level.isClientSide || next.is(this)
                || (raw && next.is(fired()))) return;
        BlockPos origin = pos.subtract(corner(BlockPos.ZERO, state.getValue(parts())));
        for (int i = 0; i < cells(); i++) {
            BlockPos part = corner(origin, i);
            if (level.getBlockState(part) == state.setValue(parts(), i)) level.removeBlock(part, false);
        }
    }

    public static InteractionResult pickUp(BlockState state, Level level, BlockPos pos, Player player) {
        if (!player.getMainHandItem().isEmpty() || !player.mayBuild() || !level.mayInteract(player, pos)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockState(pos) != state) return InteractionResult.FAIL;
        var oven = CokeOvenStructure.findOven(level, pos, pos, pos);
        if (oven != null && oven.isActive(level)) return InteractionResult.FAIL;
        if (state.getBlock() instanceof OvenCrucibleBlock crucible && !crucible.intact(level, pos, state)) {
            return InteractionResult.FAIL;
        }
        // onRemove clears the other sections without dropping extra items.
        if (!level.removeBlock(pos, false)) return InteractionResult.FAIL;
        player.getInventory().placeItemBackInInventory(new ItemStack(state.getBlock()));
        return InteractionResult.CONSUME;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        return pickUp(state, level, pos, player);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SmeltingCrucibleBlock.shape(large, state.getValue(parts()));
    }
}
