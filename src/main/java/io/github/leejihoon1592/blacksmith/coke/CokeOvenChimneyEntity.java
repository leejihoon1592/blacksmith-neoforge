package io.github.leejihoon1592.blacksmith.coke;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class CokeOvenChimneyEntity extends BlockEntity {
    private static final int COOLDOWN_TICKS = 60;
    private static final double CAMPFIRE_SMOKE_PER_TICK = 0.11 * 2.5;

    private BlockPos ovenDoor;
    private long startedAt;
    private int duration;
    private long cooldownUntil;

    CokeOvenChimneyEntity(BlockPos pos, BlockState state) {
        super(CokeOvenBlocks.CHIMNEY_ENTITY.get(), pos, state);
    }

    void start(BlockPos door, long gameTime, int firingTicks) {
        ovenDoor = door.immutable();
        startedAt = gameTime;
        duration = firingTicks;
        cooldownUntil = 0;
        setChanged();
    }

    void finish(long gameTime) {
        if (ovenDoor == null) return;
        ovenDoor = null;
        cooldownUntil = gameTime + COOLDOWN_TICKS;
        setChanged();
    }

    void emitSmoke() {
        if (!(level instanceof ServerLevel server) || (ovenDoor == null && cooldownUntil == 0)) return;
        long now = server.getGameTime();
        Smoke smoke;
        if (ovenDoor != null) {
            if (!server.hasChunkAt(ovenDoor)) return;
            BlockState state = server.getBlockState(ovenDoor);
            if (!(state.getBlock() instanceof CokeOvenDoorBlock) || !state.getValue(CokeOvenDoorBlock.FIRING)) {
                ovenDoor = null;
                setChanged();
                return;
            }
            double progress = Math.clamp((double) (now - startedAt) / duration, 0, 1);
            smoke = smokeAt(progress);
        } else if (now < cooldownUntil) {
            smoke = white(0.20);
        } else {
            cooldownUntil = 0;
            setChanged();
            return;
        }

        var random = server.getRandom();
        if (random.nextDouble() >= CAMPFIRE_SMOKE_PER_TICK * smoke.rate()) return;

        BlockPos pos = getBlockPos();
        BlockPos above = pos.above();
        while (!server.isOutsideBuildHeight(above) && server.getBlockState(above).getBlock() instanceof CokeOvenChimneyBlock) {
            pos = above;
            above = above.above();
        }
        if (!server.getBlockState(above).isAir()) return;
        server.sendParticles(smoke.particle(), pos.getX() + 0.5, pos.getY() + 1.02, pos.getZ() + 0.5,
                0, (random.nextDouble() - 0.5) * 0.02, 0.07, (random.nextDouble() - 0.5) * 0.02, 1);
    }

    private static Smoke smokeAt(double progress) {
        if (progress <= 0.30) return white(1 + 0.50 * progress / 0.30);
        if (progress <= 0.70) return new Smoke(CokeOvenBlocks.BLACK_SMOKE.get(), 1.50);
        if (progress <= 0.80) return new Smoke(CokeOvenBlocks.GRAY_SMOKE.get(), 1.20);
        if (progress <= 0.90) return new Smoke(CokeOvenBlocks.GRAY_SMOKE.get(), 1.00);
        return white(progress < 1 ? 0.50 : 0.20);
    }

    private static Smoke white(double rate) {
        return new Smoke(ParticleTypes.CAMPFIRE_COSY_SMOKE, rate);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (ovenDoor != null) {
            tag.putLong("OvenDoor", ovenDoor.asLong());
            tag.putLong("StartedAt", startedAt);
            tag.putInt("Duration", duration);
        }
        if (cooldownUntil != 0) tag.putLong("CooldownUntil", cooldownUntil);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        duration = tag.getInt("Duration");
        ovenDoor = tag.contains("OvenDoor") && duration > 0 ? BlockPos.of(tag.getLong("OvenDoor")) : null;
        startedAt = tag.getLong("StartedAt");
        cooldownUntil = tag.getLong("CooldownUntil");
    }

    private record Smoke(ParticleOptions particle, double rate) {}
}
