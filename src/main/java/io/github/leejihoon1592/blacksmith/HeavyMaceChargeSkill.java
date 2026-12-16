package io.github.leejihoon1592.blacksmith;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import yesman.epicfight.api.utils.LevelUtil;
import yesman.epicfight.api.utils.TimePairList;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.client.input.EpicFightKeyMappings;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.network.server.SPSkillFeedback;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.modules.ChargeableSkill;
import yesman.epicfight.skill.weaponinnate.WeaponInnateSkill;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;
import yesman.epicfight.registry.entries.EpicFightSounds;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

final class HeavyMaceChargeSkill extends WeaponInnateSkill implements ChargeableSkill {
    private static final int SEGMENTS = 8;
    private static final int TICKS_PER_SEGMENT = 5;
    private static final int MAX_RADIUS = 5;
    private static final double DAMAGE_BONUS_PER_SEGMENT = 0.02;
    private static final ResourceLocation HAMMER = ResourceLocation.fromNamespaceAndPath(
            BlacksmithMod.MODID, "two_handed_mace");
    private static final ResourceLocation AXE = ResourceLocation.fromNamespaceAndPath(
            BlacksmithMod.MODID, "two_handed_axe");
    private static final Map<ServerPlayer, Leap> LEAPS = new WeakHashMap<>();
    private static final Map<ServerPlayer, Integer> LANDING_CHARGES = new WeakHashMap<>();
    private static AnimationAccessor<ActionAnimation> landing;

    private record Leap(Vec3 origin, Vec3 direction, int distance, int startTick,
                        net.minecraft.server.level.ServerLevel level) {}

    HeavyMaceChargeSkill(Builder<?> builder) {
        super(builder);
    }

    @Override public int getMinChargingTicks() { return TICKS_PER_SEGMENT; }
    @Override public int getMaxChargingTicks() { return SEGMENTS * TICKS_PER_SEGMENT; }
    @Override public int getAllowedMaxChargingTicks() { return getMaxChargingTicks() + 20; }

    @Override
    public KeyMapping getKeyMapping() {
        return EpicFightKeyMappings.WEAPON_INNATE_SKILL;
    }

    @Override
    public ResourceLocation getSkillTexture() {
        return ResourceLocation.fromNamespaceAndPath("epicfight", "textures/gui/skills/weapon_innate/steel_whirlwind.png");
    }

    @Override
    public WeaponInnateSkill registerPropertiesToAnimation() {
        return this;
    }

    static void registerLanding(AnimationBuilder builder) {
        landing = builder.nextAccessor("biped/combat/heavy_mace_landing", id -> {
            var animation = new ActionAnimation(0.14F, id, Armatures.BIPED);
            animation.setResourceLocation("epicfight", "biped/combat/greatsword_dash");
            animation.addProperty(ActionAnimationProperty.MOVE_TIME, TimePairList.create(0.0F, 0.0F));
            animation.addEvents(AnimationEvent.InTimeEvent.create(0.40F,
                    (AnimationEvent.E0) (patch, clip, parameters) -> {
                        if (!(patch.getOriginal() instanceof ServerPlayer player)) return;
                        Integer charge = LANDING_CHARGES.remove(player);
                        if (charge != null && player.isAlive() && holdingSupportedWeapon(player)) slam(player, charge);
                    }, AnimationEvent.Side.SERVER));
            return animation;
        });
    }

    @Override
    public void onStopHolding(SkillContainer container, SPSkillFeedback feedback) {
        var patch = container.getExecutor();
        int distance = segments(patch.getAccumulatedChargeTicks());
        if (patch.getOriginal() instanceof ServerPlayer player && distance > 0 && player.onGround()
                && holdingSupportedWeapon(player) && !LEAPS.containsKey(player)) {
            LANDING_CHARGES.remove(player);
            Vec3 aim = Vec3.directionFromRotation(0, player.getYRot());
            var leap = new Leap(player.position(), aim, distance, player.tickCount, player.serverLevel());
            LEAPS.put(player, leap);
            patch.playAnimationSynchronized(Animations.BIPED_MOB_SWORD_DUAL3, 0);
            propel(player, aim, distance / 10.0, 0.48);
        }
        if (!patch.isLogicalClient()) cancelOnServer(container, null);
    }

    private static int segments(int ticks) {
        return Math.clamp(ticks / TICKS_PER_SEGMENT, 0, SEGMENTS);
    }

    private static boolean holdingSupportedWeapon(ServerPlayer player) {
        var weapon = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem());
        return HAMMER.equals(weapon) || AXE.equals(weapon);
    }

    static void useLandingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource() instanceof EpicFightDamageSource source
                && source.getEntity() instanceof ServerPlayer player && holdingSupportedWeapon(player)
                && Animations.BIPED_MOB_SWORD_DUAL3.equals(source.getAnimation())) {
            event.setCanceled(true);
        }
    }

    static void tickLeap(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Leap leap = LEAPS.get(player);
        if (leap == null) return;
        int elapsed = player.tickCount - leap.startTick();
        if (!player.isAlive() || player.serverLevel() != leap.level() || !holdingSupportedWeapon(player)
                || player.isInWater() || elapsed > 40) {
            LEAPS.remove(player);
            return;
        }
        if (elapsed < 2) return;
        if (player.onGround()) {
            LEAPS.remove(player);
            propel(player, leap.direction(), 0, player.getDeltaMovement().y);
            var patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
            if (patch != null && landing != null) {
                LANDING_CHARGES.put(player, leap.distance());
                patch.playAnimationSynchronized(landing, -0.20F);
            }
            return;
        }
        double traveled = player.position().subtract(leap.origin()).dot(leap.direction());
        double remaining = Math.clamp(leap.distance() - traveled, 0, leap.distance());
        double step = player.horizontalCollision ? 0 : Math.min(remaining, leap.distance() / 10.0);
        propel(player, leap.direction(), step, player.getDeltaMovement().y);
    }

    private static void propel(ServerPlayer player, Vec3 direction, double speed, double vertical) {
        player.setDeltaMovement(direction.x * speed, vertical, direction.z * speed);
        player.hurtMarked = true;
    }

    private static void slam(ServerPlayer player, int charge) {
        int radius = Math.min(MAX_RADIUS, charge);
        var level = player.serverLevel();
        Vec3 feet = player.position();
        Vec3 forward = feet.add(Vec3.directionFromRotation(0, player.getYRot()).scale(0.85));
        BlockHitResult ground = findGround(player, forward);
        if (ground.getType() == HitResult.Type.MISS) ground = findGround(player, feet);
        Vec3 center = feet;
        if (ground.getType() == HitResult.Type.BLOCK) {
            Vec3 blockCenter = Vec3.atCenterOf(ground.getBlockPos());
            LevelUtil.circleSlamFracture(player, level, blockCenter, radius, true, false, false);
            center = new Vec3(blockCenter.x, ground.getLocation().y, blockCenter.z);
        }
        level.playSound(null, center.x, center.y, center.z,
                EpicFightSounds.SLAM_HEAVY.get(), SoundSource.PLAYERS, 1.0F, 0.9F);
        float damage = (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE)
                * (1 + charge * DAMAGE_BONUS_PER_SEGMENT));
        var source = level.damageSources().mobAttack(player);
        var bounds = new AABB(center.x - radius, center.y - 1, center.z - radius,
                center.x + radius, center.y + 2, center.z + radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                bounds, LivingEntity::isAlive)) {
            if (target == player || player.isAlliedTo(target)
                    || (target instanceof Player other && !player.canHarmPlayer(other))) continue;
            double x = target.getX() - center.x;
            double z = target.getZ() - center.z;
            if (x * x + z * z <= radius * radius) target.hurt(source, damage);
        }
    }

    private static BlockHitResult findGround(ServerPlayer player, Vec3 position) {
        return player.serverLevel().clip(new ClipContext(position.add(0, 0.75, 0), position.add(0, -1.25, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }
}
