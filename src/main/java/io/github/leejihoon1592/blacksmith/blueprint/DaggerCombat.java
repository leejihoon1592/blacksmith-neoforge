package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.world.damagesource.DamageTypes;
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

    @SubscribeEvent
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
        var source = event.getSource();
        if (!source.is(DamageTypes.PLAYER_ATTACK) || !(source.getEntity() instanceof Player player)
                || source.getDirectEntity() != player) return;
        var stats = DaggerStats.combatStats(player.getMainHandItem());
        if (stats != null) {
            event.setAmount((float) (event.getAmount() * (1 + stats.damageBonus())));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void allowRapidDaggerHits(LivingIncomingDamageEvent event) {
        var source = event.getSource();
        if (event.getEntity().level().isClientSide || event.getAmount() <= 0
                || !source.is(DamageTypes.PLAYER_ATTACK) || !(source.getEntity() instanceof Player player)
                || source.getDirectEntity() != player || DaggerStats.combatStats(player.getMainHandItem()) == null) return;

        // Vanilla compares against the last hit only while this timer exceeds ten ticks.
        var target = event.getEntity();
        target.invulnerableTime = Math.min(target.invulnerableTime, UNRESTRICTED_HURT_TIME);
        event.setInvulnerabilityTicks(UNRESTRICTED_HURT_TIME);
    }
}
