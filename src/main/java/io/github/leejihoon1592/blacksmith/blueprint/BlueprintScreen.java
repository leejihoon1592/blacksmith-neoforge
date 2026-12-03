package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

import java.util.List;
import java.util.Locale;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
public final class BlueprintScreen extends AbstractContainerScreen<BlueprintMenu> {
    private static final int ROWS = 5;
    private final Button[] options = new Button[ROWS];
    private Button back;
    private Button root;
    private Button up;
    private Button down;
    private Button confirm;
    private EditBox search;
    private List<String> visibleEntries = List.of();
    private String source;
    private String category;
    private String part;
    private BlueprintModels.Entry selected;
    private int offset;

    public BlueprintScreen(BlueprintMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 320;
        imageHeight = 238;
        inventoryLabelX = 80;
        inventoryLabelY = 144;
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(BlueprintTable.MENU.get(), BlueprintScreen::new);
    }

    @Override
    protected void init() {
        super.init();
        String previousSearch = search == null ? "" : search.getValue();
        search = addRenderableWidget(new EditBox(font, leftPos + 8, topPos + 20, 104, 16, label("search")));
        search.setHint(label("search"));
        search.setValue(previousSearch);
        back = button(label("back"), 8, 40, 47, 18, this::goBack);
        root = button(label("root"), 58, 40, 54, 18, () -> { source = null; navigate(null, null); });
        for (int i = 0; i < ROWS; i++) {
            final int row = i;
            options[i] = button(Component.empty(), 8, 62 + i * 15, 88, 14,
                    () -> choose(visibleEntries.get(offset + row)));
        }
        up = button(Component.literal("▲"), 98, 62, 14, 14, () -> scroll(-1));
        down = button(Component.literal("▼"), 98, 122, 14, 14, () -> scroll(1));
        confirm = button(label("confirm"), 147, 113, 64, 19, () -> {
            if (selected != null) BlueprintNetwork.draft(menu, selected.model().id());
        });
        search.setResponder(query -> { offset = 0; refresh(); });
        refresh();
    }

    private Button button(Component text, int x, int y, int width, int height, Runnable action) {
        return addRenderableWidget(Button.builder(text, ignored -> action.run())
                .bounds(leftPos + x, topPos + y, width, height).build());
    }

    private void navigate(String nextCategory, String nextPart) {
        category = nextCategory;
        part = nextPart;
        selected = null;
        offset = 0;
        search.setValue("");
        refresh();
    }

    private void goBack() {
        if (category == null) source = null;
        navigate(part == null ? null : category, null);
    }

    private void choose(String id) {
        if (source == null) {
            source = id;
            navigate(null, null);
        } else if (category == null) navigate(id, null);
        else if (part == null) navigate(category, id);
        else selected = BlueprintModels.entries().stream().filter(this::inFolder)
                .filter(entry -> entry.variant().equals(id)).findFirst().orElse(null);
        refresh();
    }

    private boolean inFolder(BlueprintModels.Entry entry) {
        return ("custom".equals(source) == CustomBlueprints.isCustom(entry.variant()))
                && (category == null || category.equals(entry.category()))
                && (part == null || part.equals(entry.part()));
    }

    private void scroll(int direction) {
        offset = Math.clamp(offset + direction, 0, Math.max(0, visibleEntries.size() - ROWS));
        refresh();
    }

    private void refresh() {
        String query = search.getValue().strip().toLowerCase(Locale.ROOT);
        visibleEntries = source == null ? List.of("builtin", "custom")
                : BlueprintModels.entries().stream().filter(this::inFolder)
                .map(entry -> category == null ? entry.category() : part == null ? entry.part() : entry.variant())
                .distinct()
                .filter(id -> id.contains(query) || optionName(id).getString().toLowerCase(Locale.ROOT).contains(query))
                .toList();
        offset = Math.min(offset, Math.max(0, visibleEntries.size() - ROWS));
        for (int i = 0; i < ROWS; i++) {
            boolean present = offset + i < visibleEntries.size();
            options[i].visible = present;
            options[i].active = present;
            if (present) {
                String id = visibleEntries.get(offset + i);
                Component name = optionName(id);
                if (selected != null && id.equals(selected.variant())) {
                    name = Component.literal("✓ ").append(name);
                }
                options[i].setMessage(Component.literal(font.plainSubstrByWidth(name.getString(), 82)));
            }
        }
        back.active = source != null;
        root.active = source != null;
        up.active = offset > 0;
        down.active = offset + ROWS < visibleEntries.size();
    }

    private Component optionName(String id) {
        if (source == null) return label(id);
        if (category == null) return name("category", id);
        if (part == null) return PartBlueprintItem.partName(category, id);
        return PartBlueprintItem.variantName(category, part, id);
    }

    private static Component name(String kind, String id) {
        return PartBlueprintItem.name(kind, id);
    }

    private static Component label(String id) {
        return Component.translatable("gui.blacksmith.blueprint." + id);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xffd3bf98);
        graphics.fill(x + 7, y + 61, x + 113, y + 137, 0xff594b3c);
        graphics.fill(x + 119, y + 22, x + 238, y + 110, 0xff594b3c);
        graphics.fill(x + 121, y + 24, x + 236, y + 108, 0xff302822);
        for (var slot : menu.slots) {
            graphics.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xff554634);
            graphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xff97876b);
        }
        if (selected != null && (CustomBlueprints.isCustom(selected.variant()) || DaggerStyle.isSpear(selected.category()))) {
            String id = selected.model().id().toString();
            var item = DaggerStyle.forgedPart(id);
            if (item != null) {
                var preview = new net.minecraft.world.item.ItemStack(item);
                var style = DaggerStyle.forBlueprint(id);
                if (style != null) style.apply(preview);
                CustomBlueprints.apply(preview, id);
                var pose = graphics.pose();
                pose.pushPose();
                pose.translate(x + 147, y + 35, 0);
                pose.scale(4, 4, 1);
                graphics.renderItem(preview, 0, 0);
                pose.popPose();
            }
        } else if (selected != null && minecraft.getResourceManager().getResource(selected.previewTexture()).isPresent()) {
            graphics.blit(selected.previewTexture(), x + 139, y + 26, 80, 80, 0, 0, 128, 128, 128, 128);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        Component path = category == null ? label("root") : name("category", category);
        if (part != null) path = path.copy().append(" › ").append(PartBlueprintItem.partName(category, part));
        graphics.drawString(font, path, 120, 10, 0x403022, false);
        graphics.drawString(font, label("paper"), 245, 15, 0x403022, false);
        graphics.drawString(font, label("pen"), 275, 15, 0x403022, false);
        graphics.drawString(font, label("output"), 242, 44, 0x403022, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        confirm.active = selected != null && menu.hasDraftingMaterials();
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
