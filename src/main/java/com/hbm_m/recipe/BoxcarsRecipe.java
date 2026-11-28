package com.hbm_m.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

import java.util.List;

/** Ordered ingredients in occupied slots, read left to right and then top to bottom. */
public final class BoxcarsRecipe implements Recipe<CraftingContainer> {
    private final ResourceLocation id;
    private final List<Ingredient> inputs;
    private final ItemStack result;

    private BoxcarsRecipe(ResourceLocation id, List<Ingredient> inputs, ItemStack result) {
        if (inputs.isEmpty() || inputs.size() > 4 || inputs.contains(Ingredient.EMPTY) || result.getCount() != 1) {
            throw new IllegalArgumentException("Boxcars recipes need one to four ingredients and a single result");
        }
        this.id = id;
        this.inputs = List.copyOf(inputs);
        this.result = result.copy();
    }

    @Override
    public boolean matches(CraftingContainer grid, Level level) {
        if (!canCraftInDimensions(grid.getWidth(), grid.getHeight())) return false;
        int index = 0;
        for (int slot = 0; slot < grid.getContainerSize(); slot++) {
            ItemStack stack = grid.getItem(slot);
            if (stack.isEmpty()) continue;
            if (index == inputs.size() || !inputs.get(index++).test(stack)) return false;
        }
        return index == inputs.size();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width == 2 && height == 2;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        var ingredients = NonNullList.<Ingredient>create();
        ingredients.addAll(inputs);
        return ingredients;
    }

    @Override public ItemStack assemble(CraftingContainer grid, RegistryAccess registryAccess) { return result.copy(); }
    @Override public ItemStack getResultItem(RegistryAccess registryAccess) { return result.copy(); }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeType<?> getType() { return ModRecipes.BOXCARS_TYPE.get(); }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipes.BOXCARS_SERIALIZER.get(); }
    @Override public boolean isSpecial() { return true; }

    public static final class Serializer implements RecipeSerializer<BoxcarsRecipe> {
        @Override
        public BoxcarsRecipe fromJson(ResourceLocation id, JsonObject json) {
            var ingredients = GsonHelper.getAsJsonArray(json, "ingredients");
            if (ingredients.isEmpty() || ingredients.size() > 4) {
                throw new JsonSyntaxException("Expected one to four Boxcars ingredients");
            }
            var inputs = ingredients.asList().stream().map(Ingredient::fromJson).toList();
            return new BoxcarsRecipe(id, inputs,
                    ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result")));
        }

        @Override
        public BoxcarsRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            int size = buf.readVarInt();
            if (size < 1 || size > 4) throw new IllegalArgumentException("Invalid Boxcars ingredient count");
            var ingredients = NonNullList.withSize(size, Ingredient.EMPTY);
            for (int i = 0; i < size; i++) ingredients.set(i, Ingredient.fromNetwork(buf));
            return new BoxcarsRecipe(id, ingredients, buf.readItem());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, BoxcarsRecipe recipe) {
            buf.writeVarInt(recipe.inputs.size());
            recipe.inputs.forEach(ingredient -> ingredient.toNetwork(buf));
            buf.writeItem(recipe.result);
        }
    }
}
