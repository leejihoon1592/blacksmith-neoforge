package io.github.leejihoon1592.blacksmith.smelting;

import io.github.leejihoon1592.blacksmith.WorkstationMenus;
import io.github.leejihoon1592.blacksmith.coke.CokeOvenBlocks;
import io.github.leejihoon1592.blacksmith.coke.OvenCrucibleBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

public final class SmeltingFurnaceBlock extends HorizontalDirectionalBlock implements EntityBlock {
    private static final MapCodec<SmeltingFurnaceBlock> CODEC = simpleCodec(SmeltingFurnaceBlock::new);

    SmeltingFurnaceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<SmeltingFurnaceBlock> codec() {
        return CODEC;
    }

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
            if (player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof SmeltingFurnaceEntity furnace) {
                furnace.returnInputs(player);
            } else {
                Component problem = structureProblem(level, pos);
                if (problem != null) {
                    player.displayClientMessage(problem, true);
                } else if (level.getBlockEntity(pos) instanceof SmeltingFurnaceEntity furnace) {
                    player.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                            new SmeltingScreenMenu(id, inventory, furnace), getName()));
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SmeltingFurnaceEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        // Keep the grille usable as a placement surface while assembling the furnace.
        if (stack.getItem() instanceof BlockItem && structureProblem(level, pos) != null) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!SmeltingFurnaceEntity.isSmeltingInput(stack)) {
            return player.isShiftKeyDown() ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                    : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            Component problem = structureProblem(level, pos);
            if (problem != null) {
                player.displayClientMessage(problem, true);
            } else if (level.getBlockEntity(pos) instanceof SmeltingFurnaceEntity furnace) {
                boolean inserted = furnace.insert(player, stack, false);
                player.displayClientMessage(Component.translatable(inserted
                        ? "smelting.blacksmith.input_added" : "smelting.blacksmith.input_full"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock())) WorkstationMenus.closeInvalid(level);
        if (!level.isClientSide && !state.is(next.getBlock())
                && level.getBlockEntity(pos) instanceof SmeltingFurnaceEntity furnace) {
            furnace.dropInputs();
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != SmeltingBlocks.FURNACE_ENTITY.get()) return null;
        return (world, pos, currentState, entity) ->
                SmeltingFurnaceEntity.tick(world, pos, currentState, (SmeltingFurnaceEntity) entity);
    }

    static Component structureProblem(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(SmeltingBlocks.BRICK_FURNACE.get())) {
            return regularProblem(level, pos, state.getValue(FACING));
        }
        return netherProblem(level, pos, state.getValue(FACING));
    }

    // Coordinates relative to the grille, looking at it from outside.
    private static boolean inCore(int right, int back) {
        return right >= 0 && right <= 1 && back >= 1 && back <= 2;
    }

    private static Component netherProblem(Level level, BlockPos controller, Direction front) {
        Direction right = front.getCounterClockWise();
        Direction back = front.getOpposite();
        BlockState firebox = level.getBlockState(controller.below());
        if (!firebox.is(SmeltingBlocks.NETHER_REFRACTORY_FIREBOX.get()) || firebox.getValue(FACING) != front)
            return missing(SmeltingBlocks.NETHER_REFRACTORY_FIREBOX.get(), controller.below());

        Block brick = CokeOvenBlocks.NETHER_REFRACTORY_BRICKS.get();
        Block chimney = CokeOvenBlocks.NETHER_REFRACTORY_CHIMNEY.get();
        Block crucible = CokeOvenBlocks.NETHER_CRUCIBLE.get();
        Block inlet = SmeltingBlocks.NETHER_BELLOWS_INLET.get();
        Block outlet = SmeltingBlocks.NETHER_BRICK_SPOUT.get();
        boolean hasInlet = false, hasOutlet = false;
        BlockPos stack = null;
        BlockPos first = controller.relative(back);
        BlockPos opposite = first.relative(back).relative(right);
        BlockPos origin = new BlockPos(Math.min(first.getX(), opposite.getX()), first.getY(),
                Math.min(first.getZ(), opposite.getZ()));
        for (int y = -1; y <= 1; y++) {
            for (int z = 0; z <= 3; z++) {
                for (int x = -1; x <= 2; x++) {
                    boolean core = inCore(x, z);
                    if ((x == 0 && z == 0) || (y == 1 && !core)) continue;
                    BlockPos part = controller.relative(right, x).relative(back, z).above(y);
                    if (!level.hasChunkAt(part)) return missing(brick, part);
                    BlockState block = level.getBlockState(part);
                    if (core && y == 0) {
                        if (!block.is(crucible)) return missing(crucible, part);
                    } else if (y == 1 && block.is(chimney)) {
                        if (stack != null) return Component.translatable("smelting.blacksmith.one_chimney");
                        stack = part;
                    } else if (block.is(inlet)) hasInlet = true;
                    else if (block.is(outlet)) hasOutlet = true;
                    else if (!block.is(brick)) return missing(brick, part);
                }
            }
        }
        if (!OvenCrucibleBlock.isCompleteNetherCrucible(level, origin)) return missing(crucible, origin);
        if (stack == null) return Component.translatable("smelting.blacksmith.one_chimney");
        if (!level.getBlockState(stack.above()).is(chimney)) return missing(chimney, stack.above());
        if (!hasInlet || !hasOutlet) return Component.translatable("smelting.blacksmith.wall_port",
                (hasInlet ? outlet : inlet).getName());
        return null;
    }

    private static Component missing(Block block, BlockPos pos) {
        return Component.translatable("smelting.blacksmith.missing_part", block.getName(),
                pos.getX(), pos.getY(), pos.getZ());
    }

    private static Component regularProblem(Level level, BlockPos controller, Direction front) {
        BlockPos center = controller.relative(front.getOpposite());
        BlockState firebox = level.getBlockState(controller.below());
        if (!firebox.is(SmeltingBlocks.REFRACTORY_FIREBOX.get()) || firebox.getValue(FACING) != front)
            return missing(SmeltingBlocks.REFRACTORY_FIREBOX.get(), controller.below());
        if (!level.hasChunkAt(center) || !level.getBlockState(center).is(SmeltingBlocks.SMELTING_CRUCIBLE.get()))
            return missing(SmeltingBlocks.SMELTING_CRUCIBLE.get(), center);
        for (int offset = 1; offset <= 2; offset++) {
            BlockPos chimney = center.above(offset);
            if (!level.getBlockState(chimney).is(CokeOvenBlocks.refractoryChimney()))
                return missing(CokeOvenBlocks.refractoryChimney(), chimney);
        }

        boolean inlet = false, outlet = false;
        for (BlockPos part : BlockPos.betweenClosed(center.offset(-1,-1,-1), center.offset(1,0,1))) {
            if (part.equals(controller) || part.equals(controller.below()) || part.equals(center)) continue;
            if (!level.hasChunkAt(part)) return missing(CokeOvenBlocks.refractoryBricks(), part);
            BlockState block = level.getBlockState(part);
            if (block.is(CokeOvenBlocks.refractoryBricks())) continue;
            if (block.getBlock() instanceof BellowsInletBlock) inlet = true;
            else if (block.getBlock() instanceof BrickSpoutBlock) outlet = true;
            else return missing(CokeOvenBlocks.refractoryBricks(), part);
        }
        if (!inlet || !outlet) return Component.translatable("smelting.blacksmith.wall_port",
                (inlet ? SmeltingBlocks.BRICK_SPOUT : SmeltingBlocks.BELLOWS_INLET).get().getName());
        return null;
    }

    private static boolean containsPort(BlockPos pos, BlockState state, BlockPos port) {
        Direction front = state.getValue(FACING);
        Direction right = front.getCounterClockWise();
        int dx = port.getX() - pos.getX(), dz = port.getZ() - pos.getZ();
        int x = dx * right.getStepX() + dz * right.getStepZ();
        int z = -dx * front.getStepX() - dz * front.getStepZ();
        int y = port.getY() - pos.getY();
        if (state.is(SmeltingBlocks.NETHER_BRICK_FURNACE.get())) {
            if (y == 1) return inCore(x, z);
            return x >= -1 && x <= 2 && z >= 0 && z <= 3 && (y == -1 || !inCore(x,z));
        }
        return y <= 0 && Math.abs(x) <= 1 && z >= 0 && z <= 2;
    }

    private static SmeltingFurnaceEntity portOwner(Level level, BlockPos port) {
        SmeltingFurnaceEntity found = null;
        for (BlockPos pos : BlockPos.betweenClosed(port.offset(-3,-1,-3), port.offset(3,1,3))) {
            if (!level.hasChunkAt(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof SmeltingFurnaceBlock) || !containsPort(pos, state, port)
                    || structureProblem(level, pos) != null) continue;
            if (level.getBlockEntity(pos) instanceof SmeltingFurnaceEntity furnace) {
                if (found != null) return null;
                found = furnace;
            }
        }
        return found;
    }

    static SmeltingFurnaceEntity forInlet(Level level, BlockPos inlet) {
        return level.getBlockState(inlet).getBlock() instanceof BellowsInletBlock ? portOwner(level, inlet) : null;
    }

    private static boolean mountedTap(Level level, BlockPos tap, BlockPos spout) {
        BlockState state = level.getBlockState(tap);
        return state.getBlock() instanceof FaucetBlock
                && tap.relative(state.getValue(FACING).getOpposite()).equals(spout)
                && state.canSurvive(level, tap);
    }

    static SmeltingFurnaceEntity forOutlet(Level level, BlockPos spout) {
        BlockState outlet = level.getBlockState(spout);
        if (!(outlet.getBlock() instanceof BrickSpoutBlock)
                || !mountedTap(level, spout.relative(outlet.getValue(FACING)), spout)) return null;
        return portOwner(level, spout);
    }
}
