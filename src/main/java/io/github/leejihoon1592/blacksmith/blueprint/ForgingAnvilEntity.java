package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.smelting.ForgingGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class ForgingAnvilEntity extends BlockEntity {
    private static final String MATERIAL = "AnvilMaterial";
    final SimpleContainer workpieces = new SimpleContainer(ForgingGrid.SIZE);
    private boolean loading;
    private static final String PROGRESS = "ForgingProgress";
    private long forgingRevision;

    record Progress(int hits, int points, boolean legacy) {}

    long forgingRevision() { return forgingRevision; }

    private CompoundTag progress(String model) {
        CompoundTag current = null;
        int members = 0;
        int count = 0;
        for (int slot = 0; slot < ForgingGrid.SIZE; slot++) {
            ItemStack stack = workpieces.getItem(slot);
            if (stack.isEmpty()) continue;
            count++;
            var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(PROGRESS);
            if (ForgingGrid.isBillet(stack)) return model.equals(tag.getString("Model")) ? tag : new CompoundTag();
            int member = tag.getInt("Member");
            if (!model.equals(tag.getString("Model")) || !tag.hasUUID("Job")
                    || member < 0 || member >= ForgingGrid.SIZE || (members & (1 << member)) != 0) return new CompoundTag();
            members |= 1 << member;
            tag.remove("Member");
            if (current == null) current = tag;
            else if (!current.equals(tag)) return new CompoundTag();
        }
        return current != null && current.getInt("Count") == count ? current : new CompoundTag();
    }

    static CompoundTag billetProgress(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(PROGRESS);
    }

    Progress forgingProgress(String model) {
        var data = progress(model);
        int hits = data.getInt("Hits");
        return new Progress(hits, data.getInt("Points"), hits > 0 && !data.getBoolean("RevisedScoring"));
    }

    int forgingHits(String model) { return forgingProgress(model).hits(); }

    Progress recordStrike(String model, ForgingQuality.Strike strike) {
        var data = progress(model);
        if (!data.hasUUID("Job")) data.putUUID("Job", java.util.UUID.randomUUID());
        data.putString("Model", model);
        int count = 0;
        for (int slot = 0; slot < ForgingGrid.SIZE; slot++) {
            if (!workpieces.getItem(slot).isEmpty()) count++;
        }
        data.putInt("Count", count);
        int hits = data.getInt("Hits") + 1;
        boolean legacy = hits > 1 && !data.getBoolean("RevisedScoring");
        int points = data.getInt("Points") + strike.points(legacy);
        data.putBoolean("RevisedScoring", !legacy);
        data.putInt("Hits", hits);
        data.putInt("Points", points);
        writeProgress(data);
        forgingRevision++;
        syncWorkpieces();
        return new Progress(hits, points, legacy);
    }

    private void writeProgress(CompoundTag data) {
        for (int slot = 0; slot < ForgingGrid.SIZE; slot++) {
            ItemStack stack = workpieces.getItem(slot);
            if (stack.isEmpty()) continue;
            var copy = data.copy();
            copy.putInt("Member", slot);
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put(PROGRESS, copy));
        }
    }

    private void syncWorkpieces() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }
    private CompoundTag material = new CompoundTag();

    ForgingAnvilEntity(BlockPos pos, BlockState state) {
        super(BlueprintTable.ANVIL_ENTITY.get(), pos, state);
        workpieces.addListener(container -> {
            if (loading || level == null || level.isClientSide) return;
            forgingRevision++;
            syncWorkpieces();
        });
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
        for (int slot = 0; slot < ForgingGrid.SIZE; slot++) {
            ItemStack stack = workpieces.getItem(slot);
            if (!stack.isEmpty()) tag.put("Workpiece" + slot, stack.save(registries));
        }
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        loading = true;
        try {
            for (int slot = 0; slot < ForgingGrid.SIZE; slot++) {
                workpieces.setItem(slot, ItemStack.parseOptional(registries, tag.getCompound("Workpiece" + slot)));
            }
        } finally {
            loading = false;
        }
        if (tag.getInt("ForgingHits") > 0) {
            var legacy = new CompoundTag();
            legacy.putUUID("Job", java.util.UUID.randomUUID());
            legacy.putString("Model", tag.getString("ForgingModel"));
            legacy.putInt("Hits", tag.getInt("ForgingHits"));
            legacy.putInt("Points", tag.getInt("ForgingPoints"));
            legacy.putInt("Count", (int) java.util.stream.IntStream.range(0, ForgingGrid.SIZE).mapToObj(workpieces::getItem).filter(stack -> !stack.isEmpty()).count());
            writeProgress(legacy);
        }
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
