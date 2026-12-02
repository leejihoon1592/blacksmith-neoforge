package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.alloy.AlloyFormula;
import io.github.leejihoon1592.blacksmith.item.MetalIngotItem.Stats;
import io.github.leejihoon1592.blacksmith.research.thermal.MaterialPhysics;
import io.github.leejihoon1592.blacksmith.smelting.ForgingGrid;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;

final class ForgingMaterial {
    private static final List<String> PROPERTIES = List.of("Durability", "Polish", "Hardness", "Elasticity", "Conductivity");
    private static final double DEFAULT_STAT = 5;

    private ForgingMaterial() {}

    static CompoundTag collect(ForgingAnvilEntity anvil) {
        var materials = new ArrayList<CompoundTag>();
        for (int slot = 0; slot < ForgingGrid.SIZE; slot++) {
            var stack = anvil.workpieces.getItem(slot);
            if (stack.isEmpty()) continue;
            var material = ForgingGrid.isBillet(stack)
                    ? io.github.leejihoon1592.blacksmith.item.ForgedBladeItem.material(stack) : AnvilAssemblyRecipe.material(stack);
            if (material.isEmpty()) return material;
            materials.add(material);
        }
        if (materials.isEmpty()) return new CompoundTag();
        var first = materials.getFirst();
        if (materials.stream().allMatch(first::equals)) return first;

        double[] values = new double[PROPERTIES.size()];
        var result = new CompoundTag();
        for (int i = 0; i < values.length; i++) {
            String property = PROPERTIES.get(i);
            values[i] = materials.stream().mapToDouble(material ->
                    material.contains(property) ? material.getDouble(property) : DEFAULT_STAT)
                    .average().orElseThrow();
            result.putDouble(property, values[i]);
        }
        var stats = new Stats(values[0], values[1], values[2], values[3], values[4]);
        int weight = MaterialPhysics.weight(stats);
        result.putInt("Weight", weight);
        result.putInt("Difficulty", MaterialPhysics.difficulty(stats, weight));
        result.putInt("MeltingPoint", MaterialPhysics.meltingPoint(stats));
        result.putInt("ForgingMinimum", MaterialPhysics.forgingMinimum(stats));
        result.putInt("ForgingMaximum", MaterialPhysics.forgingMaximum(stats));
        result.putInt("Color", AlloyFormula.color(stats));
        return result;
    }
}
