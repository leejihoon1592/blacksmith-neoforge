package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.smelting.MetalPalette;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

final class ForgingToolRecipe extends CustomRecipe {
    private static final String MATERIAL = "ToolMaterial";

    ForgingToolRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override public boolean matches(CraftingInput input, Level level) {
        return !result(input).isEmpty();
    }

    @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return result(input);
    }

    private static ItemStack result(CraftingInput input) {
        if (input.height() != 2) return ItemStack.EMPTY;
        if (input.width() == 2) {
            if (input.getItem(1).isEmpty() && input.getItem(2).isEmpty()) {
                return tongs(input.getItem(0), input.getItem(3));
            }
            if (input.getItem(0).isEmpty() && input.getItem(3).isEmpty()) {
                return tongs(input.getItem(1), input.getItem(2));
            }
        } else if (input.width() == 3 && input.getItem(3).isEmpty()
                && input.getItem(4).is(Items.STICK) && input.getItem(5).isEmpty()) {
            ItemStack ingot = input.getItem(0);
            if (sameIngot(ingot, input.getItem(1)) && sameIngot(ingot, input.getItem(2))) {
                return withMaterial(new ItemStack(BlueprintTable.HAMMER.get()), ingot);
            }
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack tongs(ItemStack first, ItemStack second) {
        return sameIngot(first, second) ? withMaterial(new ItemStack(BlueprintTable.TONGS.get()), first) : ItemStack.EMPTY;
    }

    private static boolean sameIngot(ItemStack first, ItemStack second) {
        return !first.isEmpty() && ItemStack.isSameItemSameComponents(first, second);
    }

    private static ItemStack withMaterial(ItemStack tool, ItemStack ingot) {
        var material = AnvilAssemblyRecipe.material(ingot);
        if (material.isEmpty()) return ItemStack.EMPTY;
        CustomData.update(DataComponents.CUSTOM_DATA, tool, data -> data.put(MATERIAL, material));
        return tool;
    }

    static int color(ItemStack stack) {
        var material = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getCompound(MATERIAL);
        return material.contains("Color") ? material.getInt("Color") : MetalPalette.color("");
    }

    @Override public boolean canCraftInDimensions(int width, int height) { return width >= 2 && height >= 2; }
    @Override public RecipeSerializer<?> getSerializer() { return BlueprintTable.FORGING_TOOL_RECIPE.get(); }
}
