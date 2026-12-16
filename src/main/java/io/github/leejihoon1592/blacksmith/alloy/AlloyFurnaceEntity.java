package io.github.leejihoon1592.blacksmith.alloy;

import io.github.leejihoon1592.blacksmith.smelting.SmeltingFuel;
import io.github.leejihoon1592.blacksmith.smelting.FireboxEntity;
import io.github.leejihoon1592.blacksmith.smelting.AlloyCasting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class AlloyFurnaceEntity extends BlockEntity {
    private SmeltingFuel fuel = SmeltingFuel.restore("standard");
    final SimpleContainer inputs = new SimpleContainer(AlloyTrialMenu.SLOTS);
    AlloyBatch batch = new AlloyBatch();
    private boolean crucibleMounted;
    private int poured;
    private int temperature;
    private int burnTicks;
    private Direction checkedFront;
    private BlockPos structureMin;
    private BlockPos structureMax;
    private boolean crossesChunkBoundary;
    private boolean structureDirty = true;
    private Component cachedStructureProblem;

    Component structureProblem(Level level) {
        Direction front = front();
        if (checkedFront != front) {
            BlockPos first = worldPosition.relative(front.getClockWise());
            BlockPos last = worldPosition.relative(front.getCounterClockWise(), 2).relative(front.getOpposite(), 3);
            structureMin = new BlockPos(Math.min(first.getX(), last.getX()), worldPosition.getY() - 1,
                    Math.min(first.getZ(), last.getZ()));
            structureMax = new BlockPos(Math.max(first.getX(), last.getX()), worldPosition.getY() + 1,
                    Math.max(first.getZ(), last.getZ()));
            crossesChunkBoundary = (structureMin.getX() >> 4) != (structureMax.getX() >> 4)
                    || (structureMin.getZ() >> 4) != (structureMax.getZ() >> 4);
            checkedFront = front;
            structureDirty = true;
        }
        if (crossesChunkBoundary && !level.hasChunksAt(structureMin, structureMax)) {
            structureDirty = true;
            return Component.translatable("alloy.blacksmith.structure_unloaded");
        }
        if (structureDirty) {
            cachedStructureProblem = AlloyFurnaceBlock.structureProblem(level, worldPosition, front);
            structureDirty = false;
        }
        return cachedStructureProblem;
    }

    public void structurePartChanged(BlockPos part) {
        Direction front = front();
        Direction right = front.getCounterClockWise();
        Direction back = front.getOpposite();
        int dx = part.getX() - worldPosition.getX();
        int dz = part.getZ() - worldPosition.getZ();
        int x = dx * right.getStepX() + dz * right.getStepZ() + 1;
        int z = dx * back.getStepX() + dz * back.getStepZ();
        if (x >= 0 && x < 4 && z >= 0 && z < 4) structureDirty = true;
    }

    AlloyFurnaceEntity(BlockPos pos, BlockState state) {
        super(AlloyTrial.FURNACE_ENTITY.get(), pos, state);
        inputs.addListener(container -> setChanged());
    }

    boolean hasMountedCrucible() { return crucibleMounted; }

    void setCrucibleMounted(boolean mounted) {
        crucibleMounted = mounted;
        setChanged();
    }

    void resetFailedBatch() {
        if (!batch.failed()) return;
        inputs.clearContent();
        batch = new AlloyBatch();
        poured = 0;
        setChanged();
    }

    void dropInputs(Level level) {
        if (batch.failed()) return;
        if (batch.status() != AlloyBatch.Status.SUCCEEDED) {
            if (batch.status() == AlloyBatch.Status.ACTIVE
                    && batch.progress().stream().noneMatch(charge -> charge.meltedTicks() > 0)) {
                Containers.dropContents(level, worldPosition, inputs);
            }
        } else {
            batch.result().ifPresent(result -> {
                var data = AlloyTrialMenu.castingData(result, AlloyTrialMenu.calculateProperties(inputs));
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                        AlloyCasting.filledMoulds(data, remainingPours()));
            });
        }
    }

    int remainingPours() {
        return batch.status() == AlloyBatch.Status.SUCCEEDED ? batch.metalCount() - poured : 0;
    }

    public static boolean pourFromNearbyFurnace(Level level, BlockPos stand) {
        AlloyFurnaceEntity found = null;
        for (BlockPos pos : BlockPos.betweenClosed(stand.offset(-4, -1, -4), stand.offset(4, 1, 4))) {
            if (!level.hasChunkAt(pos) || !(level.getBlockEntity(pos) instanceof AlloyFurnaceEntity furnace)
                    || !furnace.isCastingStandPosition(stand)
                    || furnace.structureProblem(level) != null) continue;
            if (found != null) return false;
            found = furnace;
        }
        return found != null && found.pourFromStand(stand);
    }

    private Direction front() { return getBlockState().getValue(AlloyFurnaceBlock.FACING); }

    private boolean isCastingStandPosition(BlockPos stand) {
        int dy = stand.getY() - worldPosition.getY();
        if (dy < -1 || dy > 1) return false;
        int dx = stand.getX() - worldPosition.getX();
        int dz = stand.getZ() - worldPosition.getZ();
        Direction right = front().getCounterClockWise();
        Direction back = front().getOpposite();
        int x = dx * right.getStepX() + dz * right.getStepZ() + 1;
        int z = dx * back.getStepX() + dz * back.getStepZ();
        return ((x == -1 || x == 4) && z >= 0 && z < 4)
                || ((z == -1 || z == 4) && x >= 0 && x < 4);
    }

    private boolean pourFromStand(BlockPos stand) {
        if (remainingPours() == 0) return false;
        var data = AlloyTrialMenu.castingData(batch.result().orElseThrow(), AlloyTrialMenu.calculateProperties(inputs));
        return pourAt(stand, data);
    }

    boolean pour(CompoundTag data) {
        if (level == null || remainingPours() <= 0) return false;
        BlockPos preferred = worldPosition.relative(front()).relative(front().getCounterClockWise());
        if (pourAt(preferred, data)) return true;
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-4, -1, -4), worldPosition.offset(4, 1, 4))) {
            if (!pos.equals(preferred) && level.hasChunkAt(pos) && isCastingStandPosition(pos)
                    && pourAt(pos, data)) return true;
        }
        return false;
    }

    private boolean pourAt(BlockPos stand, CompoundTag data) {
        int transferred = AlloyCasting.pourIntoStand(level, stand, data, remainingPours());
        if (transferred == 0) return false;
        poured += transferred;
        if (remainingPours() == 0) {
            inputs.clearContent();
            batch = new AlloyBatch(batch.metalCount());
            poured = 0;
        }
        setChanged();
        return true;
    }

    int temperature() { return temperature; }

    public boolean pumpFrom(BlockPos bellows, int heat) {
        var front = getBlockState().getValue(AlloyFurnaceBlock.FACING);
        BlockPos pumpPosition = worldPosition.below().relative(front.getClockWise()).relative(front);
        if (level == null || !bellows.equals(pumpPosition)
                || burnTicks <= 0 || temperature >= fuel.bellowsLimit()
                || structureProblem(level) != null) {
            return false;
        }
        temperature = Math.min(fuel.bellowsLimit(), temperature + heat);
        setChanged();
        return true;
    }

    static void tick(Level level, BlockPos pos, BlockState state, AlloyFurnaceEntity furnace) {
        if (furnace.burnTicks == 0
                && FireboxEntity.hasFuel(level, pos.below())
                && furnace.structureProblem(level) == null) {
            var burn = FireboxEntity.takeFuel(level, pos.below());
            if (burn != null) {
                furnace.fuel = burn.profile();
                furnace.burnTicks = burn.duration();
            }
        }
        boolean burning = furnace.burnTicks > 0;
        int previousTemperature = furnace.temperature;
        if (burning) furnace.burnTicks--;
        int target = burning ? furnace.fuel.baseLimit() : 0;
        if (furnace.temperature < target) {
            furnace.temperature = Math.min(target, furnace.temperature + 10);
        } else if (furnace.temperature > target && level.getGameTime() % 5 == 0) {
            furnace.temperature--;
        }
        if (furnace.batch.isMelting()
                && furnace.structureProblem(level) == null) {
            furnace.batch.tick(furnace.temperature);
            furnace.setChanged();
        }
        if (burning || previousTemperature != furnace.temperature) furnace.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Temperature", temperature);
        tag.putInt("BurnTicks", burnTicks);
        tag.putString("Fuel", fuel.savedName());
        tag.put("Batch", batch.save());
        tag.putInt("Poured", poured);
        tag.putBoolean("CrucibleMounted", crucibleMounted);
        for (int i = 0; i < inputs.getContainerSize(); i++) {
            ItemStack stack = inputs.getItem(i);
            if (!stack.isEmpty()) tag.put("Input" + i, stack.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        temperature = Math.clamp(tag.getInt("Temperature"), 0, 2500);
        burnTicks = Math.max(0, tag.getInt("BurnTicks"));
        fuel = SmeltingFuel.restore(tag.getString("Fuel"));
        crucibleMounted = tag.getBoolean("CrucibleMounted");
        batch = AlloyBatch.load(tag.getCompound("Batch"));
        poured = Math.clamp(tag.getInt("Poured"), 0, Math.max(0, batch.metalCount() - 1));
        for (int i = 0; i < inputs.getContainerSize(); i++) {
            inputs.setItem(i, ItemStack.parseOptional(registries, tag.getCompound("Input" + i)));
        }
    }
}
