package com.hbm_m.datagen.recipes;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hbm_m.item.ModItems;
import java.util.function.Consumer;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

/** Optional additions only. Tinkers already handles standard Forge metal forms. */
public final class TinkersResourceRecipes {
    private TinkersResourceRecipes() {}

    public static void generate(Consumer<FinishedRecipe> writer) {
        melting(writer, "hematite", Ingredient.of(CommonResourceRecipeGenerator.strataTag("hematite")), "iron", 180, 800, 125, true);
        melting(writer, "malachite", Ingredient.of(CommonResourceRecipeGenerator.strataTag("malachite")), "copper", 180, 500, 125, true);
        melting(writer, "bauxite", Ingredient.of(CommonResourceRecipeGenerator.strataTag("bauxite")), "aluminum", 180, 425, 118, true);
        // A recovered chunk is one ingot, not a full ore block. No ore multiplier.
        melting(writer, "malachite_chunk", Ingredient.of(ModItems.MALACHITE_CHUNK.get()), "copper", 90, 500, 45, false);
        melting(writer, "billet_cobalt", Ingredient.of(ModItems.BILLET_COBALT.get()), "cobalt", 60, 950, 40, false);
    }

    private static void melting(Consumer<FinishedRecipe> writer, String name, Ingredient input,
                                String metal, int amount, int temperature, int time, boolean ore) {
        writer.accept(new FinishedRecipe() {
            @Override public void serializeRecipeData(JsonObject json) {
                // Override the default serializer name without loading optional mod classes in datagen.
                json.addProperty("type", ore ? "tconstruct:ore_melting" : "tconstruct:melting");
                JsonArray conditions = new JsonArray();
                JsonObject loaded = new JsonObject();
                loaded.addProperty("type", "forge:mod_loaded");
                loaded.addProperty("modid", "tconstruct");
                conditions.add(loaded);
                json.add("conditions", conditions);
                json.add("ingredient", input.toJson());
                JsonObject result = new JsonObject();
                result.addProperty("fluid", "tconstruct:molten_" + metal);
                result.addProperty("amount", amount);
                json.add("result", result);
                json.addProperty("temperature", temperature);
                json.addProperty("time", time);
                if (ore) json.addProperty("rate", "metal");
            }
            @Override public ResourceLocation getId() { return ResourceLocation.fromNamespaceAndPath("hbm_m", "compat/tconstruct/melting/" + name); }
            @Override public RecipeSerializer<?> getType() { return RecipeSerializer.SHAPELESS_RECIPE; }
            @Override public JsonObject serializeAdvancement() { return null; }
            @Override public ResourceLocation getAdvancementId() { return null; }
        });
    }
}
