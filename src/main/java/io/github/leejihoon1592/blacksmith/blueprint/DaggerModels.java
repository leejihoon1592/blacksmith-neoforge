package io.github.leejihoon1592.blacksmith.blueprint;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
public final class DaggerModels {
    private static final List<String> PART_ITEMS =
            List.of("forged_dagger_blade", "dagger_guard", "dagger_grip", "dagger_pommel");
    private static final List<String> SHORT_SWORD_PART_ITEMS =
            List.of("short_sword_blade", "short_sword_guard", "short_sword_grip", "short_sword_pommel");

    private static final List<String> LONG_SWORD_PART_ITEMS =
            List.of("long_sword_blade", "long_sword_guard", "long_sword_grip", "long_sword_pommel");
    private static final List<String> GREAT_SWORD_PART_ITEMS =
            List.of("great_sword_blade", "great_sword_guard", "great_sword_grip", "great_sword_pommel");
    private static final List<String> ULTRA_GREAT_SWORD_PART_ITEMS =
            List.of("ultra_great_sword_blade", "ultra_great_sword_guard", "ultra_great_sword_grip", "ultra_great_sword_pommel");

    private DaggerModels() {}

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        for (DaggerStyle style : DaggerStyle.values()) {
            if (style.category().equals("axe")) continue;
            if (hasFirstPersonBlade(style)) {
                event.register(model("dagger_assembled", style, "blade_first_person"));
            }
            for (String part : DaggerStyle.PART_NAMES) {
                if ((style.category().equals("mace") || style.category().equals("two_handed_mace")) && !part.equals("blade")) continue;
                if (DaggerStyle.isSpear(style.category()) && !spearHasVariant(style, part)) continue;
                event.register(model("dagger_assembled", style, part));
                if (style != DaggerStyle.CLASSIC && spearPreviewStyle(style) == style) {
                    event.register(model("dagger_parts", style, part));
                }
            }
        }
    }

    @SubscribeEvent
    public static void bakeModels(ModelEvent.ModifyBakingResult event) {
        var models = event.getModels();
        for (int i = 0; i < PART_ITEMS.size(); i++) {
            String part = DaggerStyle.PART_NAMES.get(i);
            var itemIds = new ArrayList<>(List.of(PART_ITEMS.get(i), SHORT_SWORD_PART_ITEMS.get(i),
                    LONG_SWORD_PART_ITEMS.get(i), GREAT_SWORD_PART_ITEMS.get(i), ULTRA_GREAT_SWORD_PART_ITEMS.get(i)));
            if (part.equals("blade")) itemIds.addAll(List.of("mace_head", "two_handed_mace_head", "axe_head"));
            if (!part.equals("guard")) {
                itemIds.add("short_spear_" + part);
                itemIds.add("long_spear_" + part);
            }
            for (String item : itemIds) {
                models.computeIfPresent(ModelResourceLocation.inventory(id(item)), (key, base) ->
                        new OverrideModel(base, stack ->
                                resolvePart(models, stack, false,
                                        models.getOrDefault(model("dagger_parts", spearPreviewStyle(DaggerStyle.of(stack)), part), base))));
            }
        }
        for (String item : List.of("classic_dagger", "short_sword", "long_sword", "great_sword", "ultra_great_sword", "short_spear", "long_spear", "mace", "two_handed_mace", "one_handed_axe", "two_handed_axe")) {
            models.computeIfPresent(ModelResourceLocation.inventory(id(item)), (key, base) -> new OverrideModel(base, stack -> {
                var contents = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
                var parts = contents.stream().toList();
                if (parts.size() != DaggerStyle.PART_NAMES.size()
                        || parts.stream().allMatch(part -> DaggerStyle.of(part) == DaggerStyle.CLASSIC
                                && CustomBlueprints.model(part, true) == null)) return base;
                var pieces = new ArrayList<BakedModel>(parts.size());
                boolean axe = item.equals("one_handed_axe");
                boolean heavyMace = item.equals("two_handed_mace");
                boolean heavyAxe = item.equals("two_handed_axe");
                boolean twoShafts = (item.equals("long_spear") || heavyMace || heavyAxe) && !parts.get(1).isEmpty();
                for (int i = 0; i < parts.size(); i++) {
                    if (i == 1 && (DaggerStyle.isSpear(item) || item.equals("mace") || axe) && parts.get(i).isEmpty()) continue;
                    boolean shaft = twoShafts && (i == 1 || i == 2);
                    String part = shaft ? "grip" : DaggerStyle.PART_NAMES.get(i);
                    var piece = resolvePart(models, parts.get(i), true,
                            models.get(model("dagger_assembled", DaggerStyle.of(parts.get(i)), part)));
                    if (piece == null) return base;
                    if ((axe || heavyAxe) && i == 0) {
                        piece = transformFitting(piece, i, heavyAxe ? 1.18F : 1,
                                heavyAxe ? 1.42F : 1.02F, heavyAxe ? 1.18F : 1);
                    } else if ((heavyMace || heavyAxe) && i != 0) {
                        piece = fitHeavyMaceFitting(piece, i, DaggerStyle.partCategory(parts.get(i)).equals("long_spear"));
                    } else if (DaggerStyle.isSpear(item) || ((item.equals("mace") || axe) && i != 0)) {
                        boolean sourceLong = DaggerStyle.partCategory(parts.get(i)).equals("long_spear");
                        boolean targetLong = item.equals("long_spear");
                        if (targetLong || sourceLong || i != 0) {
                            piece = fitSpearPart(piece, i, sourceLong, targetLong, twoShafts);
                        }
                    }
                    pieces.add(piece);
                }
                var bladeStyle = DaggerStyle.of(parts.getFirst());
                var firstPersonBlade = CustomBlueprints.model(parts.getFirst(), true) == null
                        && hasFirstPersonBlade(bladeStyle) && item.equals(bladeStyle.category())
                        ? models.get(model("dagger_assembled", bladeStyle, "blade_first_person"))
                        : null;
                return new AssembledModel(base, pieces, bladeStyle, firstPersonBlade);
            }));
        }
    }

    private static BakedModel fitHeavyMaceFitting(BakedModel model, int slot, boolean sourceLong) {
        float sourceBottom = sourceLong ? -0.045F : 0.245F;
        float shaftBottom = -0.04F;
        float halfLength = 0.78F;
        if (slot == 3) {
            return transformFitting(model, slot, 1, shaftBottom - sourceBottom, 1.2F);
        }
        float scale = halfLength / (sourceLong ? 1.45F : 0.87F);
        float start = slot == 1 ? shaftBottom + halfLength : shaftBottom;
        float seam = slot == 1 ? sourceBottom : sourceBottom + (sourceLong ? 1.45F : 0.87F);
        return transformFitting(model, slot, scale, start - sourceBottom * scale, 1.2F, seam);
    }

    private static BakedModel fitSpearPart(BakedModel model, int slot, boolean sourceLong,
                                          boolean targetLong, boolean twoShafts) {
        float sourceBottom = sourceLong ? -0.045F : 0.245F;
        float targetBottom = targetLong ? -0.045F : 0.245F;
        float rearExtension = targetLong ? 0.65F : 0.24F;
        float frontExtension = targetLong ? 1.20F : 0;
        float scale = 1;
        float offset;
        if (slot == 1 || slot == 2) {
            float length = targetLong && twoShafts
                    ? 0.725F + (slot == 1 ? frontExtension : rearExtension)
                    : (targetLong ? 1.45F : 0.87F) + frontExtension + rearExtension;
            scale = length / (sourceLong ? 1.45F : 0.87F);
            float start = slot == 1 ? 0.68F : targetBottom - rearExtension;
            offset = start - sourceBottom * scale;
        } else {
            offset = slot == 0 ? sourceBottom - targetBottom + frontExtension
                    : targetBottom - sourceBottom - rearExtension;
        }
        return transformFitting(model, slot, scale, offset, 1);
    }

    private static BakedModel transformFitting(BakedModel model, int slot, float lengthScale,
                                               float offset, float widthScale) {
        return transformFitting(model, slot, lengthScale, offset, widthScale, Float.NaN);
    }

    private static BakedModel transformFitting(BakedModel model, int slot, float lengthScale,
                                               float offset, float widthScale, float hiddenCap) {
        int tint = switch (slot) { case 1 -> 2; case 2 -> 1; default -> -1; };
        var quads = model.getQuads(null, null, RandomSource.create(0)).stream()
                .filter(quad -> !isCapAt(quad, hiddenCap)).map(quad -> {
            int[] vertices = quad.getVertices().clone();
            int stride = vertices.length / 4;
            for (int i = 0; i < vertices.length; i += stride) {
                if (widthScale != 1) {
                    vertices[i] = Float.floatToRawIntBits(0.5F + (Float.intBitsToFloat(vertices[i]) - 0.5F) * widthScale);
                    vertices[i + 2] = Float.floatToRawIntBits(0.5F + (Float.intBitsToFloat(vertices[i + 2]) - 0.5F) * widthScale);
                }
                vertices[i + 1] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[i + 1]) * lengthScale + offset);
            }
            return new BakedQuad(vertices, tint < 0 ? quad.getTintIndex() : tint, quad.getDirection(), quad.getSprite(), quad.isShade(),
                    quad.hasAmbientOcclusion());
        }).toList();
        return new BakedModelWrapper<>(model) {
            @Override
            public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
                return side == null ? quads : List.of();
            }

            @Override
            public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random,
                                           ModelData data, RenderType renderType) {
                return getQuads(state, side, random);
            }
        };
    }

    private static boolean isCapAt(BakedQuad quad, float height) {
        if (Float.isNaN(height)) return false;
        int[] vertices = quad.getVertices();
        int stride = vertices.length / 4;
        for (int i = 1; i < vertices.length; i += stride) {
            if (Math.abs(Float.intBitsToFloat(vertices[i]) - height) > 0.00001F) return false;
        }
        return true;
    }

    private static BakedModel resolvePart(java.util.Map<ModelResourceLocation, BakedModel> models,
                                          ItemStack stack, boolean assembled, BakedModel fallback) {
        var style = DaggerStyle.of(stack);
        if (style.category().equals("axe")) {
            return models.getOrDefault(ModelResourceLocation.standalone(
                    id("blueprints/axe/head/" + style.id.substring(4))), fallback);
        }
        var custom = CustomBlueprints.model(stack, assembled);
        return custom == null ? fallback : models.getOrDefault(ModelResourceLocation.standalone(custom), fallback);
    }

    private static DaggerStyle spearPreviewStyle(DaggerStyle style) {
        if (!style.slashingSpearBlade || !style.category().equals("short_spear")) return style;
        return DaggerStyle.valueOf(style.name().replace("SHORT_SPEAR_", "LONG_SPEAR_"));
    }

    private static boolean spearHasVariant(DaggerStyle style, String part) {
        return switch (part) {
            case "blade" -> true;
            case "grip" -> style.id.endsWith("_01");
            case "pommel" -> !style.slashingSpearBlade && !style.id.endsWith("_05");
            default -> false;
        };
    }

    private static boolean hasFirstPersonBlade(DaggerStyle style) {
        return switch (style.category()) {
            case "long_sword", "great_sword", "ultra_great_sword" -> true;
            default -> false;
        };
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(BlacksmithMod.MODID, path);
    }

    private static ModelResourceLocation model(String directory, DaggerStyle style, String part) {
        return ModelResourceLocation.standalone(id("item/" + directory + "/" + style.id + "/" + part));
    }

    private static final class OverrideModel extends BakedModelWrapper<BakedModel> {
        private final ItemOverrides overrides;

        OverrideModel(BakedModel base, java.util.function.Function<ItemStack, BakedModel> resolveModel) {
            super(base);
            overrides = new ItemOverrides() {
                @Override
                public BakedModel resolve(BakedModel model, ItemStack stack, ClientLevel level,
                                          LivingEntity entity, int seed) {
                    return resolveModel.apply(stack);
                }
            };
        }

        @Override public ItemOverrides getOverrides() { return overrides; }
    }

    private static final class AssembledModel extends BakedModelWrapper<BakedModel> {
        private final List<BakedModel> pieces;
        private final DaggerStyle bladeStyle;
        private final BakedModel firstPersonBlade;

        AssembledModel(BakedModel base, List<BakedModel> pieces, DaggerStyle bladeStyle, BakedModel firstPersonBlade) {
            super(base);
            this.pieces = List.copyOf(pieces);
            this.bladeStyle = bladeStyle;
            this.firstPersonBlade = firstPersonBlade;
        }

        @Override
        public BakedModel applyTransform(ItemDisplayContext context, PoseStack poses, boolean leftHand) {
            originalModel.applyTransform(context, poses, leftHand);
            if (bladeStyle == DaggerStyle.PAEDO
                    && (context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                        || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND)) {
                // The grip center is y=0.23 in the uncentered mesh.
                poses.translate(0, -0.27, 0);
                poses.mulPose(Axis.ZP.rotationDegrees(leftHand ? -10 : 10));
                poses.translate(0, 0.27, 0);
            }
            if (firstPersonBlade != null && (context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                    || context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND)) {
                var firstPersonPieces = new ArrayList<>(pieces);
                firstPersonPieces.set(0, firstPersonBlade);
                return new AssembledModel(originalModel, firstPersonPieces, bladeStyle, null);
            }
            return this;
        }

        @Override
        public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
            return pieces;
        }
    }
}
