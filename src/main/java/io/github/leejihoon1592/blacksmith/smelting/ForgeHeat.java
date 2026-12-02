package io.github.leejihoon1592.blacksmith.smelting;

import io.github.leejihoon1592.blacksmith.alloy.AlloyTrial;
import io.github.leejihoon1592.blacksmith.item.ForgedBladeItem;
import io.github.leejihoon1592.blacksmith.item.MetalIngotItem;
import io.github.leejihoon1592.blacksmith.research.thermal.MaterialPhysics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class ForgeHeat {
    public static final int AMBIENT = 20;
    private static final int COOLING_PER_SECOND = 10;
    private static final String HEAT = "ForgeHeat";
    private static final String HEATED_AT = "ForgeHeatedAt";

    public record Range(int minimum, int maximum, int meltingPoint) {}

    private ForgeHeat() {}

    public static Range range(ItemStack stack) {
        if (stack.getItem() instanceof ForgedBladeItem) return materialRange(ForgedBladeItem.material(stack));
        return ingotRange(stack);
    }

    public static Range ingotRange(ItemStack stack) {
        if (stack.getItem() instanceof MetalIngotItem ingot) {
            var stats = ingot.baseStats();
            return new Range(MaterialPhysics.forgingMinimum(stats), MaterialPhysics.forgingMaximum(stats),
                    MaterialPhysics.meltingPoint(stats));
        }
        if (!stack.is(AlloyTrial.ALLOY_INGOT.get())) return null;
        return materialRange(AlloyCasting.ingotData(stack));
    }

    private static Range materialRange(CompoundTag data) {
        int point = data.getInt("MeltingPoint");
        int minimum = data.getInt("ForgingMinimum");
        int maximum = data.getInt("ForgingMaximum");
        if (minimum <= AMBIENT || maximum < minimum || maximum >= point) return null;
        return new Range(minimum, maximum, point);
    }

    public static int temperature(ItemStack stack, long now) {
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        int stored = data.getInt(HEAT);
        long elapsed = Math.max(0, now - data.getLong(HEATED_AT));
        long cooling = Math.min(elapsed, (long) stored * 20) * COOLING_PER_SECOND / 20;
        return (int) Math.max(AMBIENT, stored - cooling);
    }

    public static void setTemperature(ItemStack stack, int temperature, long now) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putInt(HEAT, temperature);
            tag.putLong(HEATED_AT, now);
        });
    }

    public static void clearTemperature(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.remove(HEAT);
            tag.remove(HEATED_AT);
        });
    }

    /** The alpha channel is how much the heat color replaces the original material color. */
    public static int glow(int degrees, Range range) {
        int onset = Math.max(AMBIENT, range.minimum() / 2);
        int redAt = Math.max(onset + 1, range.minimum() * 9 / 10);
        int whiteAt = Math.max(range.maximum() + 1, range.meltingPoint() - 1);

        int red = 0xffdc3224;
        int orange = 0xffff7626;
        int yellow = 0xffffd34d;
        int white = 0xfffff9ed;
        if (degrees <= onset) return 0;
        if (degrees < redAt) return blend(degrees, onset, redAt, red & 0xffffff, red);
        if (degrees < range.minimum()) return blend(degrees, redAt, range.minimum(), red, orange);
        if (degrees < range.maximum()) return blend(degrees, range.minimum(), range.maximum(), orange, yellow);
        return blend(degrees, range.maximum(), whiteAt, yellow, white);
    }

    private static int blend(int degrees, int from, int to, int start, int end) {
        float progress = Math.clamp((float) (degrees - from) / (to - from), 0.0F, 1.0F);
        return FastColor.ARGB32.lerp(progress, start, end);
    }
}
