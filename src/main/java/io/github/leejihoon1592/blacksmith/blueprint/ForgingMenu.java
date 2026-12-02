package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.smelting.ForgingGrid;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class ForgingMenu extends AbstractContainerMenu {
    private final ContainerLevelAccess access;

    ForgingMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL, ItemStack.EMPTY, new SimpleContainer(ForgingGrid.SIZE));
    }

    ForgingMenu(int id, Inventory inventory, ContainerLevelAccess access, ItemStack blueprint, SimpleContainer workpieces) {
        super(BlueprintTable.FORGING_MENU.get(), id);
        this.access = access;
        SimpleContainer display = new SimpleContainer(1);
        display.setItem(0, blueprint.copy());
        addSlot(new DisplaySlot(display, 0, 130, 37));
        for (int i = 0; i < ForgingGrid.SIZE; i++) {
            addSlot(new DisplaySlot(workpieces, i, 8 + i % ForgingGrid.COLUMNS * 18,
                    20 + i / ForgingGrid.COLUMNS * 18));
        }
        for (int i = 0; i < 27; i++) addSlot(new Slot(inventory, i + 9, 8 + i % 9 * 18, 130 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 8 + i * 18, 188));
    }

    ItemStack blueprint() { return getSlot(0).getItem(); }

    ItemStack workpiece(int slot) { return getSlot(slot + 1).getItem(); }

    @Override
    public void broadcastChanges() {
        access.execute((level, pos) -> {
            if (!ForgingAnvilBlock.isAssembled(level, pos)) return;
            ItemStack blueprint = ForgingAnvilBlock.nearbyBlueprint(level, pos);
            if (!ItemStack.matches(blueprint(), blueprint)) getSlot(0).set(blueprint);
        });
        super.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, pos) -> ForgingAnvilBlock.isAssembled(level, pos)
                && (player.canInteractWithBlock(pos, 0.0) || player.canInteractWithBlock(
                        pos.relative(level.getBlockState(pos).getValue(ForgingAnvilBlock.FACING)), 0.0)), true);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        int inventoryStart = 1 + ForgingGrid.SIZE;
        if (index < inventoryStart) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack original = stack.copy();
        int hotbarStart = inventoryStart + 27;
        boolean moved = index < hotbarStart ? moveItemStackTo(stack, hotbarStart, slots.size(), false)
                : moveItemStackTo(stack, inventoryStart, hotbarStart, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    private static final class DisplaySlot extends Slot {
        DisplaySlot(SimpleContainer container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override public boolean mayPlace(ItemStack stack) { return false; }
        @Override public boolean mayPickup(Player player) { return false; }
    }
}
