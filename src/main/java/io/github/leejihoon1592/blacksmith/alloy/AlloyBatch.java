package io.github.leejihoon1592.blacksmith.alloy;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Tick-based melting and stirring rules for a batch of distinct metals. */
public final class AlloyBatch {
    private static final int MIN_METALS = 2;
    private static final int MAX_METALS = 9;
    private static final int TICKS_PER_SECOND = 20;
    private static final List<Rule> RULES = List.of(
            new Rule(10, 10), new Rule(9, 20), new Rule(8, 35), new Rule(7, 45),
            new Rule(5, 60), new Rule(4, 70), new Rule(3, 80), new Rule(2, 100));

    private record Rule(int seconds, int bonusPercent) {}

    static int bonusFor(int metalCount) {
        return metalCount < MIN_METALS ? 0 : RULES.get(metalCount - MIN_METALS).bonusPercent();
    }

    public enum Status { ACTIVE, SUCCEEDED, EARLY_STIR, TIMED_OUT }

    /** Each metal in the composition contributed one ingot. */
    public record Result(List<String> metals, int bonusPercent) {
        public Result {
            metals = List.copyOf(metals);
        }
    }

    public record Progress(String metal, int meltedTicks, int requiredTicks) {
        public boolean fullyMelted() {
            return meltedTicks == requiredTicks;
        }
    }

    private static final class Charge {
        private final String metal;
        private final double meltingPoint;
        private final int requiredTicks;
        private int meltedTicks;

        private Charge(String metal, double meltingPoint, int requiredTicks) {
            this.metal = metal;
            this.meltingPoint = meltingPoint;
            this.requiredTicks = requiredTicks;
        }
    }

    private final int metalCount;
    private final Rule rule;
    private final List<Charge> charges;
    private int ticksSinceFirstMelt = -1;
    private Status status = Status.ACTIVE;
    private Result result;

    public AlloyBatch() {
        this(MIN_METALS);
    }

    public AlloyBatch(int metalCount) {
        if (metalCount < MIN_METALS || metalCount > MAX_METALS) {
            throw new IllegalArgumentException("Alloy batches require 2–9 metals");
        }
        this.metalCount = metalCount;
        rule = RULES.get(metalCount - MIN_METALS);
        charges = new ArrayList<>(metalCount);
    }

    /** Adds one ingot using its research melting point and duration. */
    public boolean addIngot(String metal, double meltingPoint, int requiredTicks) {
        if (metal == null || metal.isBlank() || !Double.isFinite(meltingPoint)
                || meltingPoint <= 0 || requiredTicks <= 0
                || status != Status.ACTIVE || charges.size() >= metalCount
                || charges.stream().anyMatch(charge -> charge.metal.equals(metal))) {
            return false;
        }
        charges.add(new Charge(metal, meltingPoint, requiredTicks));
        return true;
    }

    public void tick(double temperature) { tick(temperature, 0); }

    void tick(double temperature, int extraSeconds) {
        if (status != Status.ACTIVE) return;
        if (ticksSinceFirstMelt >= 0 && ++ticksSinceFirstMelt > (rule.seconds() + extraSeconds) * TICKS_PER_SECOND) {
            status = Status.TIMED_OUT;
            return;
        }

        for (Charge charge : charges) {
            if (charge.meltedTicks < charge.requiredTicks && temperature >= charge.meltingPoint) {
                charge.meltedTicks++;
                if (charge.meltedTicks == charge.requiredTicks && ticksSinceFirstMelt < 0) {
                    ticksSinceFirstMelt = 0;
                }
            }
        }
    }

    public Status stir() {
        if (status == Status.ACTIVE) {
            boolean ready = charges.size() == metalCount
                    && charges.stream().allMatch(charge -> charge.meltedTicks == charge.requiredTicks);
            status = ready ? Status.SUCCEEDED : Status.EARLY_STIR;
            if (ready) {
                result = new Result(charges.stream().map(charge -> charge.metal).sorted().toList(),
                        rule.bonusPercent());
            }
        }
        return status;
    }

    boolean failed() { return status == Status.EARLY_STIR || status == Status.TIMED_OUT; }

    int metalCount() { return metalCount; }

    boolean isMelting() { return status == Status.ACTIVE && !charges.isEmpty(); }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Target", metalCount);
        tag.putInt("Elapsed", ticksSinceFirstMelt);
        tag.putString("Status", status.name());
        ListTag entries = new ListTag();
        for (Charge charge : charges) {
            CompoundTag entry = new CompoundTag();
            entry.putString("Metal", charge.metal);
            entry.putDouble("Point", charge.meltingPoint);
            entry.putInt("Required", charge.requiredTicks);
            entry.putInt("Melted", charge.meltedTicks);
            entries.add(entry);
        }
        tag.put("Charges", entries);
        return tag;
    }

    static AlloyBatch load(CompoundTag tag) {
        AlloyBatch batch = new AlloyBatch(Math.clamp(tag.getInt("Target"), MIN_METALS, MAX_METALS));
        ListTag entries = tag.getList("Charges", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            int required = entry.getInt("Required");
            if (batch.addIngot(entry.getString("Metal"), entry.getDouble("Point"), required)) {
                batch.charges.getLast().meltedTicks = Math.clamp(entry.getInt("Melted"), 0, required);
            }
        }
        batch.ticksSinceFirstMelt = tag.contains("Elapsed") ? Math.max(-1, tag.getInt("Elapsed")) : -1;
        switch (tag.getString("Status")) {
            case "SUCCEEDED" -> batch.stir();
            case "EARLY_STIR" -> batch.status = Status.EARLY_STIR;
            case "TIMED_OUT" -> batch.status = Status.TIMED_OUT;
            default -> { }
        }
        return batch;
    }

    public Status status() {
        return status;
    }

    public int bonusPercent() {
        return result == null ? 0 : result.bonusPercent();
    }

    public Optional<Result> result() {
        return Optional.ofNullable(result);
    }

    public List<Progress> progress() {
        return charges.stream()
                .map(charge -> new Progress(charge.metal, charge.meltedTicks, charge.requiredTicks))
                .toList();
    }
}
