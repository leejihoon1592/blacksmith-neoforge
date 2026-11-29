package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import io.github.leejihoon1592.blacksmith.smelting.MetalPalette;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
public final class ForgingScreen extends AbstractContainerScreen<ForgingMenu> {
    private Button action;

    public ForgingScreen(ForgingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 194;
        inventoryLabelY = 101;
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(BlueprintTable.FORGING_MENU.get(), ForgingScreen::new);
    }

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, world, pos, tint) -> {
            if (tint != 0) return -1;
            int fallback = MetalPalette.colorForIndex(state.getValue(ForgingAnvilBlock.METAL));
            return world != null && pos != null && world.getBlockEntity(pos) instanceof ForgingAnvilEntity anvil
                    ? anvil.color(fallback) : fallback;
        }, BlueprintTable.FORGING_ANVIL.get());
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> {
            if (tint != 0) return -1;
            var material = ForgingAnvilEntity.itemMaterial(stack);
            if (material.contains("Color")) return 0xff000000 | material.getInt("Color");
            var properties = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
            Integer metal = properties.get(ForgingAnvilBlock.METAL);
            return 0xff000000 | MetalPalette.colorForIndex(metal == null ? 0 : metal);
        }, BlueprintTable.ANVIL_ITEM.get(), BlueprintTable.ANVIL_RIGHT_ITEM.get());
    }

    @Override
    protected void init() {
        super.init();
        action = addRenderableWidget(Button.builder(label("start"), button -> {
            if (minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                        menu.started() ? ForgingMenu.CANCEL : ForgingMenu.START);
            }
        }).bounds(leftPos + 105, topPos + 33, 63, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        action.setMessage(label(menu.started() ? "cancel" : "start"));
        action.active = menu.started() || menu.ready();
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xffd3bf98);
        for (var slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xff554634);
            graphics.fill(x, y, x + 16, y + 16, menu.started() && slot.index < 2 ? 0xff453b32 : 0xff97876b);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawCenteredString(font, label("blueprint"), 39, 22, 0xff403022);
        graphics.drawCenteredString(font, label("ingot"), 79, 22, 0xff403022);
        if (!menu.blueprint().isEmpty()) {
            String name = font.plainSubstrByWidth(menu.blueprint().getHoverName().getString(), 160);
            graphics.drawString(font, name, 8, 62, 0xff403022, false);
        }
        if (menu.started()) graphics.drawString(font, label("started"), 8, 79, 0xff403022, false);
    }

    private static Component label(String key) {
        return Component.translatable("gui.blacksmith.forging." + key);
    }
}
