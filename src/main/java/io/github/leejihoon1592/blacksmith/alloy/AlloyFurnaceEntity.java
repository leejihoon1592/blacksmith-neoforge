package io.github.leejihoon1592.blacksmith.alloy;

import io.github.leejihoon1592.blacksmith.smelting.SmeltingFuel;
import io.github.leejihoon1592.blacksmith.smelting.FireboxEntity;
import io.github.leejihoon1592.blacksmith.smelting.AlloyCasting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class AlloyFurnaceEntity extends AlloyController {
    private SmeltingFuel fuel = SmeltingFuel.restore("standard");
    private boolean crucibleMounted;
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
    }

    boolean hasMountedCrucible() { return crucibleMounted; }

    void setCrucibleMounted(boolean mounted) {
        crucibleMounted = mounted;
        setChanged();
    }

    public static boolean pourFromFaucet(Level level, BlockPos tap, Direction front) {
        BlockPos controller = tap.relative(front.getOpposite()).relative(front.getClockWise());
        if (!level.hasChunkAt(controller) || !(level.getBlockEntity(controller) instanceof AlloyFurnaceEntity furnace)
                || furnace.front() != front || furnace.remainingPours() <= 0 || furnace.structureProblem(level) != null) {
            return false;
        }
        var data = AlloyTrialMenu.castingData(furnace.batch.result().orElseThrow(),
                AlloyTrialMenu.calculateProperties(furnace.inputs));
        return furnace.pour(data);
    }

    private Direction front() { return getBlockState().getValue(AlloyFurnaceBlock.FACING); }

    @Override protected boolean pour(CompoundTag data) {
        return transfer(worldPosition.relative(front()).relative(front().getCounterClockWise()), front(), data);
    }

    @Override protected int temperature() { return temperature; }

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
        tag.putBoolean("CrucibleMounted", crucibleMounted);
        saveAlloy(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        temperature = Math.clamp(tag.getInt("Temperature"), 0, 2500);
        burnTicks = Math.max(0, tag.getInt("BurnTicks"));
        fuel = SmeltingFuel.restore(tag.getString("Fuel"));
        crucibleMounted = tag.getBoolean("CrucibleMounted");
        loadAlloy(tag, registries);
    }
}
