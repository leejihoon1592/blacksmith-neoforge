package io.github.leejihoon1592.blacksmith.smelting;

import io.github.leejihoon1592.blacksmith.alloy.AlloyTrial;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class AlloyCasting {
    static final String METAL = "alloy";
    static final String DATA = "Alloy";

    private AlloyCasting() {}

    public static CompoundTag ingotData(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(DATA);
    }

    public static boolean fillMoulds(Player player, CompoundTag alloy, int count) {
        var inventory = player.getInventory();
        int available = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (emptyMould(stack)) available += stack.getCount();
        }
        if (available < count) return false;
        int remaining = count;
        for (int i = 0; remaining > 0 && i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!emptyMould(stack)) continue;
            int used = Math.min(remaining, stack.getCount());
            stack.shrink(used);
            remaining -= used;
        }
        inventory.placeItemBackInInventory(filledMoulds(alloy, count));
        return true;
    }

    public static int emptyPlacedMouldCapacity(Level level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.is(SmeltingBlocks.PLACED_CAST.get())
                && level.getBlockEntity(pos) instanceof PlacedMouldEntity mould && mould.volume() == 0
                ? PlacedMouldBlock.capacity(state) : 0;
    }

    public static int pourThroughFaucet(Level level, BlockPos pos, CompoundTag alloy, int availableIngots, net.minecraft.core.Direction outletFace) {
        var state = level.getBlockState(pos);
        var open = net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN;
        if (!(state.getBlock() instanceof FaucetBlock) || !state.getValue(open)
                || state.getValue(FaucetBlock.FACING) != outletFace || !state.canSurvive(level, pos)) return 0;
        BlockPos below = pos.below();
        int capacity = emptyPlacedMouldCapacity(level, below);
        int cost = capacity / MetalVolume.INGOT;
        if (cost == 0 || availableIngots < cost
                || !(level.getBlockEntity(below) instanceof PlacedMouldEntity mould)) return 0;
        boolean block = capacity == MetalVolume.BLOCK;
        mould.loadCast(filledMould(alloy, 1, block), capacity);
        level.setBlockAndUpdate(pos, state.setValue(open, false));
        return cost;
    }

    public static ItemStack filledMoulds(CompoundTag alloy, int count) {
        return filledMould(alloy, count, false);
    }

    private static ItemStack filledMould(CompoundTag alloy, int count, boolean block) {
        ItemStack filled = new ItemStack(block ? SmeltingBlocks.BLOCK_CAST.get() : SmeltingBlocks.INGOT_CAST.get(), count);
        CustomData.update(DataComponents.CUSTOM_DATA, filled, tag -> {
            tag.putString("CastMetal", METAL);
            tag.putInt("CastVolume", block ? MetalVolume.BLOCK : MetalVolume.INGOT);
            tag.put(DATA, alloy.copy());
        });
        return filled;
    }

    private static boolean emptyMould(ItemStack stack) {
        return stack.is(SmeltingBlocks.INGOT_CAST.get()) && !PlacedMouldEntity.castData(stack).contains("CastMetal");
    }

    static ItemStack unmould(boolean block, String metal, int volume, CompoundTag alloy) {
        if (!METAL.equals(metal)) return PlacedMouldBlock.solidifiedCast(block, metal, volume);
        if (volume != (block ? MetalVolume.BLOCK : MetalVolume.INGOT) || alloy.isEmpty()) return ItemStack.EMPTY;
        ItemStack ingot = new ItemStack(block ? AlloyTrial.ALLOY_BLOCK.get() : AlloyTrial.ALLOY_INGOT.get());
        CustomData.update(DataComponents.CUSTOM_DATA, ingot, tag -> tag.put(DATA, alloy.copy()));
        return ingot;
    }
}
