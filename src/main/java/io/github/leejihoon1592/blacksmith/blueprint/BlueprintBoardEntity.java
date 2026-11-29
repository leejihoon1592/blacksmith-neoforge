package io.github.leejihoon1592.blacksmith.blueprint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class BlueprintBoardEntity extends BlockEntity {
    private ItemStack blueprint = ItemStack.EMPTY;

    BlueprintBoardEntity(BlockPos pos, BlockState state) {
        super(BlueprintTable.BOARD_ENTITY.get(), pos, state);
    }

    ItemStack blueprint() { return blueprint; }

    void setBlueprint(ItemStack stack) {
        blueprint = stack.copyWithCount(1);
        setChanged();
    }

    ItemStack removeBlueprint() {
        ItemStack stack = blueprint;
        blueprint = ItemStack.EMPTY;
        setChanged();
        return stack;
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!blueprint.isEmpty()) tag.put("Blueprint", blueprint.save(registries));
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        blueprint = ItemStack.parseOptional(registries, tag.getCompound("Blueprint"));
    }
}
