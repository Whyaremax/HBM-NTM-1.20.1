package com.hbm_m.datagen.recipes;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.datagen.recipes.custom.AssemblerRecipeBuilder;
import com.hbm_m.item.ModItems;
import java.util.function.Consumer;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.data.recipes.RecipeCategory;

public final class PlasmaForgeConstructionRecipes {
    private PlasmaForgeConstructionRecipes(){}
    public static void generate(Consumer<FinishedRecipe> out){
        // AssemblyMachineRecipes610:8source6-ingotwelds→12modern4-ingotwelds;
        //16source3-ingotcasts→24modern2-ingotcasts. Densewire and circuits unchanged.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.PLASMA_FORGE.get()),1_200,100)
                .addIngredient(Ingredient.of(ModItems.PLATE_WELDED_TCALLOY.get(),ModItems.PLATE_WELDED_CDALLOY.get()),12)
                .addIngredient(ModItems.WIRE_DENSE_BSCCO.get(),32)
                .addIngredient(Ingredient.of(ModItems.PLATE_CAST_BBRONZE.get(),ModItems.PLATE_CAST_ABRONZE.get()),24)
                .addIngredient(ModItems.BISMOID_CIRCUIT.get(),4).save(out,"fusionplasmaforge");
        packing(out,"cs137",ModItems.CS137_POWDER_TINY.get(),ModItems.CS137_POWDER.get());
        packing(out,"i131",ModItems.I131_POWDER_TINY.get(),ModItems.I131_POWDER.get());
        packing(out,"xe135",ModItems.XE135_POWDER_TINY.get(),ModItems.XE135_POWDER.get());
    }
    private static void packing(Consumer<FinishedRecipe> out,String isotope,Item tiny,Item full){
        // Original MaterialShapes:DUSTTINY8/72ingot. Restore reversible physical packing, not breeding.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC,full).requires(tiny,9)
                .unlockedBy("has_source_tiny",InventoryChangeTrigger.TriggerInstance.hasItems(tiny))
                .save(out,ResourceLocation.fromNamespaceAndPath("hbm_m","plasma_forge/pack_"+isotope));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC,tiny,9).requires(full)
                .unlockedBy("has_source_full",InventoryChangeTrigger.TriggerInstance.hasItems(full))
                .save(out,ResourceLocation.fromNamespaceAndPath("hbm_m","plasma_forge/unpack_"+isotope));
    }
}
