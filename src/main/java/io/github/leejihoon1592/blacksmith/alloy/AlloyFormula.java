package io.github.leejihoon1592.blacksmith.alloy;

import io.github.leejihoon1592.blacksmith.item.MetalIngotItem.Stats;
import io.github.leejihoon1592.blacksmith.research.thermal.MaterialPhysics;

import java.util.List;
import java.util.function.ToDoubleFunction;

public final class AlloyFormula {
    record Properties(Stats baseStats, Stats finalStats, int weight, int difficulty,
                      int meltingPoint, int forgingMinimum, int forgingMaximum, int color) {}

    private record Stat(int base, int boosted) {}

    private AlloyFormula() {}

    static Properties calculate(List<Stats> metals) {
        Stat durability = combine(metals, Stats::durability);
        Stat polish = combine(metals, Stats::polish);
        Stat hardness = combine(metals, Stats::hardness);
        Stat elasticity = combine(metals, Stats::elasticity);
        Stat conductivity = combine(metals, Stats::conductivity);
        Stats base = new Stats(durability.base(), polish.base(), hardness.base(), elasticity.base(), conductivity.base());
        Stats boosted = new Stats(durability.boosted(), polish.boosted(), hardness.boosted(),
                elasticity.boosted(), conductivity.boosted());
        int weight = MaterialPhysics.weight(base);
        return new Properties(base, boosted, weight, MaterialPhysics.difficulty(boosted, weight),
                MaterialPhysics.meltingPoint(base), MaterialPhysics.forgingMinimum(base),
                MaterialPhysics.forgingMaximum(base), color(base));
    }

    private static Stat combine(List<Stats> metals, ToDoubleFunction<Stats> property) {
        double sum = 0;
        int count = 0;
        for (Stats metal : metals) {
            double value = property.applyAsDouble(metal);
            if (value == 0) continue;
            sum += value;
            count++;
        }
        if (count == 0) return new Stat(0, 0);
        int base = excelRound(sum / count);
        int boosted = excelRound(base * (100 + AlloyBatch.bonusFor(count)) / 100.0);
        return new Stat(base, boosted);
    }

    public static int color(Stats stats) {
        double red = 60 + (stats.polish() + stats.conductivity()) * 3;
        double green = 60 + stats.elasticity() * 6;
        double blue = 60 + stats.hardness() * 6;
        double gray = (red + green + blue) / 3;
        double density = stats.durability() / 4.0;
        return brightenColor(channel(red, gray, density) << 16 | channel(green, gray, density) << 8
                | channel(blue, gray, density));
    }

    public static int brightenColor(int color) {
        int r = color >>> 16 & 255;
        int g = color >>> 8 & 255;
        int b = color & 255;
        int brightnessDeficit = 110 * 3 - (r + g + b);
        int lift = Math.max(0, (brightnessDeficit + 2) / 3);
        int headroom = 255 - Math.max(r, Math.max(g, b));
        if (lift > headroom) {
            // At this brightness only one channel can saturate, leaving two to lift.
            lift = (brightnessDeficit - headroom + 1) / 2;
        }
        return Math.min(255, r + lift) << 16 | Math.min(255, g + lift) << 8
                | Math.min(255, b + lift);
    }

    private static int channel(double raw, double gray, double density) {
        return Math.max(0, Math.min(255, excelRound(gray + density * (raw - gray))));
    }

    private static int excelRound(double value) {
        return (int) Math.copySign(Math.floor(Math.abs(value) + 0.5), value);
    }
}
