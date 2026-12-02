package io.github.leejihoon1592.blacksmith.smelting;

import io.github.leejihoon1592.blacksmith.blueprint.BlueprintTable;
import io.github.leejihoon1592.blacksmith.item.ForgingTongsItem;
import java.util.function.IntFunction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;

public final class ForgingGrid {
    public static final int COLUMNS = 5;
    public static final int ROWS = 5;
    public static final int SIZE = COLUMNS * ROWS;

    private ForgingGrid() {}

    public static int slot(double column, double row) {
        if (column < 0 || column > 1 || row < 0 || row > 1) return -1;
        return Math.min(COLUMNS - 1, (int) (column * COLUMNS))
                + COLUMNS * Math.min(ROWS - 1, (int) (row * ROWS));
    }

    public static boolean isBillet(ItemStack stack) {
        return stack.is(BlueprintTable.FORGING_BILLET.get());
    }

    public static void setBilletShape(ItemStack billet, int shape) {
        CustomData.update(DataComponents.CUSTOM_DATA, billet, tag -> tag.putInt("BilletShape", shape));
    }

    public static int billetCells(ItemStack billet, int anchor) {
        int shape = billet.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getInt("BilletShape");
        if (shape == 0) shape = 0b11; // Older dagger billets occupied two horizontal cells.
        if (anchor < 0 || anchor >= SIZE || (shape >>> SIZE) != 0) return 0;
        int first = Integer.numberOfTrailingZeros(shape);
        int occupied = 0;
        for (int remaining = shape; remaining != 0; remaining &= remaining - 1) {
            int cell = Integer.numberOfTrailingZeros(remaining);
            int column = anchor % COLUMNS + cell % COLUMNS - first % COLUMNS;
            int row = anchor / COLUMNS + cell / COLUMNS - first / COLUMNS;
            if (column < 0 || column >= COLUMNS || row < 0 || row >= ROWS) return 0;
            occupied |= 1 << (row * COLUMNS + column);
        }
        return occupied;
    }

    public static int anchor(IntFunction<ItemStack> slots, int slot) {
        for (int i = 0; i <= slot; i++) {
            ItemStack stack = slots.apply(i);
            if (isBillet(stack) && (billetCells(stack, i) & (1 << slot)) != 0) return i;
        }
        return slot;
    }

    public static boolean canPlaceBillet(IntFunction<ItemStack> slots, ItemStack billet, int slot) {
        int cells = billetCells(billet, slot);
        if (cells == 0) return false;
        for (int remaining = cells; remaining != 0; remaining &= remaining - 1) {
            int cell = Integer.numberOfTrailingZeros(remaining);
            if ((cell != slot && !slots.apply(cell).isEmpty()) || anchor(slots, cell) != cell) return false;
        }
        return true;
    }

    public static Bounds billetBounds(ItemStack billet, int slot) {
        int cells = billetCells(billet, slot);
        int left = slot % COLUMNS, right = left, top = slot / COLUMNS, bottom = top;
        for (int remaining = cells; remaining != 0; remaining &= remaining - 1) {
            int cell = Integer.numberOfTrailingZeros(remaining);
            left = Math.min(left, cell % COLUMNS);
            right = Math.max(right, cell % COLUMNS);
            top = Math.min(top, cell / COLUMNS);
            bottom = Math.max(bottom, cell / COLUMNS);
        }
        return new Bounds((left + right + 1.0) / (2 * COLUMNS), (top + bottom + 1.0) / (2 * ROWS),
                right - left + 1, bottom - top + 1);
    }

    public record Bounds(double x, double z, int width, int depth) {}

    public static void transfer(ItemStack tongs, SimpleContainer slots, int slot) {
        ItemStack held = ForgingTongsItem.held(tongs);
        int anchor = anchor(slots::getItem, slot);
        if (!held.isEmpty() && (anchor != slot
                || (isBillet(held) && !canPlaceBillet(slots::getItem, held, slot)))) return;
        ForgingTongsItem.transfer(tongs, slots, anchor);
    }

    public static Vec3 center(int slot, double height) {
        return new Vec3((slot % COLUMNS + 0.5) / COLUMNS, height, (slot / COLUMNS + 0.5) / ROWS);
    }
}
