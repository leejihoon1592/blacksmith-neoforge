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
    private long litUntil;
    final SimpleContainer inventory = new SimpleContainer(1);

    FireboxEntity(BlockPos pos, BlockState state) {
        super(SmeltingBlocks.FIREBOX_ENTITY.get(), pos, state);
        inventory.addListener(container -> {
            setChanged();
            syncLight();
        });
    }

    @Override public void onLoad() {
        super.onLoad();
        syncLight();
    }

    void syncLight() {
        if (level == null || level.isClientSide || isRemoved()) return;
        BlockState state = level.getBlockState(worldPosition);
        if (!(state.getBlock() instanceof FireboxBlock)) return;
        long remaining = litUntil - level.getGameTime();
        boolean lit = remaining > 0 || SmeltingFuel.burnTime(inventory.getItem(0)) > 0;
        if (state.getValue(FireboxBlock.LIT) != lit) {
            level.setBlockAndUpdate(worldPosition, state.setValue(FireboxBlock.LIT, lit));
        }
        if (remaining > 0) level.scheduleTick(worldPosition, state.getBlock(), (int) remaining);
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
        firebox.litUntil = level.getGameTime() + duration;
        firebox.inventory.removeItem(0, 1);
        if (!remainder.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), remainder);
        return burn;
    }

    void dropFuel(Level level) {
        Containers.dropContents(level, worldPosition, inventory);
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("LitUntil", litUntil);
        ItemStack fuel = inventory.getItem(0);
        if (!fuel.isEmpty()) tag.put("Fuel", fuel.save(registries));
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        litUntil = tag.getLong("LitUntil");
        inventory.setItem(0, ItemStack.parseOptional(registries, tag.getCompound("Fuel")));
    }
}
