package io.github.leejihoon1592.blacksmith.alloy;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

final class CruciblePartRecipe extends CustomRecipe {
    CruciblePartRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return part(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        var part = part(input);
        return part == null ? ItemStack.EMPTY : new ItemStack(part.get());
    }

    private static DeferredHolder<Item, Item> part(CraftingInput input) {
        if (input.height() != 3 || input.ingredientCount() != 3) return null;
        int pattern = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (!stack.is(Items.CLAY_BALL)) return null;
            pattern |= 1 << i;
        }
        // CraftingInput has already trimmed empty outer columns.
        return switch (input.width()) {
            case 1 -> AlloyTrial.STRAIGHT_WALL;
            case 2 -> switch (pattern) {
                case 41 -> AlloyTrial.UPPER_LEFT;
                case 22 -> AlloyTrial.UPPER_RIGHT;
                default -> null;
            };
            case 3 -> switch (pattern) {
                case 273 -> AlloyTrial.LOWER_LEFT;
                case 84 -> AlloyTrial.LOWER_RIGHT;
                default -> null;
            };
            default -> null;
        };
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return AlloyTrial.CRUCIBLE_PART_RECIPE.get();
    }
}
