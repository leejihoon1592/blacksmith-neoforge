package io.github.leejihoon1592.blacksmith.coke;

import io.github.leejihoon1592.blacksmith.smelting.SmeltingBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import static io.github.leejihoon1592.blacksmith.coke.CokeOvenPileBlock.AMOUNT;
import static io.github.leejihoon1592.blacksmith.coke.CokeOvenPileBlock.CAPACITY;

final class CokeOvenFiring {
    private static final int REQUIRED_LOGS = 18;
    private static final int IGNITION_TIMEOUT = 200;

    private static final int FIRING_TICKS = 90 * 20;

    static int requiredLogs(int cells) {
        return REQUIRED_LOGS * Math.max(1, cells);
    }

    // Each occupied cell costs two full firewood piles.
    static int crucibleCells(LevelReader level, CokeOvenStructure.Oven oven) {
        int cells = 0;
        boolean other = false;
        for (BlockPos pos : oven.interior()) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof OvenCrucibleBlock crucible) {
                if (!crucible.raw || !crucible.intact(level, pos, state)) return -1;
                cells++;
            } else if (state.is(SmeltingBlocks.SMELTING_CRUCIBLE.get())) return -1;
            else if (!state.isAir() && !state.is(CokeOvenBlocks.COKE_OVEN_FIREWOOD.get())) other = true;
        }
        return cells > 0 && other ? -1 : cells;
    }

    private static void fireCrucibles(ServerLevel level, CokeOvenStructure.Oven oven) {
        for (BlockPos pos : oven.interior()) {
            BlockState state = level.getBlockState(pos);
            if (state.is(CokeOvenBlocks.RAW_CRUCIBLE.get())) {
                level.setBlockAndUpdate(pos, SmeltingBlocks.SMELTING_CRUCIBLE.get().defaultBlockState());
            } else if (state.getBlock() instanceof OvenCrucibleBlock crucible && crucible.raw) {
                level.setBlockAndUpdate(pos, crucible.fired().defaultBlockState()
                        .setValue(crucible.parts(), state.getValue(crucible.parts())));
            }
        }
    }

    private CokeOvenFiring() {}

    static void ignite(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getItemStack().is(Items.FLINT_AND_STEEL)) return;
        Level level = event.getLevel();
        BlockPos clicked = event.getPos();
        BlockState target = level.getBlockState(clicked);
        if (!target.is(CokeOvenBlocks.COKE_OVEN_FIREWOOD.get()) && !target.is(CokeOvenBlocks.RAW_ALLOY.get())) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide) return;

        var player = event.getEntity();
        var oven = CokeOvenStructure.findOvenForLoading(level, player.blockPosition(), clicked, clicked);
        if (oven == null) {
            player.displayClientMessage(Component.translatable("smelting.blacksmith.coke_oven_ignition_position"), true);
            return;
        }
        if (oven.isActive(level)) return;
        int cells = crucibleCells(level, oven);
        if (cells < 0) {
            player.displayClientMessage(Component.translatable("smelting.blacksmith.crucible_only"), true);
            return;
        }
        int needed = requiredLogs(cells);
        if (count(level, oven, CokeOvenBlocks.COKE_OVEN_FIREWOOD.get()) < needed) {
            player.displayClientMessage(cells == 0 ? Component.translatable("smelting.blacksmith.coke_oven_need_logs")
                    : Component.translatable("smelting.blacksmith.crucible_logs", needed), true);
            return;
        }
        if (cells == 0 && count(level, oven, CokeOvenBlocks.COKE_OVEN_COAL.get()) < 2) {
            player.displayClientMessage(Component.translatable("smelting.blacksmith.coke_oven_need_coal"), true);
            return;
        }
        BlockState door = level.getBlockState(oven.door());
        level.setBlockAndUpdate(oven.door(), door.setValue(CokeOvenDoorBlock.WAITING, true));
        setFirewoodLit(level, oven, true);
        level.scheduleTick(oven.door().above(), door.getBlock(), IGNITION_TIMEOUT);
        if (!player.getAbilities().instabuild) {
            event.getItemStack().hurtAndBreak(1, player, LivingEntity.getSlotForHand(event.getHand()));
        }
        level.playSound(null, clicked, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        player.displayClientMessage(Component.translatable("smelting.blacksmith.coke_oven_ignited"), true);
    }

    static boolean startProcessing(Level level, BlockPos pos, BlockState door) {
        var oven = CokeOvenStructure.atDoor(level, pos, door);
        if (oven == null) return false;
        level.setBlockAndUpdate(pos, door.setValue(CokeOvenDoorBlock.WAITING, false)
                .setValue(CokeOvenDoorBlock.FIRING, true));
        int duration = crucibleCells(level, oven) > 0 ? FIRING_TICKS : oven.firingTicks();
        level.scheduleTick(pos, door.getBlock(), duration);
        if (level.getBlockEntity(oven.chimney()) instanceof CokeOvenChimneyEntity chimney) {
            chimney.start(pos, level.getGameTime(), duration);
        }
        return true;
    }

    static void expireIgnition(ServerLevel level, BlockPos doorPos) {
        BlockState door = level.getBlockState(doorPos);
        if (!(door.getBlock() instanceof CokeOvenDoorBlock) || !door.getValue(CokeOvenDoorBlock.WAITING)) return;

        var oven = CokeOvenStructure.atDoor(level, doorPos, door);
        level.setBlockAndUpdate(doorPos, door.setValue(CokeOvenDoorBlock.WAITING, false));
        if (oven == null) return;
        consumeFirewood(level, oven);
    }

    static int count(LevelReader level, CokeOvenStructure.Oven oven, Block material) {
        int count = 0;
        for (BlockPos pos : oven.interior()) {
            BlockState state = level.getBlockState(pos);
            if (state.is(material)) count += state.getValue(AMOUNT);
        }
        return count;
    }

    private static void setFirewoodLit(Level level, CokeOvenStructure.Oven oven, boolean lit) {
        for (BlockPos pos : oven.interior()) {
            BlockState state = level.getBlockState(pos);
            if (!state.is(CokeOvenBlocks.COKE_OVEN_FIREWOOD.get())) continue;
            level.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.LIT, lit));
            if (lit) level.scheduleTick(pos, state.getBlock(), IGNITION_TIMEOUT + oven.firingTicks() + 1);
        }
    }

    private static void consumeFirewood(Level level, CokeOvenStructure.Oven oven) {
        for (BlockPos pos : oven.interior()) {
            if (level.getBlockState(pos).is(CokeOvenBlocks.COKE_OVEN_FIREWOOD.get())) {
                level.removeBlock(pos, false);
            }
        }
    }

    static void finish(ServerLevel level, CokeOvenStructure.Oven oven) {
        setFirewoodLit(level, oven, false);
        int cells = crucibleCells(level, oven);
        if (cells < 0 || count(level, oven, CokeOvenBlocks.COKE_OVEN_FIREWOOD.get()) < requiredLogs(cells)) return;
        consumeFirewood(level, oven);
        if (level.getBlockEntity(oven.chimney()) instanceof CokeOvenChimneyEntity chimney) {
            chimney.finish(level.getGameTime());
        }
        if (cells > 0) {
            fireCrucibles(level, oven);
            return;
        }
        int remainder = 0;
        for (int x = 0; x < oven.sizeX(); x++) {
            for (int z = 0; z < oven.sizeZ(); z++) {
                var coalPositions = new java.util.ArrayList<BlockPos>();
                int coal = 0;
                for (int y = 1; y <= oven.height() - 2; y++) {
                    BlockPos pos = oven.floor().offset(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (state.is(CokeOvenBlocks.COKE_OVEN_COAL.get())) {
                        coalPositions.add(pos);
                        coal += state.getValue(AMOUNT);
                    }
                }

                // Carry thirds between columns so the whole batch rounds down only once.
                int thirds = coal * 2 + remainder;
                int coke = thirds / 3;
                remainder = thirds % 3;
                for (BlockPos pos : coalPositions) {
                    int amount = Math.min(CAPACITY, coke);
                    if (amount == 0) level.removeBlock(pos, false);
                    else level.setBlockAndUpdate(pos, CokeOvenBlocks.COKE_OVEN_COKE.get().defaultBlockState().setValue(AMOUNT, amount));
                    coke -= amount;
                }
            }
        }
    }
}
