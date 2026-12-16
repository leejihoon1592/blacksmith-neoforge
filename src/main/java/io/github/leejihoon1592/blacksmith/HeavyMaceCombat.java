package io.github.leejihoon1592.blacksmith;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import yesman.epicfight.api.ex_cap.data.Moveset;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.gameasset.ColliderPreset;
import yesman.epicfight.registry.entries.EpicFightMovesets;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.weaponinnate.WeaponInnateSkill;
import yesman.epicfight.world.capabilities.item.CapabilityItem.Styles;
import yesman.epicfight.world.capabilities.item.CapabilityItem.WeaponCategories;

final class HeavyMaceCombat {
    private static final DeferredHolder<Skill, WeaponInnateSkill> HEAVY_MACE_HOLD_SKILL =
            EpicFightCombat.SKILLS.register("heavy_mace_hold", key ->
                    WeaponInnateSkill.createWeaponInnateBuilder(
                            HeavyMaceChargeSkill::new)
                            .setResource(Skill.Resource.NONE)
                            .setActivateType(Skill.ActivateType.HELD)
                            .newProperty().build(key));

    private HeavyMaceCombat() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(HeavyMaceChargeSkill::tickLeap);
        NeoForge.EVENT_BUS.addListener(HeavyMaceChargeSkill::useLandingDamage);
        EpicFightCombat.registerPreset("two_handed_mace", Styles.TWO_HAND, WeaponCategories.GREATSWORD,
                ColliderPreset.GREATSWORD, true, HeavyMaceCombat::twoHandedMoveset);
    }

    static Moveset.Builder twoHandedMoveset() {
        return Moveset.builder().parent(EpicFightMovesets.GREATSWORD_2H)
                .addInnateSkill((stack, player) -> HEAVY_MACE_HOLD_SKILL.get())
                .replaceComboAttacks(Animations.GREATSWORD_AUTO1, Animations.SPEAR_TWOHAND_AUTO2,
                        Animations.GREATSWORD_DASH, Animations.GREATSWORD_DASH, Animations.THE_GUILLOTINE);
    }
}
