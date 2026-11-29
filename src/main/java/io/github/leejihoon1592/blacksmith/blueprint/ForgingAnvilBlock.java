package io.github.leejihoon1592.blacksmith.blueprint;

import com.mojang.serialization.MapCodec;
import io.github.leejihoon1592.blacksmith.item.MetalIngotItem;
import io.github.leejihoon1592.blacksmith.smelting.MetalPalette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class ForgingAnvilBlock extends HorizontalDirectionalBlock implements EntityBlock {
    private static final MapCodec<ForgingAnvilBlock> CODEC = simpleCodec(ForgingAnvilBlock::new);
    static final BooleanProperty END = BooleanProperty.create("end");
    static final IntegerProperty METAL = IntegerProperty.create("metal", 0, 20);
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 15, 15);

    ForgingAnvilBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH)
                .setValue(END, false).setValue(METAL, 0));
    }

    @Override protected MapCodec<ForgingAnvilBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, END, METAL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ForgingAnvilEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ForgingAnvilEntity anvil) {
            anvil.setMaterial(ForgingAnvilEntity.itemMaterial(stack));
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    private static BlockPos partner(BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        return pos.relative(state.getValue(END) ? facing.getOpposite() : facing);
    }

    private boolean matchesPartner(BlockState state, BlockState other) {
        return other.is(this) && other.getValue(FACING) == state.getValue(FACING)
                && other.getValue(END) != state.getValue(END);
    }

    static boolean isAssembled(Level level, BlockPos anchor) {
        BlockState state = level.getBlockState(anchor);
        return state.getBlock() instanceof ForgingAnvilBlock anvil && !state.getValue(END)
                && anvil.matchesPartner(state, level.getBlockState(partner(anchor, state)));
    }

    static ItemStack nearbyBlueprint(Level level, BlockPos anchor) {
        Direction axis = level.getBlockState(anchor).getValue(FACING);
        Direction side = axis.getClockWise();
        BlockPos start = anchor.relative(axis.getOpposite());
        BlockPos end = anchor.relative(axis, 2).relative(side).above();
        BlueprintBoardEntity nearest = null;
        int distance = Integer.MAX_VALUE;
        BlockPos other = anchor.relative(axis);
        for (BlockPos pos : BlockPos.betweenClosed(start, end)) {
            if (!level.hasChunkAt(pos) || !(level.getBlockEntity(pos) instanceof BlueprintBoardEntity board)
                    || !PartBlueprintItem.isUsable(board.blueprint())) continue;
            int candidate = Math.min(pos.distManhattan(anchor), pos.distManhattan(other));
            if (candidate < distance) {
                nearest = board;
                distance = candidate;
            }
        }
        return nearest == null ? ItemStack.EMPTY : nearest.blueprint().copy();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        BlockPos other = partner(pos, state);
        if (!matchesPartner(state, level.getBlockState(other))) return InteractionResult.PASS;
        BlockPos anchor = state.getValue(END) ? other : pos;
        if (!level.isClientSide) {
            ItemStack blueprint = nearbyBlueprint(level, anchor);
            if (blueprint.isEmpty()) {
                player.displayClientMessage(Component.translatable("gui.blacksmith.forging.no_blueprint"), true);
                return InteractionResult.CONSUME;
            }
            player.openMenu(new SimpleMenuProvider(
                    (id, inventory, viewer) -> new ForgingMenu(id, inventory,
                            ContainerLevelAccess.create(level, anchor), blueprint),
                    getName()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof MetalIngotItem)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        int metal = MetalPalette.indexForIngot(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
        if (metal == 0) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        BlockPos other = partner(pos, state);
        BlockState otherState = level.getBlockState(other);
        if (!matchesPartner(state, otherState)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            level.setBlockAndUpdate(pos, state.setValue(METAL, metal));
            level.setBlockAndUpdate(other, otherState.setValue(METAL, metal));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
