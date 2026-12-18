package io.github.leejihoon1592.blacksmith.research;

import io.github.leejihoon1592.blacksmith.item.MetalIngotItem;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public abstract class MaterialTestMenu extends AbstractContainerMenu {
    protected static final int SAMPLE_SLOT = 7;
    protected static final int PAPER_SLOT = 8;
    protected static final int PEN_SLOT = 9;
    private int firstInput;
    private int firstPlayerSlot;

    protected MaterialTestMenu(MenuType<?> type, int id) {
        super(type, id);
    }

    // Strength puts its outputs first. Preserve menu indices on both sides.
    protected final void addInputs(Container station, int sampleX, int paperX, int penX, int y, boolean sampleFirst) {
        firstInput = slots.size();
        Slot sample = new Slot(station, SAMPLE_SLOT, sampleX, y) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MetalIngotItem; }
            @Override public int getMaxStackSize() { return 1; }
            @Override public void setChanged() {
                super.setChanged();
                onSampleChanged();
            }
        };
        if (sampleFirst) addSlot(sample);
        addSlot(new Slot(station, PAPER_SLOT, paperX, y) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(Items.PAPER); }
        });
        addSlot(new Slot(station, PEN_SLOT, penX, y) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(ResearchRegistry.PEN.get()); }
            @Override public int getMaxStackSize() { return 1; }
        });
        if (!sampleFirst) addSlot(sample);
    }

    protected void onSampleChanged() {}

    protected final void addOutputs(Container station, int count, int x, int y, int spacing) {
        for (int i = 0; i < count; i++) {
            addSlot(new Slot(station, i + 1, x + spacing * i, y) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }
    }

    protected final void addPlayerSlots(Inventory inventory) {
        firstPlayerSlot = slots.size();
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 79 + column * 18, 154 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 79 + column * 18, 212));
        }
    }

    @Override public final ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < firstPlayerSlot
                ? moveItemStackTo(stack, firstPlayerSlot, slots.size(), true)
                : moveItemStackTo(stack, firstInput, firstInput + 3, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
