package io.github.leejihoon1592.blacksmith.coke;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import static net.minecraft.world.level.block.DoorBlock.HALF;

final class CokeOvenStructure {
    private static final int MIN_HEIGHT = 5;
    private static final int MAX_HEIGHT = 8;

    private CokeOvenStructure() {}

    static Oven atDoor(LevelReader level, BlockPos pos, BlockState state) {
        BlockPos door = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        BlockState lower = level.getBlockState(door);
        BlockState upper = level.getBlockState(door.above());
        if (!(lower.getBlock() instanceof CokeOvenDoorBlock) || !upper.is(lower.getBlock()) || lower.getValue(HALF) != DoubleBlockHalf.LOWER
                || upper.getValue(HALF) != DoubleBlockHalf.UPPER) {
            return null;
        }

        boolean nether = lower.is(CokeOvenBlocks.NETHER_REFRACTORY_DOOR.get());
        Block bricks = nether ? CokeOvenBlocks.NETHER_REFRACTORY_BRICKS.get() : CokeOvenBlocks.REFRACTORY_BRICKS.get();
        Block chimney = nether ? CokeOvenBlocks.NETHER_REFRACTORY_CHIMNEY.get() : CokeOvenBlocks.COKE_OVEN_CHIMNEY.get();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos floor = door.relative(direction, 2).below();
            int height = heightFromFloor(level, floor, door, bricks, chimney);
            if (height != 0) return new Oven(floor, door.immutable(), height, nether);
        }
        return null;
    }

    static Oven findOven(LevelReader level, BlockPos player, BlockPos target, BlockPos clicked) {
        return findOven(level, player, target, clicked, 1);
    }

    static Oven findOvenForLoading(LevelReader level, BlockPos player, BlockPos target, BlockPos clicked) {
        return findOven(level, player, target, clicked, 2);
    }

    private static Oven findOven(LevelReader level, BlockPos player, BlockPos target, BlockPos clicked, int radius) {
        int doorSearchRadius = radius + 2;
        for (BlockPos pos : BlockPos.betweenClosed(player.offset(-doorSearchRadius, 3 - MAX_HEIGHT, -doorSearchRadius),
                player.offset(doorSearchRadius, 0, doorSearchRadius))) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof CokeOvenDoorBlock) || state.getValue(HALF) != DoubleBlockHalf.LOWER) {
                continue;
            }
            Oven oven = atDoor(level, pos, state);
            if (oven != null && oven.contains(player, radius)
                    && (oven.contains(target) || (oven.contains(clicked) && target.getY() == oven.floor().getY() + oven.height() - 1))) {
                return oven;
            }
        }
        return null;
    }

    record Oven(BlockPos floor, BlockPos door, int height, boolean nether) {
        int firingTicks() {
            return (nether ? 8 : 10) * 60 * 20;
        }

        BlockPos chimney() {
            return floor.above(height - 1);
        }

        Iterable<BlockPos> interior() {
            return BlockPos.betweenClosed(floor.offset(-1, 1, -1), floor.offset(1, height - 2, 1));
        }

        boolean isActive(LevelReader level) {
            BlockState state = level.getBlockState(door);
            return state.getValue(CokeOvenDoorBlock.FIRING) || state.getValue(CokeOvenDoorBlock.WAITING);
        }

        boolean contains(BlockPos pos) {
            return contains(pos, 1);
        }

        private boolean contains(BlockPos pos, int radius) {
            return Math.abs(pos.getX() - floor.getX()) <= radius
                    && Math.abs(pos.getZ() - floor.getZ()) <= radius
                    && pos.getY() > floor.getY() && pos.getY() < floor.getY() + height - 1;
        }
    }

    private static int heightFromFloor(LevelReader level, BlockPos floor, BlockPos door, Block bricks, Block chimney) {
        if (!matchesLayer(level, floor, door, false, bricks)) return 0;

        for (int height = 2; height <= MAX_HEIGHT; height++) {
            BlockPos center = floor.above(height - 1);
            if (height >= MIN_HEIGHT && matchesRoof(level, center, bricks, chimney)) return height;
            if (!matchesLayer(level, center, door, true, bricks)) return 0;
        }
        return 0;
    }

    private static boolean matchesRoof(LevelReader level, BlockPos center, Block bricks, Block chimney) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
            Block expected = pos.equals(center)
                    ? chimney : bricks;
            if (!level.getBlockState(pos).is(expected)) return false;
        }
        return true;
    }

    private static boolean matchesLayer(LevelReader level, BlockPos center, BlockPos door, boolean hollow, Block bricks) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) == 2 && Math.abs(z) == 2) continue;
                BlockPos pos = center.offset(x, 0, z);
                if (hollow && (pos.equals(door) || pos.equals(door.above()))) continue;

                BlockState state = level.getBlockState(pos);
                boolean inside = Math.abs(x) < 2 && Math.abs(z) < 2;
                if (hollow && inside ? !(state.isAir() || state.getBlock() instanceof CokeOvenPileBlock
                        || state.getBlock() instanceof OvenCrucibleBlock || state.is(io.github.leejihoon1592.blacksmith.smelting.SmeltingBlocks.SMELTING_CRUCIBLE.get()))
                        : !state.is(bricks)) {
                    return false;
                }
            }
        }
        return true;
    }
}
