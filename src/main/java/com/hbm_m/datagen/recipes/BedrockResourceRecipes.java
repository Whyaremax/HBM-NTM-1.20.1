package com.hbm_m.datagen.recipes;

import com.hbm_m.datagen.recipes.custom.ChemicalPlantRecipeBuilder;
import com.hbm_m.datagen.recipes.custom.ShredderRecipeBuilder;
import com.hbm_m.datagen.recipes.custom.AssemblerRecipeBuilder;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.BedrockOreFragments;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import java.util.function.Consumer;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.world.level.material.Fluids;

/** Source routes plus explicitly modern non-smeltable recovery envelopes, never isotope conversion. */
public final class BedrockResourceRecipes {
    private BedrockResourceRecipes(){}
    public static void generate(Consumer<FinishedRecipe> writer){
        // Original AssemblyMachineRecipes363, complete ordinary-material bill.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.MINING_DRILL.get()),200,100)
                .addIngredient(Items.STONE_BRICKS,8).addIngredient(ModItems.getIngot(ModIngots.STEEL).get(),8)
                .addIngredient(Items.IRON_INGOT,8).addIngredient(ModItems.MOTOR.get(),2).addIngredient(ModItems.ANALOG_CIRCUIT.get(),1)
                .save(writer,"excavator");
        for(var kind:BedrockOreFragments.Kind.values())if(kind.requiresModernRecovery()){
            var output=kind.modernRecoveryOutput();if(output.isEmpty())throw new IllegalStateException("Unusable modern mineral recovery "+kind);
            // MODERN ADAPTATION: original non-smeltable fragments had no
            // terminal recipe. Nine8q fragments = one72q same-mineral unit.
            // Washing is a paid100t/100HE envelope,250water retained as250slop;
            // it never reconstructs fortune-sensitive ore blocks, diamonds,
            // emeralds, or a different isotope. Smeltables use the real
            // fractional crucible instead and are deliberately absent here.
            ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100,100)
                    .addItemInput(BedrockOreFragments.stack(kind,1).getItem(),9)
                    .addFluidInput(Fluids.WATER,250).addItemOutput(output)
                    .addFluidOutput(ModFluids.SLOP.getSource(),250)
                    .save(writer,"bedrock/recover_"+kind.id());
        }
        // MODERN POWDER-EQUIVALENT ENVELOPE of MixerRecipes97: source bauxite
        // mineral is retained as powder, not a placeable ore reintroduced into
        // fortune or ore-doubling processing. The source300solution/50lye bill
        // is retained; work uses this port's50t100HE processing bridge.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(50,100)
                .addItemInput(ModItems.POWDER_BAUXITE.get(),1).addFluidInput(ModFluids.LYE.getSource(),50)
                .addFluidOutput(ModFluids.BAUXITE_SOLUTION.getSource(),300).save(writer,"bedrock/bauxite_powder_solution");
        // Genuine source autogen ingot->dust form conversions (ShredderRecipes
        // registerPost), not a direct fragment-packing substitution.
        ShredderRecipeBuilder.shredderRecipe(ModItems.INGOT_BORAX.get(),new ItemStack(ModItems.BORAX.get())).save(writer,"bedrock/shred_borax_ingot");
        ShredderRecipeBuilder.shredderRecipe(ModItems.INGOT_REDSTONE.get(),new ItemStack(Items.REDSTONE)).save(writer,"bedrock/shred_redstone_ingot");
        // Original PowderRecipes75: red phosphorus remains red phosphorus;
        // no unannounced white-phosphorus/allotrope transformation.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC,ModItems.POWDER_FERTILIZER.get(),4)
                .requires(ModItems.getPowder(ModIngots.CALCIUM).get()).requires(ModItems.POWDER_FIRE.get())
                .requires(ModItems.SALTPETER.get()).requires(ModItems.SULFUR.get())
                .unlockedBy("has_red_phosphorus",InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.POWDER_FIRE.get()))
                .save(writer,net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("hbm_m","bedrock/red_phosphorus_fertilizer"));
    }
}
