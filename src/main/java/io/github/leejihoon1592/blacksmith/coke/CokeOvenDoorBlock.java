package io.github.leejihoon1592.blacksmith.coke;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;

final class CokeOvenDoorBlock extends DoorBlock {
    private static final MapCodec<CokeOvenDoorBlock> CODEC = simpleCodec(CokeOvenDoorBlock::new);
    static final BooleanProperty FIRING = BooleanProperty.create("firing");
    static final BooleanProperty WAITING = BooleanProperty.create("waiting");

    CokeOvenDoorBlock(Properties properties) {
        super(BlockSetType.OAK, properties);
        registerDefaultState(defaultBlockState().setValue(FIRING, false).setValue(WAITING, false));
    }

    @Override
    public MapCodec<? extends DoorBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (isLocked(state, level, pos)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("smelting.blacksmith.coke_oven_locked"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        InteractionResult result = super.useWithoutItem(state, level, pos, player, hit);
        if (!level.isClientSide && result.consumesAction()) {
            if (startOnClose(state, level, pos)) return result;
            var oven = CokeOvenStructure.atDoor(level, pos, state);
            player.displayClientMessage(oven == null
                    ? Component.translatable("smelting.blacksmith.coke_oven_incomplete")
                    : Component.translatable("smelting.blacksmith.coke_oven_formed", oven.height(), 9 * (oven.height() - 2)), true);
        }
        return result;
    }

    private boolean startOnClose(BlockState previous, Level level, BlockPos pos) {
        if (level.isClientSide || !previous.getValue(OPEN)) return false;
        BlockPos lowerPos = previous.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        BlockState lower = level.getBlockState(lowerPos);
        if (!lower.is(this) || lower.getValue(OPEN) || !lower.getValue(WAITING)) return false;
        return CokeOvenFiring.startProcessing(level, lowerPos, lower);
    }

    private boolean isLocked(BlockState state, Level level, BlockPos pos) {
        if (state.getValue(OPEN)) return false;
        BlockState lower = state.getValue(HALF) == DoubleBlockHalf.LOWER ? state : level.getBlockState(pos.below());
        return lower.is(this) && lower.getValue(FIRING);
    }

    @Override
    public void setOpen(Entity entity, Level level, BlockState state, BlockPos pos, boolean open) {
        if (open && isLocked(state, level, pos)) return;
        super.setOpen(entity, level, state, pos, open);
        startOnClose(state, level, pos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        if (isLocked(state, level, pos)) return;
        super.neighborChanged(state, level, pos, block, from, moved);
        startOnClose(state, level, pos);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FIRING, WAITING);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            CokeOvenFiring.expireIgnition(level, pos.below());
            return;
        }
        if (!state.getValue(FIRING)) return;
        var oven = CokeOvenStructure.atDoor(level, pos, state);
        level.setBlockAndUpdate(pos, state.setValue(FIRING, false));
        if (oven != null) CokeOvenFiring.finish(level, oven);
    }
}
