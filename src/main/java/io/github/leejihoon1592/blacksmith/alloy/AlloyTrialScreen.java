package io.github.leejihoon1592.blacksmith.alloy;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import io.github.leejihoon1592.blacksmith.smelting.AlloyCasting;
import io.github.leejihoon1592.blacksmith.smelting.MouldContentsRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
public final class AlloyTrialScreen extends AbstractContainerScreen<AlloyTrialMenu> {
    private Button targetButton;
    private Button castButton;
    private Button resetButton;

    public AlloyTrialScreen(AlloyTrialMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 218;
        inventoryLabelY = 124;
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(AlloyTrial.MENU.get(), AlloyTrialScreen::new);
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> {
            var data = AlloyCasting.ingotData(stack);
            return layer == 0 && data.contains("Color") ? 0xff000000 | AlloyFormula.brightenColor(data.getInt("Color")) : -1;
        }, AlloyTrial.ALLOY_INGOT.get());
    }

    @Override
    protected void init() {
        super.init();
        targetButton = addRenderableWidget(Button.builder(targetLabel(), button -> send(AlloyTrialMenu.CHANGE_TARGET))
                .bounds(leftPos + 97, topPos + 7, 70, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("alloy.blacksmith.stir"), button -> send(AlloyTrialMenu.STIR))
                .bounds(leftPos + 97, topPos + 29, 70, 20).build());
        castButton = addRenderableWidget(Button.builder(Component.translatable("alloy.blacksmith.cast"),
                button -> send(AlloyTrialMenu.CAST)).bounds(leftPos + 97, topPos + 100, 70, 18).build());
        resetButton = addRenderableWidget(Button.builder(Component.translatable("alloy.blacksmith.reset"),
                button -> send(AlloyTrialMenu.RESET)).bounds(leftPos + 97, topPos + 100, 70, 18).build());
        resetButton.visible = false;
        resetButton.active = false;
    }

    private Component targetLabel() {
        return Component.translatable("alloy.blacksmith.target", menu.target());
    }

    private void send(int button) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        targetButton.setMessage(targetLabel());
        targetButton.active = menu.canChangeTarget();
        resetButton.visible = menu.canReset();
        resetButton.active = resetButton.visible;
        castButton.visible = !resetButton.visible;
        castButton.active = menu.canCast();
        castButton.setMessage(menu.remainingPours() > 0
                ? Component.translatable("alloy.blacksmith.cast_remaining", menu.remainingPours())
                : Component.translatable("alloy.blacksmith.cast"));
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderSlot(GuiGraphics graphics, Slot slot) {
        if (!isMeltedInput(slot)) super.renderSlot(graphics, slot);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (hoveredSlot == null || !isMeltedInput(hoveredSlot)) {
            super.renderTooltip(graphics, mouseX, mouseY);
        }
    }

    private boolean isMeltedInput(Slot slot) {
        return slot.index < AlloyTrialMenu.SLOTS && slot.hasItem() && menu.progress(slot.index) == 100;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xffd3bf98);
        for (int i = 0; i < menu.slots.size(); i++) {
            var slot = menu.getSlot(i);
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xff554634);
            int slotColor = 0xff97876b;
            if (i < AlloyTrialMenu.SLOTS) {
                if (slot.hasItem()) slotColor = 0xff453b32;
                else if (i >= menu.target()) slotColor = 0xff655c51;
            }
            graphics.fill(x, y, x + 16, y + 16, slotColor);
            if (i >= AlloyTrialMenu.SLOTS) continue;
            graphics.fill(x + 18, y, x + 22, y + 16, 0xff392f27);
            int height = menu.progress(i) * 16 / 100;
            if (height > 0) graphics.fill(x + 18, y + 16 - height, x + 22, y + 16, 0xffff9c38);
        }
        drawMolten(graphics);
    }

    private void drawMolten(GuiGraphics graphics) {
        int x = leftPos + 97;
        int y = topPos + 54;
        graphics.fill(x, y, x + 70, y + 30, 0xff332a24);
        graphics.fill(x + 2, y + 2, x + 68, y + 28, 0xff211c18);
        int left = x + 2;
        int right = x + 68;
        int bottom = y + 28;
        int capacity = menu.target();
        long tick = minecraft == null || minecraft.level == null ? 0 : minecraft.level.getGameTime();

        if (menu.status() == AlloyBatch.Status.SUCCEEDED) {
            int units = menu.remainingPours();
            // The command menu casts the whole batch at once and has no world reservoir.
            if (units == 0 && menu.canCast()) units = capacity;
            if (units > 0) {
                drawLiquidLayer(graphics, left, right, bottom - units * 26 / capacity,
                        bottom, menu.alloyColor(), tick, true);
            }
            return;
        }

        int filled = 0;
        for (int i = 0; i < AlloyTrialMenu.SLOTS; i++) {
            Slot slot = menu.getSlot(i);
            if (!isMeltedInput(slot)) continue;
            String metal = AlloyTrialMenu.metalId(slot.getItem());
            if (metal == null) continue;
            int layerBottom = bottom - filled * 26 / capacity;
            int layerTop = bottom - ++filled * 26 / capacity;
            drawLiquidLayer(graphics, left, right, layerTop, layerBottom,
                    MouldContentsRenderer.ingotColor(metal), tick, false);
        }
        if (filled > 0) {
            int surface = bottom - filled * 26 / capacity;
            graphics.fill(left, surface, right, surface + 1, 0x4dffddaa);
        }
    }

    private static void drawLiquidLayer(GuiGraphics graphics, int left, int right, int top, int bottom,
                                        int color, long tick, boolean surface) {
        graphics.fill(left, top, right, bottom, 0xff000000 | color);
        graphics.fill(left, bottom - 1, right, bottom, 0x55000000);
        if (surface) graphics.fill(left, top, right, top + 1, 0x4dffddaa);
        if (bottom - top < 4) return;
        int phase = (int) ((tick / 4) % 14);
        for (int x = left + phase; x < right; x += 14) {
            int length = Math.min(5, right - x);
            graphics.fill(x, top + 2, x + length, top + 3, 0x35ffcc88);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        Component status = switch (menu.status()) {
            case ACTIVE -> null;
            case SUCCEEDED -> Component.translatable("alloy.blacksmith.success", menu.bonusPercent());
            case EARLY_STIR -> Component.translatable("alloy.blacksmith.early");
            case TIMED_OUT -> Component.translatable("alloy.blacksmith.timeout");
        };
        graphics.drawString(font, menu.temperature() + " °C", 12, 102, 0x403022, false);
        if (status != null) graphics.drawString(font, status, 97, 88, 0x403022, false);
    }
}
