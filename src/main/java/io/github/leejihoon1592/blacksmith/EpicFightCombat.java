package io.github.leejihoon1592.blacksmith;

import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import yesman.epicfight.api.animation.AnimationManager.AnimationRegistryEvent;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.ex_cap.data.Moveset;
import yesman.epicfight.api.ex_cap.provider.ProviderConditional;
import yesman.epicfight.registry.EpicFightRegistries;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.registry.entries.EpicFightSounds;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.weaponinnate.SimpleWeaponInnateSkill;
import yesman.epicfight.skill.weaponinnate.WeaponInnateSkill;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem.Styles;
import yesman.epicfight.world.capabilities.item.Style;
import yesman.epicfight.world.capabilities.item.WeaponCapability;
import yesman.epicfight.world.capabilities.item.WeaponCategory;

public final class EpicFightCombat {
    static final DeferredRegister<Skill> SKILLS =
            DeferredRegister.create(EpicFightRegistries.Keys.SKILL, BlacksmithMod.MODID);
    private EpicFightCombat() {}

    static void register(IEventBus bus) {
        SKILLS.register(bus);
        bus.addListener(EpicFightCombat::registerAnimations);
        SpearCombat.register();
        MaceCombat.register();
        HeavyMaceCombat.register();
        AxeCombat.register();
    }

    private static void registerAnimations(AnimationRegistryEvent event) {
        event.newBuilder(BlacksmithMod.MODID, builder -> {
            HeavyMaceChargeSkill.registerLanding(builder);
            MaceCombat.registerAnimations(builder);
            SpearCombat.registerAnimations(builder);
        });
    }

    static void registerPreset(String name, Style style, WeaponCategory category, Collider collider,
                               boolean blunt, Supplier<Moveset.Builder> moveset) {
        registerPreset(name, style, category, collider, blunt, moveset, null, null);
    }

    static void registerPreset(String name, Style style, WeaponCategory category, Collider collider,
                               boolean blunt, Supplier<Moveset.Builder> moveset,
                               Supplier<Moveset.Builder> alternate, Predicate<LivingEntityPatch<?>> usesAlternate) {
        ResourceLocation preset = ResourceLocation.fromNamespaceAndPath(BlacksmithMod.MODID, name);
        ResourceLocation alternatePreset = preset.withSuffix("_slash");
        EpicFightEventHooks.Registry.EX_CAP_MOVESET_REGISTRY.registerEvent(event -> {
            event.addMoveset(preset, moveset.get());
            if (alternate != null) event.addMoveset(alternatePreset, alternate.get());
        });
        EpicFightEventHooks.Registry.EX_CAP_CONDITIONAL_REGISTRATION.registerEvent(event -> {
            if (alternate == null) {
                event.addConditional(preset, ProviderConditional.createDefault(style, false));
            } else {
                event.addConditional(preset, ProviderConditional.createCustom(style, usesAlternate.negate(), false));
                event.addConditional(alternatePreset, ProviderConditional.createCustom(Styles.TWO_HAND, usesAlternate, false));
            }
        });
        EpicFightEventHooks.Registry.WEAPON_CAPABILITY_PRESET.registerEvent(event ->
                event.getTypeEntry().put(preset, item -> {
                    var weapon = WeaponCapability.builder()
                            .identifier(preset)
                            .category(category)
                            .swingSound(blunt ? EpicFightSounds.WHOOSH : EpicFightSounds.WHOOSH_ROD)
                            .hitSound(blunt ? EpicFightSounds.BLUNT_HIT : EpicFightSounds.BLADE_HIT)
                            .hitParticle(EpicFightParticles.HIT_BLADE)
                            .collider(collider)
                            .addConditionals(preset)
                            .canBePlacedOffhand(false)
                            .addMoveset(style, preset);
                    if (alternate != null) {
                        weapon.addConditionals(alternatePreset).addMoveset(Styles.TWO_HAND, alternatePreset);
                    }
                    return weapon;
                }));
    }

    static java.util.List<net.minecraft.world.entity.Entity> addAimedHits(
            LivingEntityPatch<?> patch, java.util.List<net.minecraft.world.entity.Entity> existing, double reach) {
        if (reach <= 0) return existing;

        var attacker = patch.getOriginal();
        var eye = attacker.getEyePosition();
        var look = attacker.getLookAngle();
        double horizontal = Math.hypot(look.x, look.z);
        var aim = eye.add(look.scale(Math.min(reach / Math.max(horizontal, 1.0E-6), 2 * reach)));
        var hits = new java.util.ArrayList<>(existing);
        for (var target : attacker.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                attacker.getBoundingBox().inflate(reach), candidate -> candidate != attacker && candidate.isAlive())) {
            if (!hits.contains(target) && target.getBoundingBox().clip(eye, aim).isPresent()
                    && attacker.hasLineOfSight(target)) {
                hits.add(target);
            }
        }
        return hits;
    }

    public static boolean isEpicFightDamage(net.minecraft.world.damagesource.DamageSource source) {
        return source instanceof yesman.epicfight.world.damagesource.EpicFightDamageSource;
    }

    static final class HoldSkill extends SimpleWeaponInnateSkill {
        private final java.util.function.Consumer<ServerPlayer> play;

        HoldSkill(Builder builder, java.util.function.Consumer<ServerPlayer> play) {
            super(builder);
            this.play = play;
        }

        @Override
        public void executeOnServer(SkillContainer container, CompoundTag arguments) {
            play.accept((ServerPlayer) container.getExecutor().getOriginal());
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
}
