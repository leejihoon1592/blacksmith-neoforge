package io.github.leejihoon1592.blacksmith.building;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
public final class BuildingChimneyRenderer implements BlockEntityRenderer<BuildingChimneyEntity> {
    private static final ResourceLocation TOP = ResourceLocation.fromNamespaceAndPath(
            BlacksmithMod.MODID, "textures/block/building_chimney_top.png");

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(BuildingChimneyBlock.ENTITY.get(), context -> new BuildingChimneyRenderer());
    }

    @Override
    public void render(BuildingChimneyEntity chimney, float tickDelta, PoseStack poses,
                       MultiBufferSource buffers, int light, int overlay) {
        var cover = chimney.cover();
        var level = chimney.getLevel();
        if (level == null) return;

        // Render one complete model with world lighting, including the uncovered chimney.
        var square = chimney.opening();
        var state = cover != null ? cover : square == null ? chimney.getBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState();
        var renderer = Minecraft.getInstance().getBlockRenderer();
        var model = renderer.getBlockModel(state);
        var pos = chimney.getBlockPos();
        long seed = state.getSeed(pos);
        var random = RandomSource.create(seed);
        var data = model.getModelData(level, pos, state, ModelData.EMPTY);
        for (var layer : model.getRenderTypes(state, random, data)) {
            var target = layer == RenderType.translucent() ? RenderType.translucentMovingBlock() : layer;
            poses.pushPose();
            renderer.getModelRenderer().tesselateBlock(level, model, state, pos, poses, buffers.getBuffer(target),
                    true, random, seed, overlay, data, layer);
            poses.popPose();
        }

        if ((square != null || cover != null) && level.getBlockState(pos.above()).isAir()) {
            drawOpening(square, true, poses, buffers, LevelRenderer.getLightColor(level, pos.above()), overlay);
        }
        var below = level.getBlockState(pos.below());
        if (!below.is(BuildingChimneyBlock.BLOCK.get()) && !below.isSolidRender(level, pos.below())) {
            drawOpening(chimney.bottomOpening(), false, poses, buffers,
                    LevelRenderer.getLightColor(level, pos.below()), overlay);
        }
    }

    private static void drawOpening(BuildingChimneyEntity.Opening square, boolean top, PoseStack poses,
                                    MultiBufferSource buffers, int light, int overlay) {
        var opening = buffers.getBuffer(RenderType.entityCutout(TOP));
        var pose = poses.last();
        // Keep a three-pixel rim on the outside only. Interior tiles use the dark center.
        boolean west = square == null || square.x() == 0;
        boolean east = square == null || square.x() == square.size() - 1;
        boolean north = square == null || square.z() == 0;
        boolean south = square == null || square.z() == square.size() - 1;
        float inset = 3 / 16F;
        float uv = square == null ? inset : 5 / 16F;
        for (int i = 0; i < 4; i++) {
            boolean right = top ? i >= 2 : i < 2;
            boolean bottom = i == 1 || i == 2;
            boolean edgeX = right ? east : west;
            boolean edgeZ = bottom ? south : north;
            float x = edgeX ? inset : 0;
            float z = edgeZ ? inset : 0;
            float u = edgeX ? uv : 0.5F;
            float v = edgeZ ? uv : 0.5F;
            opening.addVertex(pose, right ? 1 - x : x, top ? 1.001F : -0.001F, bottom ? 1 - z : z)
                    .setColor(-1).setUv(right ? 1 - u : u, bottom ? 1 - v : v)
                    .setOverlay(overlay).setLight(light).setNormal(pose, 0, top ? 1 : -1, 0);
        }
    }
}
