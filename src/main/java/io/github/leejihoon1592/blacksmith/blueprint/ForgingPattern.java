package io.github.leejihoon1592.blacksmith.blueprint;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import io.github.leejihoon1592.blacksmith.smelting.ForgeHeat;
import io.github.leejihoon1592.blacksmith.smelting.ForgingGrid;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntFunction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.fml.ModList;

final class ForgingPattern {
    private static final Gson GSON = new Gson();
    private static final ConcurrentHashMap<ResourceLocation, Optional<ForgingPattern>> PATTERNS = new ConcurrentHashMap<>();
    private final int shape;
    private final int mirroredShape;
    private final int[] axeOrientations;
    private final String model;

    private ForgingPattern(boolean[] required, ResourceLocation model) {
        this.model = model.toString();
        int mask = 0;
        for (int slot = 0; slot < required.length; slot++) if (required[slot]) mask |= 1 << slot;
        shape = normalize(mask);
        int mirrored = 0;
        String[] path = model.getPath().split("/");
        boolean polearmPattern = DaggerStyle.isSpear(path[1]) || (path[1].equals("mace") || path[1].equals("two_handed_mace"));
        if (polearmPattern || this.model.startsWith("blacksmith:blueprints/long_sword/pommel/")
                || this.model.startsWith("blacksmith:blueprints/great_sword/pommel/")
                || this.model.startsWith("blacksmith:blueprints/ultra_great_sword/guard/")) {
            for (int slot = 0; slot < required.length; slot++) {
                if (required[slot]) {
                    int row = slot / ForgingGrid.COLUMNS;
                    int column = ForgingGrid.COLUMNS - 1 - slot % ForgingGrid.COLUMNS;
                    mirrored |= 1 << (row * ForgingGrid.COLUMNS + column);
                }
            }
        }
        mirroredShape = normalize(mirrored);
        axeOrientations = ("axe".equals(path[1]) || "two_handed_axe".equals(path[1])) && "head".equals(path[2])
                ? orientations(mask) : new int[0];
    }

    static Optional<ForgingPattern> forBlueprint(ItemStack blueprint) {
        if (blueprint.isEmpty()) return Optional.empty();
        var data = blueprint.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        var model = ResourceLocation.tryParse(data.getString("Model"));
        if (model == null || !model.getNamespace().equals(BlacksmithMod.MODID)
                || !BlueprintMenu.isDraftablePath(model.getPath())) return Optional.empty();
        if (CustomBlueprints.isCustom(model.getPath())) {
            String template = CustomBlueprints.template(model.getPath());
            if (template == null) return Optional.empty();
            model = model.withPath(template);
        }
        return PATTERNS.computeIfAbsent(model, ForgingPattern::load);
    }

    private static Optional<ForgingPattern> load(ResourceLocation model) {
        var mod = ModList.get().getModFileById(BlacksmithMod.MODID).getFile();
        var path = mod.findResource("data", BlacksmithMod.MODID, "forging_patterns",
                DaggerStyle.numberedAxeBlueprint(model.getPath()).substring("blueprints/".length()) + ".json");
        if (!Files.isRegularFile(path)) return Optional.empty();
        try (var reader = Files.newBufferedReader(path)) {
            var pattern = GSON.fromJson(reader, String[].class);
            if (pattern == null || pattern.length != ForgingGrid.ROWS) return Optional.empty();
            boolean[] required = new boolean[ForgingGrid.SIZE];
            boolean hasIngot = false;
            for (int row = 0; row < pattern.length; row++) {
                if (pattern[row] == null || !pattern[row].matches("[.#]{" + ForgingGrid.COLUMNS + "}")) {
                    return Optional.empty();
                }
                for (int column = 0; column < ForgingGrid.COLUMNS; column++) {
                    boolean ingot = pattern[row].charAt(column) == '#';
                    required[row * ForgingGrid.COLUMNS + column] = ingot;
                    hasIngot |= ingot;
                }
            }
            return hasIngot ? Optional.of(new ForgingPattern(required, model)) : Optional.empty();
        } catch (IOException | JsonParseException ignored) {
            return Optional.empty();
        }
    }

    static int normalize(int mask) {
        if (mask == 0) return 0;
        int columns = (1 << ForgingGrid.COLUMNS) - 1;
        while ((mask & columns) == 0) mask >>>= ForgingGrid.COLUMNS;
        int firstColumn = 0;
        for (int row = 0; row < ForgingGrid.ROWS; row++) {
            firstColumn |= 1 << (row * ForgingGrid.COLUMNS);
        }
        while ((mask & firstColumn) == 0) mask >>>= 1;
        return mask;
    }

    private static int[] orientations(int mask) {
        int size = ForgingGrid.COLUMNS;
        int[] result = new int[8];
        for (int rotation = 0; rotation < 4; rotation++) {
            int rotated = 0;
            int mirrored = 0;
            for (int slot = 0; slot < ForgingGrid.SIZE; slot++) {
                if ((mask & (1 << slot)) == 0) continue;
                int row = slot / size;
                int column = slot % size;
                rotated |= 1 << (column * size + size - 1 - row);
                mirrored |= 1 << (row * size + size - 1 - column);
            }
            result[2 * rotation] = normalize(mask);
            result[2 * rotation + 1] = normalize(mirrored);
            mask = rotated;
        }
        return result;
    }

    int shape() { return shape; }

    private boolean matches(int occupied) {
        int actualShape = normalize(occupied);
        if (actualShape == shape || (mirroredShape != 0 && actualShape == mirroredShape)) return true;
        for (int orientation : axeOrientations) {
            if (actualShape == orientation) return true;
        }
        return false;
    }

    Status status(IntFunction<ItemStack> slots, long now) {
        boolean tooCold = false;
        boolean tooHot = false;
        int occupied = 0;
        for (int slot = 0; slot < ForgingGrid.SIZE; slot++) {
            ItemStack stack = slots.apply(slot);
            if (stack.isEmpty()) continue;
            boolean billet = ForgingGrid.isBillet(stack);
            if (billet) {
                int cells = ForgingGrid.billetCells(stack, slot);
                if (occupied != 0 || !matches(cells)
                        || !model.equals(ForgingAnvilEntity.billetProgress(stack).getString("Model"))) {
                    return Status.PATTERN_MISMATCH;
                }
                for (int other = slot + 1; other < ForgingGrid.SIZE; other++) {
                    if (!slots.apply(other).isEmpty()) return Status.PATTERN_MISMATCH;
                }
                occupied = cells;
            } else {
                occupied |= 1 << slot;
            }
            ForgeHeat.Range range = billet ? ForgeHeat.range(stack) : ForgeHeat.ingotRange(stack);
            if (range == null) return Status.PATTERN_MISMATCH;
            int temperature = ForgeHeat.temperature(stack, now);
            tooCold |= temperature < range.minimum();
            tooHot |= temperature > range.maximum();
        }
        if (!matches(occupied)) return Status.PATTERN_MISMATCH;
        if (tooCold && tooHot) return Status.MIXED_TEMPERATURE;
        if (tooCold) return Status.TOO_COLD;
        return tooHot ? Status.TOO_HOT : Status.READY;
    }

    enum Status {
        PATTERN_MISMATCH, TOO_COLD, TOO_HOT, MIXED_TEMPERATURE, READY;

        Component label() {
            return Component.translatable("gui.blacksmith.forging." + name().toLowerCase(java.util.Locale.ROOT));
        }
    }
}
