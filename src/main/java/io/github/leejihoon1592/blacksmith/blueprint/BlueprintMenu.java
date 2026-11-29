package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.neoforged.fml.ModList;

import java.nio.file.Files;
import java.util.regex.Pattern;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class BlueprintMenu extends AbstractContainerMenu {
    private static final int FIRST_PLAYER_SLOT = 14;
    private static final Pattern MODEL_PATH = Pattern.compile("blueprints/[a-z0-9_-]+/[a-z0-9_-]+/[a-z0-9_-]+");
    private final SimpleContainer table = new SimpleContainer(FIRST_PLAYER_SLOT);
    private final ContainerLevelAccess access;

    BlueprintMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    BlueprintMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(BlueprintTable.MENU.get(), id);
        this.access = access;
        addSlot(new Slot(table, 0, 248, 26) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(Items.PAPER); }
        });
        addSlot(new Slot(table, 1, 274, 26) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(BlueprintTable.PEN.get()); }
        });
        for (int i = 0; i < 12; i++) {
            addSlot(new Slot(table, i + 2, 242 + i % 3 * 18, 53 + i / 3 * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }
        for (int i = 0; i < 27; i++) addSlot(new Slot(inventory, i + 9, 80 + i % 9 * 18, 155 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 80 + i * 18, 213));
    }

    boolean hasDraftingMaterials() {
        return table.getItem(0).is(Items.PAPER) && table.getItem(1).is(BlueprintTable.PEN.get());
    }

    static boolean isDraftablePath(String model) {
        return model.length() <= 192 && MODEL_PATH.matcher(model).matches();
    }

    static boolean modelExists(String model) {
        if (!isDraftablePath(model)) return false;
        var file = ModList.get().getModFileById(BlacksmithMod.MODID).getFile();
        return Files.isRegularFile(file.findResource("assets", BlacksmithMod.MODID, "models", model + ".json"));
    }

    void draft(Player player, String model) {
        if (!stillValid(player) || !hasDraftingMaterials() || !isDraftablePath(model)) return;

        if (!modelExists(model)) {
            player.displayClientMessage(Component.translatable("gui.blacksmith.blueprint.unknown_model"), true);
            return;
        }

        String[] names = model.split("/");
        ItemStack blueprint = PartBlueprintItem.create(names[1], names[2], names[3], BlacksmithMod.MODID + ":" + model);
        int empty = -1;
        for (int i = 2; i < FIRST_PLAYER_SLOT; i++) {
            ItemStack output = table.getItem(i);
            if (output.isEmpty() && empty == -1) empty = i;
            if (ItemStack.isSameItemSameComponents(output, blueprint) && output.getCount() < output.getMaxStackSize()) {
                table.setItem(i, output.copyWithCount(output.getCount() + 1));
                finishDraft();
                return;
            }
        }
        if (empty == -1) {
            player.displayClientMessage(Component.translatable("gui.blacksmith.blueprint.output_full"), true);
            return;
        }
        table.setItem(empty, blueprint);
        finishDraft();
    }

    private void finishDraft() {
        table.removeItem(0, 1);
        broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, BlueprintTable.BLOCK.get());
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> clearContainer(player, table));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < FIRST_PLAYER_SLOT
                ? moveItemStackTo(stack, FIRST_PLAYER_SLOT, slots.size(), true)
                : moveItemStackTo(stack, 0, 2, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }
}
