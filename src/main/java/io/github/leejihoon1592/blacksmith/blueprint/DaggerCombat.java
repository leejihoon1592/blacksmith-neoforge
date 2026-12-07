package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import io.github.leejihoon1592.blacksmith.EpicFightThrustTest;
import net.neoforged.fml.ModList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;

@EventBusSubscriber(modid = BlacksmithMod.MODID)
public final class DaggerCombat {
    private static final double FALLING_CRITICAL_CHANCE_BONUS = 0.10;
    private static final int UNRESTRICTED_HURT_TIME = 10;

    private DaggerCombat() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void rollCritical(CriticalHitEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;
        var stats = DaggerStats.combatStats(player.getMainHandItem());
        if (stats == null) return;

        // Vanilla falling-critical timing grants a bonus to the dagger roll.
        double chance = stats.criticalChance();
        if (event.isVanillaCritical()) chance += FALLING_CRITICAL_CHANCE_BONUS;
        boolean critical = player.getRandom().nextDouble() < Math.min(1, chance);
        event.setCriticalHit(critical);
        if (critical) event.setDamageMultiplier((float) stats.criticalMultiplier());
    }

    @SubscribeEvent
    public static void applyDamageBonus(LivingIncomingDamageEvent event) {
        var player = directAttacker(event.getSource());
        if (player == null || player.level().isClientSide) return;
        var stats = DaggerStats.combatStats(player.getMainHandItem());
        if (stats != null) {
            event.setAmount((float) (event.getAmount() * (1 + stats.damageBonus())));
        }
    }

    @SubscribeEvent
    public static void addSpearReach(ItemAttributeModifierEvent event) {
        if (!event.getItemStack().is(BlueprintTable.LONG_SPEAR.get())) return;
        event.addModifier(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(
                ResourceLocation.fromNamespaceAndPath(BlacksmithMod.MODID, "long_spear_reach"),
                2.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void applySpearDistance(LivingIncomingDamageEvent event) {
        var player = directSpearAttacker(event.getSource());
        if (player == null || player.level().isClientSide) return;
        double reach = spearReach(player);
        if (reach == 0) return;

        double distance = hitDistance(player, event.getEntity());
        if (distance > reach) {
            event.setCanceled(true);
            return;
        }
        if (ModList.get().isLoaded("epicfight")
                && EpicFightThrustTest.isSpearSweep(event.getSource())) return;

        double multiplier = distance <= reach - 2 ? 0.50
                : distance <= reach - 1 ? 0.80
                : DaggerStyle.spearReach(player.getMainHandItem()) == 3 ? 1.50 : 2.00;
        event.setAmount((float) (event.getAmount() * multiplier));
    }

    @SubscribeEvent
    public static void pushWithSpear(LivingDamageEvent.Post event) {
        var player = directSpearAttacker(event.getSource());
        if (player == null || player.level().isClientSide || event.getNewDamage() <= 0) return;
        double reach = spearReach(player);
        var target = event.getEntity();
        if (reach == 0 || hitDistance(player, target) > reach - 1 || !target.isAlive()) return;

        Vec3 away = target.position().subtract(player.position()).multiply(1, 0, 1);
        if (away.lengthSqr() < 1.0E-6) {
            away = player.getLookAngle().multiply(1, 0, 1);
        }
        target.knockback(0.4, -away.x, -away.z);
    }

    public static double spearReach(Player player) {
        int base = DaggerStyle.spearReach(player.getMainHandItem());
        return base == 0 ? 0 : Math.max(base, player.entityInteractionRange() - (player.isCreative() ? 2 : 0));
    }

    private static Player directAttacker(DamageSource source) {
        return source.is(DamageTypes.PLAYER_ATTACK) && source.getEntity() instanceof Player player
                && source.getDirectEntity() == player ? player : null;
    }

    private static Player directSpearAttacker(DamageSource source) {
        if (!(source.getEntity() instanceof Player player) || source.getDirectEntity() != player) return null;
        return source.is(DamageTypes.PLAYER_ATTACK)
                || (ModList.get().isLoaded("epicfight") && EpicFightThrustTest.isEpicFightDamage(source))
                ? player : null;
    }

    private static double hitDistance(Player player, LivingEntity target) {
        return Math.hypot(player.getX() - target.getX(), player.getZ() - target.getZ());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void allowRapidDaggerHits(LivingIncomingDamageEvent event) {
        var player = directAttacker(event.getSource());
        if (player == null || player.level().isClientSide || event.getAmount() <= 0
                || !ModList.get().isLoaded("epicfight")
                || !EpicFightThrustTest.isThrustFlurry(event.getSource())) return;

        event.setInvulnerabilityTicks(UNRESTRICTED_HURT_TIME);
    }
}
