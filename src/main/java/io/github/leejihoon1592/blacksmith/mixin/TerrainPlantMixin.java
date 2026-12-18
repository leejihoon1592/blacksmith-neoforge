package io.github.leejihoon1592.blacksmith.mixin;

import io.github.leejihoon1592.blacksmith.building.TerrainPlants;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.MangrovePropaguleBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class TerrainPlantMixin {
    @Inject(method = "getOffset", at = @At("RETURN"), cancellable = true)
    private void blacksmith$lowerPlant(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Vec3> result) {
        BlockState state = (BlockState) (Object) this;
        if (TerrainPlants.lowered(level, pos, state)) {
            Vec3 offset = result.getReturnValue();
            result.setReturnValue(new Vec3(offset.x, -0.5, offset.z));
        }
    }

    @Inject(method = "getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
            at = @At("RETURN"), cancellable = true)
    private void blacksmith$lowerOutline(BlockGetter level, BlockPos pos, CollisionContext context,
            CallbackInfoReturnable<VoxelShape> result) {
        BlockState state = (BlockState) (Object) this;
        // These two already apply the model offset to their selection shapes.
        if (state.getBlock() instanceof FlowerBlock || state.getBlock() instanceof MangrovePropaguleBlock) return;
        if (TerrainPlants.lowered(level, pos, state)) result.setReturnValue(result.getReturnValue().move(0, -0.5, 0));
    }
}
