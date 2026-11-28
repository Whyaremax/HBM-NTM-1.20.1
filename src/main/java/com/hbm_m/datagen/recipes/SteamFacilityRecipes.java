package com.hbm_m.datagen.recipes;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.datagen.recipes.custom.AssemblerRecipeBuilder;
import com.hbm_m.datagen.recipes.custom.ChemicalPlantRecipeBuilder;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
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
import net.minecraftforge.common.Tags;

public final class SteamFacilityRecipes {
    private SteamFacilityRecipes() {}
    public static void generate(Consumer<FinishedRecipe> writer) {
        // AssemblyMachineRecipes.ass.hpcondenser original solid material bill.
        // The current assembler has no fluid inputs: pay all four buckets of
        // real lubricant in a separate chemical finishing stage, not by testing
        // only a filled-container item ID and accepting empty/wrong containers.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.POWERED_CONDENSER_UNLUBRICATED.get()), 500, 100)
                .addIngredient(ModItems.PLATE_WELDED_STEEL.get(), 8)
                .addIngredient(Ingredient.of(ModItems.PLATE_WELDED_TCALLOY.get(), ModItems.PLATE_WELDED_CDALLOY.get()), 4)
                .addIngredient(ModItems.PLATE_COPPER.get(), 16)
                .addIngredient(ModItems.MOTOR_DESH.get(), 3)
                .addIngredient(ModItems.PIPE_STEEL.get(), 24)
                .save(writer, "steam_facility/powered_condenser_assembly");
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 100)
                .withIconItem(ModBlocks.CONDENSER_POWERED.get().asItem())
                .addItemInput(ModItems.POWERED_CONDENSER_UNLUBRICATED.get(), 1)
                .addFluidInput(ModFluids.LUBRICANT.getSource(), 4000)
                .addItemOutput(new ItemStack(ModBlocks.CONDENSER_POWERED.get()))
                .save(writer, "steam_facility/powered_condenser_lubrication");

        // Original CraftingManager292, retaining the published working modern
        // solar_boiler ID rather than registering another machine_solar_boiler.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.SOLAR_BOILER.get())
                .pattern("SHS").pattern("DHD").pattern("SHS")
                .define('S', tag("ingots/steel")).define('H', ModItems.SHELL_STEEL.get()).define('D', Tags.Items.DYES_BLACK)
                .unlockedBy("has_steel_shell", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.SHELL_STEEL.get()))
                .save(writer, id("solar_boiler"));
        // Original CraftingManager293 outputs three mirrors. The original
        // unavailable steel_beam was3ingots/8 (CraftingManager458). Existing
        // deco_steel_scaffold is7ingots/8: an explicit +1/2ingot conservative
        // substitution per three mirrors, not a newly invented material feed.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.SOLAR_MIRRORS.get(), 3)
                .pattern("AAA").pattern(" B ").pattern("SSS")
                .define('A', tag("plates/aluminum")).define('B', ModBlocks.DECO_STEEL_SCAFFOLD.get()).define('S', tag("ingots/steel"))
                .unlockedBy("has_aluminum_plate", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.PLATE_ALUMINUM.get()))
                .save(writer, id("solar_mirrors"));
        // Original crafting/ToolRecipes132, two aluminium and two iron ingots.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.MIRROR_TOOL.get())
                .pattern(" A ").pattern(" IA").pattern("I  ")
                .define('A', tag("ingots/aluminum")).define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_iron", InventoryChangeTrigger.TriggerInstance.hasItems(net.minecraft.world.item.Items.IRON_INGOT))
                .save(writer, id("mirror_tool"));

        // machine_large_turbine is explicitly @Deprecated in original
        // ModBlocks949 and has no original crafting/assembly recipe. This is
        // an intentional modern survival upgrade, NOT a claimed legacy bill.
        // It consumes a complete working industrial turbine and real existing
        // reinforcement, rotor-drive, cabling and control material chains.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.MACHINE_LARGE_TURBINE.get()), 600, 500)
                .addIngredient(ModItems.INDUSTRIAL_TURBINE.get(), 1)
                .addIngredient(ModItems.PLATE_WELDED_STEEL.get(), 8)
                .addIngredient(Ingredient.of(tag("plates/titanium")), 8)
                .addIngredient(ModItems.PIPE_STEEL.get(), 32)
                .addIngredient(ModItems.WIRE_DENSE_GOLD.get(), 16)
                .addIngredient(ModItems.INTEGRATED_CIRCUIT.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 4)
                .save(writer, "steam_facility/large_turbine_upgrade");

        // Extended Edition's Leviathan bill differs from 1.7.10: Generator
        // Bodies, not empty steel shells. Collapse its three steel rotors
        // into their exact six gold coils and three steel ingots, since the
        // intermediate rotor isn't registered here.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.GENERATOR_STEEL.get()), 100, 100)
                .addIngredient(ModItems.COIL_GOLD.get(), 6)
                .addIngredient(ModItems.COIL_GOLD_TORUS.get(), 3)
                .addIngredient(Ingredient.of(tag("ingots/steel")), 6)
                .save(writer, "steam_facility/leviathan_generator_body");
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.BLADE_TUNGSTEN.get(), 2)
                .pattern("IP").pattern("TP").pattern("TI")
                .define('I', tag("ingots/tungsten")).define('P', tag("plates/titanium")).define('T', tag("ingots/titanium"))
                .unlockedBy("has_tungsten", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.getIngot(ModIngots.TUNGSTEN).get()))
                .save(writer, id("leviathan_tungsten_blades"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.TURBINE_TUNGSTEN.get())
                .pattern("BBB").pattern("BSB").pattern("BBB")
                .define('B', ModItems.BLADE_TUNGSTEN.get()).define('S', tag("ingots/dura_steel"))
                .unlockedBy("has_blades", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.BLADE_TUNGSTEN.get()))
                .save(writer, id("leviathan_tungsten_turbine"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.FLYWHEEL_BERYLLIUM.get())
                .pattern("IBI").pattern("BTB").pattern("IBI")
                .define('B', ModBlocks.getIngotBlock(ModIngots.BERYLLIUM).get()).define('I', ModItems.PLATE_CAST_IRON.get())
                .define('T', ModItems.PIPE_DURA_STEEL.get())
                .unlockedBy("has_beryllium", InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.getIngotBlock(ModIngots.BERYLLIUM).get()))
                .save(writer, id("leviathan_beryllium_flywheel"));
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.MACHINE_CHUNGUS.get()), 600, 100)
                .addIngredient(ModItems.GENERATOR_STEEL.get(), 6)
                .addIngredient(ModItems.PLATE_WELDED_STEEL.get(), 16)
                .addIngredient(Ingredient.of(tag("plates/titanium")), 12)
                .addIngredient(Ingredient.of(ModItems.getIngot(ModIngots.TCALLOY).get(), ModItems.getIngot(ModIngots.CDALLOY).get()), 16)
                .addIngredient(ModItems.TURBINE_TUNGSTEN.get(), 5)
                .addIngredient(ModItems.TURBINE_TITANIUM.get(), 3)
                .addIngredient(ModItems.FLYWHEEL_BERYLLIUM.get(), 1)
                .addIngredient(ModItems.WIRE_DENSE_GOLD.get(), 48)
                .addIngredient(ModItems.PIPE_DURA_STEEL.get(), 16)
                .addIngredient(ModItems.PIPE_STEEL.get(), 16)
                .save(writer, "steam_facility/leviathan");
    }
    private static TagKey<Item> tag(String path) { return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("forge", path)); }
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("hbm_m", "steam_facility/" + path); }
}
