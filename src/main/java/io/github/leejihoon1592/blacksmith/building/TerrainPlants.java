package io.github.leejihoon1592.blacksmith.building;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

public final class TerrainPlants {
    private TerrainPlants() {}

    public static boolean plant(BlockState state) {
        Block block = state.getBlock();
        return block instanceof SaplingBlock || block instanceof FlowerBlock || block instanceof TallFlowerBlock
                || block instanceof TallGrassBlock || block instanceof PinkPetalsBlock
                || block == Blocks.TALL_GRASS || block == Blocks.LARGE_FERN;
    }

    public static boolean lowered(BlockGetter level, BlockPos pos, BlockState plant) {
        if (level == null || !(plant.getBlock() instanceof BushBlock) || !plant(plant)) return false;
        boolean upper = plant.hasProperty(DoublePlantBlock.HALF)
                && plant.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER;
        BlockState soil = level.getBlockState(pos.below(upper ? 2 : 1));
        return soil.getBlock() instanceof TerrainSoil.Slab && soil.getValue(SlabBlock.TYPE) == SlabType.BOTTOM;
    }

}
