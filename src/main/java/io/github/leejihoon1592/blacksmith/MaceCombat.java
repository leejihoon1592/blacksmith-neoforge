package io.github.leejihoon1592.blacksmith;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.registries.DeferredHolder;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.ex_cap.data.Moveset;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.gameasset.ColliderPreset;
import yesman.epicfight.registry.entries.EpicFightMovesets;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.weaponinnate.SimpleWeaponInnateSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem.Styles;
import yesman.epicfight.world.capabilities.item.CapabilityItem.WeaponCategories;

public final class MaceCombat {
    private static final DeferredHolder<Skill, SimpleWeaponInnateSkill> MACE_HOLD_SKILL =
            EpicFightCombat.SKILLS.register("mace_rushing_tempo", key ->
                    SimpleWeaponInnateSkill.createSimpleWeaponInnateBuilder(
                            builder -> new EpicFightCombat.HoldSkill(builder, MaceCombat::playMaceHold))
                            .setResource(Skill.Resource.NONE).newProperty().build(key));

    private static AnimationAccessor<ComboAttackAnimation> maceFirstAttack;
    private static AnimationAccessor<ComboAttackAnimation> maceSecondAttack;
    private static AnimationAccessor<ComboAttackAnimation> maceThirdAttack;

    private MaceCombat() {}

    static void register() {
        EpicFightCombat.registerPreset("mace", Styles.ONE_HAND, WeaponCategories.SWORD, ColliderPreset.TOOLS,
                true, () -> Moveset.builder().parent(EpicFightMovesets.SWORD_1H)
                        .addInnateSkill((stack, player) -> MACE_HOLD_SKILL.get())
                        .replaceComboAttacks(maceFirstAttack, maceSecondAttack, maceThirdAttack,
                                Animations.TOOL_DASH, Animations.SWORD_AIR_SLASH));
    }

    static void registerAnimations(AnimationBuilder builder) {
        maceFirstAttack = builder.nextAccessor("biped/combat/mace_tool_auto1", id ->
                maceComboLink(id, Animations.TOOL_AUTO1, "biped/combat/sword_auto1", 0.13F, 1.0F));
        maceSecondAttack = builder.nextAccessor("biped/combat/mace_sword_auto1", id ->
                maceComboLink(id, Animations.SWORD_AUTO1, "biped/combat/sword_auto1", 0.13F, 1.0F));
        maceThirdAttack = builder.nextAccessor("biped/combat/mace_mob_onehand1", id ->
                maceComboLink(id, Animations.BIPED_MOB_ONEHAND1, "biped/combat/mob_onehand1", 0.30F, 1.1F));
    }

    public static boolean isMaceHold(net.minecraft.world.damagesource.DamageSource source) {
        return source instanceof yesman.epicfight.world.damagesource.EpicFightDamageSource epicSource
                && Animations.RUSHING_TEMPO2.equals(epicSource.getAnimation());
    }

    private static void playMaceHold(ServerPlayer player) {
        playMaceHold(player, Animations.RUSHING_TEMPO2);
    }

    private static void playMaceHold(ServerPlayer player, AnimationAccessor<? extends AttackAnimation> animation) {
        var patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch != null && patch.isEpicFightMode() && !patch.getEntityState().inaction()) {
            patch.playAnimationSynchronized(animation, 0);
        }
    }

    private static ComboAttackAnimation maceComboLink(AnimationAccessor<ComboAttackAnimation> id,
            AnimationAccessor<? extends AttackAnimation> original, String path, float blend, float damage) {
        var phases = java.util.Arrays.stream(original.get().phases).map(source -> {
            var phase = new AttackAnimation.Phase(source.start, source.antic, source.preDelay,
                    source.contact, source.recovery, source.end, source.noStateBind, source.hand, source.colliders) {
                @Override
                public java.util.List<net.minecraft.world.entity.Entity> getCollidingEntities(
                        LivingEntityPatch<?> patch, AttackAnimation attack, float previous, float elapsed, float speed) {
                    return EpicFightCombat.addAimedHits(patch, super.getCollidingEntities(patch, attack, previous, elapsed, speed), 2.0);
                }
            };
            phase.addProperties(source.getPropertyEntries());
            if (damage != 1.0F) {
                phase.addProperty(AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(damage));
            }
            return phase;
        }).toArray(AttackAnimation.Phase[]::new);
        var animation = new ComboAttackAnimation(blend, id, Armatures.BIPED, phases);
        animation.setResourceLocation("epicfight", path);
        return animation;
    }
}
