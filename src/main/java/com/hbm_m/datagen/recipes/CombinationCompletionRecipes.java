package com.hbm_m.datagen.recipes;

import com.google.gson.JsonObject;
import com.hbm_m.datagen.recipes.custom.PressRecipeBuilder;
import com.hbm_m.datagen.recipes.custom.ShredderRecipeBuilder;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModTags;
import com.hbm_m.recipe.CombinationOvenRecipe;
import java.util.Arrays;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/** Remaining fifteen original Combination defaults plus their real briquette supply. */
public final class CombinationCompletionRecipes {
    private CombinationCompletionRecipes(){}
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static TagKey<Item> tag(String path){return TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge",path));}
    private static Ingredient either(String... paths){return Ingredient.fromValues(Arrays.stream(paths).map(path->new Ingredient.TagValue(tag(path))));}

    public static void generate(Consumer<FinishedRecipe> out){
        // PressRecipes70-72: one full dust unit, ordinary reusable flat stamp.
        PressRecipeBuilder.pressRecipe(new ItemStack(ModItems.COAL_BRIQUETTE.get()))
                .stamp(ModTags.Items.STAMPS_FLAT).material(tag("dusts/coal")).save(out,id("briquette/coal"));
        PressRecipeBuilder.pressRecipe(new ItemStack(ModItems.LIGNITE_BRIQUETTE.get()))
                .stamp(ModTags.Items.STAMPS_FLAT).material(tag("dusts/lignite")).save(out,id("briquette/lignite"));
        // Recipe-only compatibility for equivalent declared wood dust. No
        // HBM hazards or burn properties are assigned through this shared tag.
        PressRecipeBuilder.pressRecipe(new ItemStack(ModItems.WOOD_BRIQUETTE.get()))
                .stamp(ModTags.Items.STAMPS_FLAT).material(tag("dusts/wood")).save(out,id("briquette/wood"));
        // ShredderRecipes217-218, preserving source log4/plank1 quantities.
        ShredderRecipeBuilder.shredderRecipe(Ingredient.of(ItemTags.LOGS),new ItemStack(ModItems.POWDER_SAWDUST.get(),4))
                .save(out,id("shredder/log_sawdust"));
        ShredderRecipeBuilder.shredderRecipe(Ingredient.of(ItemTags.PLANKS),new ItemStack(ModItems.POWDER_SAWDUST.get()))
                .save(out,id("shredder/plank_sawdust"));

        thermal(out,"coal_briquette",Ingredient.of(ModItems.COAL_BRIQUETTE.get()),new ItemStack(ModItems.COAL_COKE.get()),ModFluids.COALCREOSOTE.getSource(),150);
        thermal(out,"lignite_briquette",Ingredient.of(ModItems.LIGNITE_BRIQUETTE.get()),new ItemStack(ModItems.LIGNITE_COKE.get()),ModFluids.COALCREOSOTE.getSource(),100);
        thermal(out,"wood_briquette",Ingredient.of(ModItems.WOOD_BRIQUETTE.get()),new ItemStack(Items.CHARCOAL),ModFluids.WOODOIL.getSource(),500);

        // Original OreDictManager438: modern MOLYSITE is the existing full
        // powder unit, not an ore block, fragment or invented new identity.
        thermal(out,"molysite",Ingredient.of(tag("dusts/molysite")),new ItemStack(Items.IRON_INGOT),ModFluids.CHLORINE.getSource(),250);
        // Original CINNABAR registers the same cinnebar identity under both
        // crystal and gem forms. Keep full-unit recipe interchangeability.
        thermal(out,"cinnabar",either("crystals/cinnabar","gems/cinnabar"),new ItemStack(ModItems.SULFUR.get()),ModFluids.MERCURY.getSource(),100);
        thermal(out,"glowstone",Ingredient.of(Items.GLOWSTONE_DUST),new ItemStack(ModItems.SULFUR.get()),ModFluids.CHLORINE.getSource(),100);
        thermal(out,"sodalite",Ingredient.of(tag("gems/sodalite")),new ItemStack(ModItems.POWDER_SODIUM.get()),ModFluids.CHLORINE.getSource(),100);
        thermal(out,"cryolite",Ingredient.of(ModItems.CRYOLITE.get()),new ItemStack(ModItems.getPowder(ModIngots.ALUMINUM).get()),ModFluids.LYE.getSource(),150);
        thermal(out,"sodium",Ingredient.of(tag("dusts/sodium")),ItemStack.EMPTY,ModFluids.SODIUM.getSource(),100);

        // CombinationRecipes62-65. Source tar coking has NO fluid coproduct.
        thermal(out,"crude_tar",Ingredient.of(ModItems.CRUDE_TAR.get()),new ItemStack(ModItems.PETROLEUM_COKE.get()),null,0);
        thermal(out,"crack_tar",Ingredient.of(ModItems.CRACK_TAR.get()),new ItemStack(ModItems.PETROLEUM_COKE.get()),null,0);
        thermal(out,"coal_tar",Ingredient.of(ModItems.COAL_TAR.get()),new ItemStack(ModItems.COAL_COKE.get()),null,0);
        thermal(out,"wood_tar",Ingredient.of(ModItems.WOOD_TAR.get()),new ItemStack(ModItems.COAL_COKE.get()),null,0);
        thermal(out,"sugar_cane",Ingredient.of(Items.SUGAR_CANE),new ItemStack(Items.SUGAR,2),ModFluids.ETHANOL.getSource(),50);
        thermal(out,"clay",Ingredient.of(Blocks.CLAY),new ItemStack(Blocks.BRICKS),null,0);
    }

    private static void thermal(Consumer<FinishedRecipe> out,String path,Ingredient input,ItemStack output,@Nullable Fluid fluid,int amount){
        out.accept(new FinishedRecipe(){
            @Override public void serializeRecipeData(JsonObject json){
                json.addProperty("mode","thermal");json.add("ingredient",input.toJson());json.addProperty("count",1);json.addProperty("heat",20000);
                if(!output.isEmpty()){
                    var result=new JsonObject();result.addProperty("item",BuiltInRegistries.ITEM.getKey(output.getItem()).toString());result.addProperty("count",output.getCount());json.add("result",result);
                }
                if(fluid!=null){var coproduct=new JsonObject();coproduct.addProperty("fluid",BuiltInRegistries.FLUID.getKey(fluid).toString());coproduct.addProperty("amount",amount);json.add("fluid_output",coproduct);}
            }
            @Override public ResourceLocation getId(){return id("combination_oven/"+path);}
            @Override public RecipeSerializer<?> getType(){return CombinationOvenRecipe.Serializer.INSTANCE;}
            @Override public @Nullable JsonObject serializeAdvancement(){return null;}
            @Override public @Nullable ResourceLocation getAdvancementId(){return null;}
        });
    }
}
