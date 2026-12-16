package io.github.leejihoon1592.blacksmith.smelting;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class FireboxEntity extends BlockEntity {
    final SimpleContainer inventory = new SimpleContainer(1);

    FireboxEntity(BlockPos pos, BlockState state) {
        super(SmeltingBlocks.FIREBOX_ENTITY.get(), pos, state);
        inventory.addListener(container -> setChanged());
    }

    public record Burn(SmeltingFuel profile, int duration) {}

    public static boolean hasFuel(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof FireboxEntity firebox && !firebox.inventory.isEmpty();
    }

    public static Burn takeFuel(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof FireboxEntity firebox)) return null;
        ItemStack fuel = firebox.inventory.getItem(0);
        int duration = SmeltingFuel.burnTime(fuel);
        if (duration <= 0) return null;
        var burn = new Burn(SmeltingFuel.of(fuel), duration);
        ItemStack remainder = fuel.copyWithCount(1).getCraftingRemainingItem();
        firebox.inventory.removeItem(0, 1);
        if (!remainder.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), remainder);
        return burn;
    }

    void dropFuel(Level level) {
        Containers.dropContents(level, worldPosition, inventory);
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ItemStack fuel = inventory.getItem(0);
        if (!fuel.isEmpty()) tag.put("Fuel", fuel.save(registries));
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.setItem(0, ItemStack.parseOptional(registries, tag.getCompound("Fuel")));
    }
}
