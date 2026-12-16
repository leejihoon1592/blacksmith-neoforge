package io.github.leejihoon1592.blacksmith;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import yesman.epicfight.registry.EpicFightRegistries;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.weaponinnate.SimpleWeaponInnateSkill;
import yesman.epicfight.skill.weaponinnate.WeaponInnateSkill;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationRegistryEvent;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.ex_cap.data.Moveset;
import yesman.epicfight.api.ex_cap.provider.ProviderConditional;
import yesman.epicfight.registry.entries.EpicFightMovesets;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.registry.entries.EpicFightSounds;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.gameasset.ColliderPreset;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem.Styles;
import yesman.epicfight.world.capabilities.item.CapabilityItem.WeaponCategories;
import yesman.epicfight.world.capabilities.item.WeaponCapability;

final class EpicFightThrustTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final float STRONG_THRUST_CONTACT_END = 0.40F;
    private static final float STRONG_THRUST_RECOVERY_END = STRONG_THRUST_CONTACT_END + 0.30F;
    private static final DeferredRegister<Skill> SKILLS =
            DeferredRegister.create(EpicFightRegistries.Keys.SKILL, BlacksmithMod.MODID);
    private static final DeferredHolder<Skill, SimpleWeaponInnateSkill> FLURRY_SKILL =
            SKILLS.register("thrust_test_flurry", key ->
                    SimpleWeaponInnateSkill.createSimpleWeaponInnateBuilder(HoldSkill::new)
                            .setResource(Skill.Resource.NONE).newProperty().build(key));

    private static AnimationAccessor<ComboAttackAnimation> strongThrust;
    private static AnimationAccessor<AttackAnimation> flurry;

    private EpicFightThrustTest() {}

    static void register(IEventBus bus) {
        SKILLS.register(bus);
        bus.addListener(EpicFightThrustTest::registerAnimations);
        ResourceLocation preset = ResourceLocation.fromNamespaceAndPath(BlacksmithMod.MODID, "thrust_test");
        EpicFightEventHooks.Registry.EX_CAP_MOVESET_REGISTRY.registerEvent(event ->
                event.addMoveset(preset, Moveset.builder()
                        .parent(EpicFightMovesets.SPEAR_1H)
                        .addInnateSkill((stack, player) -> FLURRY_SKILL.get())
                        .replaceComboAttacks(Animations.SPEAR_ONEHAND_AUTO, Animations.SPEAR_ONEHAND_AUTO,
                                strongThrust, Animations.SPEAR_DASH, Animations.SPEAR_ONEHAND_AIR_SLASH)));
        EpicFightEventHooks.Registry.EX_CAP_CONDITIONAL_REGISTRATION.registerEvent(event ->
                event.addConditional(preset, ProviderConditional.createDefault(Styles.ONE_HAND, false)));
        EpicFightEventHooks.Registry.WEAPON_CAPABILITY_PRESET.registerEvent(event ->
                event.getTypeEntry().put(preset, (Item item) -> WeaponCapability.builder()
                        .identifier(preset)
                        .category(WeaponCategories.SPEAR)
                        .swingSound(EpicFightSounds.WHOOSH_ROD)
                        .hitSound(EpicFightSounds.BLADE_HIT)
                        .hitParticle(EpicFightParticles.HIT_BLADE)
                        .collider(ColliderPreset.SPEAR)
                        .addConditionals(preset)
                        .canBePlacedOffhand(false)
                        .addMoveset(Styles.ONE_HAND, preset)));
    }

    private static void registerAnimations(AnimationRegistryEvent event) {
        event.newBuilder(BlacksmithMod.MODID, builder -> {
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
                var attack = new AttackAnimation(0.05F, id, Armatures.BIPED, phases) {
                    @Override
                    protected void hurtCollidingEntities(LivingEntityPatch<?> patch, float previous, float elapsed,
                            EntityState previousState, EntityState state, Phase phase) {
                        int triedBefore = patch.getCurrentlyAttackTriedEntities().size();
                        int hitBefore = patch.getCurrentlyActuallyHitEntities().size();
                        super.hurtCollidingEntities(patch, previous, elapsed, previousState, state, phase);
                        LOGGER.info("[ThrustDebug] phase={} time={} active={} newAttempts={} newHits={}",
                                getPhaseOrderByTime(elapsed) + 1, elapsed, state.attacking(),
                                patch.getCurrentlyAttackTriedEntities().size() - triedBefore,
                                patch.getCurrentlyActuallyHitEntities().size() - hitBefore);
                    }

                    @Override
                    public void end(LivingEntityPatch<?> patch, AssetAccessor<? extends DynamicAnimation> next,
                            boolean completed) {
                        if (!patch.isLogicalClient()) {
                            LOGGER.info("[ThrustDebug] end completed={} next={}", completed, next);
                        }
                        super.end(patch, next, completed);
                    }
                };
                attack.addProperty(AttackAnimationProperty.ATTACK_SPEED_FACTOR, 0.0F);
                return attack;
            });
        });
    }

    private static AttackAnimation.Phase phase(float start, float strike, float contact, float end) {
        return new AttackAnimation.Phase(start, Math.max(start, strike - 0.025F), strike, contact, end, end, false,
                InteractionHand.MAIN_HAND, Armatures.BIPED.get().toolR, null);
    }

    private static final class HoldSkill extends SimpleWeaponInnateSkill {
        private HoldSkill(Builder builder) {
            super(builder);
        }

        @Override
        public void executeOnServer(SkillContainer container, CompoundTag arguments) {
            playFlurry((ServerPlayer) container.getExecutor().getOriginal());
        }

        @Override
        public WeaponInnateSkill registerPropertiesToAnimation() {
            return this;
        }

        @Override
        public ResourceLocation getSkillTexture() {
            return ResourceLocation.fromNamespaceAndPath("epicfight",
                    "textures/gui/skills/weapon_innate/heartpiercer.png");
        }
    }

    private static boolean canCancelStrongThrust(ServerPlayerPatch patch) {
        var animation = patch.getAnimator().getPlayerFor(null);
        if (animation == null || strongThrust == null || !strongThrust.equals(animation.getAnimation())) {
            return false;
        }
        float time = animation.getElapsedTime();
        return time >= STRONG_THRUST_CONTACT_END && time < STRONG_THRUST_RECOVERY_END;
    }

    static void playFlurry(ServerPlayer player) {
        var patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        LOGGER.info("[ThrustDebug] hold request: combatMode={} busy={} registered={}",
                patch != null && patch.isEpicFightMode(),
                patch != null && patch.getEntityState().inaction(), flurry != null);
        if (patch != null && patch.isEpicFightMode() && flurry != null
                && (!patch.getEntityState().inaction() || canCancelStrongThrust(patch))) {
            LOGGER.info("[ThrustDebug] start");
            patch.playAnimationSynchronized(flurry, 0);
        }
    }
}
