package com.hbm_m.datagen.recipes;

import com.google.gson.JsonObject;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.datagen.recipes.custom.AssemblerRecipeBuilder;
import com.hbm_m.datagen.recipes.custom.ChemicalPlantRecipeBuilder;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.CombinationOvenRecipe;
import java.util.function.Consumer;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.jetbrains.annotations.Nullable;

/** Source acquisition for all three previously blocked Solidifier oil families. */
public final class OilAcquisitionRecipes {
    private OilAcquisitionRecipes(){}
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static TagKey<Item> tag(String path){return TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge",path));}
    public static void generate(Consumer<FinishedRecipe> out){
        // The sole original7steel→8canonical producer preserves the existing
        // crafting/deco_steel_scaffold recipe ID in ModVanillaRecipeProvider.
        // Both published world-block IDs remain distinct and recoverable.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS,ModBlocks.STEEL_SCAFFOLD.get())
                .requires(ModBlocks.DECO_STEEL_SCAFFOLD.get())
                .unlockedBy("has_decorative_scaffold",InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.DECO_STEEL_SCAFFOLD.get()))
                .save(out,id("oil_acquisition/steel_scaffold"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS,ModBlocks.DECO_STEEL_SCAFFOLD.get())
                .requires(ModBlocks.STEEL_SCAFFOLD.get())
                .unlockedBy("has_canonical_scaffold",InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.STEEL_SCAFFOLD.get()))
                .save(out,id("oil_acquisition/decorative_scaffold"));
        // AssemblyMachineRecipes316-319. Source SHELL=4ingots(MaterialShapes33);
        // current real SHELL mold=1000mB/one ingot(MoldCastingRecipes52/75).
        // Preserve the existing producer ID, replacing its underweight6-shell bill.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.CRACKING_TOWER.get()),200,100)
                .addIngredient(ModBlocks.STEEL_SCAFFOLD.get().asItem(),16).addIngredient(ModItems.SHELL_STEEL.get(),24)
                .addIngredient(Ingredient.of(tag("ingots/desh")),12).addIngredient(Ingredient.of(tag("ingots/niobium")),4)
                .save(out,"crackingtower");
        // CombinationRecipes58-59; TileEntityFurnaceCombination37 consumes20kTU,
        // NOT20kFE or fixed ticks. The distinct genuine WOOD briquette route
        // is restored separately in CombinationCompletionRecipes.
        wood(out,"log_pyrolysis",Ingredient.of(ItemTags.LOGS),new ItemStack(Items.CHARCOAL),250);
        wood(out,"sapling_pyrolysis",Ingredient.of(ItemTags.SAPLINGS),new ItemStack(ModItems.WOOD_ASH_POWDER.get()),50);
        // Original ChemicalPlantRecipes388-392. Preserve both earned coproducts.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100,10000)
                .addItemInput(Ingredient.of(ModItems.EGG_BALEFIRE_SHARD.get()),1)
                .addFluidInput(ModFluids.KEROSENE.getSource(),6000)
                .addItemOutput(new ItemStack(ModItems.POWDER_BALEFIRE.get()))
                .addFluidOutput(ModFluids.BALEFIRE.getSource(),8000).withIconFluid(ModFluids.BALEFIRE.getSource())
                .save(out,"chemplant/chem_balefire");
    }
    private static void wood(Consumer<FinishedRecipe> out,String path,Ingredient input,ItemStack output,int amount){
        out.accept(new FinishedRecipe(){
            @Override public void serializeRecipeData(JsonObject json){
                json.add("ingredient",input.toJson());json.addProperty("count",1);json.addProperty("heat",20000);
                var result=new JsonObject();result.addProperty("item",BuiltInRegistries.ITEM.getKey(output.getItem()).toString());result.addProperty("count",output.getCount());json.add("result",result);
                var fluid=new JsonObject();fluid.addProperty("fluid",BuiltInRegistries.FLUID.getKey(ModFluids.WOODOIL.getSource()).toString());fluid.addProperty("amount",amount);json.add("fluid_output",fluid);
            }
            @Override public ResourceLocation getId(){return id("combination_oven/"+path);}
            @Override public RecipeSerializer<?> getType(){return CombinationOvenRecipe.Serializer.INSTANCE;}
            @Override public @Nullable JsonObject serializeAdvancement(){return null;}
            @Override public @Nullable ResourceLocation getAdvancementId(){return null;}
        });
    }
}
