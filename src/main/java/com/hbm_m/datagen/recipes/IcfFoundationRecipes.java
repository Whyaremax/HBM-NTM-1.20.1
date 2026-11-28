package com.hbm_m.datagen.recipes;

import com.hbm_m.datagen.recipes.custom.PressRecipeBuilder;
import com.hbm_m.datagen.recipes.custom.AssemblerRecipeBuilder;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModTags;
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

public final class IcfFoundationRecipes {
    private IcfFoundationRecipes(){}
    private static TagKey<Item> tag(String key){return TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge",key));}
    public static void generate(Consumer<FinishedRecipe> out){
        IcfBootstrapRecipes.generate(out);
        SolidifierCompletionRecipes.generate(out);
        // Original ass.pyrooven300t/100HE. Legacy welded plates6ingots and pipes3;
        // modern welded plates4 and pipes1: preserve the complete material invoice.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.PYROOVEN.get()),300,100)
                .addIngredient(ModItems.PLATE_WELDED_STEEL.get(),24)
                .addIngredient(Ingredient.of(ModItems.getIngot(ModIngots.PVC).get(),ModItems.getIngot(ModIngots.POLYMER_COMPOSITE).get()),16)
                .addIngredient(Ingredient.of(tag("ingots/cft")),4).addIngredient(ModItems.PIPE_COPPER.get(),36)
                .addIngredient(ModItems.MOTOR_DESH.get(),1).addIngredient(ModItems.BISMOID_CIRCUIT.get(),1)
                .save(out,"icf/pyrooven");
        // Original MaterialShapes.WIRE9/INGOT72: eight genuine fine wires per ingot.
        PressRecipeBuilder.pressRecipe(new ItemStack(ModItems.WIRE_LEAD.get(),8)).stamp(ModTags.Items.STAMPS_WIRE)
                .material(tag("ingots/lead")).save(out,ResourceLocation.fromNamespaceAndPath("hbm_m","wire_lead"));
        PressRecipeBuilder.pressRecipe(new ItemStack(ModItems.WIRE_ZIRCONIUM.get(),8)).stamp(ModTags.Items.STAMPS_WIRE)
                .material(tag("ingots/zirconium")).save(out,ResourceLocation.fromNamespaceAndPath("hbm_m","wire_zirconium"));
        // RodRecipes151: half an ingot each of real lead and zirconium, not carbon-as-lead.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC,ModItems.ICF_PELLET_EMPTY.get())
                .pattern("ZLZ").pattern("L L").pattern("ZLZ")
                .define('Z',tag("wires/zirconium")).define('L',tag("wires_fine/lead"))
                .unlockedBy("has_lead_wire",InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.WIRE_LEAD.get()))
                .save(out,ResourceLocation.fromNamespaceAndPath("hbm_m","icf/empty_pellet"));
    }
}
