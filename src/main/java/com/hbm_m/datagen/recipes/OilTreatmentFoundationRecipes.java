package com.hbm_m.datagen.recipes;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.datagen.recipes.custom.AssemblerRecipeBuilder;
import com.hbm_m.item.ModItems;
import java.util.Arrays;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Original normal-mode Vacuum Refinery and Hydrotreater construction bills. */
public final class OilTreatmentFoundationRecipes {
    private OilTreatmentFoundationRecipes(){}
    private static TagKey<Item> tag(String path){return TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge",path));}
    private static Ingredient either(String... paths){return Ingredient.fromValues(Arrays.stream(paths).map(path->new Ingredient.TagValue(tag(path))));}
    public static void generate(Consumer<FinishedRecipe> out){
        // AssemblyMachineRecipes327-329. MaterialShapes: cast3/pipe3 ingots;
        // actual modern molds: cast2/pipe1. Preserve48+36steel ingots.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.VACUUM_DISTILL.get()),200,100)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(),24)
                .addIngredient(Ingredient.of(tag("plates/copper")),16)
                .addIngredient(either("ingots/tcalloy","ingots/cdalloy"),4)
                .addIngredient(ModItems.SPHERE_STEEL.get(),1)
                .addIngredient(ModItems.PIPE_STEEL.get(),36)
                .addIngredient(ModItems.MOTOR_DESH.get(),3)
                .addIngredient(ModItems.BISMOID_CHIP.get(),4).save(out,"vacuum_distill");
        // AssemblyMachineRecipes334-337. Source welded6/cast3/shell4/pipe3,
        // current welded4/cast2/shell1/pipe1. Preserve48+8+24steel and12Cu.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.HYDROTREATER.get()),200,100)
                .addIngredient(ModItems.PLATE_WELDED_STEEL.get(),12)
                .addIngredient(ModItems.PLATE_CAST_COPPER.get(),6)
                .addIngredient(Ingredient.of(tag("ingots/niobium")),8)
                .addIngredient(either("ingots/tcalloy","ingots/cdalloy"),4)
                .addIngredient(ModItems.SHELL_STEEL.get(),8)
                .addIngredient(ModItems.PIPE_STEEL.get(),24)
                .addIngredient(ModItems.MOTOR_DESH.get(),2)
                .addIngredient(ModItems.BISMOID_CIRCUIT.get(),1).save(out,"hydrotreater");
    }
}
