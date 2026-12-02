package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.item.ForgedBladeItem;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

public final class DaggerStats {
    private static final double DAMAGE_BONUS = 0.35;
    private DaggerStats() {}

    // Weapon workbook, Sheet2, Dagger rows 3, 5 and 25.
    static void apply(ItemStack result, List<ItemStack> parts, int grade) {
        double attack = 2;
        double criticalStrength = 0;
        double weight = 0;
        int ingots = 0;
        for (int slot = 0; slot < parts.size(); slot++) {
            int count = DaggerStyle.ingotCount(parts.get(slot), slot);
            var material = ForgedBladeItem.material(parts.get(slot));
            double polish = material.contains("Polish") ? material.getDouble("Polish") : 5;
            double hardness = material.contains("Hardness") ? material.getDouble("Hardness") : 5;
            int ingotWeight = material.contains("Weight") ? material.getInt("Weight") : 12;
            attack += count * (polish * 0.06 + hardness * 0.04);
            criticalStrength += count * hardness * 0.1;
            weight += count * ingotWeight * 0.1;
            ingots += count;
        }
        double delta = weight - ingots * 1.2;
        double speed = Math.clamp(2.3 - delta * 0.07, 0.3, 2.8);
        double criticalChance = 0.25 + Math.min(0.6, criticalStrength * 0.0045 - delta * 0.025) + 0.2;
        double criticalMultiplier = 1.5 + criticalStrength * 0.005 - delta * 0.01;

        int qualityPercent = ForgingQuality.statPercent(grade);
        double quality = qualityPercent / 100.0;
        attack *= quality;
        int durability = Math.max(1, (int) Math.round(result.getItem().components().getOrDefault(DataComponents.MAX_DAMAGE, 1) * quality));
        result.set(DataComponents.MAX_DAMAGE, durability);

        var attributes = ItemAttributeModifiers.builder();
        for (var entry : SwordItem.createAttributes(Tiers.IRON, 2, -2.0F).modifiers()) {
            // The player already supplies 1 attack damage and 4 attack speed.
            double amount = entry.attribute().equals(Attributes.ATTACK_DAMAGE) ? attack - 1 : speed - 4;
            var modifier = entry.modifier();
            attributes.add(entry.attribute(), new AttributeModifier(modifier.id(), amount, modifier.operation()), entry.slot());
        }
        result.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes.build().withTooltip(false));
        double totalWeight = weight;
        CustomData.update(DataComponents.CUSTOM_DATA, result, tag -> {
            tag.putInt("ForgingStatPercent", qualityPercent);
            tag.putBoolean("BaseAttackSpeed", true);
            tag.putDouble("WeaponWeight", totalWeight);
            tag.putDouble("CriticalChance", Math.clamp(criticalChance, 0, 1));
            tag.putDouble("CriticalMultiplier", criticalMultiplier * quality);
            tag.putDouble("DamageBonus", DAMAGE_BONUS);
        });
    }

    static void updateLegacyAttackSpeed(ItemStack stack) {
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        int qualityPercent = data.getInt("ForgingStatPercent");
        if (qualityPercent <= 0 || data.getBoolean("BaseAttackSpeed") || !data.contains("CriticalChance")) return;

        var oldAttributes = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        var attributes = ItemAttributeModifiers.builder();
        for (var entry : oldAttributes.modifiers()) {
            var modifier = entry.modifier();
            if (entry.attribute().equals(Attributes.ATTACK_SPEED)
                    && modifier.id().equals(net.minecraft.world.item.Item.BASE_ATTACK_SPEED_ID)
                    && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                double baseSpeed = (modifier.amount() + 4) * 100 / qualityPercent;
                modifier = new AttributeModifier(modifier.id(), baseSpeed - 4, modifier.operation());
            }
            attributes.add(entry.attribute(), modifier, entry.slot());
        }
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes.build().withTooltip(oldAttributes.showInTooltip()));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean("BaseAttackSpeed", true));
    }

    public static List<Component> displayLines(ItemStack stack, boolean includeNativeStats) {
        var combat = combatStats(stack);
        if (combat == null) return List.of();

        var attributes = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        double attack = 1;
        double speed = 4;
        for (var entry : attributes.modifiers()) {
            if (entry.attribute().equals(Attributes.ATTACK_DAMAGE)) attack += entry.modifier().amount();
            if (entry.attribute().equals(Attributes.ATTACK_SPEED)) speed += entry.modifier().amount();
        }
        double chance = combat.criticalChance();
        double multiplier = combat.criticalMultiplier();
        double damageBonus = combat.damageBonus();
        double dps = attack * speed * (1 + chance * (multiplier - 1)) * (1 + damageBonus);
        var critical = line("critical", chance * 100);
        var criticalBonus = line("critical_bonus", (multiplier - 1) * 100);
        var expectedDps = line("dps", dps);
        if (!includeNativeStats && attributes.showInTooltip()) return List.of(critical, criticalBonus, expectedDps);
        return List.of(line("attack", attack), line("speed", speed), critical, criticalBonus, expectedDps);
    }

    static CombatStats combatStats(ItemStack stack) {
        if (!DaggerStyle.isForgedWeapon(stack)) return null;
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!data.contains("CriticalChance") || !data.contains("CriticalMultiplier")) return null;
        return new CombatStats(Math.clamp(data.getDouble("CriticalChance"), 0, 1),
                data.getDouble("CriticalMultiplier"),
                data.contains("DamageBonus") ? data.getDouble("DamageBonus") : DAMAGE_BONUS);
    }

    record CombatStats(double criticalChance, double criticalMultiplier, double damageBonus) {}

    private static Component line(String stat, double value) {
        return Component.translatable("tooltip.blacksmith.dagger." + stat, String.format(Locale.ROOT, "%.2f", value));
    }
}
