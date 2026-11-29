package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.alloy.AlloyTrial;
import io.github.leejihoon1592.blacksmith.item.MetalIngotItem;
import io.github.leejihoon1592.blacksmith.smelting.AlloyCasting;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class ForgingMenu extends AbstractContainerMenu {
    static final int START = 0;
    static final int CANCEL = 1;
    private final SimpleContainer inputs = new SimpleContainer(2);
    private final DataSlot started = addDataSlot(DataSlot.standalone());
    private final ContainerLevelAccess access;

    ForgingMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL, ItemStack.EMPTY);
    }

    ForgingMenu(int id, Inventory inventory, ContainerLevelAccess access, ItemStack blueprint) {
        super(BlueprintTable.FORGING_MENU.get(), id);
        this.access = access;
        SimpleContainer display = new SimpleContainer(1);
        display.setItem(0, blueprint.copy());
        addSlot(new Slot(display, 0, 31, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) { return false; }
            @Override public int getMaxStackSize() { return 1; }
        });
        addSlot(new Slot(inputs, 1, 71, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return !started() && isIngot(stack); }
            @Override public boolean mayPickup(Player player) { return !started(); }
            @Override public int getMaxStackSize() { return 1; }
        });
        for (int i = 0; i < 27; i++) addSlot(new Slot(inventory, i + 9, 8 + i % 9 * 18, 112 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 8 + i * 18, 170));
    }

    private static boolean isIngot(ItemStack stack) {
        return stack.getItem() instanceof MetalIngotItem
                || (stack.is(AlloyTrial.ALLOY_INGOT.get()) && !AlloyCasting.ingotData(stack).isEmpty());
    }

    ItemStack blueprint() { return getSlot(0).getItem(); }
    boolean started() { return started.get() != 0; }

    boolean ready() {
        return blueprint().is(BlueprintTable.BLUEPRINT.get()) && isIngot(inputs.getItem(1));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (player.level().isClientSide || !stillValid(player)) return false;
        if (id == START && !started() && ready() && PartBlueprintItem.isUsable(blueprint())) {
            started.set(1);
        } else if (id == CANCEL && started()) {
            started.set(0);
        } else {
            return false;
        }
        broadcastChanges();
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, BlueprintTable.FORGING_ANVIL.get())
                && access.evaluate((level, pos) -> ForgingAnvilBlock.isAssembled(level, pos)
                        && ItemStack.isSameItemSameComponents(blueprint(), ForgingAnvilBlock.nearbyBlueprint(level, pos)), true);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> clearContainer(player, inputs));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (index == 0 || started() || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < 2 ? moveItemStackTo(stack, 2, slots.size(), true)
                : moveItemStackTo(stack, 1, 2, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }
}
