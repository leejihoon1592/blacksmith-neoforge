package io.github.leejihoon1592.blacksmith.blueprint;

import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

enum AssemblyFamily {
    SWORD(AssemblyMenu.SWORD, "sword", null, "sword", "sword", false, false),
    SHORT_SPEAR(AssemblyMenu.SHORT_SPEAR, "short_spear", BlueprintTable.SHORT_SPEAR,
            "spear", "short_spear", true, true),
    LONG_SPEAR(AssemblyMenu.LONG_SPEAR, "long_spear", BlueprintTable.LONG_SPEAR,
            "spear", "long_spear", false, true),
    MACE(AssemblyMenu.MACE, "mace", BlueprintTable.MACE, "mace", "short_spear", true, true),
    TWO_HANDED_MACE(AssemblyMenu.TWO_HANDED_MACE, "two_handed_mace", BlueprintTable.TWO_HANDED_MACE,
            "two_handed_mace", "long_spear", false, false),
    ONE_HANDED_AXE(AssemblyMenu.ONE_HANDED_AXE, "axe", BlueprintTable.ONE_HANDED_AXE,
            "axe", "short_spear", true, true),
    TWO_HANDED_AXE(AssemblyMenu.TWO_HANDED_AXE, "axe", BlueprintTable.TWO_HANDED_AXE,
            "axe", "long_spear", false, false);

    final int id;
    final String name;
    private final Supplier<Item> weapon;
    private final String headGroup;
    private final String fittingsLabel;
    private final boolean hideSecondSlot;
    private final boolean allowMissingStoredSecondSlot;

    AssemblyFamily(int id, String name, Supplier<Item> weapon, String headGroup, String fittingsLabel,
                   boolean hideSecondSlot, boolean allowMissingStoredSecondSlot) {
        this.id = id;
        this.name = name;
        this.weapon = weapon;
        this.headGroup = headGroup;
        this.fittingsLabel = fittingsLabel;
        this.hideSecondSlot = hideSecondSlot;
        this.allowMissingStoredSecondSlot = allowMissingStoredSecondSlot;
    }

    static AssemblyFamily byId(int id) {
        for (var family : values()) if (family.id == id) return family;
        return SWORD;
    }

    static AssemblyFamily ofWeapon(ItemStack stack) {
        for (var family : values()) {
            if (family.weapon != null && stack.is(family.weapon.get())) return family;
        }
        return SWORD;
    }

    boolean showsPart(int slot) {
        return slot != 1 || !hideSecondSlot;
    }

    boolean allowsEmptyStoredPart(int slot) {
        return slot == 1 && allowMissingStoredSecondSlot;
    }

    Item result(ItemStack blade) {
        return weapon == null ? DaggerStyle.weaponForPart(blade) : weapon.get();
    }

    boolean usesSharedSpearFittings() {
        return !headGroup.equals("sword") && !headGroup.equals("spear");
    }

    boolean acceptsGroup(int slot, String group, String bladeGroup) {
        if (!usesSharedSpearFittings()) return group.equals(bladeGroup);
        return showsPart(slot) && group.equals(slot == 0 ? headGroup : "spear");
    }

    boolean acceptsInputGroup(String group) {
        return !group.equals("mace") && !group.equals("two_handed_mace") && !group.equals("axe")
                && group.equals("spear") == headGroup.equals("spear");
    }

    Component partLabel(int slot) {
        if (slot == 0 && usesSharedSpearFittings()) return PartBlueprintItem.partName(name, "head");
        String part = slot == 1 && fittingsLabel.equals("long_spear") ? "grip" : DaggerStyle.PART_NAMES.get(slot);
        return PartBlueprintItem.partName(fittingsLabel, part);
    }
}
