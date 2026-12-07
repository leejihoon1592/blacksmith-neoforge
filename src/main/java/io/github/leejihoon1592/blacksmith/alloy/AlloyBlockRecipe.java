package io.github.leejihoon1592.blacksmith.alloy;

import io.github.leejihoon1592.blacksmith.smelting.AlloyCasting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

final class AlloyBlockRecipe extends CustomRecipe {
    AlloyBlockRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !result(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return result(input);
    }

    private static ItemStack result(CraftingInput input) {
        if (input.width() != 3 || input.height() != 3) return ItemStack.EMPTY;
        ItemStack first = input.getItem(0);
        if (!first.is(AlloyTrial.ALLOY_INGOT.get())) return ItemStack.EMPTY;
        CompoundTag alloy = AlloyCasting.ingotData(first);
        if (alloy.isEmpty()) return ItemStack.EMPTY;

        for (int slot = 1; slot < input.size(); slot++) {
            ItemStack ingot = input.getItem(slot);
            if (!ingot.is(AlloyTrial.ALLOY_INGOT.get()) || !alloy.equals(AlloyCasting.ingotData(ingot))) {
                return ItemStack.EMPTY;
            }
        }

        ItemStack block = new ItemStack(AlloyTrial.ALLOY_BLOCK.get());
        block.set(DataComponents.CUSTOM_DATA, first.get(DataComponents.CUSTOM_DATA));
        return block;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return AlloyTrial.ALLOY_BLOCK_RECIPE.get();
    }
}
