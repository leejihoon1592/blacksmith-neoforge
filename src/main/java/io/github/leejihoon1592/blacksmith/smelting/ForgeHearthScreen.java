package io.github.leejihoon1592.blacksmith.smelting;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
public final class ForgeHearthScreen extends AbstractContainerScreen<ForgeHearthMenu> {
    private static final String GUI = "gui.blacksmith.forge_hearth.";

    public ForgeHearthScreen(ForgeHearthMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 211;
        inventoryLabelY = 117;
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(SmeltingBlocks.FORGE_HEARTH_MENU.get(), ForgeHearthScreen::new);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff242121);
        graphics.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, 0xffefdfcb);
        graphics.fill(leftPos + 3, topPos + 3, leftPos + imageWidth - 3, topPos + imageHeight - 3, 0xffd3c3b0);
        long now = minecraft.level.getGameTime();
        for (var slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xff54483f);
            graphics.fill(x, y, x + 16, y + 16, 0xffa49282);
            if (slot.index >= ForgeHearthEntity.WORK_SLOTS) continue;
            if (ForgingGrid.anchor(i -> menu.getSlot(i).getItem(), slot.index) != slot.index) {
                graphics.fill(x, y, x + 16, y + 16, 0xff746758);
            }
            if (!slot.hasItem()) continue;
            ItemStack stack = slot.getItem();
            ForgeHeat.Range range = ForgeHeat.range(stack);
            if (range == null) continue;
            int glow = ForgeHeat.glow(ForgeHeat.temperature(stack, now), range);
            if (glow != 0) graphics.fill(x, y + 15, x + 16, y + 16, glow);
        }
        var remaining = menu.burnTicks();
        graphics.drawString(font, Component.translatable(GUI + "temperature", menu.temperature()),
                leftPos + 105, topPos + 21, 0xff33251e, false);
        graphics.drawString(font, Component.translatable(GUI + "fuel_seconds", (remaining + 19) / 20),
                leftPos + 105, topPos + 37, 0xff33251e, false);
    }

    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        var lines = super.getTooltipFromContainerItem(stack);
        if (hoveredSlot == null || hoveredSlot.index >= ForgeHearthEntity.WORK_SLOTS) return lines;
        ForgeHeat.Range range = ForgeHeat.range(stack);
        if (range == null) return lines;
        int degrees = ForgeHeat.temperature(stack, minecraft.level.getGameTime());
        String status = degrees < range.minimum() ? "cold" : degrees > range.maximum() ? "overheated" : "workable";
        var tooltip = new ArrayList<>(lines);
        tooltip.add(Component.translatable(GUI + "ingot_temperature", degrees));
        tooltip.add(Component.translatable(GUI + "range", range.minimum(), range.maximum()));
        tooltip.add(Component.translatable(GUI + status));
        return tooltip;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
