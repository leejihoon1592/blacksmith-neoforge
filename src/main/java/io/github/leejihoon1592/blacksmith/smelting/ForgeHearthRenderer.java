package io.github.leejihoon1592.blacksmith.smelting;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
public final class ForgeHearthRenderer implements BlockEntityRenderer<ForgeHearthEntity> {
    private final ItemRenderer items;

    private ForgeHearthRenderer(ItemRenderer items) {
        this.items = items;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SmeltingBlocks.FORGE_HEARTH_ENTITY.get(),
                context -> new ForgeHearthRenderer(context.getItemRenderer()));
    }

    @Override
    public void render(ForgeHearthEntity hearth, float partialTick, PoseStack poses,
                       MultiBufferSource buffers, int light, int overlay) {
        var level = hearth.getLevel();
        if (level == null) return;
        var grid = buffers.getBuffer(RenderType.debugQuads());
        float start = 1F / 16;
        float end = 15F / 16;
        for (int i = 1; i < ForgingGrid.COLUMNS; i++) {
            float x = start + (end - start) * i / ForgingGrid.COLUMNS;
            gridLine(poses, grid, x - .002F, start, x + .002F, end);
        }
        for (int i = 1; i < ForgingGrid.ROWS; i++) {
            float z = start + (end - start) * i / ForgingGrid.ROWS;
            gridLine(poses, grid, start, z - .002F, end, z + .002F);
        }
        for (int i = 0; i < ForgeHearthEntity.WORK_SLOTS; i++) {
            ItemStack stack = hearth.contents.getItem(i);
            if (stack.isEmpty()) continue;
            var cell = ForgingGrid.center(i, 7.65 / 16);
            poses.pushPose();
            double x = (1 + 14 * cell.x) / 16;
            double z = (1 + 14 * cell.z) / 16;
            if (ForgingGrid.isBillet(stack)) {
                var bounds = ForgingGrid.billetBounds(stack, i);
                poses.translate((1 + 14 * bounds.x()) / 16, 7.5 / 16, (1 + 14 * bounds.z()) / 16);
                poses.mulPose(Axis.YP.rotationDegrees(90));
                poses.scale(0.27F * bounds.depth(), 0.30F, 0.1525F * bounds.width());
            } else {
                poses.translate(x, cell.y, z);
                poses.mulPose(Axis.XP.rotationDegrees(-90));
                poses.scale(0.17F, 0.17F, 0.17F);
            }
            renderWorkpiece(items, stack, ItemDisplayContext.FIXED, poses, buffers, level, light, overlay);
            poses.popPose();
        }
    }

    private static void gridLine(PoseStack poses, com.mojang.blaze3d.vertex.VertexConsumer grid,
                                 float x1, float z1, float x2, float z2) {
        float y = 7.025F / 16;
        int color = 0xb827211c;
        grid.addVertex(poses.last(), x1, y, z1).setColor(color);
        grid.addVertex(poses.last(), x1, y, z2).setColor(color);
        grid.addVertex(poses.last(), x2, y, z2).setColor(color);
        grid.addVertex(poses.last(), x2, y, z1).setColor(color);
    }

    public static void renderWorkpiece(ItemRenderer renderer, ItemStack stack, ItemDisplayContext context,
                                       PoseStack poses, MultiBufferSource buffers, Level level, int light, int overlay) {
        ForgeHeat.Range range = ForgeHeat.range(stack);
        int glow = range == null || level == null ? 0
                : ForgeHeat.glow(ForgeHeat.temperature(stack, level.getGameTime()), range);
        if (glow == 0 || !ForgeHeatRenderType.isReady()) {
            renderer.renderStatic(stack, context, light, overlay, poses, buffers, level, 0);
            return;
        }
        // The heat shader reads ARGB from the two 16-bit overlay coordinates.
        renderer.renderStatic(stack, context, light, glow, poses,
                type -> buffers.getBuffer(type.format() == ForgeHeatRenderType.WORKPIECE.format()
                        ? ForgeHeatRenderType.WORKPIECE : type), level, 0);
    }
}
