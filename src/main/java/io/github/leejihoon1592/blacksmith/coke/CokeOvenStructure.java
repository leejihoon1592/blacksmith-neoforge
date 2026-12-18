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

        boolean carbon = lower.getBlock() == CokeOvenBlocks.CARBON_REFRACTORY_DOOR.asOptional().orElse(null);
        boolean nether = carbon || lower.is(CokeOvenBlocks.NETHER_REFRACTORY_DOOR.get());
        Block bricks = carbon ? CokeOvenBlocks.CARBON_REFRACTORY_BRICKS.get() : nether ? CokeOvenBlocks.NETHER_REFRACTORY_BRICKS.get() : CokeOvenBlocks.REFRACTORY_BRICKS.get();
        Block chimney = carbon ? CokeOvenBlocks.CARBON_REFRACTORY_CHIMNEY.get() : nether ? CokeOvenBlocks.NETHER_REFRACTORY_CHIMNEY.get() : CokeOvenBlocks.COKE_OVEN_CHIMNEY.get();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos front = door.relative(direction);
            if (!interiorBlock(level.getBlockState(front))) continue;
            int max = nether ? 5 : 3;
            Direction right = direction.getClockWise();
            int left = extent(level, front, right.getOpposite(), max);
            int width = 1 + left + extent(level, front, right, max);
            int depth = 1 + extent(level, front, direction, max);
            if (width < 3 || width > max || depth < 3 || depth > max) continue;
            BlockPos first = front.relative(right, -left).below();
            BlockPos last = first.relative(right, width - 1).relative(direction, depth - 1);
            BlockPos floor = new BlockPos(Math.min(first.getX(), last.getX()), first.getY(), Math.min(first.getZ(), last.getZ()));
            int sizeX = Math.abs(first.getX() - last.getX()) + 1;
            int sizeZ = Math.abs(first.getZ() - last.getZ()) + 1;
            for (int y = 0; y < MAX_HEIGHT; y++) {
                BlockPos base = floor.above(y);
                if (y >= MIN_HEIGHT - 1) {
                    BlockPos vent = roof(level, base, sizeX, sizeZ, bricks, chimney);
                    if (vent != null) return new Oven(floor, door.immutable(), y + 1, nether, sizeX, sizeZ, vent);
                }
                if (!layer(level, base, sizeX, sizeZ, door, y > 0, bricks)) break;
            }
        }
        return null;
    }

    private static int extent(LevelReader level, BlockPos front, Direction direction, int max) {
        int n = 0;
        while (n < max && interiorBlock(level.getBlockState(front.relative(direction, n + 1)))) n++;
        return n;
    }

    private static boolean interiorBlock(BlockState state) {
        return state.isAir() || state.getBlock() instanceof CokeOvenPileBlock
                || state.getBlock() instanceof OvenCrucibleBlock
                || state.is(io.github.leejihoon1592.blacksmith.smelting.SmeltingBlocks.SMELTING_CRUCIBLE.get());
    }

    static Oven findOven(LevelReader level, BlockPos player, BlockPos target, BlockPos clicked) {
        return findOven(level, player, target, clicked, 1);
    }

    static Oven findOvenForLoading(LevelReader level, BlockPos player, BlockPos target, BlockPos clicked) {
        return findOven(level, player, target, clicked, 2);
    }

    private static Oven findOven(LevelReader level, BlockPos player, BlockPos target, BlockPos clicked, int radius) {
        int doorSearchRadius = 5 + radius - 1;
        for (BlockPos pos : BlockPos.betweenClosed(player.offset(-doorSearchRadius, 3 - MAX_HEIGHT, -doorSearchRadius),
                player.offset(doorSearchRadius, 0, doorSearchRadius))) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof CokeOvenDoorBlock) || state.getValue(HALF) != DoubleBlockHalf.LOWER) {
                continue;
            }
            Oven oven = atDoor(level, pos, state);
            if (oven != null && (oven.contains(player, radius) || (radius == 2 && player.distManhattan(oven.door()) == 1))
                    && (oven.contains(target) || (oven.contains(clicked) && target.getY() == oven.floor().getY() + oven.height() - 1))) {
                return oven;
            }
        }
        return null;
    }

    record Oven(BlockPos floor, BlockPos door, int height, boolean nether, int sizeX, int sizeZ, BlockPos chimney) {
        int firingTicks() {
            return (nether ? 8 : 10) * 60 * 20;
        }

        int volume() { return sizeX * sizeZ * (height - 2); }

        Iterable<BlockPos> interior() {
            return BlockPos.betweenClosed(floor.above(), floor.offset(sizeX - 1, height - 2, sizeZ - 1));
        }

        boolean isActive(LevelReader level) {
            BlockState state = level.getBlockState(door);
            return state.getValue(CokeOvenDoorBlock.FIRING) || state.getValue(CokeOvenDoorBlock.WAITING);
        }

        boolean contains(BlockPos pos) {
            return contains(pos, 1);
        }

        private boolean contains(BlockPos pos, int radius) {
            int margin = radius - 1;
            int x = pos.getX() - floor.getX(), z = pos.getZ() - floor.getZ();
            return x >= -margin && x < sizeX + margin && z >= -margin && z < sizeZ + margin
                    && pos.getY() > floor.getY() && pos.getY() < floor.getY() + height - 1;
        }
    }

    private static BlockPos roof(LevelReader level, BlockPos base, int width, int depth, Block bricks, Block chimney) {
        BlockPos vent = null;
        for (BlockPos p : BlockPos.betweenClosed(base, base.offset(width - 1, 0, depth - 1))) {
            BlockState state = level.getBlockState(p);
            if (state.is(chimney) && vent == null) vent = p.immutable();
            else if (!state.is(bricks)) return null;
        }
        return vent;
    }

    private static boolean layer(LevelReader level, BlockPos base, int width, int depth, BlockPos door,
                                 boolean hollow, Block bricks) {
        for (int x = -1; x <= width; x++) {
            for (int z = -1; z <= depth; z++) {
                boolean side = x == -1 || x == width;
                boolean end = z == -1 || z == depth;
                if (side && end) continue;
                BlockPos pos = base.offset(x, 0, z);
                if (hollow && (pos.equals(door) || pos.equals(door.above()))) continue;
                BlockState state = level.getBlockState(pos);
                if (hollow && !side && !end ? !interiorBlock(state) : !state.is(bricks)) return false;
            }
        }
        return true;
    }
}
