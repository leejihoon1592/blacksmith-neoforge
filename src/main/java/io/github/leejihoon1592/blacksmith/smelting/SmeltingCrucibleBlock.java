package io.github.leejihoon1592.blacksmith.smelting;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import io.github.leejihoon1592.blacksmith.coke.OvenCrucibleBlock;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;

public final class SmeltingCrucibleBlock extends Block {
    private static final VoxelShape SHAPE = profile(false, 0);
    private static final VoxelShape[] QUARTERS = {profile(true, 0), profile(true, 1), profile(true, 2), profile(true, 3)};

    public static VoxelShape shape(boolean large, int part) {
        return large ? QUARTERS[part] : SHAPE;
    }

    private static VoxelShape profile(boolean large, int part) {
        int cx = large ? (part % 2 == 0 ? 16 : 0) : 8;
        int cz = large ? (part < 2 ? 16 : 0) : 8;
        VoxelShape shape = Shapes.empty();
        for (int y = 0; y < 15; y += 3) {
            double outer = (5.25 + y * .17) * (large ? 2 : 1);
            double inner = outer - (large ? 2.5 : 1.5);
            for (int x = 0; x < 16; x++) {
                double dx = x + .5 - cx;
                if (Math.abs(dx) >= outer) continue;
                int end = (int)Math.round(Math.sqrt(outer * outer - dx * dx));
                int start = y == 0 || Math.abs(dx) >= inner ? 0 : (int)Math.round(Math.sqrt(inner * inner - dx * dx));
                if (start >= end) continue;
                if (cz > 0) shape = Shapes.or(shape, box(x, y, cz-end, x+1, y+3, cz-start));
                if (cz < 16) shape = Shapes.or(shape, box(x, y, cz+start, x+1, y+3, cz+end));
            }
        }
        return shape;
    }

    SmeltingCrucibleBlock(Properties properties) { super(properties); }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        return OvenCrucibleBlock.pickUp(state, level, pos, player);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
