package com.hbm_m.datagen.recipes;

import com.google.gson.JsonObject;
import com.hbm_m.datagen.recipes.custom.BlastFurnaceRecipeBuilder;
import com.hbm_m.datagen.recipes.custom.PressRecipeBuilder;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.CokeItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModTags;
import com.hbm_m.recipe.CombinationOvenRecipe;
import java.util.Arrays;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.crafting.ConditionalRecipe;
import net.minecraftforge.common.crafting.conditions.NotCondition;
import net.minecraftforge.common.crafting.conditions.TagEmptyCondition;
import org.jetbrains.annotations.Nullable;

/** Original four ordinary coke pyrolyses and source ANY_COKE material consumers. */
public final class CokeFoundationRecipes {
    private CokeFoundationRecipes(){}
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static TagKey<Item> tag(String path){return TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge",path));}
    private static Ingredient either(String... paths){return Ingredient.fromValues(Arrays.stream(paths).map(path->new Ingredient.TagValue(tag(path))));}
    public static void generate(Consumer<FinishedRecipe> out){
        // CombinationRecipes41-46; TileEntityFurnaceCombination.processTime20k
        // is thermal work, not200ticks and not Forge Energy. COAL.gem is NOT
        // minecraft:coals: charcoal must not become Coal Coke/creosote.
        roast(out,"coal_coke",Ingredient.of(tag("gems/coal")),ModItems.COAL_COKE.get(),100);
        roast(out,"coal_dust_coke",Ingredient.of(tag("dusts/coal")),ModItems.COAL_COKE.get(),100);
        roast(out,"lignite_coke",Ingredient.of(tag("gems/lignite")),ModItems.LIGNITE_COKE.get(),50);
        roast(out,"lignite_dust_coke",Ingredient.of(tag("dusts/lignite")),ModItems.LIGNITE_COKE.get(),50);

        // Original BlastFurnaceRecipes49/51 and getRecipeStacks115-117.
        // One iron ingot/ordinary plate/dust/gem is one full source unit. No
        // nugget/block reinterpretation and no replacement of published rows.
        BlastFurnaceRecipeBuilder.blastFurnaceRecipe(new ItemStack(ModItems.getIngot(ModIngots.STEEL).get()),
                either("ingots/iron","plates/iron","dusts/iron"),CokeItem.anyCokeIngredient())
                .save(out,id("blast_furnace/steel_from_any_coke"));
        // Original IRON.gem compatibility is optional. A pack without real
        // iron gems must never load/display an empty-tag ingredient barrier.
        var gemRecipe=id("blast_furnace/steel_from_iron_gem_any_coke");
        ConditionalRecipe.builder().addCondition(new NotCondition(new TagEmptyCondition("forge:gems/iron")))
                .addRecipe(consumer->BlastFurnaceRecipeBuilder.blastFurnaceRecipe(new ItemStack(ModItems.getIngot(ModIngots.STEEL).get()),
                        Ingredient.of(tag("gems/iron")),CokeItem.anyCokeIngredient()).save(consumer,gemRecipe))
                .build(out,gemRecipe);
        BlastFurnaceRecipeBuilder.blastFurnaceRecipe(new ItemStack(ModItems.getIngot(ModIngots.STEEL).get(),3),
                Ingredient.of(Tags.Items.ORES_IRON),CokeItem.anyCokeIngredient())
                .save(out,id("blast_furnace/steel_from_ore_any_coke"));

        // Original PressRecipes66: one ANY_COKE +reusable FLAT stamp →graphite1.
        // The shared Coke tag includes the existing coal_coke compatibility
        // tag, without adding petroleum/lignite to that distinct identity.
        PressRecipeBuilder.pressRecipe(new ItemStack(ModItems.getIngot(ModIngots.GRAPHITE).get()))
                .stamp(ModTags.Items.STAMPS_FLAT).material(CokeItem.ANY_COKE)
                .save(out,id("graphite_from_coke"));
    }
    private static void roast(Consumer<FinishedRecipe> out,String path,Ingredient input,Item output,int amount){
        out.accept(new FinishedRecipe(){
            @Override public void serializeRecipeData(JsonObject json){
                json.add("ingredient",input.toJson());json.addProperty("count",1);json.addProperty("heat",20000);
                var result=new JsonObject();result.addProperty("item",BuiltInRegistries.ITEM.getKey(output).toString());result.addProperty("count",1);json.add("result",result);
                var fluid=new JsonObject();fluid.addProperty("fluid",BuiltInRegistries.FLUID.getKey(ModFluids.COALCREOSOTE.getSource()).toString());fluid.addProperty("amount",amount);json.add("fluid_output",fluid);
            }
            @Override public ResourceLocation getId(){return id("combination_oven/"+path);}
            @Override public RecipeSerializer<?> getType(){return CombinationOvenRecipe.Serializer.INSTANCE;}
            @Override public @Nullable JsonObject serializeAdvancement(){return null;}
            @Override public @Nullable ResourceLocation getAdvancementId(){return null;}
        });
    }
}
