package io.github.leejihoon1592.blacksmith.smelting;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class FireboxMenu extends AbstractContainerMenu {
    private final FireboxEntity firebox;

    FireboxMenu(int id, Inventory inventory) { this(id, inventory, null); }

    FireboxMenu(int id, Inventory inventory, FireboxEntity firebox) {
        super(SmeltingBlocks.FIREBOX_MENU.get(), id);
        this.firebox = firebox;
        addSlot(new Slot(firebox == null ? new SimpleContainer(1) : firebox.inventory, 0, 80, 36) {
            @Override public boolean mayPlace(ItemStack stack) { return SmeltingFuel.burnTime(stack) > 0; }
            @Override public int getMaxStackSize() { return 64; }
        });
        for (int i = 0; i < 27; i++) addSlot(new Slot(inventory, i + 9, 8 + i % 9 * 18, 84 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 8 + i * 18, 142));
    }

    @Override public boolean stillValid(Player player) {
        return firebox == null || (!firebox.isRemoved()
                && player.level().getBlockState(firebox.getBlockPos()).getBlock() instanceof FireboxBlock
                && player.level().getBlockEntity(firebox.getBlockPos()) == firebox
                && player.distanceToSqr(firebox.getBlockPos().getCenter()) <= 64);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index == 0 ? moveItemStackTo(stack, 1, slots.size(), true)
                : moveItemStackTo(stack, 0, 1, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }
}
