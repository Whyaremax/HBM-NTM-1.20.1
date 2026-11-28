package com.hbm_m.datagen.recipes;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.anvils.AnvilTier;
import com.hbm_m.datagen.recipes.custom.AnvilRecipeBuilder;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.AnvilRecipe;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/** Original AnvilRecipes262-274; published names and tier2 bills are retained. */
public final class SolidFuelHeaterConstructionRecipes {
    private SolidFuelHeaterConstructionRecipes(){}
    private static Ingredient material(String path){return Ingredient.of(TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge",path)));}
    public static void generate(Consumer<FinishedRecipe> out){
        AnvilRecipeBuilder.anvilRecipe(ItemStack.EMPTY,ItemStack.EMPTY,new ItemStack(ModBlocks.FIREBOX.get()),AnvilTier.STEEL)
                .withOverlay(AnvilRecipe.OverlayType.CONSTRUCTION)
                .addInventoryRequirement(new ItemStack(Items.FURNACE))
                .addInventoryRequirement(material("plates/steel"),8)
                .addInventoryRequirement(material("ingots/copper"),8)
                .save(out,ResourceLocation.fromNamespaceAndPath("hbm_m","anvil/steel/craft_firebox"));
        AnvilRecipeBuilder.anvilRecipe(ItemStack.EMPTY,ItemStack.EMPTY,new ItemStack(ModBlocks.HEATING_OVEN.get()),AnvilTier.STEEL)
                .withOverlay(AnvilRecipe.OverlayType.CONSTRUCTION)
                .addInventoryRequirement(new ItemStack(ModItems.FIREBRICK.get(),16))
                .addInventoryRequirement(material("plates/steel"),4)
                .addInventoryRequirement(material("ingots/copper"),8)
                .save(out,ResourceLocation.fromNamespaceAndPath("hbm_m","anvil/steel/craft_heating_oven"));
    }
}
