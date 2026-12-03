package io.github.leejihoon1592.blacksmith.blueprint;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import io.github.leejihoon1592.blacksmith.smelting.ForgeHearthRenderer;
import io.github.leejihoon1592.blacksmith.smelting.ForgingGrid;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
public final class ForgingAnvilRenderer implements BlockEntityRenderer<ForgingAnvilEntity> {
    private static final float INGOT_SCALE = 0.20F;
    // Visible length of the ingot sprite at INGOT_SCALE.
    private static final float INGOT_LENGTH = 0.18F;
    // Bounds of each OBJ along its longest axis and its thickness axis.
    private static final PartDisplay BLADE = new PartDisplay(0.80F, 0.542F, 0.018F, 2);
    private static final PartDisplay GRIP = new PartDisplay(0.2984F, 0.2232F, 0.035139F, 1);
    private static final PartDisplay GUARD = new PartDisplay(0.178864F, 0.3892F, 0.034368F, 1);
    private static final PartDisplay POMMEL = new PartDisplay(0.0664F, 0.0644F, 0.0292F, 1);
    private static final PartDisplay VARIANT_BLADE = new PartDisplay(0.72F, 0.5F, 0, 2);
    private static final PartDisplay VARIANT_FITTING = new PartDisplay(0.72F, 0.5F, 0, 1);
    private static final PartDisplay ULTRA_GREAT_SWORD_BLADE = new PartDisplay(0.72F, 0.5F, 0, 8);
    private static final PartDisplay ULTRA_GREAT_SWORD_GUARD = new PartDisplay(0.72F, 0.5F, 0, 7);
    private static final PartDisplay ULTRA_GREAT_SWORD_FITTING = new PartDisplay(0.72F, 0.5F, 0, 6);
    private static final PartDisplay GREAT_SWORD_LARGE_PART = new PartDisplay(0.72F, 0.5F, 0, 5);
    private static final PartDisplay GREAT_SWORD_SMALL_PART = new PartDisplay(0.72F, 0.5F, 0, 4);
    private static final PartDisplay LONG_SWORD_BLADE = new PartDisplay(0.72F, 0.5F, 0, 4);
    private static final PartDisplay LONG_SWORD_FITTING = new PartDisplay(0.72F, 0.5F, 0, 3);
    private static final PartDisplay SHORT_SWORD_BLADE = new PartDisplay(0.72F, 0.5F, 0, 3);
    private static final PartDisplay SHORT_SWORD_FITTING = new PartDisplay(0.72F, 0.5F, 0, 2);

    private static final PartDisplay SPEAR_BLADE = new PartDisplay(0.84F, 0.5F, 0.04F, 3);
    private static final PartDisplay SPEAR_POMMEL = new PartDisplay(0.84F, 0.5F, 0.20F, 4);
    private static final PartDisplay SPEAR_SHAFT = new PartDisplay(0.84F, 0.5F, 0.042F, 4);

    private final ItemRenderer items;

    private ForgingAnvilRenderer(ItemRenderer items) {
        this.items = items;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(BlueprintTable.ANVIL_ENTITY.get(),
                context -> new ForgingAnvilRenderer(context.getItemRenderer()));
    }

    @Override
    public AABB getRenderBoundingBox(ForgingAnvilEntity anvil) {
        var pos = anvil.getBlockPos();
        Direction facing = anvil.getBlockState().getValue(ForgingAnvilBlock.FACING);
        return new AABB(pos).expandTowards(facing.getStepX(), 0, facing.getStepZ());
    }

    @Override
    public void render(ForgingAnvilEntity anvil, float partialTick, PoseStack poses,
                       MultiBufferSource buffers, int light, int overlay) {
        var level = anvil.getLevel();
        if (level == null || !ForgingAnvilBlock.isAssembled(level, anvil.getBlockPos())) return;
        Direction facing = anvil.getBlockState().getValue(ForgingAnvilBlock.FACING);
        drawGrid(facing, poses, buffers);
        for (int i = 0; i < ForgingGrid.SIZE; i++) {
            var stack = anvil.workpieces.getItem(i);
            if (stack.isEmpty()) continue;
            if (ForgingGrid.isBillet(stack)) {
                renderBillet(anvil, i, stack, facing, poses, buffers, light, overlay);
                continue;
            }
            PartDisplay part = partDisplay(stack);
            float scale = part == null ? INGOT_SCALE : INGOT_LENGTH * part.ingots / part.length;
            if (part == SPEAR_POMMEL) scale = 0.34F;
            int partIndex = DaggerStyle.partIndex(stack.getItem());
            if (part == GREAT_SWORD_LARGE_PART) {
                // Blade length follows the columns; guard span follows the rows.
                double span = partIndex == 0 ? ForgingAnvilBlock.PLATE_LENGTH : ForgingAnvilBlock.PLATE_WIDTH;
                scale = (float) (0.96 * span / part.length);
            }
            double height = part == null ? 15.65 / 16 : 15.04 / 16 + part.halfThickness * scale;
            var cell = ForgingGrid.center(i, height);
            double column = part == SPEAR_SHAFT ? 0.5 : cell.x;
            var point = ForgingAnvilBlock.platePoint(facing, column, cell.z, cell.y);
            poses.pushPose();
            poses.translate(point.x, point.y, point.z);
            poses.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
            poses.mulPose(Axis.XP.rotationDegrees(-90));
            if (partIndex == 0 || partIndex == 1) poses.mulPose(Axis.ZP.rotationDegrees(180));
            // Extend the displayed span along the five cells while preserving the cross-section.
            float bladeLengthScale = part == GREAT_SWORD_LARGE_PART && partIndex == 0 ? 2.0F : 1.0F;
            float guardSpanScale = part == GREAT_SWORD_LARGE_PART && partIndex == 1 ? 2.0F : 1.0F;
            float lengthScale = part == SPEAR_SHAFT
                    ? (float) (ForgingAnvilBlock.PLATE_LENGTH * SPEAR_SHAFT.ingots / ForgingGrid.COLUMNS / SPEAR_SHAFT.length)
                    : scale * bladeLengthScale;
            poses.scale(scale * guardSpanScale, lengthScale, scale);
            if (part != null) poses.translate(0, 0.5F - part.centerY, 0);
            ForgeHearthRenderer.renderWorkpiece(items, stack, ItemDisplayContext.FIXED, poses, buffers, level, light, overlay);
            poses.popPose();
        }
    }

    private void renderBillet(ForgingAnvilEntity anvil, int slot, net.minecraft.world.item.ItemStack stack,
                              Direction facing, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        var data = ForgingAnvilEntity.billetProgress(stack);
        int total = ForgingQuality.hits(ForgingAnvilBlock.difficulty(anvil));
        int weldAt = (total + 4) / 5;
        float progress = Math.clamp((data.getInt("Hits") - weldAt) / (float) (total - weldAt), 0, 1);
        float thickness = 0.40F - 0.25F * progress;
        var bounds = ForgingGrid.billetBounds(stack, slot);
        var point = ForgingAnvilBlock.platePoint(facing, bounds.x(), bounds.z(), 15.04 / 16 + 0.1 * thickness);
        poses.pushPose();
        poses.translate(point.x, point.y, point.z);
        poses.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        if (data.getString("Model").startsWith("blacksmith:blueprints/ultra_great_sword/")) {
            double rowSize = ForgingAnvilBlock.PLATE_WIDTH / ForgingGrid.ROWS;
            double columnSize = ForgingAnvilBlock.PLATE_LENGTH / ForgingGrid.COLUMNS;
            // Match the occupied grid footprint using the billet mesh spans (X: 0.64, Z: 0.86).
            poses.scale((float) (rowSize * bounds.depth() * (0.91F - 0.25F * progress) / 0.64),
                    thickness, (float) (columnSize * bounds.width() * 0.91 / 0.86));
        } else {
            poses.scale((0.27F - 0.18F * progress) * bounds.depth(), thickness, 0.255F * bounds.width());
        }
        ForgeHearthRenderer.renderWorkpiece(items, stack, ItemDisplayContext.FIXED, poses, buffers,
                anvil.getLevel(), light, overlay);
        poses.popPose();
    }

    private static PartDisplay partDisplay(ItemStack stack) {
        int part = DaggerStyle.partIndex(stack.getItem());
        if (DaggerStyle.isSpear(DaggerStyle.partCategory(stack))) {
            return switch (part) {
                case 0 -> SPEAR_BLADE;
                case 2 -> SPEAR_SHAFT;
                default -> SPEAR_POMMEL;
            };
        }
        if (part >= 0 && DaggerStyle.partCategory(stack).equals("ultra_great_sword")) {
            return switch (part) {
                case 0 -> ULTRA_GREAT_SWORD_BLADE;
                case 1 -> ULTRA_GREAT_SWORD_GUARD;
                default -> ULTRA_GREAT_SWORD_FITTING;
            };
        }
        if (part >= 0 && DaggerStyle.partCategory(stack).equals("great_sword")) {
            return part < 2 ? GREAT_SWORD_LARGE_PART : GREAT_SWORD_SMALL_PART;
        }
        if (part >= 0 && DaggerStyle.partCategory(stack).equals("long_sword")) {
            return part == 0 ? LONG_SWORD_BLADE : LONG_SWORD_FITTING;
        }
        if (part >= 0 && DaggerStyle.isShortSwordPart(stack)) {
            return part == 0 ? SHORT_SWORD_BLADE : SHORT_SWORD_FITTING;
        }
        if (DaggerStyle.of(stack) != DaggerStyle.CLASSIC) {
            if (part == 0) return VARIANT_BLADE;
            if (part > 0) return VARIANT_FITTING;
        }
        if (stack.is(BlueprintTable.FORGED_BLADE.get())) return BLADE;
        if (stack.is(BlueprintTable.DAGGER_GRIP.get())) return GRIP;
        if (stack.is(BlueprintTable.DAGGER_GUARD.get())) return GUARD;
        if (stack.is(BlueprintTable.DAGGER_POMMEL.get())) return POMMEL;
        return null;
    }

    private record PartDisplay(float length, float centerY, float halfThickness, int ingots) {}

    private static void drawGrid(Direction facing, PoseStack poses, MultiBufferSource buffers) {
        var vertices = buffers.getBuffer(RenderType.debugQuads());
        for (int column = 1; column < ForgingGrid.COLUMNS; column++) {
            double edge = (double) column / ForgingGrid.COLUMNS;
            line(facing, edge - 0.003, 0, edge + 0.003, 1, poses, vertices);
        }
        for (int row = 1; row < ForgingGrid.ROWS; row++) {
            double edge = (double) row / ForgingGrid.ROWS;
            line(facing, 0, edge - 0.005, 1, edge + 0.005, poses, vertices);
        }
    }

    private static void line(Direction facing, double x1, double z1, double x2, double z2,
                             PoseStack poses, com.mojang.blaze3d.vertex.VertexConsumer vertices) {
        var corners = new double[][]{{x1, z1}, {x1, z2}, {x2, z2}, {x2, z1}};
        for (var corner : corners) {
            var point = ForgingAnvilBlock.platePoint(facing, corner[0], corner[1], 15.025 / 16);
            vertices.addVertex(poses.last(), (float) point.x, (float) point.y, (float) point.z).setColor(0xb827211c);
        }
    }
}
