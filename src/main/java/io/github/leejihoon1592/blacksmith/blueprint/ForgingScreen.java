package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import io.github.leejihoon1592.blacksmith.item.ForgedBladeItem;
import io.github.leejihoon1592.blacksmith.smelting.ForgeHeat;
import io.github.leejihoon1592.blacksmith.smelting.ForgingGrid;
import io.github.leejihoon1592.blacksmith.smelting.MetalPalette;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
public final class ForgingScreen extends AbstractContainerScreen<ForgingMenu> {
    public ForgingScreen(ForgingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 212;
        inventoryLabelY = 119;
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
        event.register((stack, tint) -> tint == 0 ? 0xff000000 | ForgedBladeItem.color(stack) : -1,
                BlueprintTable.FORGED_BLADE.get(), BlueprintTable.SHORT_SWORD_BLADE.get(), BlueprintTable.LONG_SWORD_BLADE.get(), BlueprintTable.GREAT_SWORD_BLADE.get(), BlueprintTable.ULTRA_GREAT_SWORD_BLADE.get(), BlueprintTable.FORGING_BILLET.get(),
                BlueprintTable.SHORT_SPEAR_BLADE.get(), BlueprintTable.LONG_SPEAR_BLADE.get(), BlueprintTable.AXE_HEAD.get(), BlueprintTable.MACE_HEAD.get(), BlueprintTable.TWO_HANDED_MACE_HEAD.get());
        event.register((stack, tint) -> tint == 0 ? gripColor(stack) : -1,
                BlueprintTable.DAGGER_GRIP.get(), BlueprintTable.DAGGER_GUARD.get(), BlueprintTable.DAGGER_POMMEL.get(),
                BlueprintTable.SHORT_SWORD_GRIP.get(), BlueprintTable.SHORT_SWORD_GUARD.get(), BlueprintTable.SHORT_SWORD_POMMEL.get(),
                BlueprintTable.LONG_SWORD_GRIP.get(), BlueprintTable.LONG_SWORD_GUARD.get(), BlueprintTable.LONG_SWORD_POMMEL.get(),
                BlueprintTable.GREAT_SWORD_GRIP.get(), BlueprintTable.GREAT_SWORD_GUARD.get(), BlueprintTable.GREAT_SWORD_POMMEL.get(),
                BlueprintTable.ULTRA_GREAT_SWORD_GRIP.get(), BlueprintTable.ULTRA_GREAT_SWORD_GUARD.get(), BlueprintTable.ULTRA_GREAT_SWORD_POMMEL.get(),
                BlueprintTable.SHORT_SPEAR_GRIP.get(), BlueprintTable.SHORT_SPEAR_POMMEL.get(),
                BlueprintTable.LONG_SPEAR_GRIP.get(), BlueprintTable.LONG_SPEAR_POMMEL.get());
        event.register((stack, tint) -> {
            var parts = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
            if (tint == 0) return 0xff000000 | ForgedBladeItem.color(parts.copyOne());
            int index = switch (tint) { case 1 -> 2; case 2 -> 1; case 3 -> 3; default -> -1; };
            if (index >= 0) return parts.stream().skip(index).findFirst().map(ForgingScreen::gripColor).orElse(-1);
            return -1;
        }, BlueprintTable.CLASSIC_DAGGER.get(), BlueprintTable.SHORT_SWORD.get(), BlueprintTable.LONG_SWORD.get(), BlueprintTable.GREAT_SWORD.get(), BlueprintTable.ULTRA_GREAT_SWORD.get(),
                BlueprintTable.SHORT_SPEAR.get(), BlueprintTable.LONG_SPEAR.get(), BlueprintTable.ONE_HANDED_AXE.get(), BlueprintTable.TWO_HANDED_AXE.get(), BlueprintTable.MACE.get(), BlueprintTable.TWO_HANDED_MACE.get());
        event.register((stack, tint) -> tint == 0 ? 0xff000000 | ForgingToolRecipe.color(stack) : -1,
                BlueprintTable.TONGS.get(), BlueprintTable.HAMMER.get());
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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        var lines = super.getTooltipFromContainerItem(stack);
        if (hoveredSlot == null || hoveredSlot.index == 0 || hoveredSlot.index > ForgingGrid.SIZE) return lines;
        if (ForgeHeat.range(stack) == null || minecraft.level == null) return lines;
        var tooltip = new ArrayList<>(lines);
        tooltip.add(Component.translatable("gui.blacksmith.forge_hearth.ingot_temperature",
                ForgeHeat.temperature(stack, minecraft.level.getGameTime())));
        return tooltip;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xffd3bf98);
        for (var slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xff554634);
            int index = slot.index - 1;
            boolean reserved = index >= 0 && index < ForgingGrid.SIZE
                    && ForgingGrid.anchor(menu::workpiece, index) != index;
            graphics.fill(x, y, x + 16, y + 16, reserved ? 0xff746650 : 0xff97876b);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawCenteredString(font, label("blueprint"), 138, 24, 0xff403022);
        if (menu.blueprint().isEmpty()) {
            graphics.drawWordWrap(font, label("no_blueprint"), 105, 61, 61, 0xff403022);
            return;
        }
        var pattern = ForgingPattern.forBlueprint(menu.blueprint());
        if (pattern.isEmpty()) {
            graphics.drawWordWrap(font, label("no_pattern"), 105, 61, 61, 0xff403022);
        } else if (minecraft.level != null) {
            var status = pattern.get().status(menu::workpiece, minecraft.level.getGameTime());
            graphics.drawWordWrap(font, status.label(), 105, 61, 61, 0xff403022);
        }
    }

    private static int gripColor(ItemStack stack) {
        var material = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound("GripMaterial");
        if (!material.contains("Color")) material = ForgedBladeItem.material(stack);
        return material.contains("Color") ? 0xff000000 | material.getInt("Color") : -1;
    }

    private static Component label(String key) {
        return Component.translatable("gui.blacksmith.forging." + key);
    }
}
