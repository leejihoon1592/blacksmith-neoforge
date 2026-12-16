package io.github.leejihoon1592.blacksmith.blueprint;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/** Model data IDs are stored on forged parts. Keep them stable. */
public enum DaggerStyle {
    CLASSIC(0, "classic"),
    JAMBIYA(1, "jambiya"),
    KRIS(2, "kris"),
    XIPHOS(3, "xiphos"),
    TANTO(4, "tanto"),
    PAEDO(5, "paedo"),
    DIRK(6, "dirk"),
    SHORT_DAGGER(7, "short_dagger"),
    STILETTO(8, "stiletto"),
    CRESCENT(9, "crescent"),
    RING_DAGGER(10, "ring_dagger"),
    HOOK_DAGGER(11, "hook_dagger"),
    CLIP_DAGGER(12, "clip_dagger"),
    SHORT_SWORD_01(13, "short_sword_01"),
    SHORT_SWORD_02(14, "short_sword_02"),
    SHORT_SWORD_03(15, "short_sword_03"),
    SHORT_SWORD_04(16, "short_sword_04"),
    SHORT_SWORD_05(17, "short_sword_05"),
    SHORT_SWORD_06(18, "short_sword_06"),
    SHORT_SWORD_07(19, "short_sword_07"),
    SHORT_SWORD_08(20, "short_sword_08"),
    SHORT_SWORD_09(21, "short_sword_09"),
    SHORT_SWORD_10(22, "short_sword_10"),
    SHORT_SWORD_11(23, "short_sword_11"),
    SHORT_SWORD_12(24, "short_sword_12"),
    SHORT_SWORD_13(25, "short_sword_13"),
    SHORT_SWORD_14(26, "short_sword_14"),
    SHORT_SWORD_15(27, "short_sword_15"),
    SHORT_SWORD_16(28, "short_sword_16"),
    SHORT_SWORD_17(29, "short_sword_17"),
    SHORT_SWORD_18(30, "short_sword_18"),
    LONG_SWORD_01(31, "long_sword_01"),
    LONG_SWORD_02(32, "long_sword_02"),
    LONG_SWORD_03(33, "long_sword_03"),
    LONG_SWORD_04(34, "long_sword_04"),
    LONG_SWORD_05(35, "long_sword_05"),
    LONG_SWORD_06(36, "long_sword_06"),
    LONG_SWORD_07(37, "long_sword_07"),
    LONG_SWORD_08(38, "long_sword_08"),
    LONG_SWORD_09(39, "long_sword_09"),
    LONG_SWORD_10(40, "long_sword_10"),
    LONG_SWORD_11(41, "long_sword_11"),
    LONG_SWORD_12(42, "long_sword_12"),
    LONG_SWORD_13(43, "long_sword_13"),
    GREAT_SWORD_01(44, "great_sword_01"),
    GREAT_SWORD_02(45, "great_sword_02"),
    GREAT_SWORD_03(46, "great_sword_03"),
    GREAT_SWORD_04(47, "great_sword_04"),
    GREAT_SWORD_05(48, "great_sword_05"),
    GREAT_SWORD_06(49, "great_sword_06"),
    GREAT_SWORD_07(50, "great_sword_07"),
    GREAT_SWORD_08(51, "great_sword_08"),
    GREAT_SWORD_09(52, "great_sword_09"),
    GREAT_SWORD_10(53, "great_sword_10"),
    ULTRA_GREAT_SWORD_01(54, "ultra_great_sword_01"),
    ULTRA_GREAT_SWORD_02(55, "ultra_great_sword_02"),
    ULTRA_GREAT_SWORD_03(56, "ultra_great_sword_03"),
    ULTRA_GREAT_SWORD_04(57, "ultra_great_sword_04"),
    ULTRA_GREAT_SWORD_05(58, "ultra_great_sword_05"),
    ULTRA_GREAT_SWORD_06(59, "ultra_great_sword_06"),
    ULTRA_GREAT_SWORD_07(60, "ultra_great_sword_07"),
    ULTRA_GREAT_SWORD_08(61, "ultra_great_sword_08"),
    ULTRA_GREAT_SWORD_09(62, "ultra_great_sword_09"),
    ULTRA_GREAT_SWORD_10(63, "ultra_great_sword_10"),
    ULTRA_GREAT_SWORD_11(64, "ultra_great_sword_11"),
    ULTRA_GREAT_SWORD_12(65, "ultra_great_sword_12"),
    SHORT_SPEAR_01(66, "short_spear_01"),
    SHORT_SPEAR_02(67, "short_spear_02"),
    SHORT_SPEAR_03(68, "short_spear_03"),
    SHORT_SPEAR_04(69, "short_spear_04"),
    SHORT_SPEAR_05(70, "short_spear_05"),
    LONG_SPEAR_01(71, "long_spear_01"),
    LONG_SPEAR_02(72, "long_spear_02"),
    LONG_SPEAR_03(73, "long_spear_03"),
    LONG_SPEAR_04(74, "long_spear_04"),
    LONG_SPEAR_05(75, "long_spear_05"),
    LONG_SPEAR_GUANDAO(76, "long_spear_guandao", true),
    LONG_SPEAR_YANYUEDAO(77, "long_spear_yanyuedao", true),
    LONG_SPEAR_PODAO(78, "long_spear_podao", true),
    LONG_SPEAR_MIAODAO(79, "long_spear_miaodao", true),
    LONG_SPEAR_GLAIVE(80, "long_spear_glaive", true),
    SHORT_SPEAR_GUANDAO(81, "short_spear_guandao", true),
    SHORT_SPEAR_YANYUEDAO(82, "short_spear_yanyuedao", true),
    SHORT_SPEAR_PODAO(83, "short_spear_podao", true),
    SHORT_SPEAR_MIAODAO(84, "short_spear_miaodao", true),
    SHORT_SPEAR_GLAIVE(85, "short_spear_glaive", true),
    SHORT_SPEAR_SWORD_BLADE(86, "short_spear_sword_blade", true),
    LONG_SPEAR_SWORD_BLADE(87, "long_spear_sword_blade", true),
    SHORT_SPEAR_CROSS_BLADE(88, "short_spear_cross_blade"),
    LONG_SPEAR_CROSS_BLADE(89, "long_spear_cross_blade"),
    SHORT_SPEAR_SWORD_BLADE_2(90, "short_spear_sword_blade_2"),
    LONG_SPEAR_SWORD_BLADE_2(91, "long_spear_sword_blade_2"),
    MACE_ROUND(92, "mace_round"),
    MACE_MELON_FLANGED(93, "mace_melon_flanged"),
    MACE_DIAMOND_FLANGED(94, "mace_diamond_flanged"),
    MACE_DOUBLE_FLANGED(95, "mace_double_flanged"),
    MACE_MORNINGSTAR(96, "mace_morningstar"),
    MACE_RINGED(97, "mace_ringed"),
    MACE_STUDDED_CLUB(98, "mace_studded_club"),
    MACE_SPIKED_CYLINDER(99, "mace_spiked_cylinder"),
    HEAVY_MACE_FLARED(100, "heavy_mace_flared"),
    HEAVY_MACE_CRESTED(101, "heavy_mace_crested"),
    HEAVY_MACE_BLOCK(102, "heavy_mace_block"),
    HEAVY_MACE_BANDED(103, "heavy_mace_banded"),
    AXE_1(105, "axe_1"),
    AXE_2(104, "axe_2"),
    AXE_3(106, "axe_3"),
    AXE_4(107, "axe_4"),
    AXE_5(108, "axe_5"),
    AXE_6(109, "axe_6");

    static final List<String> PART_NAMES = List.of("blade", "guard", "grip", "pommel");
    private static final DaggerStyle[] STYLES = values();
    final String id;
    private final int modelData;
    final boolean slashingSpearBlade;

    DaggerStyle(int modelData, String id) {
        this(modelData, id, false);
    }

    DaggerStyle(int modelData, String id, boolean slashingSpearBlade) {
        this.slashingSpearBlade = slashingSpearBlade;
        this.modelData = modelData;
        this.id = id;
    }

    static List<Item> parts() {
        return List.of(BlueprintTable.FORGED_BLADE.get(), BlueprintTable.DAGGER_GUARD.get(),
                BlueprintTable.DAGGER_GRIP.get(), BlueprintTable.DAGGER_POMMEL.get());
    }

    static List<Item> shortSwordParts() {
        return List.of(BlueprintTable.SHORT_SWORD_BLADE.get(), BlueprintTable.SHORT_SWORD_GUARD.get(),
                BlueprintTable.SHORT_SWORD_GRIP.get(), BlueprintTable.SHORT_SWORD_POMMEL.get());
    }

    public static boolean hasSlashingSpearBlade(ItemStack weapon) {
        if (!weapon.is(BlueprintTable.SHORT_SPEAR.get()) && !weapon.is(BlueprintTable.LONG_SPEAR.get())) {
            return false;
        }
        var contents = weapon.getOrDefault(DataComponents.CONTAINER,
                net.minecraft.world.item.component.ItemContainerContents.EMPTY);
        return contents.stream().findFirst().map(blade -> of(blade).slashingSpearBlade).orElse(false);
    }

    public static int spearReach(ItemStack weapon) {
        if (weapon.is(BlueprintTable.SHORT_SPEAR.get())) return 3;
        return weapon.is(BlueprintTable.LONG_SPEAR.get()) ? 5 : 0;
    }

    static boolean isSpear(String category) {
        return category.equals("short_spear") || category.equals("long_spear");
    }

    private static int spearPartIndex(Item item, String category) {
        if (category.equals("short_spear")) {
            if (item == BlueprintTable.SHORT_SPEAR_BLADE.get()) return 0;
            if (item == BlueprintTable.SHORT_SPEAR_GRIP.get()) return 2;
            if (item == BlueprintTable.SHORT_SPEAR_POMMEL.get()) return 3;
        } else {
            if (item == BlueprintTable.LONG_SPEAR_BLADE.get()) return 0;
            if (item == BlueprintTable.LONG_SPEAR_GRIP.get()) return 2;
            if (item == BlueprintTable.LONG_SPEAR_POMMEL.get()) return 3;
        }
        return -1;
    }

    static int partIndex(Item item) {
        if (item == BlueprintTable.AXE_HEAD.get() || item == BlueprintTable.TWO_HANDED_MACE_HEAD.get() || item == BlueprintTable.MACE_HEAD.get()) return 0;
        int spearIndex = Math.max(spearPartIndex(item, "short_spear"), spearPartIndex(item, "long_spear"));
        if (spearIndex >= 0) return spearIndex;
        int index = parts().indexOf(item);
        if (index >= 0) return index;
        index = shortSwordParts().indexOf(item);
        if (index >= 0) return index;
        index = longSwordParts().indexOf(item);
        if (index >= 0) return index;
        index = greatSwordParts().indexOf(item);
        return index >= 0 ? index : ultraGreatSwordParts().indexOf(item);
    }

    static boolean isShortSwordPart(ItemStack stack) {
        return shortSwordParts().contains(stack.getItem())
                || (parts().contains(stack.getItem()) && of(stack).category().equals("short_sword"));
    }

    private static List<Item> longSwordParts() {
        return List.of(BlueprintTable.LONG_SWORD_BLADE.get(), BlueprintTable.LONG_SWORD_GUARD.get(),
                BlueprintTable.LONG_SWORD_GRIP.get(), BlueprintTable.LONG_SWORD_POMMEL.get());
    }
    private static List<Item> greatSwordParts() {
        return List.of(BlueprintTable.GREAT_SWORD_BLADE.get(), BlueprintTable.GREAT_SWORD_GUARD.get(),
                BlueprintTable.GREAT_SWORD_GRIP.get(), BlueprintTable.GREAT_SWORD_POMMEL.get());
    }
    private static List<Item> ultraGreatSwordParts() {
        return List.of(BlueprintTable.ULTRA_GREAT_SWORD_BLADE.get(), BlueprintTable.ULTRA_GREAT_SWORD_GUARD.get(),
                BlueprintTable.ULTRA_GREAT_SWORD_GRIP.get(), BlueprintTable.ULTRA_GREAT_SWORD_POMMEL.get());
    }

    static boolean isForgedWeapon(ItemStack stack) {
        return stack.is(BlueprintTable.CLASSIC_DAGGER.get()) || stack.is(BlueprintTable.SHORT_SWORD.get())
                || stack.is(BlueprintTable.LONG_SWORD.get()) || stack.is(BlueprintTable.GREAT_SWORD.get())
                || stack.is(BlueprintTable.ULTRA_GREAT_SWORD.get())
                || stack.is(BlueprintTable.SHORT_SPEAR.get()) || stack.is(BlueprintTable.LONG_SPEAR.get()) || stack.is(BlueprintTable.TWO_HANDED_AXE.get()) || stack.is(BlueprintTable.ONE_HANDED_AXE.get()) || stack.is(BlueprintTable.MACE.get()) || stack.is(BlueprintTable.TWO_HANDED_MACE.get());
    }

    static Item weaponForPart(ItemStack part) {
        return switch (partCategory(part)) {
            case "ultra_great_sword" -> BlueprintTable.ULTRA_GREAT_SWORD.get();
            case "great_sword" -> BlueprintTable.GREAT_SWORD.get();
            case "long_sword" -> BlueprintTable.LONG_SWORD.get();
            case "short_sword" -> BlueprintTable.SHORT_SWORD.get();
            case "short_spear" -> BlueprintTable.SHORT_SPEAR.get();
            case "long_spear" -> BlueprintTable.LONG_SPEAR.get();
            default -> BlueprintTable.CLASSIC_DAGGER.get();
        };
    }

    static int ingotCount(ItemStack part, int slot) {
        return switch (partCategory(part)) {
            case "ultra_great_sword" -> slot == 0 ? 8 : 6;
            case "great_sword" -> switch (slot) {
                case 0 -> 6;
                case 3 -> 3;
                default -> 4;
            };
            case "long_sword" -> slot == 0 ? 4 : 3;
            case "short_sword" -> switch (slot) {
                case 0 -> 3;
                case 1 -> 2;
                default -> 1;
            };
            case "short_spear", "long_spear" -> slot == 0 ? 7 : 4;
            case "two_handed_mace" -> 10;
            case "mace" -> slot == 0 ? 6 : 3;
            default -> slot == 0 ? 2 : 1;
        };
    }

    public static String partCategory(ItemStack stack) {
        if (stack.is(BlueprintTable.TWO_HANDED_MACE_HEAD.get())) return "two_handed_mace";
        if (stack.is(BlueprintTable.AXE_HEAD.get())) return "axe";
        if (stack.is(BlueprintTable.MACE_HEAD.get())) return "mace";
        if (spearPartIndex(stack.getItem(), "short_spear") >= 0) return "short_spear";
        if (spearPartIndex(stack.getItem(), "long_spear") >= 0) return "long_spear";
        if (partIndex(stack.getItem()) < 0) return "";
        if (ultraGreatSwordParts().contains(stack.getItem())) return "ultra_great_sword";
        if (greatSwordParts().contains(stack.getItem())) return "great_sword";
        if (longSwordParts().contains(stack.getItem())) return "long_sword";
        return isShortSwordPart(stack) ? "short_sword" : "dagger";
    }

    static DaggerStyle forBlueprint(String model) {
        if (model.startsWith("blacksmith:blueprints/") && CustomBlueprints.isCustom(model)) {
            String template = CustomBlueprints.template(model.substring("blacksmith:".length()));
            return template == null ? null : forBlueprint(template);
        }
        model = numberedAxeBlueprint(model.replace("blueprints/two_handed_axe/head/", "blueprints/axe/head/"));
        int slash = model.lastIndexOf('/');
        if (slash < 0) return null;
        String id = model.substring(slash + 1);
        if (model.startsWith("blacksmith:blueprints/axe/head/")) id = "axe_" + id;
        if (model.startsWith("blacksmith:blueprints/mace/head/")) id = "mace_" + id;
        if (model.startsWith("blacksmith:blueprints/two_handed_mace/head/")) id = "heavy_mace_" + id;
        for (DaggerStyle style : STYLES) {
            if (style.id.equals(id)) return style;
        }
        return null;
    }

    static String numberedAxeBlueprint(String model) {
        String prefix = "blueprints/axe/head/";
        String path = model.startsWith("blacksmith:") ? model.substring("blacksmith:".length()) : model;
        if (!path.startsWith(prefix)) return model;
        String variant = switch (path.substring(prefix.length())) {
            case "hooked" -> "1";
            case "wedge" -> "2";
            case "double_bit" -> "3";
            default -> null;
        };
        return variant == null ? model : model.substring(0, model.lastIndexOf('/') + 1) + variant;
    }

    static Item forgedPart(String model) {
        if (model.startsWith("blacksmith:blueprints/") && CustomBlueprints.isCustom(model)) {
            String template = CustomBlueprints.template(model.substring("blacksmith:".length()));
            return template == null ? null : forgedPart("blacksmith:" + template);
        }
        DaggerStyle style = forBlueprint(model);
        if (style == null) return null;
        if (style.category().equals("axe")) {
            return numberedAxeBlueprint(model.replace("blueprints/two_handed_axe/head/", "blueprints/axe/head/"))
                    .equals("blacksmith:blueprints/axe/head/" + style.id.substring(4))
                    ? BlueprintTable.AXE_HEAD.get() : null;
        }
        if (style.category().equals("two_handed_mace")) {
            return model.equals("blacksmith:blueprints/two_handed_mace/head/" + style.id.substring("heavy_mace_".length()))
                    ? BlueprintTable.TWO_HANDED_MACE_HEAD.get() : null;
        }
        if (style.category().equals("mace")) {
            return model.equals("blacksmith:blueprints/mace/head/" + style.id.substring("mace_".length()))
                    ? BlueprintTable.MACE_HEAD.get() : null;
        }
        for (int i = 0; i < PART_NAMES.size(); i++) {
            if (model.equals("blacksmith:blueprints/" + style.category() + "/" + PART_NAMES.get(i) + "/" + style.id)) {
                return switch (style.category()) {
                    case "ultra_great_sword" -> ultraGreatSwordParts().get(i);
                    case "great_sword" -> greatSwordParts().get(i);
                    case "long_sword" -> longSwordParts().get(i);
                    case "short_sword" -> shortSwordParts().get(i);
                    case "short_spear" -> switch (i) {
                        case 0 -> BlueprintTable.SHORT_SPEAR_BLADE.get();
                        case 2 -> BlueprintTable.SHORT_SPEAR_GRIP.get();
                        case 3 -> BlueprintTable.SHORT_SPEAR_POMMEL.get();
                        default -> null;
                    };
                    case "long_spear" -> switch (i) {
                        case 0 -> BlueprintTable.LONG_SPEAR_BLADE.get();
                        case 2 -> BlueprintTable.LONG_SPEAR_GRIP.get();
                        case 3 -> BlueprintTable.LONG_SPEAR_POMMEL.get();
                        default -> null;
                    };
                    default -> parts().get(i);
                };
            }
        }
        return null;
    }

    static DaggerStyle of(ItemStack stack) {
        int id = stack.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.DEFAULT).value();
        for (DaggerStyle style : STYLES) {
            if (style.modelData == id) return style;
        }
        return CLASSIC;
    }

    void apply(ItemStack part) {
        if (this != CLASSIC) part.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(modelData));
    }

    Component name(String part) {
        String category = category();
        if (category.equals("two_handed_mace")) return Component.translatable(part.isEmpty() ? "item.blacksmith.two_handed_mace" : "item.blacksmith.two_handed_mace_head");
        if (category.equals("axe")) return Component.translatable(part.isEmpty()
                ? "item.blacksmith.one_handed_axe" : "item.blacksmith.axe_head");
        if (category.equals("mace")) return Component.translatable(part.isEmpty() ? "item.blacksmith.mace" : "item.blacksmith.mace_head");
        if (isSpear(category)) {
            if (part.isEmpty()) return Component.translatable("item.blacksmith." + category);
            return Component.translatable("item.blacksmith." + category + "_" + part);
        }
        if (!category.equals("dagger")) {
            return Component.translatable("item.blacksmith." + category + "_style." + (part.isEmpty() ? "weapon" : part),
                    Integer.parseInt(id.substring(category.length() + 1)));
        }
        return Component.translatable("item.blacksmith.dagger_style." + (part.isEmpty() ? "weapon" : part),
                PartBlueprintItem.name("variant", id));
    }

    String category() {
        if (id.startsWith("heavy_mace_")) return "two_handed_mace";
        if (id.startsWith("axe_")) return "axe";
        if (id.startsWith("mace_")) return "mace";
        if (id.startsWith("short_spear_")) return "short_spear";
        if (id.startsWith("long_spear_")) return "long_spear";
        if (id.startsWith("ultra_great_sword_")) return "ultra_great_sword";
        if (id.startsWith("great_sword_")) return "great_sword";
        if (id.startsWith("long_sword_")) return "long_sword";
        return id.startsWith("short_sword_") ? "short_sword" : "dagger";
    }

    public static Component partName(ItemStack stack, Component fallback) {
        DaggerStyle style = of(stack);
        if (style == CLASSIC) return fallback;
        int part = partIndex(stack.getItem());
        return part < 0 ? fallback : style.name(PART_NAMES.get(part));
    }
}
