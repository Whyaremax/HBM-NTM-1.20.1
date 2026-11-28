package com.hbm_m.datagen.recipes;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.datagen.recipes.custom.AssemblerRecipeBuilder;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import java.util.function.Consumer;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** AssemblyMachineRecipes574-607, normalized by actual current foundry form mass. */
public final class FusionConstructionRecipes {
    private FusionConstructionRecipes(){}
    private static Ingredient resistantCast(){return Ingredient.of(ModItems.PLATE_CAST_TCALLOY.get(),ModItems.PLATE_CAST_CDALLOY.get());}
    private static Ingredient resistantWeld(){return Ingredient.of(ModItems.PLATE_WELDED_TCALLOY.get(),ModItems.PLATE_WELDED_CDALLOY.get());}
    private static Ingredient resistantIngot(){return Ingredient.of(ModItems.getIngot(ModIngots.TCALLOY).get(),ModItems.getIngot(ModIngots.CDALLOY).get());}
    private static Ingredient hardPlastic(){return Ingredient.of(ModItems.getIngot(ModIngots.PVC).get(),ModItems.getIngot(ModIngots.POLYMER_COMPOSITE).get());}
    public static void generate(Consumer<FinishedRecipe> out){
        FusionCircuitRecipes.generate(out);
        PlasmaForgeConstructionRecipes.generate(out);
        SolderingUpgradeRecipes.generate(out);
        IcfFoundationRecipes.generate(out);
        nuggetPacking(out,"copper",ModItems.NUGGET_COPPER.get(),net.minecraft.world.item.Items.COPPER_INGOT);
        nuggetPacking(out,"calcium",ModItems.NUGGET_CALCIUM.get(),ModItems.getIngot(ModIngots.CALCIUM).get());
        nuggetPacking(out,"strontium",ModItems.NUGGET_STRONTIUM.get(),ModItems.getIngot(ModIngots.STRONTIUM).get());
        // Source cast/weld/shell/pipe masses3/6/4/3ingots; modern2/4/1/1.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.STRUCT_TORUS_CORE.get()),600,100)
                .addIngredient(resistantWeld(),12).addIngredient(hardPlastic(),32).addIngredient(ModItems.BISMOID_CIRCUIT.get(),8).save(out,"fusioncore");
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.FUSION_COMPONENT.get(),2),100,100)
                .addIngredient(ModItems.WIRE_DENSE_BSCCO.get(),1).addIngredient(ModItems.PIPE_COPPER.get(),3)
                .addIngredient(resistantIngot(),1).addIngredient(Ingredient.of(ModItems.getIngot(ModIngots.POLYMER).get(),ModItems.getIngot(ModIngots.BAKELITE).get()),4).save(out,"fusionbscco");
        // Original odd6-ingot tungsten weld requires an exact double batch.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.FUSION_COMPONENT_BLANKET.get(),8),200,100)
                .addIngredient(ModItems.PLATE_WELDED_TUNGSTEN.get(),3).addIngredient(ModItems.PLATE_WELDED_STEEL.get(),6)
                .addIngredient(ModItems.getIngot(ModIngots.BERYLLIUM).get(),8).save(out,"fusionblanket");
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.FUSION_COMPONENT_MOTOR.get(),4),100,100)
                .addIngredient(hardPlastic(),4).addIngredient(ModItems.PIPE_COPPER.get(),6).addIngredient(ModItems.MOTOR.get(),2)
                .addIngredient(ModItems.INTEGRATED_CIRCUIT.get(),1).save(out,"fusionpipes");
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.KLYSTRON.get()),300,100)
                .addIngredient(ModItems.PLATE_WELDED_TUNGSTEN.get(),6).addIngredient(resistantCast(),24).addIngredient(ModItems.PLATE_COPPER.get(),32)
                .addIngredient(hardPlastic(),16).addIngredient(ModItems.WIRE_DENSE_BSCCO.get(),8).addIngredient(ModItems.BISMOID_CIRCUIT.get(),2).save(out,"fusionklystron");
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.COLLECTOR.get()),300,100)
                .addIngredient(resistantCast(),6).addIngredient(ModItems.PLATE_STEEL.get(),16).addIngredient(ModItems.getIngot(ModIngots.GRAPHITE).get(),16)
                .addIngredient(hardPlastic(),4).save(out,"fusioncollector");
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.BOILER_FUSION.get()),300,100)
                .addIngredient(resistantCast(),24).addIngredient(ModItems.SHELL_COPPER.get(),64).addIngredient(ModItems.PIPE_STEEL.get(),24)
                .addIngredient(hardPlastic(),16).save(out,"fusionboiler");
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.COUPLER.get()),300,100)
                .addIngredient(resistantWeld(),6).addIngredient(ModItems.PLATE_COPPER.get(),32).addIngredient(ModItems.WIRE_DENSE_BSCCO.get(),16)
                .addIngredient(ModItems.BISMOID_CIRCUIT.get(),4).save(out,"fusioncoupler");
        // Source4resistantcast+4steelpipe masses normalize to6casts+12pipes.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.BREEDER_FUSION.get()),300,100)
                .addIngredient(resistantCast(),6).addIngredient(ModItems.PIPE_STEEL.get(),12).addIngredient(ModItems.getIngot(ModIngots.BORON).get(),16)
                .addIngredient(hardPlastic(),16).save(out,"fusionbreeder");
        // Original64copper6-ingot weldedplates are96modern4-ingot plates.
        // Two real input stacks avoid the assembler's64-item slot limit.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.MHDT.get()),1200,100)
                .addIngredient(resistantWeld(),24).addIngredient(ModItems.PLATE_WELDED_COPPER.get(),64).addIngredient(ModItems.PLATE_WELDED_COPPER.get(),32)
                .addIngredient(Ingredient.of(ModItems.PLATE_CAST_BBRONZE.get(),ModItems.PLATE_CAST_ABRONZE.get()),24)
                .addIngredient(ModItems.WIRE_DENSE_SCHRABIDATE.get(),64).addIngredient(ModItems.QUANTUM_CIRCUIT.get(),4).save(out,"fusionmhdt");
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.ITER.get()), 1200, 100)
                .addIngredient(ModBlocks.STRUCT_TORUS_CORE.get().asItem(), 1)
                .addIngredient(ModBlocks.MHDT.get().asItem(), 1)
                .addIngredient(ModBlocks.FUSION_COMPONENT_BLANKET.get().asItem(), 8)
                .addIngredient(ModBlocks.FUSION_COMPONENT_MOTOR.get().asItem(), 8)
                .addIngredient(ModItems.QUANTUM_CIRCUIT.get(), 4)
                .save(out, "fusioniter");
        // ToolRecipes145-146: empty refillable tools, never default fuel.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS,ModItems.BLOWTORCH.get())
                .pattern("CC ").pattern(" I ").pattern("CCC")
                .define('C',TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","plates/copper")))
                .define('I',TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","ingots/iron")))
                .unlockedBy("has_copper_plate",InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.PLATE_COPPER.get()))
                .save(out,ResourceLocation.fromNamespaceAndPath("hbm_m","fusion/blowtorch"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS,ModItems.ACETYLENE_TORCH.get())
                .pattern("SS ").pattern(" PS").pattern(" T ")
                .define('S',TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","plates/steel")))
                .define('P',Ingredient.of(ModItems.getIngot(ModIngots.POLYMER).get(),ModItems.getIngot(ModIngots.BAKELITE).get()))
                .define('T',ModItems.TANK_STEEL.get())
                .unlockedBy("has_steel_tank",InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.TANK_STEEL.get()))
                .save(out,ResourceLocation.fromNamespaceAndPath("hbm_m","fusion/acetylene_torch"));
    }
    private static void nuggetPacking(Consumer<FinishedRecipe> out,String material,net.minecraft.world.item.Item nugget,net.minecraft.world.item.Item ingot){
        var ingots=TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","ingots/"+material));
        var nuggets=TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","nuggets/"+material));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC,nugget,9).requires(ingots)
                .unlockedBy("has_ingot",InventoryChangeTrigger.TriggerInstance.hasItems(ingot))
                .save(out,ResourceLocation.fromNamespaceAndPath("hbm_m","fusion/"+material+"_nuggets"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC,ingot).requires(Ingredient.of(nuggets),9)
                .unlockedBy("has_nugget",InventoryChangeTrigger.TriggerInstance.hasItems(nugget))
                .save(out,ResourceLocation.fromNamespaceAndPath("hbm_m","fusion/"+material+"_ingot"));
    }
}
