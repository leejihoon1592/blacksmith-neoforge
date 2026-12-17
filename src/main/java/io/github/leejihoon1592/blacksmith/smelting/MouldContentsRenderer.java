package io.github.leejihoon1592.blacksmith.smelting;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;



@EventBusSubscriber(modid = "blacksmith", value = Dist.CLIENT)
public final class MouldContentsRenderer implements BlockEntityRenderer<PlacedMouldEntity> {
    private static final ResourceLocation SURFACE = ResourceLocation.fromNamespaceAndPath(
            "blacksmith", "textures/block/cast_metal_surface.png");
    private static final int YELLOW = 0xFFE469;
    private static final int ORANGE = 0xFF8A24;
    private static final int RED = 0xE63226;
    private static final float SURFACE_HEIGHT = 0.187F;
    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SmeltingBlocks.PLACED_MOULD_ENTITY.get(), context -> new MouldContentsRenderer());
    }

    @Override
    public void render(PlacedMouldEntity mould, float partialTick, PoseStack poses,
                       MultiBufferSource buffers, int light, int overlay) {
        if (mould.volume() <= 0 || PlacedMouldBlock.capacity(mould.getBlockState()) != MetalVolume.INGOT) return;

        float progress = mould.coolingProgress(partialTick);
        int finalColor = mould.alloy().contains("Color") ? mould.alloy().getInt("Color") : ingotColor(mould.metal());
        int color = 0xFF000000 | coolingColor(progress, finalColor);
        float glow = 1 - progress;
        int surfaceLight = LightTexture.pack(interpolate(LightTexture.block(light), 15, glow),
                interpolate(LightTexture.sky(light), 15, glow));
        VertexConsumer vertices = buffers.getBuffer(RenderType.entitySolid(SURFACE));
        PoseStack.Pose pose = poses.last();
        vertex(vertices, pose, 0.2234F, 0.3900F, 0, 0, color, surfaceLight, overlay);
        vertex(vertices, pose, 0.2234F, 0.6100F, 0, 1, color, surfaceLight, overlay);
        vertex(vertices, pose, 0.7766F, 0.6100F, 1, 1, color, surfaceLight, overlay);
        vertex(vertices, pose, 0.7766F, 0.3900F, 1, 0, color, surfaceLight, overlay);
    }

    public static int ingotColor(String metal) {
        return MetalPalette.color(metal);
    }

    private static int coolingColor(float progress, int finalColor) {
        float segment = progress * 3;
        if (segment < 1) return blend(YELLOW, ORANGE, segment);
        if (segment < 2) return blend(ORANGE, RED, segment - 1);
        return blend(RED, finalColor, segment - 2);
    }

    private static int blend(int start, int end, float amount) {
        int red = interpolate(start >> 16 & 255, end >> 16 & 255, amount);
        int green = interpolate(start >> 8 & 255, end >> 8 & 255, amount);
        int blue = interpolate(start & 255, end & 255, amount);
        return red << 16 | green << 8 | blue;
    }

    private static int interpolate(int start, int end, float amount) {
        return Math.round(start + (end - start) * amount);
    }

    private static void vertex(VertexConsumer vertices, PoseStack.Pose pose, float x, float z,
                               float u, float v, int color, int light, int overlay) {
        vertices.addVertex(pose, x, SURFACE_HEIGHT, z).setColor(color).setUv(u, v)
                .setOverlay(overlay).setLight(light).setNormal(pose, 0, 1, 0);
    }
}
