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

public final class OvenCrucibleBlock extends Block {
    static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);
    final boolean large;
    final boolean raw;

    OvenCrucibleBlock(Properties properties, boolean large, boolean raw) {
        super(properties);
        this.large = large;
        this.raw = raw;
        registerDefaultState(defaultBlockState().setValue(PART, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    private static BlockPos corner(BlockPos origin, int part) {
        return origin.offset(part & 1, 0, part >> 1);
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
        for (int p = 0; p < 4; p++) {
            BlockPos origin = pos.subtract(corner(BlockPos.ZERO, p));
            if (fits(level, origin)) return defaultBlockState().setValue(PART, p);
        }
        return null;
    }

    private boolean fits(Level level, BlockPos origin) {
        for (int i = 0; i < 4; i++) {
            BlockPos part = corner(origin, i);
            if (!level.getWorldBorder().isWithinBounds(part) || !level.isEmptyBlock(part)
                    || !level.isUnobstructed(defaultBlockState().setValue(PART, i), part, CollisionContext.empty())) return false;
        }
        return true;
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!large) return;
        BlockPos origin = pos.subtract(corner(BlockPos.ZERO, state.getValue(PART)));
        for (int i = 0; i < 4; i++) {
            if (i != state.getValue(PART)) level.setBlockAndUpdate(corner(origin, i), state.setValue(PART, i));
        }
    }

    public static boolean isCompleteNetherCrucible(Level level, BlockPos origin) {
        BlockState state = level.getBlockState(origin);
        return state.is(CokeOvenBlocks.NETHER_CRUCIBLE.get()) && state.getValue(PART) == 0
                && ((OvenCrucibleBlock) state.getBlock()).intact(level, origin, state);
    }

    boolean intact(Level level, BlockPos pos, BlockState state) {
        if (!large) return true;
        BlockPos origin = pos.subtract(corner(BlockPos.ZERO, state.getValue(PART)));
        for (int i = 0; i < 4; i++) {
            if (level.getBlockState(corner(origin, i)) != state.setValue(PART, i)) return false;
        }
        return true;
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        super.onRemove(state, level, pos, next, moved);
        if (!large || level.isClientSide || next.is(this)
                || (raw && next.is(CokeOvenBlocks.NETHER_CRUCIBLE.get()))) return;
        BlockPos origin = pos.subtract(corner(BlockPos.ZERO, state.getValue(PART)));
        for (int i = 0; i < 4; i++) {
            BlockPos part = corner(origin, i);
            if (level.getBlockState(part) == state.setValue(PART, i)) level.removeBlock(part, false);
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
        // onRemove clears the other quarters without dropping extra items.
        if (!level.removeBlock(pos, false)) return InteractionResult.FAIL;
        player.getInventory().placeItemBackInInventory(new ItemStack(state.getBlock()));
        return InteractionResult.CONSUME;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        return pickUp(state, level, pos, player);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SmeltingCrucibleBlock.shape(large, state.getValue(PART));
    }
}
