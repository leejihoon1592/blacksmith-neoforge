package io.github.leejihoon1592.blacksmith.blueprint;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

final class PartBlueprintItem extends Item {
    PartBlueprintItem(Properties properties) { super(properties); }

    static ItemStack create(String category, String part, String variant, String model) {
        var stack = new ItemStack(BlueprintTable.BLUEPRINT.get());
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putString("Category", category);
            tag.putString("Part", part);
            tag.putString("Variant", variant);
            tag.putString("Model", model);
        });
        return stack;
    }

    static boolean isUsable(ItemStack stack) {
        if (!stack.is(BlueprintTable.BLUEPRINT.get())) return false;
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        var model = ResourceLocation.tryParse(data.getString("Model"));
        return model != null && model.getNamespace().equals("blacksmith")
                && BlueprintMenu.modelExists(model.getPath())
                && model.getPath().equals("blueprints/" + data.getString("Category") + "/"
                        + data.getString("Part") + "/" + data.getString("Variant"));
    }

    @Override
    public Component getName(ItemStack stack) {
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!data.contains("Model")) return super.getName(stack);
        return Component.translatable("item.blacksmith.part_blueprint.named",
                categoryName(data.getString("Category"), data.getString("Part"), data.getString("Model")),
                partName(data.getString("Category"), data.getString("Part")),
                variantName(data.getString("Category"), data.getString("Part"), data.getString("Variant")));
    }

    static Component workpieceName(ItemStack blueprint) {
        var data = blueprint.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return Component.translatable("gui.blacksmith.forging.workpiece",
                categoryName(data.getString("Category"), data.getString("Part"), data.getString("Model")),
                partName(data.getString("Category"), data.getString("Part")),
                variantName(data.getString("Category"), data.getString("Part"), data.getString("Variant")));
    }

    private static Component categoryName(String category, String part, String model) {
        var style = DaggerStyle.forBlueprint(model);
        if ("blade".equals(part) && DaggerStyle.isSpear(category) && style != null && style.slashingSpearBlade) {
            return name("category", category + ".slashing");
        }
        return name("category", category);
    }

    static Component partName(String category, String part) {
        if (("axe".equals(category) || "two_handed_axe".equals(category)) && "head".equals(part)) return Component.translatable("item.blacksmith.axe_head");
        return name("part", DaggerStyle.isSpear(category) ? category + "." + part : part);
    }

    static Component variantName(String category, String part, String variant) {
        if (CustomBlueprints.isCustom(variant)) return Component.literal(variant.substring("custom_".length()));
        if ("axe".equals(category) || "two_handed_axe".equals(category)) return Component.literal(variant);
        return name("variant", DaggerStyle.isSpear(category) ? category + "." + part + "." + variant : variant);
    }

    static Component name(String kind, String id) {
        return Component.translatableWithFallback("gui.blacksmith.blueprint." + kind + "." + id, id.replace('_', ' '));
    }
}
