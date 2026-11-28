package com.hbm_m.datagen.recipes;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.datagen.recipes.custom.AssemblerRecipeBuilder;
import com.hbm_m.item.ModItems;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Exact source normal-mode Coker bill, preserving its published producer ID. */
public final class CokerFoundationRecipes {
    private CokerFoundationRecipes(){}
    private static TagKey<Item> tag(String name){return TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge",name));}
    public static void generate(Consumer<FinishedRecipe> out){
        // AssemblyMachineRecipes323-326:8six-ingot welds and4four-ingot shells.
        // Actual modern weld4/shell1 preserve48+16steel ingots as12+16forms.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.COKER.get()),200,100)
                .addIngredient(ModItems.PLATE_WELDED_STEEL.get(),12).addIngredient(ModItems.SHELL_STEEL.get(),16)
                .addIngredient(Ingredient.of(tag("plates/copper")),8).addIngredient(Ingredient.of(tag("ingots/rubber")),4)
                .addIngredient(Ingredient.of(tag("ingots/niobium")),4).save(out,"coker");
    }
}
