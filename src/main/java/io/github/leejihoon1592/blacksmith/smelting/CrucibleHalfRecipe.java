package io.github.leejihoon1592.blacksmith.smelting;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

// Vanilla shaped recipes accept a horizontal reflection, but these halves are handed.
final class CrucibleHalfRecipe extends ShapedRecipe {
    private final ShapedRecipe source;

    private CrucibleHalfRecipe(ShapedRecipe source) {
        super(source.getGroup(), source.category(), source.pattern, source.getResultItem(null), source.showNotification());
        this.source = source;
    }

    @Override public boolean matches(CraftingInput input, Level level) {
        if (input.width() != getWidth() || input.height() != getHeight()) return false;
        var ingredients = getIngredients();
        for (int i = 0; i < ingredients.size(); i++) {
            if (!ingredients.get(i).test(input.getItem(i))) return false;
        }
        return true;
    }

    @Override public RecipeSerializer<?> getSerializer() {
        return SmeltingBlocks.CRUCIBLE_HALF.get();
    }

    static final class Serializer implements RecipeSerializer<CrucibleHalfRecipe> {
        @Override public MapCodec<CrucibleHalfRecipe> codec() {
            return SHAPED_RECIPE.codec().xmap(CrucibleHalfRecipe::new, r -> r.source);
        }

        @Override public StreamCodec<RegistryFriendlyByteBuf, CrucibleHalfRecipe> streamCodec() {
            return SHAPED_RECIPE.streamCodec().map(CrucibleHalfRecipe::new, r -> r.source);
        }
    }
}
