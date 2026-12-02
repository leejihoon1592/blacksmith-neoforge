package io.github.leejihoon1592.blacksmith.smelting;

import io.github.leejihoon1592.blacksmith.WorkstationMenus;
import com.mojang.serialization.MapCodec;
import io.github.leejihoon1592.blacksmith.item.ForgingTongsItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;

final class ForgeHearthBlock extends BaseEntityBlock {
    static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape SHAPE = Shapes.or(box(0, 0, 0, 16, 7, 16),
            box(0, 7, 0, 1, 9, 16), box(15, 7, 0, 16, 9, 16),
            box(1, 7, 0, 15, 9, 1), box(1, 7, 15, 15, 9, 16));

    ForgeHearthBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override protected MapCodec<ForgeHearthBlock> codec() { return simpleCodec(ForgeHearthBlock::new); }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ForgeHearthEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, SmeltingBlocks.FORGE_HEARTH_ENTITY.get(),
                ForgeHearthEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                               Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand == InteractionHand.MAIN_HAND && stack.isEmpty()
                && player.getOffhandItem().getItem() instanceof ForgingTongsItem) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(stack.getItem() instanceof ForgingTongsItem)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (hit.getDirection() != Direction.UP) return ItemInteractionResult.CONSUME;
        var point = hit.getLocation();
        int slot = ForgingGrid.slot((point.x - pos.getX() - 1.0 / 16) / (14.0 / 16),
                (point.z - pos.getZ() - 1.0 / 16) / (14.0 / 16));
        if (slot < 0) return ItemInteractionResult.CONSUME;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ForgeHearthEntity hearth) {
            ItemStack held = ForgingTongsItem.held(stack);
            if (held.isEmpty() || ForgeHeat.ingotRange(held) != null || ForgingGrid.isBillet(held)) ForgingGrid.transfer(stack, hearth.contents, slot);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ForgeHearthEntity hearth) {
            player.openMenu(new SimpleMenuProvider(
                    (id, inventory, viewer) -> new ForgeHearthMenu(id, inventory, hearth), getName()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moved) {
        if (!state.is(replacement.getBlock())) WorkstationMenus.closeInvalid(level);
        if (!level.isClientSide && !replacement.is(this)
                && level.getBlockEntity(pos) instanceof ForgeHearthEntity hearth) {
            Containers.dropContents(level, pos, hearth.contents);
        }
        super.onRemove(state, level, pos, replacement, moved);
    }
}
