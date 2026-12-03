package io.github.leejihoon1592.blacksmith.blueprint;

import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

@EventBusSubscriber(modid = BlacksmithMod.MODID)
final class CustomBlueprints {
    private static final List<String> CATEGORIES =
            List.of("dagger", "short_sword", "long_sword", "great_sword", "ultra_great_sword", "short_spear", "long_spear");
    private static final String PREFIX = "custom_";
    private static final String MODEL_TAG = "BlacksmithCustomPart";
    private static final Path INPUT = FMLPaths.CONFIGDIR.get().resolve("blacksmith/custom");
    private static Map<String, String> templates;
    private static Path packRoot;

    private CustomBlueprints() {}

    @SubscribeEvent
    static void addPack(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) return;
        load();
        if (packRoot == null || templates.isEmpty()) return;
        event.addRepositorySource(output -> {
            var info = new PackLocationInfo("blacksmith_custom_parts", Component.literal("Blacksmith Custom Parts"),
                    PackSource.BUILT_IN, Optional.empty());
            var pack = Pack.readMetaAndCreate(info, new PathPackResources.PathResourcesSupplier(packRoot),
                    PackType.CLIENT_RESOURCES, new PackSelectionConfig(true, Pack.Position.TOP, true));
            if (pack != null) output.accept(pack);
        });
    }

    @SubscribeEvent
    static void serverStarting(ServerStartingEvent event) {
        load();
    }

    static boolean isCustom(String model) {
        return model.substring(model.lastIndexOf('/') + 1).startsWith(PREFIX);
    }

    static String template(String path) {
        load();
        return templates.get(path);
    }

    static ResourceLocation model(ItemStack stack, boolean assembled) {
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        var id = ResourceLocation.tryParse(data.getString(MODEL_TAG));
        if (id == null || !id.getNamespace().equals(BlacksmithMod.MODID)
                || !BlueprintMenu.isDraftablePath(id.getPath()) || !isCustom(id.getPath())) return null;
        return assembled ? id.withPath("item/custom_assembled/" + id.getPath().substring("blueprints/".length())) : id;
    }

    static void apply(ItemStack stack, String model) {
        if (isCustom(model)) CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(MODEL_TAG, model));
    }

    private static synchronized void load() {
        if (templates != null) return;
        var found = new HashMap<String, String>();
        try {
            var temp = Files.createTempDirectory("blacksmith-parts-");
            temp.toFile().deleteOnExit();
            int format = SharedConstants.getCurrentVersion().getPackVersion(PackType.CLIENT_RESOURCES);
            write(temp.resolve("pack.mcmeta"), "{\"pack\":{\"pack_format\":" + format
                    + ",\"description\":\"Blacksmith custom parts\"}}");
            for (String category : CATEGORIES) {
                for (String part : DaggerStyle.PART_NAMES) {
                    if (DaggerStyle.isSpear(category) && part.equals("guard")) continue;
                    Path folder = INPUT.resolve(category).resolve(part);
                    Files.createDirectories(folder);
                    try (var files = Files.list(folder)) {
                        for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                            String name = file.getFileName().toString();
                            if (!name.matches("[a-z0-9_-]{1,100}\\.obj")) continue;
                            String variant = PREFIX + name.substring(0, name.length() - 4);
                            try {
                                String style = category.equals("dagger") ? "dirk" : category + "_01";
                                String template = "blueprints/" + category + "/" + part + "/" + style;
                                writeModels(temp, file, template, style, part, variant);
                                found.put("blueprints/" + category + "/" + part + "/" + variant, template);
                            } catch (IOException | RuntimeException e) {
                                LogUtils.getLogger().warn("Could not load Blacksmith OBJ {}", file, e);
                            }
                        }
                    }
                }
            }
            packRoot = temp;
        } catch (IOException e) {
            LogUtils.getLogger().warn("Could not load Blacksmith custom parts", e);
        }
        templates = Map.copyOf(found);
    }

    private static void writeModels(Path pack, Path input, String template, String style, String part, String variant)
            throws IOException {
        if (Files.size(input) > 2_000_000) throw new IOException("OBJ exceeds 2 MB");
        var mod = ModList.get().getModFileById(BlacksmithMod.MODID).getFile();
        String assembledTemplate = "item/dagger_assembled/" + style + "/" + part;
        String standaloneTemplate = "item/dagger_parts/" + style + "/" + part;
        String model = template.substring(0, template.lastIndexOf('/') + 1) + variant;
        String assembled = "item/custom_assembled/" + model.substring("blueprints/".length());
        var mesh = Mesh.read(input);
        var localBounds = Mesh.read(mod.findResource("assets", BlacksmithMod.MODID, "models", template + ".obj"));
        var assemblyBounds = Mesh.read(mod.findResource("assets", BlacksmithMod.MODID, "models", assembledTemplate + ".obj"));
        Path root = pack.resolve("assets/blacksmith/models");
        String material = "newmtl blacksmith_metal\nKd 1 1 1\nmap_Kd minecraft:block/iron_block\nneoforge_TintIndex ";
        for (String id : List.of(model, assembled)) {
            var json = JsonParser.parseString(Files.readString(mod.findResource("assets", BlacksmithMod.MODID,
                    "models", (id.equals(model) ? standaloneTemplate : assembledTemplate) + ".json"))).getAsJsonObject();
            json.addProperty("model", "blacksmith:models/" + id + ".obj");
            json.remove("mtl_override");
            int tint = 0;
            if (id.equals(assembled) && DaggerStyle.isSpear(template.split("/")[1])) {
                tint = part.equals("grip") ? 1 : part.equals("pommel") ? 3 : 0;
            }
            write(root.resolve(id + ".mtl"), material + tint + "\n");
            write(root.resolve(id + ".obj"), mesh.fit(id.substring(id.lastIndexOf('/') + 1),
                    id.equals(model) ? localBounds : assemblyBounds, part));
            write(root.resolve(id + ".json"), json.toString());
        }
    }

    private static void write(Path path, String value) throws IOException {
        var missing = new ArrayList<Path>();
        for (Path parent = path.getParent(); !Files.exists(parent); parent = parent.getParent()) {
            missing.add(parent);
        }
        Files.createDirectories(path.getParent());
        for (Path parent : missing.reversed()) parent.toFile().deleteOnExit();
        Files.writeString(path, value);
        path.toFile().deleteOnExit();
    }

    private record Mesh(List<double[]> vertices, List<String> faces, double[] min, double[] max) {
        static Mesh read(Path file) throws IOException {
            var vertices = new ArrayList<double[]>();
            var faces = new ArrayList<String>();
            double[] min = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY};
            double[] max = {Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
            for (String line : Files.readAllLines(file)) {
                String[] fields = line.split("#", 2)[0].strip().split("\\s+");
                if (fields[0].equals("v") && fields.length >= 4) {
                    double[] point = new double[3];
                    for (int axis = 0; axis < 3; axis++) {
                        point[axis] = Double.parseDouble(fields[axis + 1]);
                        if (!Double.isFinite(point[axis])) throw new IOException("Invalid vertex");
                        min[axis] = Math.min(min[axis], point[axis]);
                        max[axis] = Math.max(max[axis], point[axis]);
                    }
                    vertices.add(point);
                } else if (fields[0].equals("f") && fields.length >= 4) {
                    var indices = new ArrayList<Integer>();
                    for (int i = 1; i < fields.length; i++) {
                        int index = Integer.parseInt(fields[i].split("/", 2)[0]);
                        indices.add(index < 0 ? vertices.size() + index + 1 : index);
                    }
                    for (int i = 1; i < indices.size() - 1; i++) {
                        faces.add("f " + indices.getFirst() + " " + indices.get(i) + " " + indices.get(i + 1));
                    }
                }
            }
            if (vertices.isEmpty() || faces.isEmpty()) throw new IOException("OBJ has no mesh");
            for (String face : faces) for (String index : face.substring(2).split(" ")) {
                int number = Integer.parseInt(index);
                if (number < 1 || number > vertices.size()) throw new IOException("Invalid face index");
            }
            return new Mesh(vertices, faces, min, max);
        }

        String fit(String materialName, Mesh target, String part) throws IOException {
            int primary = part.equals("guard") ? 0 : 1;
            int longest = 0;
            for (int axis = 1; axis < 3; axis++) {
                if (max[axis] - min[axis] > max[longest] - min[longest]) longest = axis;
            }
            if (part.equals("pommel")) primary = longest;
            double length = max[longest] - min[longest];
            double targetLength = target.max[primary] - target.min[primary];
            if (part.equals("pommel")) {
                for (int axis = 0; axis < 3; axis++) {
                    targetLength = Math.max(targetLength, target.max[axis] - target.min[axis]);
                }
            }
            double scale = targetLength / length;
            if (!Double.isFinite(scale) || scale <= 0) throw new IOException("OBJ has invalid bounds");
            var result = new StringBuilder("mtllib ").append(materialName).append(".mtl\n");
            for (double[] vertex : vertices) {
                result.append("v");
                for (int axis = 0; axis < 3; axis++) {
                    int from = axis == primary ? longest : axis == longest ? primary : axis;
                    double centered = vertex[from] - (max[from] + min[from]) * 0.5;
                    if (longest != primary && axis == longest) centered = -centered;
                    result.append(' ').append(centered * scale + (target.max[axis] + target.min[axis]) * 0.5);
                }
                result.append('\n');
            }
            result.append("usemtl blacksmith_metal\n");
            faces.forEach(face -> result.append(face).append('\n'));
            return result.toString();
        }
    }
}
