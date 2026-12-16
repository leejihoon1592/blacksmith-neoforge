package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import io.github.leejihoon1592.blacksmith.item.ForgedBladeItem;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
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

    // Sheet2 uses separate ingot counts for damage/speed and critical stats.
    private record WeaponFormula(double attack, double speed, int criticalBladeIngots,
                                 double criticalChance, double criticalMultiplier, double damageBonus,
                                 boolean fixedCriticalChance) {}

    // Sheet2 rows 9–10, 11–12, and 31–32.
    private record AxeFormula(WeaponFormula weapon, int headIngots) {}

    private static AxeFormula axeFormula(ItemStack weapon) {
        var id = BuiltInRegistries.ITEM.getKey(weapon.getItem());
        if (!id.getNamespace().equals(BlacksmithMod.MODID)) return null;
        return switch (id.getPath()) {
            case "one_handed_axe" -> new AxeFormula(new WeaponFormula(8, 1.23, 7, 0.15, 1.5, 0.10, false), 7);
            case "two_handed_axe" -> new AxeFormula(new WeaponFormula(12, 0.75, 11, -0.10, 1.5, 0, false), 11);
            default -> null;
        };
    }

    private static WeaponFormula formula(ItemStack weapon, ItemStack blade) {
        if (weapon.is(BlueprintTable.TWO_HANDED_MACE.get())) return new WeaponFormula(12, 1.0, 10, -0.10, 1.5, 0, false);
        if (weapon.is(BlueprintTable.MACE.get())) return new WeaponFormula(7, 1.35, 6, 0.10, 1.5, 0, false);
        if (weapon.is(BlueprintTable.SHORT_SPEAR.get())) return new WeaponFormula(5, 1.35, 7, -0.04, 1.5, 0.10, false);
        if (weapon.is(BlueprintTable.LONG_SPEAR.get())) return new WeaponFormula(10, 1.0, 7, -0.05, 1.5, 0, false);
        return switch (DaggerStyle.partCategory(blade)) {
            case "short_sword" -> new WeaponFormula(3, 2, 3, 0.30, 1.5, 0.20, false);
            case "long_sword" -> new WeaponFormula(3, 1.6, 5, 0.15, 1.5, 0, false);
            case "great_sword" -> new WeaponFormula(10, 1.23, 6, 0.05, 2, 0, false);
            // AB8 = AA8 + AN9 in the workbook.
            case "ultra_great_sword" -> new WeaponFormula(12, 0.9, 8, 0.05, 2.5, 0, true);
            default -> new WeaponFormula(2, 2.3, 2, 0.45, 1.5, DAMAGE_BONUS, false);
        };
    }

    static void apply(ItemStack result, List<ItemStack> parts, int grade) {
        var axe = axeFormula(result);
        var formula = axe == null ? formula(result, parts.getFirst()) : axe.weapon;
        int formulaVersion = formulaVersion(result);
        boolean heavyMace = result.is(BlueprintTable.TWO_HANDED_MACE.get());
        boolean heavyAxe = axe != null && BuiltInRegistries.ITEM.getKey(result.getItem()).getPath().equals("two_handed_axe");
        boolean usePartCountsForCritical = axe != null || heavyMace || result.is(BlueprintTable.MACE.get())
                || result.is(BlueprintTable.SHORT_SPEAR.get()) || result.is(BlueprintTable.LONG_SPEAR.get());
        double attack = formula.attack;
        double weight = 0;
        double fittingHardness = 0;
        double fittingWeight = 0;
        double bladeHardness = 0;
        double bladeWeight = 0;
        int bladeIngots = axe == null ? DaggerStyle.ingotCount(parts.getFirst(), 0) : axe.headIngots;
        int fittingIngots = 0;
        for (int slot = 0; slot < parts.size(); slot++) {
            if (parts.get(slot).isEmpty()) continue;
            int count = axe == null ? DaggerStyle.ingotCount(parts.get(slot), slot)
                    : slot == 0 ? bladeIngots : 4;
            if ((heavyMace || heavyAxe) && slot != 0) count += slot == 3 ? 2 : 1;
            var material = ForgedBladeItem.material(parts.get(slot));
            double polish = material.contains("Polish") ? material.getDouble("Polish") : 5;
            double hardness = material.contains("Hardness") ? material.getDouble("Hardness") : 5;
            double ingotWeight = (material.contains("Weight") ? material.getInt("Weight") : 12) * 0.1;
            attack += count * (polish * 0.06 + hardness * 0.04);
            weight += count * ingotWeight;
            if (slot == 0) {
                bladeHardness = hardness;
                bladeWeight = ingotWeight;
            } else {
                fittingIngots += count;
                fittingHardness += count * hardness;
                fittingWeight += count * ingotWeight;
            }
        }
        double fittingDivisor = Math.max(1, fittingIngots);
        double delta = weight - (bladeIngots + fittingIngots) * 1.2;
        double speed = Math.clamp(formula.speed - delta * 0.07, 0.3, 2.8);
        int criticalBladeIngots = usePartCountsForCritical ? bladeIngots : formula.criticalBladeIngots;
        int criticalFittingIngots = usePartCountsForCritical ? fittingIngots : 2;
        double criticalStrength = (criticalBladeIngots * bladeHardness
                + criticalFittingIngots * fittingHardness / fittingDivisor) * 0.1;
        double criticalDelta = criticalBladeIngots * bladeWeight
                + criticalFittingIngots * fittingWeight / fittingDivisor
                - (criticalBladeIngots + criticalFittingIngots) * 1.2;
        double criticalChance = formula.criticalChance + (formula.fixedCriticalChance ? 0
                : Math.min(0.6, criticalStrength * 0.0045 - criticalDelta * 0.025));
        double criticalMultiplier = formula.criticalMultiplier + criticalStrength * 0.005 - criticalDelta * 0.01;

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
            tag.putInt("WeaponFormulaVersion", formulaVersion);
            tag.putDouble("WeaponWeight", totalWeight);
            tag.putDouble("CriticalChance", Math.clamp(criticalChance, 0, 1));
            tag.putDouble("CriticalMultiplier", criticalMultiplier * quality);
            tag.putDouble("DamageBonus", formula.damageBonus);
        });
    }

    private static int formulaVersion(ItemStack weapon) {
        var axe = axeFormula(weapon);
        if (axe != null) return axe.headIngots == 11 ? 4 : 3;
        if (weapon.is(BlueprintTable.TWO_HANDED_MACE.get())) return 4;
        if (weapon.is(BlueprintTable.MACE.get())) return 3;
        return (weapon.is(BlueprintTable.SHORT_SPEAR.get()) || weapon.is(BlueprintTable.LONG_SPEAR.get())
                || weapon.is(BlueprintTable.ULTRA_GREAT_SWORD.get())) ? 2 : 1;
    }

    static void updateLegacyStats(ItemStack stack) {
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (data.getInt("WeaponFormulaVersion") >= formulaVersion(stack)
                || !data.contains("ForgingGrade")) return;
        var contents = stack.getOrDefault(DataComponents.CONTAINER,
                net.minecraft.world.item.component.ItemContainerContents.EMPTY);
        var parts = contents.stream().toList();
        if (parts.size() == DaggerStyle.PART_NAMES.size()
                && !parts.getFirst().isEmpty() && parts.stream().skip(1).anyMatch(part -> !part.isEmpty())) {
            apply(stack, parts, data.getInt("ForgingGrade"));
        }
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
                stack.is(BlueprintTable.MACE.get()) ? 0
                        : data.contains("DamageBonus") ? data.getDouble("DamageBonus") : DAMAGE_BONUS);
    }

    record CombatStats(double criticalChance, double criticalMultiplier, double damageBonus) {}

    private static Component line(String stat, double value) {
        return Component.translatable("tooltip.blacksmith.dagger." + stat, String.format(Locale.ROOT, "%.2f", value));
    }
}
