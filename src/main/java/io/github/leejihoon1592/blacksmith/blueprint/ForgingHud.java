package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
public final class ForgingHud {
    private static Preview preview;

    private ForgingHud() {}

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        preview = null;
        var minecraft = Minecraft.getInstance();
        var level = minecraft.level;
        if (level == null || minecraft.player == null || minecraft.screen != null
                || !(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ForgingAnvilBlock)) return;
        BlockPos anchor = state.getValue(ForgingAnvilBlock.END) ? ForgingAnvilBlock.partner(pos, state) : pos;
        if (!ForgingAnvilBlock.isAssembled(level, anchor)
                || !(level.getBlockEntity(anchor) instanceof ForgingAnvilEntity anvil)) return;
        var blueprint = ForgingAnvilBlock.nearbyBlueprint(level, anchor);
        var pattern = ForgingPattern.forBlueprint(blueprint);
        if (pattern.isEmpty()) return;
        var status = pattern.get().status(anvil.workpieces::getItem, level.getGameTime());
        if (status != ForgingPattern.Status.PATTERN_MISMATCH) {
            int difficulty = ForgingAnvilBlock.difficulty(anvil);
            preview = new Preview(pos, PartBlueprintItem.workpieceName(blueprint), status,
                    anvil.forgingHits(ForgingAnvilBlock.model(blueprint)), ForgingQuality.hits(difficulty));
        }
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        var minecraft = Minecraft.getInstance();
        if (preview == null || minecraft.screen != null || minecraft.options.hideGui
                || !(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                || !hit.getBlockPos().equals(preview.target())) return;
        var graphics = event.getGuiGraphics();
        int x = graphics.guiWidth() / 2;
        int y = graphics.guiHeight() / 2 + 16;
        graphics.drawCenteredString(minecraft.font, preview.name(), x, y, 0xfff4e3c4);
        graphics.drawCenteredString(minecraft.font, preview.status().label(), x, y + 11,
                preview.status() == ForgingPattern.Status.READY ? 0xff91e587 : 0xffffbc79);
        graphics.drawCenteredString(minecraft.font,
                Component.translatable("gui.blacksmith.forging.progress", preview.hits(), preview.total()),
                x, y + 22, 0xfff4e3c4);
    }

    private record Preview(BlockPos target, Component name, ForgingPattern.Status status, int hits, int total) {}
}
