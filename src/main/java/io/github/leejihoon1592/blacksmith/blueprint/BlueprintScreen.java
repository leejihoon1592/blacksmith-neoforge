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
    private String family;
    private String category;
    private String part;
    private String attackType;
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
        root = button(label("root"), 58, 40, 54, 18, () -> { source = null; family = null; navigate(null, null); });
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
        attackType = null;
        selected = null;
        offset = 0;
        search.setValue("");
        refresh();
    }

    private void goBack() {
        if (attackType != null) {
            navigate(category, part);
            return;
        }
        if (part != null) {
            navigate(category, null);
            return;
        }
        if (category == null) {
            if (family == null) source = null;
            else family = null;
        }
        navigate(null, null);
    }

    private void choose(String id) {
        if (source == null) {
            source = id;
            navigate(null, null);
        } else if (family == null) {
            family = id;
            navigate(null, null);
        } else if (category == null) navigate(id, null);
        else if (part == null) navigate(category, id);
        else if (choosingAttackType()) {
            attackType = id;
            offset = 0;
            search.setValue("");
        }
        else selected = BlueprintModels.entries().stream().filter(this::inFolder)
                .filter(entry -> entry.variant().equals(id)).findFirst().orElse(null);
        refresh();
    }

    private boolean inFolder(BlueprintModels.Entry entry) {

        boolean sharedFitting = "builtin".equals(source)
                && ("axe".equals(category) || "two_handed_axe".equals(category) || "mace".equals(category) || "two_handed_mace".equals(category))
                && (fittingCategory(category, entry.part()).equals(entry.category()))
                && ("grip".equals(entry.part()) || "pommel".equals(entry.part()));
        if (sharedFitting) return part == null || part.equals(entry.part());
        return ("custom".equals(source) == CustomBlueprints.isCustom(entry.variant()))
                && (family == null || family.equals(familyOf(entry)))
                && (category == null || category.equals(entry.category()))
                && (part == null || part.equals(entry.part()))
                && (attackType == null || attackType.equals(attackTypeOf(entry)));
    }

    private boolean choosingAttackType() {
        return attackType == null && "blade".equals(part) && DaggerStyle.isSpear(category);
    }

    private static String attackTypeOf(BlueprintModels.Entry entry) {
        var style = DaggerStyle.forBlueprint(entry.model().id().toString());
        return style != null && style.slashingSpearBlade ? "slash" : "thrust";
    }

    private static String familyOf(BlueprintModels.Entry entry) {
        if (DaggerStyle.isSpear(entry.category())) return "spear";
        if (entry.category().equals("axe") || entry.category().equals("two_handed_axe")) return "axe";
        if (entry.category().equals("mace") || entry.category().equals("two_handed_mace")) return "mace";
        return "sword";
    }

    private void scroll(int direction) {
        offset = Math.clamp(offset + direction, 0, Math.max(0, visibleEntries.size() - ROWS));
        refresh();
    }

    private void refresh() {
        String query = search.getValue().strip().toLowerCase(Locale.ROOT);
        visibleEntries = source == null ? List.of("builtin", "custom")
                : choosingAttackType() ? List.of("slash", "thrust")
                : "builtin".equals(source) && "axe".equals(family) && category == null
                ? List.of("axe", "two_handed_axe").stream().filter(id -> matchesSearch(id, query)).toList()
                : "builtin".equals(source) && "mace".equals(family) && category == null
                ? List.of("mace", "two_handed_mace").stream()
                    .filter(id -> matchesSearch(id, query))
                    .toList()
                : BlueprintModels.entries().stream().filter(this::inFolder)
                .map(this::folderEntryId)
                .distinct()
                .filter(id -> matchesSearch(id, query))
                .toList();
        if (source != null && (family == null || family.equals("spear") && category == null)) {
            visibleEntries = visibleEntries.stream().sorted(java.util.Comparator.reverseOrder()).toList();
        }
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

    private boolean matchesSearch(String id, String query) {
        return id.contains(query) || optionName(id).getString().toLowerCase(Locale.ROOT).contains(query);
    }

    private String folderEntryId(BlueprintModels.Entry entry) {
        if (family == null) return familyOf(entry);
        if (category == null) return entry.category();
        if (part == null) return entry.part();
        return entry.variant();
    }

    private Component optionName(String id) {
        if (source == null) return label(id);
        if (family == null) return label("family." + id);
        if (category == null) return categoryName(id);
        if (part == null) return PartBlueprintItem.partName(fittingCategory(category, id), id);
        if (choosingAttackType()) return label("attack." + id);
        return PartBlueprintItem.variantName(fittingCategory(category, part), part, id);
    }

    private static String fittingCategory(String category, String part) {
        if ("head".equals(part) && "two_handed_axe".equals(category)) return "axe";
        if (!"grip".equals(part) && !"pommel".equals(part)) return category;
        return switch (category) {
            case "axe", "mace" -> "short_spear";
            case "two_handed_mace", "two_handed_axe" -> "long_spear";
            default -> category;
        };
    }

    private static Component categoryName(String id) {
        return DaggerStyle.isSpear(id) ? Component.translatable("gui.blacksmith.assembly." + id)
                : PartBlueprintItem.name("category", id);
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
        if (selected != null && (CustomBlueprints.isCustom(selected.variant()) || DaggerStyle.isSpear(selected.category()) || (familyOf(selected).equals("mace") || familyOf(selected).equals("axe")))) {
            String id = selected.model().id().toString();
            var item = DaggerStyle.forgedPart(id);
            if (item != null) {
                var preview = new net.minecraft.world.item.ItemStack(item);
                var style = DaggerStyle.forBlueprint(id);
                if (style != null) style.apply(preview);
                CustomBlueprints.apply(preview, id);
                var pose = graphics.pose();
                pose.pushPose();
                boolean spear = DaggerStyle.isSpear(selected.category());
                boolean axeHead = familyOf(selected).equals("axe") && selected.part().equals("head");
                pose.translate(x + (axeHead ? 114 : spear ? 139 : 147), y + (axeHead ? 2 : spear ? 27 : 35), 0);
                float zoom = axeHead ? 8 : spear ? 5 : 4;
                pose.scale(zoom, zoom, 1);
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
        Component path = category != null ? categoryName(category)
                : family != null ? label("family." + family) : label("root");
        if (part != null) path = path.copy().append(" › ").append(PartBlueprintItem.partName(fittingCategory(category, part), part));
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
