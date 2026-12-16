package io.github.leejihoon1592.blacksmith.mixin;

import io.github.leejihoon1592.blacksmith.alloy.AlloyTrial;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
abstract class LevelChunkMixin {
    @Shadow public abstract Level getLevel();

    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void blacksmith$invalidateAlloyStructure(BlockPos pos, BlockState state, boolean moving,
                                                     CallbackInfoReturnable<BlockState> callback) {
        BlockState previous = callback.getReturnValue();
        if (!getLevel().isClientSide && previous != null && previous.getBlock() != state.getBlock()) {
            AlloyTrial.onStructureBlockChanged(getLevel(), pos, previous, state);
        }
    }
}
