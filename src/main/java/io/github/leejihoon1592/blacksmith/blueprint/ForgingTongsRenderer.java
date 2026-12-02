package io.github.leejihoon1592.blacksmith.blueprint;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import io.github.leejihoon1592.blacksmith.item.ForgingTongsItem;
import io.github.leejihoon1592.blacksmith.smelting.ForgeHearthRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
public final class ForgingTongsRenderer {
    private static final ModelResourceLocation MODEL = ModelResourceLocation.inventory(
            ResourceLocation.fromNamespaceAndPath(BlacksmithMod.MODID, "blacksmith_tongs"));

    private ForgingTongsRenderer() {}

    @SubscribeEvent
    public static void wrapModel(ModelEvent.ModifyBakingResult event) {
        event.getModels().computeIfPresent(MODEL, (id, model) -> new TongsModel(model));
    }

    @SubscribeEvent
    public static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new Renderer(Minecraft.getInstance());
                return renderer;
            }
        }, BlueprintTable.TONGS.get());
    }

    private static final class TongsModel extends BakedModelWrapper<BakedModel> {
        TongsModel(BakedModel original) {
            super(original);
        }

        @Override public boolean isCustomRenderer() { return true; }

        @Override
        public BakedModel applyTransform(ItemDisplayContext context, PoseStack poses, boolean leftHand) {
            originalModel.applyTransform(context, poses, leftHand);
            return this;
        }

        BakedModel base() { return originalModel; }
    }

    private static final class Renderer extends BlockEntityWithoutLevelRenderer {
        private final Minecraft minecraft;

        Renderer(Minecraft minecraft) {
            super(minecraft.getBlockEntityRenderDispatcher(), minecraft.getEntityModels());
            this.minecraft = minecraft;
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poses,
                                 MultiBufferSource buffers, int light, int overlay) {
            if (!(minecraft.getModelManager().getModel(MODEL) instanceof TongsModel model)) return;
            var items = minecraft.getItemRenderer();
            poses.pushPose();
            poses.translate(0.5, 0.5, 0.5);
            items.render(stack, ItemDisplayContext.NONE, false, poses, buffers, light, overlay, model.base());
            poses.popPose();

            ItemStack held = ForgingTongsItem.held(stack);
            if (held.isEmpty()) return;
            poses.pushPose();
            boolean blade = DaggerStyle.partIndex(held.getItem()) == 0;
            poses.translate(0.5, blade ? 16.4 / 16 : 14.2 / 16, 0.5);
            float scale = blade ? 0.40F : 0.24F;
            poses.scale(scale, scale, scale);
            ForgeHearthRenderer.renderWorkpiece(items, held, ItemDisplayContext.FIXED, poses, buffers,
                    minecraft.level, light, overlay);
            poses.popPose();
        }
    }
}
