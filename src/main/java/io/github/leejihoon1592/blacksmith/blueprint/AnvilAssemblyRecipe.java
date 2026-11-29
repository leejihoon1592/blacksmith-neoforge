package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.alloy.AlloyTrial;
import io.github.leejihoon1592.blacksmith.item.MetalIngotItem;
import io.github.leejihoon1592.blacksmith.research.thermal.MaterialPhysics;
import io.github.leejihoon1592.blacksmith.smelting.AlloyCasting;
import io.github.leejihoon1592.blacksmith.smelting.MetalPalette;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

final class AnvilAssemblyRecipe extends CustomRecipe {
    AnvilAssemblyRecipe(CraftingBookCategory category) { super(category); }

    @Override public boolean matches(CraftingInput input, Level level) { return !result(input).isEmpty(); }

    @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return result(input);
    }

    private static ItemStack result(CraftingInput input) {
        if (input.width() != 3 || input.height() != 3) return ItemStack.EMPTY;
        ItemStack ingot = input.getItem(0);
        for (int slot : new int[]{1, 2, 6, 7, 8}) {
            if (!ItemStack.isSameItemSameComponents(ingot, input.getItem(slot))) return ItemStack.EMPTY;
        }
        boolean right = input.getItem(3).is(Items.SAND);
        if (!input.getItem(right ? 3 : 4).is(Items.SAND)) return ItemStack.EMPTY;
        if (!right && !input.getItem(5).is(Items.SAND)) return ItemStack.EMPTY;

        CompoundTag material = material(ingot);
        if (material.isEmpty() || !matchesBlock(ingot, input.getItem(right ? 4 : 3))
                || (right && !matchesBlock(ingot, input.getItem(5)))) return ItemStack.EMPTY;

        ItemStack result = new ItemStack(right ? BlueprintTable.ANVIL_RIGHT_ITEM.get() : BlueprintTable.ANVIL_ITEM.get());
        CustomData.update(DataComponents.CUSTOM_DATA, result, tag -> tag.put("AnvilMaterial", material));
        return result;
    }

    private static boolean matchesBlock(ItemStack ingot, ItemStack block) {
        if (ingot.is(AlloyTrial.ALLOY_INGOT.get())) {
            return block.is(AlloyTrial.ALLOY_BLOCK.get()) && AlloyCasting.ingotData(ingot).equals(AlloyCasting.ingotData(block));
        }
        if (block.isEmpty()) return false;
        var id = BuiltInRegistries.ITEM.getKey(ingot.getItem());
        return BuiltInRegistries.ITEM.getKey(block.getItem()).equals(
                ResourceLocation.fromNamespaceAndPath(id.getNamespace(),
                        id.getPath().substring(0, id.getPath().length() - 6) + "_block"));
    }

    private static CompoundTag material(ItemStack ingot) {
        if (ingot.is(AlloyTrial.ALLOY_INGOT.get())) {
            var data = AlloyCasting.ingotData(ingot);
            return data.contains("Color") && data.contains("Durability") ? data : new CompoundTag();
        }
        var data = new CompoundTag();
        var id = BuiltInRegistries.ITEM.getKey(ingot.getItem());
        if (ingot.is(Items.IRON_INGOT)) {
            data.putInt("Color", MetalPalette.color(""));
        } else if (ingot.getItem() instanceof MetalIngotItem metal && id.getPath().endsWith("_ingot")) {
            var stats = metal.baseStats();
            int weight = MaterialPhysics.weight(stats);
            data.putDouble("Durability", stats.durability());
            data.putDouble("Polish", stats.polish());
            data.putDouble("Hardness", stats.hardness());
            data.putDouble("Elasticity", stats.elasticity());
            data.putDouble("Conductivity", stats.conductivity());
            data.putInt("Weight", weight);
            data.putInt("Difficulty", MaterialPhysics.difficulty(stats, weight));
            data.putInt("MeltingPoint", MaterialPhysics.meltingPoint(stats));
            data.putInt("ForgingMinimum", MaterialPhysics.forgingMinimum(stats));
            data.putInt("ForgingMaximum", MaterialPhysics.forgingMaximum(stats));
            data.putInt("Color", MetalPalette.colorForIndex(MetalPalette.indexForIngot(id.getPath())));
        } else return data;
        data.putString("Material", id.toString());
        return data;
    }

    @Override public boolean canCraftInDimensions(int width, int height) { return width >= 3 && height >= 3; }
    @Override public RecipeSerializer<?> getSerializer() { return BlueprintTable.ANVIL_RECIPE.get(); }
}
