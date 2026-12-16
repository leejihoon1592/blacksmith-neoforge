package io.github.leejihoon1592.blacksmith.smelting;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class ForgeHearthEntity extends BlockEntity {
    static final int WORK_SLOTS = ForgingGrid.SIZE;
    static final int FUEL_SLOT = WORK_SLOTS;
    static final int SIZE = WORK_SLOTS + 1;

    final SimpleContainer contents = new SimpleContainer(SIZE);
    private int temperature = ForgeHeat.AMBIENT;
    private int burnTicks;
    private SmeltingFuel fuel = SmeltingFuel.restore("");
    private boolean loading;

    ForgeHearthEntity(BlockPos pos, BlockState state) {
        super(SmeltingBlocks.FORGE_HEARTH_ENTITY.get(), pos, state);
        contents.addListener(container -> {
            if (!loading) syncContents();
        });
    }

    int temperature() { return temperature; }
    int burnTicks() { return burnTicks; }

    static void serverTick(Level level, BlockPos pos, BlockState state, ForgeHearthEntity hearth) {
        if (hearth.burnTicks == 0 && hearth.temperature == ForgeHeat.AMBIENT
                && !state.getValue(ForgeHearthBlock.LIT) && hearth.contents.isEmpty()) return;

        int previousTemperature = hearth.temperature;
        int previousBurn = hearth.burnTicks;
        if (hearth.burnTicks > 0) hearth.burnTicks--;
        if (hearth.burnTicks == 0 && hearth.hasWork()) hearth.ignite();
        boolean burning = hearth.burnTicks > 0;
        int target = burning ? hearth.fuel.baseLimit() : ForgeHeat.AMBIENT;
        if (hearth.temperature < target) hearth.temperature = Math.min(target, hearth.temperature + 10);
        else if (hearth.temperature > target) hearth.temperature--;
        if (state.getValue(ForgeHearthBlock.LIT) != burning) {
            level.setBlock(pos, state.setValue(ForgeHearthBlock.LIT, burning), Block.UPDATE_CLIENTS);
        }
        if (previousTemperature != hearth.temperature || previousBurn != hearth.burnTicks) hearth.setChanged();
        if (level.getGameTime() % 10 == 0) hearth.heatWork(level.getGameTime());
    }

    void pumpBellows(int heat) {
        if (burnTicks <= 0 || temperature >= fuel.bellowsLimit()) return;
        temperature = Math.min(fuel.bellowsLimit(), temperature + heat);
        setChanged();
    }

    private boolean hasWork() {
        for (int i = 0; i < WORK_SLOTS; i++) {
            if (!contents.getItem(i).isEmpty()) return true;
        }
        return false;
    }

    private void ignite() {
        ItemStack stack = contents.getItem(FUEL_SLOT);
        int duration = SmeltingFuel.burnTime(stack);
        if (duration <= 0) return;
        burnTicks = duration;
        fuel = SmeltingFuel.of(stack);
        ItemStack remainder = stack.copyWithCount(1).getCraftingRemainingItem();
        contents.removeItem(FUEL_SLOT, 1);
        if (!remainder.isEmpty() && level != null) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), remainder);
        }
    }

    private void heatWork(long now) {
        boolean changed = false;
        for (int i = 0; i < WORK_SLOTS; i++) {
            ItemStack stack = contents.getItem(i);
            if (stack.isEmpty()) continue;
            ForgeHeat.Range range = ForgeHeat.range(stack);
            if (range == null) continue;
            int current = ForgeHeat.temperature(stack, now);
            int target = Math.min(temperature, range.meltingPoint() - 1);
            if (current >= target) continue;
            ForgeHeat.setTemperature(stack, Math.min(target, current + 50), now);
            changed = true;
        }
        if (changed) syncContents();
    }

    private void syncContents() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        for (int i = 0; i < SIZE; i++) {
            ItemStack stack = contents.getItem(i);
            if (!stack.isEmpty()) tag.put("Slot" + i, stack.save(registries));
        }
        tag.putInt("GridRows", ForgingGrid.ROWS);
        tag.putInt("Temperature", temperature);
        tag.putInt("BurnTicks", burnTicks);
        tag.putString("FuelProfile", fuel.savedName());
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        loading = true;
        try {
            int savedWorkSlots = tag.contains("GridRows") ? WORK_SLOTS : 20;
            for (int i = 0; i < WORK_SLOTS; i++) {
                contents.setItem(i, i < savedWorkSlots
                        ? ItemStack.parseOptional(registries, tag.getCompound("Slot" + i)) : ItemStack.EMPTY);
            }
            contents.setItem(FUEL_SLOT, ItemStack.parseOptional(registries, tag.getCompound("Slot" + savedWorkSlots)));
        } finally {
            loading = false;
        }
        temperature = tag.contains("Temperature", Tag.TAG_INT)
                ? Math.max(ForgeHeat.AMBIENT, tag.getInt("Temperature")) : ForgeHeat.AMBIENT;
        burnTicks = Math.max(0, tag.getInt("BurnTicks"));
        fuel = SmeltingFuel.restore(tag.getString("FuelProfile"));
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
