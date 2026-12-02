package io.github.leejihoon1592.blacksmith.smelting;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class ForgeHearthMenu extends AbstractContainerMenu {
    private final ForgeHearthEntity hearth;
    private final DataSlot temperature;
    private final DataSlot burnTicks;

    ForgeHearthMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    ForgeHearthMenu(int id, Inventory inventory, ForgeHearthEntity hearth) {
        super(SmeltingBlocks.FORGE_HEARTH_MENU.get(), id);
        this.hearth = hearth;
        var contents = hearth == null ? new SimpleContainer(ForgeHearthEntity.SIZE) : hearth.contents;
        for (int i = 0; i < ForgeHearthEntity.WORK_SLOTS; i++) {
            addSlot(new Slot(contents, i, 8 + i % ForgingGrid.COLUMNS * 18,
                    20 + i / ForgingGrid.COLUMNS * 18) {
                @Override public boolean mayPlace(ItemStack stack) {
                    int slot = getContainerSlot();
                    if (ForgingGrid.anchor(contents::getItem, slot) != slot) return false;
                    if (ForgingGrid.isBillet(stack)) {
                        return ForgeHeat.range(stack) != null && ForgingGrid.canPlaceBillet(contents::getItem, stack, slot);
                    }
                    return ForgeHeat.ingotRange(stack) != null;
                }
                @Override public int getMaxStackSize() { return 1; }
            });
        }
        addSlot(new Slot(contents, ForgeHearthEntity.FUEL_SLOT, 130, 69) {
            @Override public boolean mayPlace(ItemStack stack) { return SmeltingFuel.burnTime(stack) > 0; }
        });
        for (int i = 0; i < 27; i++) addSlot(new Slot(inventory, i + 9, 8 + i % 9 * 18, 129 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 8 + i * 18, 187));

        temperature = addDataSlot(value(hearth == null ? null : hearth::temperature));
        burnTicks = addDataSlot(value(hearth == null ? null : hearth::burnTicks));
    }

    private static DataSlot value(java.util.function.IntSupplier getter) {
        if (getter == null) return DataSlot.standalone();
        return new DataSlot() {
            @Override public int get() { return getter.getAsInt(); }
            @Override public void set(int value) {}
        };
    }

    int temperature() { return temperature.get(); }
    int burnTicks() { return burnTicks.get(); }

    @Override public boolean stillValid(Player player) {
        return hearth == null || (!hearth.isRemoved()
                && player.level().getBlockState(hearth.getBlockPos()).is(SmeltingBlocks.FORGE_HEARTH.get())
                && player.level().getBlockEntity(hearth.getBlockPos()) == hearth
                && player.canInteractWithBlock(hearth.getBlockPos(), 0.0));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        if (index < ForgeHearthEntity.SIZE) {
            moved = moveItemStackTo(stack, ForgeHearthEntity.SIZE, slots.size(), true);
        } else if (ForgeHeat.ingotRange(stack) != null || ForgingGrid.isBillet(stack)) {
            moved = moveItemStackTo(stack, 0, ForgeHearthEntity.WORK_SLOTS, false);
        } else if (SmeltingFuel.burnTime(stack) > 0) {
            moved = moveItemStackTo(stack, ForgeHearthEntity.FUEL_SLOT, ForgeHearthEntity.SIZE, false);
        } else {
            return ItemStack.EMPTY;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }
}
