package io.github.leejihoon1592.blacksmith.alloy;

import io.github.leejihoon1592.blacksmith.WorkstationMenus;
import com.mojang.serialization.MapCodec;
import io.github.leejihoon1592.blacksmith.smelting.SmeltingBlocks;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

final class AlloyFurnaceBlock extends HorizontalDirectionalBlock implements EntityBlock {
    private static final MapCodec<AlloyFurnaceBlock> CODEC = simpleCodec(AlloyFurnaceBlock::new);

    AlloyFurnaceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected MapCodec<AlloyFurnaceBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
        if (!level.isClientSide) {
            Direction front = state.getValue(FACING);
            if (player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof AlloyFurnaceEntity furnace) {
                if (furnace.inputs.isEmpty() && furnace.hasMountedCrucible()) {
                    removeCrucible(level, pos, front);
                    furnace.setCrucibleMounted(false);
                    player.getInventory().placeItemBackInInventory(new ItemStack(AlloyTrial.CRUCIBLE_ITEM.get()));
                } else {
                    furnace.resetFailedBatch();
                }
                return InteractionResult.CONSUME;
            }
            if (!(level.getBlockEntity(pos) instanceof AlloyFurnaceEntity furnace)) return InteractionResult.CONSUME;
            Component problem = furnace.structureProblem(level);
            if (problem != null) {
                player.displayClientMessage(problem, true);
            } else {
                player.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                        new AlloyTrialMenu(id, inventory, furnace, current ->
                                current.distanceToSqr(pos.getCenter()) <= 64
                                        && level.getBlockEntity(pos) == furnace
                                        && level.getBlockState(pos).equals(state)
                                        && furnace.structureProblem(level) == null), getName()));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock())) WorkstationMenus.closeInvalid(level);
        if (!level.isClientSide && !state.is(next.getBlock())
                && level.getBlockEntity(pos) instanceof AlloyFurnaceEntity furnace) {
            furnace.dropInputs(level);
            if (furnace.hasMountedCrucible()) {
                removeCrucible(level, pos, state.getValue(FACING));
                Block.popResource(level, pos, new ItemStack(AlloyTrial.CRUCIBLE_ITEM.get()));
            }
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AlloyFurnaceEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != AlloyTrial.FURNACE_ENTITY.get()) return null;
        return (world, pos, currentState, entity) -> AlloyFurnaceEntity.tick(world, pos, currentState, (AlloyFurnaceEntity) entity);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(AlloyTrial.CRUCIBLE_ITEM.get())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof AlloyFurnaceEntity furnace) {
                Direction front = state.getValue(FACING);
                if (furnace.hasMountedCrucible() || cruciblePositions(pos, front).stream()
                        .anyMatch(part -> !level.hasChunkAt(part) || !level.getBlockState(part).isAir())) {
                    player.displayClientMessage(Component.translatable("alloy.blacksmith.crucible_space"), true);
                } else {
                    var placed = new java.util.ArrayList<BlockPos>(8);
                    var parts = cruciblePositions(pos, front);
                    for (BlockPos part : parts) {
                        BlockState section = AlloyTrial.CRUCIBLE.get().defaultBlockState();
                        if (part.getY() > pos.getY()) {
                            BlockPos opposite = parts.getLast();
                            BlockPos first = parts.getFirst();
                            boolean west = part.getX() == Math.min(first.getX(), opposite.getX());
                            boolean north = part.getZ() == Math.min(first.getZ(), opposite.getZ());
                            int corner = north ? (west ? 1 : 2) : (west ? 4 : 3);
                            section = section.setValue(CrucibleBlock.SECTION, corner);
                        }
                        if (!level.setBlockAndUpdate(part, section)) {
                            for (BlockPos previous : placed) level.removeBlock(previous, false);
                            return ItemInteractionResult.FAIL;
                        }
                        placed.add(part);
                    }
                    furnace.setCrucibleMounted(true);
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private static java.util.List<BlockPos> cruciblePositions(BlockPos controller, Direction front) {
        Direction back = front.getOpposite();
        Direction right = front.getCounterClockWise();
        BlockPos corner = controller.relative(back);
        return java.util.List.of(corner, corner.relative(right), corner.relative(back),
                corner.relative(back).relative(right), corner.above(), corner.relative(right).above(),
                corner.relative(back).above(), corner.relative(back).relative(right).above());
    }

    private static void removeCrucible(Level level, BlockPos controller, Direction front) {
        for (BlockPos part : cruciblePositions(controller, front)) {
            if (level.getBlockState(part).is(AlloyTrial.CRUCIBLE.get())) level.removeBlock(part, false);
        }
    }

    static Component structureProblem(Level level, BlockPos controller, Direction front) {
        Direction right = front.getCounterClockWise();
        Direction back = front.getOpposite();
        for (int y = 0; y < 3; y++) {
            for (int z = 0; z < 4; z++) {
                for (int x = 0; x < 4; x++) {
                    if (x == 1 && y == 1 && z == 0) continue;
                    BlockPos pos = controller.relative(right, x - 1).relative(back, z).offset(0, y - 1, 0);
                    boolean inner = y > 0 && x > 0 && x < 3 && z > 0 && z < 3;
                    Block expected = Blocks.BRICKS;
                    if (inner) expected = AlloyTrial.CRUCIBLE.get();
                    else if (x == 0 && y == 0 && z == 0) expected = SmeltingBlocks.BELLOWS_INLET.get();
                    else if (x == 1 && y == 0 && z == 0) expected = SmeltingBlocks.REFRACTORY_FIREBOX.get();
                    if (x == 2 && y == 1 && z == 0 && level.hasChunkAt(pos)
                            && SmeltingBlocks.isOutlet(level.getBlockState(pos), front)) continue;
                    if (!level.hasChunkAt(pos) || !SmeltingBlocks.matchesPart(level.getBlockState(pos), expected)) {
                        return Component.translatable("alloy.blacksmith.missing_part",
                                expected.getName(), pos.getX(), pos.getY(), pos.getZ());
                    }
                }
            }
        }
        return null;
    }
}
