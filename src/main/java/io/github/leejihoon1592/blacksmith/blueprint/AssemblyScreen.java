package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
public final class AssemblyScreen extends AbstractContainerScreen<AssemblyMenu> {
    private static final String[] PARTS = {"blade", "guard", "grip", "pommel"};

    private Button assemble;
    private Button disassemble;

    public AssemblyScreen(AssemblyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 231;
        titleLabelY = 30;
        inventoryLabelY = 138;
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(BlueprintTable.ASSEMBLY_MENU.get(), AssemblyScreen::new);
    }

    @Override
    protected void init() {
        super.init();
        assemble = addRenderableWidget(modeButton(AssemblyMenu.ASSEMBLE, "assemble", 10));
        disassemble = addRenderableWidget(modeButton(AssemblyMenu.DISASSEMBLE, "disassemble", 64));
    }

    private Button modeButton(int mode, String label, int x) {
        return Button.builder(Component.translatable("gui.blacksmith.assembly." + label), button -> {
            if (minecraft != null && minecraft.gameMode != null && menu.clickMenuButton(minecraft.player, mode)) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, mode);
            }
        }).bounds(leftPos + x, topPos + 8, 50, 16).build();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff4b392a);
        graphics.fill(leftPos + 2, topPos + 2, leftPos + imageWidth - 2, topPos + imageHeight - 2, 0xffdbc7a5);
        for (var slot : menu.slots) {
            if (!slot.isActive()) continue;
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xff655341);
            graphics.fill(x, y, x + 16, y + 16, 0xffa18d73);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        for (int i = 0; i < PARTS.length; i++) {
            var label = PartBlueprintItem.name("part", PARTS[i]);
            graphics.drawString(font, label, 25 + i * 42 - font.width(label) / 2, menu.isDisassembling() ? 99 : 40, 0xff403022, false);
        }
        if (menu.isDisassembling()) return;
        int y = 94;
        for (var stat : DaggerStats.displayLines(menu.result(), true)) {
            graphics.drawString(font, stat, 8, y, 0xff403022, false);
            y += 9;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        assemble.active = menu.isDisassembling();
        disassemble.active = !menu.isDisassembling();
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
