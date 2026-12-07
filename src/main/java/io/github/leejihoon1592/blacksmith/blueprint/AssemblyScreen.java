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

    private final Button[] families = new Button[5];
    private Button assemble;
    private Button disassemble;

    public AssemblyScreen(AssemblyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth += AssemblyMenu.PANEL_WIDTH;
        titleLabelX += AssemblyMenu.PANEL_WIDTH;
        inventoryLabelX += AssemblyMenu.PANEL_WIDTH;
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
        families[0] = addRenderableWidget(familyButton(AssemblyMenu.SWORD, "sword", 18));
        families[1] = addRenderableWidget(familyButton(AssemblyMenu.SHORT_SPEAR, "short_spear", 36));
        families[2] = addRenderableWidget(familyButton(AssemblyMenu.LONG_SPEAR, "long_spear", 54));
        families[3] = addRenderableWidget(familyButton(AssemblyMenu.MACE, "mace", 72));
        families[4] = addRenderableWidget(familyButton(AssemblyMenu.TWO_HANDED_MACE, "two_handed_mace", 90));
    }

    private Button modeButton(int mode, String label, int x) {
        return Button.builder(Component.translatable("gui.blacksmith.assembly." + label), button -> {
            select(mode);
        }).bounds(leftPos + AssemblyMenu.PANEL_WIDTH + x, topPos + 8, 50, 16).build();
    }

    private Button familyButton(int id, String label, int y) {
        return Button.builder(Component.translatable("gui.blacksmith.assembly." + label), button -> select(id))
                .bounds(leftPos + 12, topPos + y, 96, 16).build();
    }

    private void select(int id) {
        if (minecraft != null && minecraft.gameMode != null && menu.clickMenuButton(minecraft.player, id)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff4b392a);
        graphics.fill(leftPos + 2, topPos + 2, leftPos + imageWidth - 2, topPos + imageHeight - 2, 0xffdbc7a5);
        graphics.fill(leftPos + 2, topPos + 2, leftPos + AssemblyMenu.PANEL_WIDTH, topPos + imageHeight - 2, 0xffcfbb94);
        graphics.fill(leftPos + 10, topPos + 16, leftPos + 110, topPos + 108, 0xff594b3c);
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
            if (!menu.showsPart(i)) continue;
            String category = switch (menu.family()) {
                case AssemblyMenu.SHORT_SPEAR -> "short_spear";
                case AssemblyMenu.LONG_SPEAR -> "long_spear";
                case AssemblyMenu.TWO_HANDED_MACE -> i == 0 ? "two_handed_mace" : "long_spear";
                case AssemblyMenu.MACE -> i == 0 ? "mace" : "short_spear";
                default -> "sword";
            };
            String part = i == 1 && category.equals("long_spear") ? "grip" : PARTS[i];
            var label = PartBlueprintItem.partName(category, (category.equals("mace") || category.equals("two_handed_mace")) ? "head" : part);
            graphics.drawString(font, label, AssemblyMenu.PANEL_WIDTH + 25 + i * 42 - font.width(label) / 2,
                    menu.isDisassembling() ? 99 : 40, 0xff403022, false);
        }
        if (menu.isDisassembling()) return;
        int y = 94;
        for (var stat : DaggerStats.displayLines(menu.result(), true)) {
            graphics.drawString(font, stat, AssemblyMenu.PANEL_WIDTH + 8, y, 0xff403022, false);
            y += 9;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        for (int i = 0; i < families.length; i++) {
            families[i].active = menu.canSelectFamily() && menu.family() != AssemblyMenu.SWORD + i;
        }
        assemble.active = menu.isDisassembling();
        disassemble.active = !menu.isDisassembling();
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
