package com.hbm_m.datagen.recipes;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.datagen.recipes.custom.AssemblerRecipeBuilder;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import java.util.Arrays;
import java.util.function.Consumer;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Original catalytic-converter crafting and normal-mode Reformer construction. */
public final class ReformerFoundationRecipes {
    private ReformerFoundationRecipes(){}
    private static TagKey<Item> tag(String path){return TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge",path));}
    private static Ingredient either(String... tags){return Ingredient.fromValues(Arrays.stream(tags).map(path->new Ingredient.TagValue(tag(path))));}
    public static void generate(Consumer<FinishedRecipe> out){
        // CraftingManager719; ANY_HARDPLASTIC=PC/PVC and ANY_BISMOID=Bi/As
        // (OreDictManager307/324), never soft polymer or bismoid bronze.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC,ModItems.CATALYTIC_CONVERTER.get())
                .pattern("PCP").pattern("PBP").pattern("PCP")
                .define('P',either("ingots/pc","ingots/pvc"))
                .define('C',tag("dusts/cobalt"))
                .define('B',either("ingots/bismuth","ingots/arsenic"))
                .unlockedBy("has_hard_plastic",InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.getIngot(ModIngots.POLYMER_COMPOSITE).get()))
                .save(out,ResourceLocation.fromNamespaceAndPath("hbm_m","crafting/catalytic_converter"));
        // AssemblyMachineRecipes330-333: source cast3/shell4/pipe3 ingots;
        // current real molds consume2/1/1. Preserve36+12+24 steel ingots,
        // with all other source lines and200ticks×100HE unchanged.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.CATALYTIC_REFORMER.get()),200,100)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(),18)
                .addIngredient(Ingredient.of(tag("plates/copper")),8)
                .addIngredient(Ingredient.of(tag("ingots/niobium")),8)
                .addIngredient(either("ingots/tcalloy","ingots/cdalloy"),4)
                .addIngredient(ModItems.SHELL_STEEL.get(),12)
                .addIngredient(ModItems.PIPE_STEEL.get(),24)
                .addIngredient(ModItems.MOTOR.get(),1)
                .addIngredient(ModItems.BISMOID_CIRCUIT.get(),1).save(out,"reformer");
    }
}
