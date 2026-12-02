package io.github.leejihoon1592.blacksmith.blueprint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class BlueprintTableEntity extends BlockEntity {
    final SimpleContainer materials = new SimpleContainer(2);

    BlueprintTableEntity(BlockPos pos, BlockState state) {
        super(BlueprintTable.TABLE_ENTITY.get(), pos, state);
        materials.addListener(container -> setChanged());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveSlot(tag, registries, "Paper", 0);
        saveSlot(tag, registries, "Pen", 1);
    }

    private void saveSlot(CompoundTag tag, HolderLookup.Provider registries, String key, int slot) {
        ItemStack stack = materials.getItem(slot);
        if (!stack.isEmpty()) tag.put(key, stack.save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        materials.setItem(0, ItemStack.parseOptional(registries, tag.getCompound("Paper")));
        materials.setItem(1, ItemStack.parseOptional(registries, tag.getCompound("Pen")));
    }
}
