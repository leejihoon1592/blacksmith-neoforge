package io.github.leejihoon1592.blacksmith.blueprint;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.component.ItemContainerContents;

final class AssemblyMenu extends AbstractContainerMenu {
    static final int ASSEMBLE = 0;
    static final int DISASSEMBLE = 1;
    static final int SWORD = 2;
    static final int SHORT_SPEAR = 3;
    static final int LONG_SPEAR = 4;
    static final int MACE = 5;
    static final int TWO_HANDED_MACE = 6;
    static final int PANEL_WIDTH = 122;
    private static final int PARTS = 4;
    private static final String RECOVERED_WEAR = "RecoveredWeaponWear";
    private static final int WEAPON_INPUT = PARTS + 1;
    private static final int INVENTORY_START = WEAPON_INPUT + 1 + PARTS;
    private final DataSlot mode = DataSlot.standalone();
    private final DataSlot family = DataSlot.standalone();
    private final DataSlot recoveredFamily = DataSlot.standalone();
    private final SimpleContainer weaponInput = new SimpleContainer(1);
    private final SimpleContainer recoveredParts = new SimpleContainer(PARTS);
    private boolean disassemblyStarted;
    private final SimpleContainer parts = new SimpleContainer(PARTS);
    private final SimpleContainer output = new SimpleContainer(1);
    private final ContainerLevelAccess access;

    AssemblyMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    AssemblyMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(BlueprintTable.ASSEMBLY_MENU.get(), id);
        this.access = access;
        for (int i = 0; i < PARTS; i++) addPart(i);
        addSlot(new Slot(output, 0, PANEL_WIDTH + 80, 76) {
            @Override public boolean isActive() { return !isDisassembling(); }
            @Override public boolean mayPickup(Player player) { return isActive(); }
            @Override public boolean mayPlace(ItemStack stack) { return false; }

            @Override public void onTake(Player player, ItemStack stack) {
                if (!player.level().isClientSide) parts.clearContent();
                super.onTake(player, stack);
            }
        });
        addSlot(new Slot(weaponInput, 0, PANEL_WIDTH + 80, 53) {
            @Override public boolean isActive() { return isDisassembling(); }
            @Override public boolean mayPickup(Player player) { return isActive(); }
            @Override public boolean mayPlace(ItemStack stack) {
                return isActive() && !disassemblyStarted
                        && (!weaponInput.getItem(0).isEmpty() || recoveredParts.isEmpty())
                        && !storedParts(stack).isEmpty();
            }
            @Override public int getMaxStackSize() { return 1; }
        });
        family.set(SWORD);
        recoveredFamily.set(SWORD);
        for (int i = 0; i < PARTS; i++) {
            int index = i;
            addSlot(new Slot(recoveredParts, i, PANEL_WIDTH + 17 + i * 42, 78) {
                @Override public boolean isActive() { return isDisassembling() && showsPart(index); }
                @Override public boolean mayPickup(Player player) { return isActive(); }
                @Override public boolean mayPlace(ItemStack stack) { return false; }

                @Override public void onTake(Player player, ItemStack stack) {
                    if (!player.level().isClientSide) {
                        if (!disassemblyStarted) {
                            disassemblyStarted = true;
                            weaponInput.setItem(0, ItemStack.EMPTY);
                        }
                        if (recoveredParts.isEmpty()) disassemblyStarted = false;
                    }
                    super.onTake(player, stack);
                }
            });
        }
        addDataSlot(mode);
        addDataSlot(family);
        addDataSlot(recoveredFamily);
        parts.addListener(this::slotsChanged);
        weaponInput.addListener(container -> {
            if (!disassemblyStarted) {
                access.execute((level, pos) -> {
                    var contents = storedParts(weaponInput.getItem(0));
                    if (!contents.isEmpty()) recoveredFamily.set(weaponFamily(weaponInput.getItem(0)));
                    for (int i = 0; i < PARTS; i++) {
                        recoveredParts.setItem(i, contents.isEmpty() ? ItemStack.EMPTY : withRecoveredWear(contents.get(i), weaponInput.getItem(0)));
                    }
                });
            }
        });
        for (int i = 0; i < 27; i++) addSlot(new Slot(inventory, i + 9, PANEL_WIDTH + 8 + i % 9 * 18, 149 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, PANEL_WIDTH + 8 + i * 18, 207));
    }

    boolean isDisassembling() {
        return mode.get() == DISASSEMBLE;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == ASSEMBLE || id == DISASSEMBLE) {
            mode.set(id);
            return true;
        }
        if (id < SWORD || id > TWO_HANDED_MACE || !canSelectFamily()) return false;
        family.set(id);
        return true;
    }

    int family() {
        return isDisassembling() ? recoveredFamily.get() : family.get();
    }

    boolean canSelectFamily() {
        return !isDisassembling() && parts.isEmpty();
    }

    boolean showsPart(int index) {
        return index != 1 || (family() != SHORT_SPEAR && family() != MACE);
    }

    private static int weaponFamily(ItemStack weapon) {
        if (weapon.is(BlueprintTable.TWO_HANDED_MACE.get())) return TWO_HANDED_MACE;
        if (weapon.is(BlueprintTable.MACE.get())) return MACE;
        if (weapon.is(BlueprintTable.SHORT_SPEAR.get())) return SHORT_SPEAR;
        if (weapon.is(BlueprintTable.LONG_SPEAR.get())) return LONG_SPEAR;
        return SWORD;
    }

    private static String partGroup(ItemStack stack) {
        String category = DaggerStyle.partCategory(stack);
        return DaggerStyle.isSpear(category) ? "spear" : category;
    }

    @Override
    public void clicked(int slot, int button, ClickType click, Player player) {
        int part = slot - WEAPON_INPUT - 1;
        ItemStack carried = getCarried();
        if (isDisassembling() && click == ClickType.PICKUP && button == 0
                && part >= 0 && part < PARTS && showsPart(part) && isAssemblyPart(part, carried)) {
            if (player.level().isClientSide || !stillValid(player) || disassemblyStarted) return;
            ItemStack weapon = weaponInput.getItem(0);
            var components = storedParts(weapon);
            if (components.isEmpty() || components.get(part).isEmpty()) return;
            String category = partGroup(components.getFirst());
            if (!matchesFamily(weaponFamily(weapon), part, carried, category)) return;
            for (int i = 0; i < components.size(); i++) {
                if (i != part && !components.get(i).isEmpty()
                        && !matchesFamily(weaponFamily(weapon), i, components.get(i), category)) return;
            }

            ItemStack oldPart = components.set(part, carried.copyWithCount(1));
            ItemStack updated = weapon.copy();
            applyParts(updated, components);
            EnchantmentHelper.updateEnchantments(updated, enchantments -> {
                for (var entry : weapon.getEnchantments().entrySet()) {
                    enchantments.set(entry.getKey(), entry.getIntValue() - 1);
                }
            });
            restoreWear(updated, Math.max(wearOf(weapon), wearOf(updated)));
            weaponInput.setItem(0, updated);
            carried.shrink(1);
            if (!carried.isEmpty()) player.getInventory().placeItemBackInInventory(oldPart);
            else setCarried(oldPart);
            broadcastChanges();
            return;
        }
        super.clicked(slot, button, click, player);
    }

    private static void applyParts(ItemStack weapon, List<ItemStack> components) {
        weapon.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(components));
        int grade = (int) components.stream().filter(part -> !part.isEmpty())
                .mapToInt(ForgingQuality::storedGrade).average().orElse(0);
        DaggerStats.apply(weapon, components, grade);
        double inheritedWear = components.stream().filter(part -> !part.isEmpty())
                .mapToDouble(part -> part.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                        .copyTag().getDouble(RECOVERED_WEAR)).max().orElse(0);
        restoreWear(weapon, inheritedWear);
        CustomData.update(DataComponents.CUSTOM_DATA, weapon, tag -> tag.putInt("ForgingGrade", grade));
    }

    private static double wearOf(ItemStack weapon) {
        return weapon.getMaxDamage() > 0 ? (double) weapon.getDamageValue() / weapon.getMaxDamage() : 0;
    }

    private static ItemStack withRecoveredWear(ItemStack part, ItemStack weapon) {
        ItemStack recovered = part.copy();
        double wear = wearOf(weapon);
        if (!recovered.isEmpty()) {
            CustomData.update(DataComponents.CUSTOM_DATA, recovered,
                    tag -> {
                        if (wear > 0) tag.putDouble(RECOVERED_WEAR, wear);
                        else tag.remove(RECOVERED_WEAR);
                    });
        }
        return recovered;
    }

    private static void restoreWear(ItemStack weapon, double wear) {
        int maximum = weapon.getMaxDamage();
        if (maximum > 0) {
            weapon.setDamageValue(Math.min(maximum - 1, (int) Math.round(maximum * Math.clamp(wear, 0, 1))));
        }
    }

    private List<ItemStack> storedParts(ItemStack weapon) {
        if (!DaggerStyle.isForgedWeapon(weapon)) return List.of();
        var contents = weapon.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        var stored = NonNullList.withSize(PARTS, ItemStack.EMPTY);
        contents.copyInto(stored);
        String category = partGroup(stored.getFirst());
        for (int i = 0; i < PARTS; i++) {
            ItemStack part = stored.get(i);
            if (i == 1 && weaponFamily(weapon) != SWORD && weaponFamily(weapon) != TWO_HANDED_MACE && part.isEmpty()) continue;
            if (part.getCount() != 1 || !isAssemblyPart(i, part)
                    || !matchesFamily(weaponFamily(weapon), i, part, category)) return List.of();
        }
        return stored;
    }

    private static boolean matchesFamily(int family, int index, ItemStack stack, String category) {
        String group = partGroup(stack);
        if (family == TWO_HANDED_MACE) return index == 0 ? group.equals("two_handed_mace") : group.equals("spear");
        if (family == MACE) return index == 0 ? group.equals("mace") : index != 1 && group.equals("spear");
        return group.equals(category);
    }

    private boolean isAssemblyPart(int index, ItemStack stack) {
        int partIndex = DaggerStyle.partIndex(stack.getItem());
        return partIndex == index || (index == 1 && partIndex == 2 && partGroup(stack).equals("spear"));
    }

    ItemStack result() {
        return output.getItem(0);
    }

    private void addPart(int index) {
        addSlot(new Slot(parts, index, PANEL_WIDTH + 17 + index * 42, 51) {
            @Override public boolean isActive() { return !isDisassembling() && showsPart(index); }
            @Override public boolean mayPickup(Player player) { return isActive(); }
            @Override public boolean mayPlace(ItemStack stack) {
                if (!isActive() || !isAssemblyPart(index, stack)) return false;
                if (family() == MACE || family() == TWO_HANDED_MACE) return matchesFamily(family(), index, stack, "");
                String group = partGroup(stack);
                if (group.equals("two_handed_mace") || group.equals("mace") || group.equals("spear") != (family() != SWORD)) return false;
                for (int i = 0; i < PARTS; i++) {
                    ItemStack other = parts.getItem(i);
                    if (i != index && !other.isEmpty()
                            && !partGroup(other).equals(group)) return false;
                }
                return true; }
            @Override public int getMaxStackSize() { return 1; }
        });
    }

    @Override
    public void slotsChanged(net.minecraft.world.Container container) {
        if (container != parts) return;
        access.execute((level, pos) -> {
            if (level.isClientSide) return;
            String category = partGroup(parts.getItem(0));
            List<ItemStack> components = new ArrayList<>(PARTS);
            for (int i = 0; i < PARTS; i++) {
                ItemStack part = parts.getItem(i);
                if (i == 1 && !showsPart(i) && part.isEmpty()) {
                    components.add(part);
                    continue;
                }
                if (!isAssemblyPart(i, part) || !matchesFamily(family(), i, part, category)) {
                    output.setItem(0, ItemStack.EMPTY);
                    return;
                }
                components.add(part);
            }
            var weapon = switch (family()) {
                case MACE -> BlueprintTable.MACE.get();
                case TWO_HANDED_MACE -> BlueprintTable.TWO_HANDED_MACE.get();
                case SHORT_SPEAR -> BlueprintTable.SHORT_SPEAR.get();
                case LONG_SPEAR -> BlueprintTable.LONG_SPEAR.get();
                default -> DaggerStyle.weaponForPart(components.getFirst());
            };
            ItemStack result = new ItemStack(weapon);
            applyParts(result, components);
            output.setItem(0, result);
        });
    }

    @Override public boolean stillValid(Player player) {
        return stillValid(access, player, BlueprintTable.ASSEMBLY_TABLE.get());
    }

    @Override public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> {
            clearContainer(player, parts);
            clearContainer(player, weaponInput);
            if (disassemblyStarted) clearContainer(player, recoveredParts);
        });
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.isActive() || !slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < INVENTORY_START ? moveItemStackTo(stack, INVENTORY_START, slots.size(), true)
                : isDisassembling() ? moveItemStackTo(stack, WEAPON_INPUT, WEAPON_INPUT + 1, false)
                : moveItemStackTo(stack, 0, PARTS, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (index < INVENTORY_START) slot.onTake(player, original);
        return original;
    }
}
