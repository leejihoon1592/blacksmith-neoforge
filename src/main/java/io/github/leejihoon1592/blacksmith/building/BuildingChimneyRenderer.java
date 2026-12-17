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
        // Map the entire opening to one gradient, excluding the cover rim.
        int size = square == null ? 1 : square.size();
        int tileX = square == null ? 0 : square.x();
        int tileZ = square == null ? 0 : square.z();
        float inset = 3 / 16F;
        float scale = (1 - 2 * inset) / (size - 2 * inset);
        for (int i = 0; i < 4; i++) {
            boolean right = top ? i >= 2 : i < 2;
            boolean bottom = i == 1 || i == 2;
            float x = right ? (tileX == size - 1 ? 1 - inset : 1) : (tileX == 0 ? inset : 0);
            float z = bottom ? (tileZ == size - 1 ? 1 - inset : 1) : (tileZ == 0 ? inset : 0);
            float u = inset + (tileX + x - inset) * scale;
            float v = inset + (tileZ + z - inset) * scale;
            opening.addVertex(pose, x, top ? 1.001F : -0.001F, z)
                    .setColor(-1).setUv(u, v)
                    .setOverlay(overlay).setLight(light).setNormal(pose, 0, top ? 1 : -1, 0);
        }
    }
}
