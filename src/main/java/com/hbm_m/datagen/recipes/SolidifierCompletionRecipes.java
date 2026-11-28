package com.hbm_m.datagen.recipes;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.datagen.recipes.custom.ChemicalPlantRecipeBuilder;
import com.hbm_m.inventory.fluid.ModFluids;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import com.hbm_m.item.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/** Original ChemicalPlantRecipes113-116; no free ore or invented tar family. */
public final class SolidifierCompletionRecipes {
    private SolidifierCompletionRecipes(){}
    public static void generate(Consumer<FinishedRecipe> out){
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(200,100)
                .addItemInput(Ingredient.of(ModBlocks.OIL_SAND.get()),16)
                .addItemInput(Ingredient.of(TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","tar"))),1)
                .addItemOutput(new ItemStack(Items.SAND,16))
                .addFluidOutput(ModFluids.BITUMEN.getSource(),1000)
                .withIconItem(new ItemStack(ModBlocks.OIL_SAND.get())).save(out,"chemplant/chem_tarsand");
        // Original MineralRecipes37 add1To9Pair: the published nugget_mercury is
        // the FULL125mB drop; nugget_mercury_tiny is its genuine one-ninth form.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC,ModItems.NUGGET_MERCURY.get())
                .requires(ModItems.NUGGET_MERCURY_TINY.get(),9)
                .unlockedBy("has_tiny_mercury",InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.NUGGET_MERCURY_TINY.get()))
                .save(out,ResourceLocation.fromNamespaceAndPath("hbm_m","solidifier/mercury_from_tiny"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC,ModItems.NUGGET_MERCURY_TINY.get(),9)
                .requires(ModItems.NUGGET_MERCURY.get())
                .unlockedBy("has_mercury",InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.NUGGET_MERCURY.get()))
                .save(out,ResourceLocation.fromNamespaceAndPath("hbm_m","solidifier/mercury_to_tiny"));
    }
}
