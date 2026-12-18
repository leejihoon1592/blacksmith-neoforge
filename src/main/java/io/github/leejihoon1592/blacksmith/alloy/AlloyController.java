package io.github.leejihoon1592.blacksmith.alloy;

import io.github.leejihoon1592.blacksmith.smelting.AlloyCasting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.SimpleMenuProvider;
import java.util.function.Predicate;

public abstract class AlloyController extends BlockEntity {
    final SimpleContainer inputs = new SimpleContainer(AlloyTrialMenu.SLOTS);
    AlloyBatch batch = new AlloyBatch();
    private int poured;

    protected AlloyController(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        inputs.addListener(container -> setChanged());
    }

    protected abstract int temperature();
    protected abstract boolean pour(CompoundTag data);

    protected void openAlloy(Player player, Predicate<Player> access) {
        player.openMenu(new SimpleMenuProvider((id, inv, viewer) ->
                new AlloyTrialMenu(id, inv, this, access), AlloyTrial.FURNACE.get().getName()));
    }

    protected void tickAlloy(int extraSeconds) {
        if (batch.isMelting()) {
            batch.tick(temperature(), extraSeconds);
            setChanged();
        }
    }

    protected boolean hasAlloy() { return !inputs.isEmpty() || batch.isMelting() || remainingPours() > 0; }

    protected void resetFailedBatch() {
        if (!batch.failed()) return;
        inputs.clearContent();
        batch = new AlloyBatch();
        poured = 0;
        setChanged();
    }

    protected void dropInputs(Level level) {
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

    protected int remainingPours() {
        return batch.status() == AlloyBatch.Status.SUCCEEDED ? batch.metalCount() - poured : 0;
    }

    protected boolean pourAt(BlockPos tap, Direction direction) {
        if (remainingPours() <= 0) return false;
        return transfer(tap, direction, AlloyTrialMenu.castingData(batch.result().orElseThrow(),
                AlloyTrialMenu.calculateProperties(inputs)));
    }

    protected boolean transfer(BlockPos tap, Direction direction, CompoundTag data) {
        if (level == null || !level.hasChunkAt(tap) || remainingPours() <= 0) return false;
        int transferred = AlloyCasting.pourThroughFaucet(level, tap, data, remainingPours(), direction);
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

    protected void saveAlloy(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("Batch", batch.save());
        tag.putInt("Poured", poured);
        for (int i = 0; i < inputs.getContainerSize(); i++) {
            ItemStack stack = inputs.getItem(i);
            if (!stack.isEmpty()) tag.put("Input" + i, stack.save(registries));
        }
    }

    protected void loadAlloy(CompoundTag tag, HolderLookup.Provider registries) {
        batch = AlloyBatch.load(tag.getCompound("Batch"));
        poured = Math.clamp(tag.getInt("Poured"), 0, Math.max(0, batch.metalCount() - 1));
        for (int i = 0; i < inputs.getContainerSize(); i++) {
            inputs.setItem(i, ItemStack.parseOptional(registries, tag.getCompound("Input" + i)));
        }
    }
}
