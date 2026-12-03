package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
public final class BlueprintModels {
    private static final String DIRECTORY = "models/blueprints";
    private static volatile List<Entry> entries = List.of();

    private BlueprintModels() {}

    public record Entry(String category, String part, String variant, ModelResourceLocation model,
                        ResourceLocation previewTexture) {}

    public static List<Entry> entries() {
        return entries;
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        var resources = Minecraft.getInstance().getResourceManager();
        var discovered = resources.listResources(DIRECTORY, id ->
                        id.getNamespace().equals(BlacksmithMod.MODID) && id.getPath().endsWith(".json"))
                .keySet().stream()
                .map(BlueprintModels::entryFor)
                .filter(java.util.Objects::nonNull)
                .sorted(Comparator.comparing(Entry::category).thenComparing(Entry::part).thenComparing(Entry::variant))
                .toList();
        for (Entry entry : discovered) {
            event.register(entry.model());
            if (CustomBlueprints.isCustom(entry.variant())) {
                var id = entry.model().id();
                event.register(ModelResourceLocation.standalone(
                        id.withPath("item/custom_assembled/" + id.getPath().substring("blueprints/".length()))));
            }
        }
        var duplicatePreviews = resources.getResource(ResourceLocation.fromNamespaceAndPath(
                BlacksmithMod.MODID, "blueprints/duplicate_previews.txt"));
        if (duplicatePreviews.isPresent()) {
            try (var reader = duplicatePreviews.get().openAsReader()) {
                var hidden = new java.util.HashSet<>(reader.lines().toList());
                entries = discovered.stream()
                        .filter(entry -> !hidden.contains(entry.category() + "/" + entry.part() + "/" + entry.variant()))
                        .toList();
                return;
            } catch (IOException | java.io.UncheckedIOException e) {
                com.mojang.logging.LogUtils.getLogger().warn("Could not read duplicate blueprint previews", e);
            }
        }
        entries = discovered;
    }

    private static Entry entryFor(ResourceLocation file) {
        String path = file.getPath();
        String relative = path.substring(DIRECTORY.length() + 1, path.length() - ".json".length());
        String modelPath = "blueprints/" + relative;
        if (!BlueprintMenu.isDraftablePath(modelPath)) return null;
        String[] segments = relative.split("/");
        var model = ModelResourceLocation.standalone(file.withPath(modelPath));
        var preview = file.withPath("textures/gui/blueprints/" + relative + ".png");
        return new Entry(segments[0], segments[1], segments[2], model, preview);
    }
}
