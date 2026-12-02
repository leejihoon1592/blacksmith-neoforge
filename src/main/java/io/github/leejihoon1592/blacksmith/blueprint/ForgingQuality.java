package io.github.leejihoon1592.blacksmith.blueprint;

import net.minecraft.network.chat.Component;

public final class ForgingQuality {
    private static final String[] GRADES = {
            "flawed", "common", "fine", "rare", "ancient", "heroic", "unique", "relic", "marvel", "epic", "legendary"
    };
    private static final int[] PERCENT = {80, 100, 105, 110, 115, 120, 125, 130, 140, 150, 160};
    private static final int[] COLORS = {
            0xaaaaaa, 0xffffff, 0x55ff55, 0x5555ff, 0xdd77ee, 0xffff55,
            0xffab72, 0xff5555, 0xc88758, 0x66e6dd, 0xffd700
    };
    private static final int[][] CUTS = {
            {0, 50, 55, 60, 65, 100},
            {0, 50, 55, 60, 65, 70, 80, 86, 100},
            {0, 50, 55, 60, 65, 70, 80, 86, 94, 98, 100}
    };
    private static final int[][] LEGACY_CUTS = {
            {0, 40, 60, 70, 85, 100},
            {0, 40, 60, 70, 80, 85, 90, 94, 100},
            {0, 40, 60, 70, 79, 83, 87, 91, 94, 97, 100}
    };
    static final int WIDTH = 100;
    static final int FANTASTIC = 1;
    static final int PERFECT = 4;
    static final int GOOD = 9;
    static final int BAD = 17;

    private ForgingQuality() {}

    static int hits(int difficulty) {
        return difficulty <= 4 ? 5 : difficulty <= 8 ? 7 : difficulty <= 11 ? 9 : 11;
    }

    static int duration(int difficulty) {
        return switch (hits(difficulty)) {
            case 5 -> 2800;
            case 7 -> 2300;
            case 9 -> 2000;
            default -> 1500;
        };
    }

    static double position(double elapsed, int duration) {
        double phase = Math.max(0, elapsed) / duration % 1;
        double travel = 1 - Math.abs(2 * phase - 1);
        return elapsed < duration / 2.0 ? WIDTH * travel : 5 + (WIDTH - 5) * travel;
    }

    static Strike judge(int elapsed, int duration, int target) {
        double distance = Math.abs(position(elapsed, duration) - target);
        if (distance <= FANTASTIC) return Strike.FANTASTIC;
        if (distance <= PERFECT) return Strike.PERFECT;
        if (distance <= GOOD) return Strike.GOOD;
        return distance <= BAD ? Strike.BAD : Strike.MISS;
    }

    static int maximumPoints(int difficulty, boolean legacy) {
        return hits(difficulty) * Strike.FANTASTIC.points(legacy);
    }

    static String displayScore(int difficulty, int points) {
        return java.math.BigDecimal.valueOf((long) difficulty * points, 1).stripTrailingZeros().toPlainString();
    }

    static int grade(int difficulty, int points, boolean legacy) {
        int[] cuts = (legacy ? LEGACY_CUTS : CUTS)[difficulty <= 7 ? 0 : difficulty <= 10 ? 1 : 2];
        int maximum = maximumPoints(difficulty, legacy);
        for (int i = cuts.length - 1; i > 0; i--) {
            if (points * 100 >= cuts[i] * maximum) return i;
        }
        return 0;
    }

    static int storedGrade(net.minecraft.world.item.ItemStack stack) {
        var data = stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
        return data.contains("ForgingGrade") ? Math.clamp(data.getInt("ForgingGrade"), 0, GRADES.length - 1) : 1;
    }

    public static int statPercent(int grade) {
        return PERCENT[Math.clamp(grade, 0, GRADES.length - 1)];
    }

    public static Component gradedName(net.minecraft.world.item.ItemStack stack, Component name) {
        var data = stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
        if (!data.contains("ForgingGrade")) return name;
        int index = storedGrade(stack);
        return Component.literal("[").append(label(index)).append("] ").append(name).withColor(COLORS[index]);
    }

    public static Component label(int grade) {
        int index = Math.clamp(grade, 0, GRADES.length - 1);
        return Component.translatable("gui.blacksmith.forging.grade." + GRADES[index]).withColor(COLORS[index]);
    }

    enum Strike {
        FANTASTIC(30, 20), PERFECT(25, 15), GOOD(20, 10), BAD(15, 5), MISS(10, -2);

        private final int points;
        private final int legacyPoints;

        Strike(int points, int legacyPoints) {
            this.points = points;
            this.legacyPoints = legacyPoints;
        }

        int points(boolean legacy) {
            return legacy ? legacyPoints : points;
        }
    }
}
