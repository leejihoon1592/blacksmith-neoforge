package io.github.leejihoon1592.blacksmith.coke;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.ItemTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.level.BlockGetter;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

final class CokeOvenPileBlock extends Block {
    static final int CAPACITY = 9;
    static final IntegerProperty AMOUNT = IntegerProperty.create("amount", 1, CAPACITY);

    private static final VoxelShape[] FIREWOOD_SHAPES = firewoodShapes();

    private final boolean firewood;

    CokeOvenPileBlock(Properties properties, boolean firewood) {
        super(properties);
        this.firewood = firewood;
        registerDefaultState(stateDefinition.any().setValue(AMOUNT, 1).setValue(BlockStateProperties.LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AMOUNT, BlockStateProperties.LIT);
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int amount = state.getValue(AMOUNT);
        return firewood ? FIREWOOD_SHAPES[amount - 1] : box(0, 0, 0, 16, layerHeight(amount), 16);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (firewood && state.getValue(BlockStateProperties.LIT)) {
            var oven = CokeOvenStructure.findOven(level, pos, pos, pos);
            if (oven != null && oven.isActive(level)) {
                level.scheduleTick(pos, this, oven.firingTicks());
            } else {
                level.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.LIT, false));
            }
        }
    }

    private static VoxelShape[] firewoodShapes() {
        VoxelShape[] shapes = new VoxelShape[CAPACITY];
        VoxelShape stack = Shapes.empty();
        for (int i = 0; i < CAPACITY; i++) {
            int row = i / 3;
            double x = 0.5 + 5 * (i % 3);
            int y = row * 5;
            int top = row == 2 ? 16 : y + 5;
            VoxelShape log = row % 2 == 0
                    ? box(x, y, 0.5, x + 4.5, top, 15.5)
                    : box(0.5, y, x, 15.5, top, x + 4.5);
            stack = Shapes.or(stack, log);
            shapes[i] = stack;
        }
        return shapes;
    }

    private static int layerHeight(int amount) {
        return (amount * 16 + CAPACITY - 1) / CAPACITY;
    }

    static void loadMaterial(PlayerInteractEvent.RightClickBlock event) {
        var player = event.getEntity();
        if (!player.isShiftKeyDown()) return;

        var stack = event.getItemStack();
        Block pile;
        if (stack.is(Items.COAL)) {
            pile = CokeOvenBlocks.COKE_OVEN_COAL.get();
        } else if (stack.is(ItemTags.LOGS)) {
            pile = CokeOvenBlocks.COKE_OVEN_FIREWOOD.get();
        } else {
            return;
        }

        Level level = event.getLevel();
        BlockPos clicked = event.getPos();
        BlockState state = level.getBlockState(clicked);
        boolean loadAbove = state.is(CokeOvenBlocks.RAW_ALLOY.get()) && pile == CokeOvenBlocks.COKE_OVEN_FIREWOOD.get();
        boolean clickedPile = state.is(pile);
        if (!loadAbove && !clickedPile && event.getFace() != Direction.UP) return;
        BlockPos target = clickedPile || loadAbove ? clicked : clicked.above();
        var oven = CokeOvenStructure.findOvenForLoading(level, player.blockPosition(), target, clicked);
        if (oven == null || (!loadAbove && !clickedPile && clicked.getY() != oven.floor().getY())) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide || oven.isActive(level)) return;

        if (loadAbove) {
            target = firewoodSpace(level, oven, pile);
            if (target == null) return;
        }
        while (oven.contains(target)) {
            BlockState existing = level.getBlockState(target);
            if (existing.is(pile) && existing.getValue(AMOUNT) == CAPACITY) {
                target = target.above();
                continue;
            }
            if (!existing.is(pile) && !existing.isAir()) return;

            BlockState next = existing.is(pile) ? existing.cycle(AMOUNT) : pile.defaultBlockState();
            if (level.setBlockAndUpdate(target, next)) stack.consume(1, player);
            return;
        }
    }

    // Fill above the bowl first, then use the remaining floor columns in wider kilns.
    static BlockPos firewoodSpace(LevelReader level, CokeOvenStructure.Oven oven, Block pile) {
        BlockPos fallback = null;
        for (BlockPos p : oven.interior()) {
            BlockState current = level.getBlockState(p);
            if (!current.isAir() && !(current.is(pile) && current.getValue(AMOUNT) < CAPACITY)) continue;
            if (p.getY() >= oven.floor().getY() + 3
                    && level.getBlockState(p.atY(oven.floor().getY() + 2)).is(CokeOvenBlocks.RAW_ALLOY.get())) {
                return p.immutable();
            }
            if (fallback == null) fallback = p.immutable();
        }
        return fallback;
    }
}
