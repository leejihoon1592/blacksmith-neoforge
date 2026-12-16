package io.github.leejihoon1592.blacksmith.building;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class BuildingChimneyEntity extends BlockEntity {
    private BlockState cover;

    BuildingChimneyEntity(BlockPos pos, BlockState state) {
        super(BuildingChimneyBlock.ENTITY.get(), pos, state);
    }

    BlockState cover() {
        return cover;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && cover != null && !BuildingChimneyBlock.canCover(cover, level, worldPosition)) {
            setCover(null);
        }
    }

    void setCover(BlockState state) {
        if (state == cover || level == null) return;
        cover = state;
        setChanged();
        BlockState chimney = getBlockState();
        level.sendBlockUpdated(worldPosition, chimney, chimney, Block.UPDATE_CLIENTS);
    }

    // Only merge a complete, exposed square. Never scan beyond the supported footprint.
    record Opening(int x, int z, int size) {}

    private boolean exposed(Direction face, BlockPos pos) {
        if (!level.getBlockState(pos).is(BuildingChimneyBlock.BLOCK.get())) return false;
        BlockState outside = level.getBlockState(pos.relative(face));
        return face == Direction.UP ? outside.isAir() : !outside.is(BuildingChimneyBlock.BLOCK.get());
    }

    private Opening cachedOpening;
    private Opening cachedBottom;
    private long nextCheck = Long.MIN_VALUE;

    Opening opening() {
        if (level == null) return null;
        long now = level.getGameTime();
        if (now >= nextCheck || now < nextCheck - 5) {
            cachedOpening = detectOpening(Direction.UP);
            if (level.isClientSide) cachedBottom = detectOpening(Direction.DOWN);
            nextCheck = now + 5;
        }
        return cachedOpening;
    }

    Opening bottomOpening() {
        opening();
        return cachedBottom;
    }

    private Opening detectOpening(Direction face) {
        if (!exposed(face, worldPosition)) return null;
        int x = 0, z = 0;
        while (x < 5 && exposed(face, worldPosition.west(x + 1))) x++;
        while (z < 5 && exposed(face, worldPosition.north(z + 1))) z++;
        if (x == 5 || z == 5) return null;
        BlockPos origin = worldPosition.offset(-x, 0, -z);
        int size = 1;
        while (size <= 5 && exposed(face, origin.east(size))) size++;
        if (size < 2 || size > 5 || x >= size || z >= size) return null;
        for (int i = 0; i < size; i++) {
            if (exposed(face, origin.offset(i, 0, -1)) || exposed(face, origin.offset(i, 0, size))
                    || exposed(face, origin.offset(-1, 0, i)) || exposed(face, origin.offset(size, 0, i))) return null;
            for (int j = 0; j < size; j++) {
                if (!exposed(face, origin.offset(i, 0, j))) return null;
            }
        }
        return new Opening(x, z, size);
    }

    void emitSmoke() {
        if (!(level instanceof ServerLevel server) || !server.getBlockState(worldPosition.above()).isAir()) return;
        var random = server.getRandom();
        if (random.nextFloat() >= 0.27F) return;

        // Only the northwest tile emits for a merged outlet.
        Opening outlet = opening();
        if (outlet != null && (outlet.x() != 0 || outlet.z() != 0)) return;
        int size = outlet == null ? 1 : outlet.size();
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                if (!hasFireBelow(server, worldPosition.offset(x, 0, z))) continue;
                server.sendParticles(BuildingChimneyBlock.SMOKE.get(),
                        worldPosition.getX() + size * 0.5, worldPosition.getY() + 1.02,
                        worldPosition.getZ() + size * 0.5,
                        0, (random.nextDouble() - 0.5) * 0.01, 0.07, (random.nextDouble() - 0.5) * 0.01, 1);
                return;
            }
        }
    }

    private static boolean hasFireBelow(ServerLevel server, BlockPos top) {
        BlockPos pos = top.below();
        while (server.getBlockState(pos).is(BuildingChimneyBlock.BLOCK.get())) pos = pos.below();
        for (int depth = 1; depth <= 3; depth++, pos = pos.below()) {
            BlockState source = server.getBlockState(pos);
            if (source.is(BlockTags.FIRE)) return true;
            if (source.is(BlockTags.CAMPFIRES)) {
                return source.hasProperty(BlockStateProperties.LIT) && source.getValue(BlockStateProperties.LIT);
            }
            if (!source.isAir()) break;
        }
        return false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (cover != null) tag.put("Cover", NbtUtils.writeBlockState(cover));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        cover = tag.contains("Cover") ? NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), tag.getCompound("Cover")) : null;
        if (cover != null && (cover.isAir() || cover.is(BuildingChimneyBlock.BLOCK.get()))) cover = null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
