package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
public final class ForgingStrikeScreen extends AbstractContainerScreen<ForgingStrikeMenu> {
    private long started;
    private double stopped = -1;

    public ForgingStrikeScreen(ForgingStrikeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 300;
        imageHeight = 144;
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(BlueprintTable.STRIKE_MENU.get(), ForgingStrikeScreen::new);
    }

    @Override
    protected void init() {
        super.init();
        GLFW.glfwSetInputMode(minecraft.getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
    }

    @Override
    public void removed() {
        long window = minecraft.getWindow().getWindow();
        if (GLFW.glfwGetInputMode(window, GLFW.GLFW_CURSOR) == GLFW.GLFW_CURSOR_HIDDEN) {
            GLFW.glfwSetInputMode(window, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
        }
        super.removed();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (started == 0) started = System.nanoTime();
        double elapsed = stopped >= 0 ? stopped : elapsed();
        int x = leftPos + (imageWidth - ForgingQuality.WIDTH * 2) / 2;
        int y = topPos + 56;
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xffdbc7a5);
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(2, 2, 1);
        x = 0;
        y = 0;
        graphics.fill(x - 1, y - 1, x + ForgingQuality.WIDTH + 1, y + 13, 0xff35291f);
        graphics.fill(x, y, x + ForgingQuality.WIDTH, y + 12, 0xff7a3832);
        band(graphics, x, y, ForgingQuality.BAD, 0xffbb7137);
        band(graphics, x, y, ForgingQuality.GOOD, 0xff588050);
        band(graphics, x, y, ForgingQuality.PERFECT, 0xff3589a5);
        band(graphics, x, y, ForgingQuality.FANTASTIC, 0xffe8c753);

        graphics.pose().pushPose();
        graphics.pose().translate(x + ForgingQuality.position(elapsed, menu.duration), y, 0);
        graphics.fill(-1, -2, 1, 14, 0xfffaf4df);
        graphics.pose().popPose();
        graphics.pose().popPose();
    }

    private void band(GuiGraphics graphics, int x, int y, int halfWidth, int color) {
        int center = x + menu.target;
        graphics.fill(center - halfWidth, y, center + halfWidth, y + 12, color);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        drawCentered(graphics, menu.score, 28);
        drawCentered(graphics, Component.translatable("gui.blacksmith.forging.strike_hint", menu.hit, menu.total), 103);
    }

    private void drawCentered(GuiGraphics graphics, Component text, int y) {
        graphics.drawString(font, text, (imageWidth - font.width(text)) / 2, y, 0xff403022, false);
    }

    private double elapsed() {
        return (System.nanoTime() - started) / 1_000_000.0;
    }

    private void strike(double elapsed) {
        if (started == 0 || stopped >= 0 || minecraft == null || minecraft.gameMode == null) return;
        stopped = Math.round(elapsed);
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, (int) Math.round(stopped));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) strike(elapsed());
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE) onClose();
        return true;
    }
}
