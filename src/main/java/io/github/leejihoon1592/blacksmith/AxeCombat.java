package io.github.leejihoon1592.blacksmith;

import yesman.epicfight.api.ex_cap.data.Moveset;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.gameasset.ColliderPreset;
import yesman.epicfight.registry.entries.EpicFightMovesets;
import yesman.epicfight.world.capabilities.item.CapabilityItem.Styles;
import yesman.epicfight.world.capabilities.item.CapabilityItem.WeaponCategories;

final class AxeCombat {
    private AxeCombat() {}

    static void register() {
        EpicFightCombat.registerPreset("one_handed_axe", Styles.ONE_HAND, WeaponCategories.AXE,
                ColliderPreset.TOOLS, false, AxeCombat::moveset);
        EpicFightCombat.registerPreset("two_handed_axe", Styles.TWO_HAND, WeaponCategories.GREATSWORD,
                ColliderPreset.GREATSWORD, false, HeavyMaceCombat::twoHandedMoveset);
    }

    private static Moveset.Builder moveset() {
        return Moveset.builder().parent(EpicFightMovesets.AXE_1H)
                .replaceComboAttacks(Animations.AXE_AUTO1, Animations.AXE_AUTO2, Animations.AXE_DASH,
                        Animations.AXE_DASH, Animations.AXE_AIRSLASH);
    }
}
