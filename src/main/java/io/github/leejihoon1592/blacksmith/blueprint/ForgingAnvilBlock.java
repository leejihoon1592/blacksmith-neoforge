package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.WorkstationMenus;
import com.mojang.serialization.MapCodec;
import io.github.leejihoon1592.blacksmith.item.ForgedBladeItem;
import io.github.leejihoon1592.blacksmith.item.ForgingTongsItem;
import io.github.leejihoon1592.blacksmith.item.MetalIngotItem;
import io.github.leejihoon1592.blacksmith.smelting.ForgeHeat;
import io.github.leejihoon1592.blacksmith.smelting.ForgingGrid;
import io.github.leejihoon1592.blacksmith.smelting.MetalPalette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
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
import net.minecraft.world.item.component.CustomData;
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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class ForgingAnvilBlock extends HorizontalDirectionalBlock implements EntityBlock {
    private static final MapCodec<ForgingAnvilBlock> CODEC = simpleCodec(ForgingAnvilBlock::new);
    static final BooleanProperty END = BooleanProperty.create("end");
    static final IntegerProperty METAL = IntegerProperty.create("metal", 0, 20);
    private static final double PLATE_START = 0.49;
    static final double PLATE_LENGTH = 1.96 - PLATE_START;
    private static final double PLATE_SIDE = 1.0 / 16;
    static final double PLATE_WIDTH = 14.0 / 16;
    private static final VoxelShape COLLISION = box(1, 0, 1, 15, 15, 15);
    private static final VoxelShape Z_SHAPE = box(1, 0, 0, 15, 15, 16);
    private static final VoxelShape X_SHAPE = box(0, 0, 1, 16, 15, 15);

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
        return state.getValue(FACING).getAxis() == Direction.Axis.X ? X_SHAPE : Z_SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION;
    }

    static BlockPos partner(BlockPos pos, BlockState state) {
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

    static Vec3 platePoint(Direction axis, double column, double row, double height) {
        Direction side = axis.getCounterClockWise();
        double along = PLATE_START + PLATE_LENGTH * column - 0.5;
        double across = PLATE_SIDE + PLATE_WIDTH * row - 0.5;
        return new Vec3(0.5 + axis.getStepX() * along + side.getStepX() * across, height,
                0.5 + axis.getStepZ() * along + side.getStepZ() * across);
    }

    private static int workSlot(Direction axis, BlockPos anchor, Vec3 hit) {
        Direction side = axis.getCounterClockWise();
        double x = hit.x - anchor.getX() - 0.5;
        double z = hit.z - anchor.getZ() - 0.5;
        double along = 0.5 + x * axis.getStepX() + z * axis.getStepZ();
        double across = 0.5 + x * side.getStepX() + z * side.getStepZ();
        return ForgingGrid.slot((along - PLATE_START) / PLATE_LENGTH, (across - PLATE_SIDE) / PLATE_WIDTH);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moved) {
        if (!state.is(replacement.getBlock())) WorkstationMenus.closeInvalid(level);
        if (!level.isClientSide && !replacement.is(this)) {
            BlockPos anchor = state.getValue(END) ? partner(pos, state) : pos;
            if (level.getBlockEntity(anchor) instanceof ForgingAnvilEntity anvil
                    && (anchor.equals(pos) || matchesPartner(state, level.getBlockState(anchor)))) {
                Containers.dropContents(level, pos, anvil.workpieces);
                anvil.workpieces.clearContent();
            }
        }
        super.onRemove(state, level, pos, replacement, moved);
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
        if (!level.isClientSide && level.getBlockEntity(anchor) instanceof ForgingAnvilEntity anvil) {
            player.openMenu(new SimpleMenuProvider(
                    (id, inventory, viewer) -> new ForgingMenu(id, inventory,
                            ContainerLevelAccess.create(level, anchor), nearbyBlueprint(level, anchor), anvil.workpieces),
                    getName()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand == InteractionHand.MAIN_HAND && stack.isEmpty()
                && player.getOffhandItem().getItem() instanceof ForgingTongsItem) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.is(BlueprintTable.HAMMER.get())) {
            BlockPos anchor = state.getValue(END) ? partner(pos, state) : pos;
            if (hit.getDirection() != Direction.UP || !isAssembled(level, anchor)) return ItemInteractionResult.CONSUME;
            if (!level.isClientSide && level.getBlockEntity(anchor) instanceof ForgingAnvilEntity anvil) {
                if (player instanceof net.minecraft.server.level.ServerPlayer server) startStrike(server, anvil);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.getItem() instanceof ForgingTongsItem) {
            BlockPos anchor = state.getValue(END) ? partner(pos, state) : pos;
            if (hit.getDirection() != Direction.UP || !isAssembled(level, anchor)) return ItemInteractionResult.CONSUME;
            int slot = workSlot(state.getValue(FACING), anchor, hit.getLocation());
            if (slot < 0) return ItemInteractionResult.CONSUME;
            if (!level.isClientSide && level.getBlockEntity(anchor) instanceof ForgingAnvilEntity anvil) {
                ItemStack held = ForgingTongsItem.held(stack);
                if (held.isEmpty() || ForgeHeat.range(held) != null) ForgingGrid.transfer(stack, anvil.workpieces, slot);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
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

    private static void startStrike(net.minecraft.server.level.ServerPlayer player, ForgingAnvilEntity anvil) {
        Level level = player.level();
        var blueprint = nearbyBlueprint(level, anvil.getBlockPos());
        if (blueprint.isEmpty()) {
            player.displayClientMessage(Component.translatable("gui.blacksmith.forging.no_blueprint"), true);
            return;
        }
        var pattern = ForgingPattern.forBlueprint(blueprint);
        if (pattern.isEmpty() || forgedPart(blueprint) == null) {
            player.displayClientMessage(Component.translatable("gui.blacksmith.forging.no_pattern"), true);
            return;
        }
        var status = pattern.get().status(anvil.workpieces::getItem, level.getGameTime());
        if (status != ForgingPattern.Status.READY) {
            player.displayClientMessage(status.label(), true);
            return;
        }
        var material = ForgingMaterial.collect(anvil);
        if (material.isEmpty()) return;
        int difficulty = Math.max(1, material.getInt("Difficulty"));
        int duration = ForgingQuality.duration(difficulty);
        int total = ForgingQuality.hits(difficulty);
        int target = 20 + level.random.nextInt(61);
        var progress = anvil.forgingProgress(model(blueprint));
        int hit = progress.hits() + 1;
        var score = ForgingStrikeMenu.scoreLabel(difficulty, progress.points(), progress.legacy());
        player.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                new ForgingStrikeMenu(id, duration, target, hit, total, score, anvil, blueprint),
                Component.empty()), buf -> {
            buf.writeVarInt(duration);
            buf.writeVarInt(target);
            buf.writeVarInt(hit);
            buf.writeVarInt(total);
            buf.writeVarInt(difficulty);
            buf.writeVarInt(progress.points());
            buf.writeBoolean(progress.legacy());
        });
    }

    static String model(ItemStack blueprint) {
        return blueprint.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString("Model");
    }

    static int difficulty(ForgingAnvilEntity anvil) {
        return Math.max(1, ForgingMaterial.collect(anvil).getInt("Difficulty"));
    }

    private static int firstWorkpiece(ForgingAnvilEntity anvil) {
        for (int slot = 0; slot < ForgingGrid.SIZE; slot++) {
            if (!anvil.workpieces.getItem(slot).isEmpty()) return slot;
        }
        return 0;
    }

    private static net.minecraft.world.item.Item forgedPart(ItemStack blueprint) {
        return DaggerStyle.forgedPart(model(blueprint));
    }

    static void finishStrike(Player player, ForgingAnvilEntity anvil, ItemStack expectedBlueprint, ForgingQuality.Strike strike) {
        Level level = player.level();
        BlockPos anchor = anvil.getBlockPos();
        var blueprint = nearbyBlueprint(level, anchor);
        if (blueprint.isEmpty()) {
            player.displayClientMessage(Component.translatable("gui.blacksmith.forging.no_blueprint"), true);
            return;
        }
        if (!ItemStack.isSameItemSameComponents(blueprint, expectedBlueprint)) return;
        var pattern = ForgingPattern.forBlueprint(blueprint);
        var part = forgedPart(blueprint);
        if (pattern.isEmpty() || part == null) {
            player.displayClientMessage(Component.translatable("gui.blacksmith.forging.no_pattern"), true);
            return;
        }
        long now = level.getGameTime();
        var status = pattern.get().status(anvil.workpieces::getItem, now);
        if (status != ForgingPattern.Status.READY) {
            player.displayClientMessage(status.label(), true);
            return;
        }

        var material = ForgingMaterial.collect(anvil);
        if (material.isEmpty()) return;
        int difficulty = Math.max(1, material.getInt("Difficulty"));
        int total = ForgingQuality.hits(difficulty);
        var progress = anvil.recordStrike(model(blueprint), strike);
        int hits = progress.hits();
        int outputSlot = firstWorkpiece(anvil);
        ItemStack first = anvil.workpieces.getItem(outputSlot);
        if (Integer.bitCount(pattern.get().shape()) > 1 && hits * 5 >= total
                && hits < total && !ForgingGrid.isBillet(first)) {
            ItemStack billet = new ItemStack(BlueprintTable.FORGING_BILLET.get());
            billet.applyComponents(net.minecraft.core.component.DataComponentPatch.builder()
                    .set(DataComponents.CUSTOM_DATA, first.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)).build());
            ForgedBladeItem.setMaterial(billet, material);
            int occupied = 1 << outputSlot;
            int temperature = ForgeHeat.temperature(first, now);
            for (int slot = outputSlot + 1; slot < ForgingGrid.SIZE; slot++) {
                var ingot = anvil.workpieces.getItem(slot);
                if (ingot.isEmpty()) continue;
                occupied |= 1 << slot;
                temperature = Math.min(temperature, ForgeHeat.temperature(ingot, now));
                anvil.workpieces.setItem(slot, ItemStack.EMPTY);
            }
            ForgeHeat.setTemperature(billet, temperature, now);
            ForgingGrid.setBilletShape(billet, ForgingPattern.normalize(occupied));
            anvil.workpieces.setItem(outputSlot, billet);
        }
        Component judgement = Component.translatable("gui.blacksmith.forging.judgement."
                + strike.name().toLowerCase(java.util.Locale.ROOT));
        level.playSound(null, anchor, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5F, 1.15F);
        if (hits < total) {
            player.displayClientMessage(Component.translatable("gui.blacksmith.forging.strike_result", judgement, hits, total), true);
            return;
        }
        int points = progress.points();
        int grade = ForgingQuality.grade(difficulty, points, progress.legacy());
        var result = new ItemStack(part);
        DaggerStyle.forBlueprint(model(blueprint)).apply(result);
        CustomBlueprints.apply(result, model(blueprint));
        ForgedBladeItem.setMaterial(result, material);
        CustomData.update(DataComponents.CUSTOM_DATA, result, tag -> {
            tag.putInt("ForgingGrade", grade);
            tag.putDouble("ForgingScore", points * (difficulty / 10.0));
        });
        ForgeHeat.setTemperature(result, ForgeHeat.temperature(first, now), now);
        for (int slot = outputSlot + 1; slot < ForgingGrid.SIZE; slot++) {
            if (!anvil.workpieces.getItem(slot).isEmpty()) anvil.workpieces.setItem(slot, ItemStack.EMPTY);
        }
        int resultSlot = outputSlot;
        String category = DaggerStyle.partCategory(result);
        if (DaggerStyle.isSpear(category) && DaggerStyle.partIndex(result.getItem()) == 2) {
            resultSlot = outputSlot / ForgingGrid.COLUMNS * ForgingGrid.COLUMNS + ForgingGrid.COLUMNS / 2;
        }
        if (category.equals("great_sword")) {
            int partIndex = DaggerStyle.partIndex(result.getItem());
            if (partIndex == 0) {
                resultSlot = outputSlot / ForgingGrid.COLUMNS * ForgingGrid.COLUMNS + ForgingGrid.COLUMNS / 2;
            } else if (partIndex == 1) {
                resultSlot = ForgingGrid.ROWS / 2 * ForgingGrid.COLUMNS + outputSlot % ForgingGrid.COLUMNS;
            }
        }
        if (resultSlot != outputSlot) anvil.workpieces.setItem(outputSlot, ItemStack.EMPTY);
        anvil.workpieces.setItem(resultSlot, result);

        player.displayClientMessage(Component.translatable("gui.blacksmith.forging.part_finished", result.getHoverName()), true);
    }
}
