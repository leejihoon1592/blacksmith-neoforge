package io.github.leejihoon1592.blacksmith.blueprint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class ForgingAnvilEntity extends BlockEntity {
    private static final String MATERIAL = "AnvilMaterial";
    private CompoundTag material = new CompoundTag();

    ForgingAnvilEntity(BlockPos pos, BlockState state) {
        super(BlueprintTable.ANVIL_ENTITY.get(), pos, state);
    }

    public static CompoundTag itemMaterial(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(MATERIAL);
    }

    int color(int fallback) { return material.contains("Color") ? material.getInt("Color") : fallback; }

    void setMaterial(CompoundTag data) {
        material = data.copy();
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!material.isEmpty()) tag.put(MATERIAL, material.copy());
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        CompoundTag updated = tag.getCompound(MATERIAL);
        boolean changed = color(0x858585) != (updated.contains("Color") ? updated.getInt("Color") : 0x858585);
        material = updated;
        if (changed && level != null && level.isClientSide) {
            var state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
        }
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
