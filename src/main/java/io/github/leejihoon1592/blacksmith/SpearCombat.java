package io.github.leejihoon1592.blacksmith;

import io.github.leejihoon1592.blacksmith.blueprint.DaggerStyle;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.registries.DeferredHolder;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.DashAttackAnimation;
import yesman.epicfight.api.collider.MultiOBBCollider;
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

public final class SpearCombat {
    private static final MultiOBBCollider LONG_SPEAR_COLLIDER = new SpearCollider(5);
    private static final float STRONG_THRUST_CONTACT_END = 0.40F;
    private static final float STRONG_THRUST_RECOVERY_END = STRONG_THRUST_CONTACT_END + 0.30F;
    private static final DeferredHolder<Skill, SimpleWeaponInnateSkill> FLURRY_SKILL =
            EpicFightCombat.SKILLS.register("thrust_test_flurry", key ->
                    SimpleWeaponInnateSkill.createSimpleWeaponInnateBuilder(builder -> new EpicFightCombat.HoldSkill(builder, SpearCombat::playFlurry))
                            .setResource(Skill.Resource.NONE).newProperty().build(key));

    private static final DeferredHolder<Skill, SimpleWeaponInnateSkill> LONG_SPEAR_SWEEP_SKILL =
            EpicFightCombat.SKILLS.register("long_spear_sweep", key ->
                    SimpleWeaponInnateSkill.createSimpleWeaponInnateBuilder(
                            builder -> new EpicFightCombat.HoldSkill(builder, SpearCombat::playLongSpearSweep))
                            .setResource(Skill.Resource.NONE).newProperty().build(key));

    private static AnimationAccessor<AttackAnimation> longSpearSweep;
    private static AnimationAccessor<ComboAttackAnimation> shortSpearAuto;
    private static AnimationAccessor<DashAttackAnimation> shortSpearFinisher;
    private static AnimationAccessor<ComboAttackAnimation> shortSpearSequence;
    private static AnimationAccessor<ComboAttackAnimation> strongThrust;
    private static AnimationAccessor<AttackAnimation> flurry;

    private SpearCombat() {}

    static void register() {
        EpicFightCombat.registerPreset("long_spear", Styles.ONE_HAND, WeaponCategories.SPEAR,
                LONG_SPEAR_COLLIDER, false, () -> thrustMoveset(true), SpearCombat::slashingMoveset,
                patch -> DaggerStyle.hasSlashingSpearBlade(patch.getOriginal().getMainHandItem()));
        EpicFightCombat.registerPreset("thrust_test", Styles.ONE_HAND, WeaponCategories.SPEAR,
                ColliderPreset.SPEAR, false, () -> spearMoveset()
                        .replaceComboAttacks(Animations.SPEAR_ONEHAND_AUTO, Animations.SPEAR_ONEHAND_AUTO,
                                strongThrust, Animations.SPEAR_DASH, Animations.SPEAR_ONEHAND_AIR_SLASH));
        EpicFightCombat.registerPreset("short_spear_separate", Styles.ONE_HAND, WeaponCategories.SPEAR,
                new SpearCollider(3), false, () -> thrustMoveset(false), SpearCombat::slashingMoveset,
                patch -> DaggerStyle.hasSlashingSpearBlade(patch.getOriginal().getMainHandItem()));
        EpicFightCombat.registerPreset("short_spear_joined", Styles.ONE_HAND, WeaponCategories.SPEAR,
                new SpearCollider(3), false, () -> spearMoveset()
                        .replaceComboAttacks(shortSpearSequence, Animations.SPEAR_DASH, Animations.SPEAR_ONEHAND_AIR_SLASH));
    }

    private static Moveset.Builder spearMoveset() {
        return Moveset.builder().parent(EpicFightMovesets.SPEAR_1H)
                .addInnateSkill((stack, player) -> FLURRY_SKILL.get());
    }

    private static Moveset.Builder thrustMoveset(boolean longSpear) {
        return Moveset.builder().parent(longSpear ? EpicFightMovesets.SPEAR_2H : EpicFightMovesets.SPEAR_1H)
                .addInnateSkill((stack, player) -> FLURRY_SKILL.get())
                .replaceComboAttacks(shortSpearAuto, shortSpearAuto, shortSpearFinisher,
                        Animations.SPEAR_DASH, Animations.SPEAR_ONEHAND_AIR_SLASH);
    }

    private static Moveset.Builder slashingMoveset() {
        return Moveset.builder().parent(EpicFightMovesets.SPEAR_2H)
                .addInnateSkill((stack, player) -> LONG_SPEAR_SWEEP_SKILL.get())
                .replaceComboAttacks(Animations.SPEAR_TWOHAND_AUTO1, Animations.SPEAR_TWOHAND_AUTO2,
                        Animations.SPEAR_TWOHAND_AIR_SLASH, Animations.SPEAR_DASH,
                        Animations.SPEAR_TWOHAND_AIR_SLASH);
    }

    static void registerAnimations(AnimationBuilder builder) {
        longSpearSweep = builder.nextAccessor("biped/combat/long_spear_hold_sweep", id -> {
            var attack = new AttackAnimation(0.10F, id, Armatures.BIPED,
                    longSpearSweepPhase(0.0F, 0.15F, 0.25F, 0.475F)
                            .addProperty(AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(1.3F)),
                    longSpearSweepPhase(0.475F, 0.75F, 0.90F, 1.9667F)
                            .addProperty(AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(1.7F)));
            attack.addProperty(AttackAnimationProperty.ATTACK_SPEED_FACTOR, 0.0F);
            return attack;
        });
        shortSpearAuto = builder.nextAccessor("biped/combat/short_spear_trident_stationary", id ->
                new ComboAttackAnimation(0.30F, 0.05F, 0.16F, 0.45F,
                        null, Armatures.BIPED.get().toolR, id, Armatures.BIPED));
        shortSpearFinisher = builder.nextAccessor("biped/combat/short_spear_finisher", id -> {
            var attack = new DashAttackAnimation(0.10F, 0.25F, 0.30F, 0.40F, 0.80F + 0.30F,
                    null, Armatures.BIPED.get().toolR, id, Armatures.BIPED, true);
            attack.setResourceLocation("epicfight", "biped/combat/spear_dash");
            attack.addProperty(AttackAnimationProperty.BASIS_ATTACK_SPEED, 1.2F);
            return attack;
        });
        shortSpearSequence = builder.nextAccessor("biped/combat/short_spear_sequence", id -> {
            var attack = new ComboAttackAnimation(0.10F, id, Armatures.BIPED,
                    phase(0.0F, 0.35F, 0.45F, 1.2167F),
                    phase(1.2167F, 1.5667F, 1.6667F, 2.4334F),
                    phase(2.4334F, 2.6834F, 2.8334F, 3.6834F));
            attack.addProperty(AttackAnimationProperty.ATTACK_SPEED_FACTOR, 0.0F);
            return attack;
        });
        strongThrust = builder.nextAccessor("biped/combat/thrust_test_3", id -> {
            var attack = new ComboAttackAnimation(0.06F, 0.25F, 0.30F,
                    STRONG_THRUST_CONTACT_END, STRONG_THRUST_RECOVERY_END,
                    null, Armatures.BIPED.get().toolR, id, Armatures.BIPED);
            attack.addProperty(AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(1.5F));
            attack.addProperty(AttackAnimationProperty.ATTACK_SPEED_FACTOR, 0.0F);
            return attack;
        });
        flurry = builder.nextAccessor("biped/combat/thrust_test_flurry", id -> {
            var phases = new AttackAnimation.Phase[7];
            for (int pair = 0; pair < 3; pair++) {
                float start = pair * 0.40F / 1.5F;
                phases[pair * 2] = phase(start, start + 0.035F / 1.5F, start + 0.12F / 1.5F, start + 0.18F / 1.5F)
                        .addProperty(AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(0.5F));
                phases[pair * 2 + 1] = phase(start + 0.18F / 1.5F, start + 0.215F / 1.5F,
                        start + 0.30F / 1.5F, (pair + 1) * 0.40F / 1.5F)
                        .addProperty(AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(0.5F));
            }
            phases[6] = phase(0.80F, 1.13F, 1.28F, 1.87F)
                    .addProperty(AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(1.3F));
            var attack = new AttackAnimation(0.05F, id, Armatures.BIPED, phases);
            attack.addProperty(AttackAnimationProperty.ATTACK_SPEED_FACTOR, 0.0F);
            return attack;
        });
    }

    private static AttackAnimation.Phase longSpearSweepPhase(float start, float strike, float contact, float end) {
        return new AttackAnimation.Phase(start, strike - 0.025F, strike, contact, end, end,
                InteractionHand.MAIN_HAND, Armatures.BIPED.get().toolR, null) {
            @Override
            public java.util.List<net.minecraft.world.entity.Entity> getCollidingEntities(
                    LivingEntityPatch<?> patch, AttackAnimation attack, float previous, float elapsed, float speed) {
                return addAimedSpearHits(patch, super.getCollidingEntities(patch, attack, previous, elapsed, speed));
            }
        };
    }

    private static AttackAnimation.Phase phase(float start, float strike, float contact, float end) {
        return new AttackAnimation.Phase(start, Math.max(start, strike - 0.025F), strike, contact, end, end, false,
                InteractionHand.MAIN_HAND, Armatures.BIPED.get().toolR, null);
    }

    private static boolean canCancelStrongThrust(ServerPlayerPatch patch) {
        var animation = patch.getAnimator().getPlayerFor(null);
        if (animation == null || strongThrust == null || !strongThrust.equals(animation.getAnimation())) {
            return false;
        }
        float time = animation.getElapsedTime();
        return time >= STRONG_THRUST_CONTACT_END && time < STRONG_THRUST_RECOVERY_END;
    }

    public static boolean isThrustFlurry(net.minecraft.world.damagesource.DamageSource source) {
        return flurry != null
                && source instanceof yesman.epicfight.world.damagesource.EpicFightDamageSource epicSource
                && flurry.equals(epicSource.getAnimation());
    }

    private static final class SpearCollider extends MultiOBBCollider {
        private final int baseReach;

        SpearCollider(int baseReach) {
            super(3, 0.6, 0.6, baseReach / 2.0, 0, 0, -baseReach / 2.0);
            this.baseReach = baseReach;
        }

        @Override
        public java.util.List<net.minecraft.world.entity.Entity> updateAndSelectCollideEntity(
                LivingEntityPatch<?> patch, AttackAnimation attack, float previous, float elapsed,
                yesman.epicfight.api.animation.Joint joint, float speed) {
            double reach = spearReach(patch);
            MultiOBBCollider extended = reach > baseReach
                    ? new MultiOBBCollider(3, 0.6, 0.6, reach / 2, 0, 0, -reach / 2) : null;
            var hits = extended == null
                    ? super.updateAndSelectCollideEntity(patch, attack, previous, elapsed, joint, speed)
                    : extended.updateAndSelectCollideEntity(patch, attack, previous, elapsed, joint, speed);
            var animation = attack.getAccessor();
            if (animation.equals(shortSpearAuto) || animation.equals(shortSpearFinisher)
                    || animation.equals(flurry) || animation.equals(shortSpearSequence)
                    || animation.equals(Animations.SPEAR_DASH)) {
                return addAimedSpearHits(patch, hits);
            }
            return hits;
        }
    }

    private static double spearReach(LivingEntityPatch<?> patch) {
        var attacker = patch.getOriginal();
        return attacker instanceof net.minecraft.world.entity.player.Player player
                ? io.github.leejihoon1592.blacksmith.blueprint.DaggerCombat.spearReach(player)
                : DaggerStyle.spearReach(attacker.getMainHandItem());
    }

    private static java.util.List<net.minecraft.world.entity.Entity> addAimedSpearHits(
            LivingEntityPatch<?> patch, java.util.List<net.minecraft.world.entity.Entity> existing) {
        return EpicFightCombat.addAimedHits(patch, existing, spearReach(patch));
    }

    public static boolean isSpearSweep(net.minecraft.world.damagesource.DamageSource source) {
        return longSpearSweep != null
                && source instanceof yesman.epicfight.world.damagesource.EpicFightDamageSource epicSource
                && longSpearSweep.equals(epicSource.getAnimation());
    }

    private static void playLongSpearSweep(ServerPlayer player) {
        var patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch != null && patch.isEpicFightMode() && longSpearSweep != null
                && !patch.getEntityState().inaction()) {
            patch.playAnimationSynchronized(longSpearSweep, 0);
        }
    }

    static void playFlurry(ServerPlayer player) {
        var patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch != null && patch.isEpicFightMode() && flurry != null
                && (!patch.getEntityState().inaction() || canCancelStrongThrust(patch))) {
            patch.playAnimationSynchronized(flurry, 0);
        }
    }
}
