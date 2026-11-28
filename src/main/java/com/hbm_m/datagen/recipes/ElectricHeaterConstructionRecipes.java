package com.hbm_m.datagen.recipes;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.AnvilRecipe;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.jetbrains.annotations.Nullable;

/** Original AnvilRecipes291-298: tier3 construction, not an assembler shortcut. */
public final class ElectricHeaterConstructionRecipes {
    private ElectricHeaterConstructionRecipes(){}
    public static void generate(Consumer<FinishedRecipe> out){
        out.accept(new FinishedRecipe(){
            @Override public void serializeRecipeData(JsonObject json){
                json.addProperty("tier","oil");json.addProperty("overlay","construction");
                var requirements=new JsonArray();
                requirements.add(requirement("tag","forge:ingots/plastic",4));
                requirements.add(requirement("tag","forge:ingots/copper",8));
                requirements.add(requirement("tag","forge:plates/steel",8));
                requirements.add(requirement("item",BuiltInRegistries.ITEM.getKey(ModItems.COIL_TUNGSTEN.get()).toString(),8));
                requirements.add(requirement("item",BuiltInRegistries.ITEM.getKey(ModItems.INTEGRATED_CIRCUIT.get()).toString(),1));
                json.add("requirements",requirements);
                var output=new JsonObject();output.addProperty("item",BuiltInRegistries.ITEM.getKey(ModBlocks.ELECTRIC_HEATER.get().asItem()).toString());
                var outputs=new JsonArray();outputs.add(output);json.add("outputs",outputs);
            }
            @Override public ResourceLocation getId(){return ResourceLocation.fromNamespaceAndPath("hbm_m","anvil/oil/electric_heater");}
            @Override public RecipeSerializer<?> getType(){return AnvilRecipe.Serializer.INSTANCE;}
            @Override public @Nullable JsonObject serializeAdvancement(){return null;}
            @Override public @Nullable ResourceLocation getAdvancementId(){return null;}
        });
    }
    private static JsonObject requirement(String kind,String value,int count){
        var ingredient=new JsonObject();ingredient.addProperty(kind,value);
        var requirement=new JsonObject();requirement.add("ingredient",ingredient);requirement.addProperty("count",count);return requirement;
    }
}
