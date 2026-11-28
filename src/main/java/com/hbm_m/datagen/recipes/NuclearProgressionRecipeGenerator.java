package com.hbm_m.datagen.recipes;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.datagen.recipes.custom.AssemblerRecipeBuilder;
import com.hbm_m.datagen.recipes.custom.BlastFurnaceRecipeBuilder;
import com.hbm_m.datagen.recipes.custom.ChemicalPlantRecipeBuilder;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import java.util.function.Consumer;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

/** Narrow survival bridges for existing machines; does not expose unfinished reactor/accelerator blocks. */
public final class NuclearProgressionRecipeGenerator {
    public static void generate(Consumer<FinishedRecipe> out) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.ANALOG_CIRCUIT.get())
                .pattern("WRW").pattern("GQG").pattern("WRW")
                .define('W', tag("wires/copper")).define('R', Items.REDSTONE)
                .define('G', Blocks.GLASS).define('Q', Items.QUARTZ)
                .unlockedBy("has_copper", has(Items.COPPER_INGOT)).save(out, id("analog_circuit"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.MACHINE_ASSEMBLER.get())
                .pattern("SCS").pattern("MRM").pattern("SCS")
                .define('S', tag("ingots/steel")).define('C', tag("plates/copper"))
                .define('M', ModItems.MOTOR.get()).define('R', tag("circuits/basic"))
                .unlockedBy("has_steel", has(ModItems.getIngot(ModIngots.STEEL).get())).save(out, id("first_assembler"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.COMBINATION_OVEN.get())
                .pattern("BBB").pattern("PFP").pattern("BBB")
                .define('B', Items.BRICK).define('P', tag("plates/steel")).define('F', Blocks.FURNACE)
                .unlockedBy("has_furnace", has(Blocks.FURNACE)).save(out, id("combination_oven"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.ARC_FURNACE.get())
                .pattern("SCS").pattern("PFP").pattern("SRS")
                .define('S', tag("ingots/steel")).define('C', ModItems.COIL_COPPER.get())
                .define('P', ModItems.PLATE_CAST_IRON.get()).define('F', Blocks.FURNACE).define('R', tag("circuits/basic"))
                .unlockedBy("has_steel", has(ModItems.getIngot(ModIngots.STEEL).get())).save(out, id("arc_furnace"));
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.MIXER.get()), 200, 1000)
                .addIngredient(ModItems.PIPE_COPPER.get(), 4).addIngredient(ModItems.MOTOR.get(), 1)
                .addIngredient(Ingredient.of(tag("circuits/basic")), 1).addIngredient(Ingredient.of(tag("ingots/steel")), 6)
                .save(out, "progression/mixer");
        BlastFurnaceRecipeBuilder.blastFurnaceRecipe(new ItemStack(ModItems.getIngot(ModIngots.GRAPHITE).get()),
                Ingredient.of(Items.COAL_BLOCK), Ingredient.of(Items.COAL, Items.CHARCOAL))
                .save(out, id("graphite_carbonization"));
        // Explicit modern fallback, not a claim to port the legacy liquefaction
        // facility. Keep oil extraction useful, but avoid a refinery bootstrap
        // dependency on drilling equipment made from its own products.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(600, 1000)
                .withIconFluid(ModFluids.CRUDE_OIL.getSource())
                .addItemInput(Ingredient.of(tag("dusts/coal")), 8)
                .addFluidInput(Fluids.WATER, 1000).addFluidInput(ModFluids.HYDROGEN.getSource(), 500)
                .addFluidOutput(ModFluids.CRUDE_OIL.getSource(), 1000)
                .save(out, id("coal_liquefaction"));
        // Niter ores/Glyphid farming are not survival sources in this port yet.
        // A deliberately lossy recovery route avoids creating a gunpowder/EMC
        // duplication loop while preserving crystallization as the ore route.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(200, 200)
                .withIconItem(ModItems.CRYSTAL_NITER.get())
                .addItemInput(Items.GUNPOWDER, 16).addFluidInput(ModFluids.PEROXIDE.getSource(), 500)
                .addItemOutput(new ItemStack(ModItems.CRYSTAL_NITER.get()))
                .save(out, id("niter_recovery"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.BOLT_TUNGSTEN.get(), 4)
                .pattern("T").pattern("T").pattern("T").define('T', tag("ingots/tungsten"))
                .unlockedBy("has_tungsten", has(ModItems.getIngot(ModIngots.TUNGSTEN).get())).save(out, id("tungsten_bolts"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.TURBINE_TITANIUM.get())
                .pattern("PPP").pattern("PSP").pattern("PPP")
                .define('P', tag("plates/titanium")).define('S', ModItems.PIPE_STEEL.get())
                .unlockedBy("has_titanium", has(ModItems.getIngot(ModIngots.TITANIUM).get())).save(out, id("titanium_turbine"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.MOLD_BASE.get())
                .pattern("CCC").pattern("CBC").pattern("CCC").define('C', Items.CLAY_BALL).define('B', Items.BRICK)
                .unlockedBy("has_clay", has(Items.CLAY_BALL)).save(out, id("mold_base"));
        // Distinct, non-mirrored patterns: all shapes supported by the actual basin.
        mold(out, "ingot", ModItems.MOLD_INGOT.get(), " C ", "CBC", " C ");
        mold(out, "ingots", ModItems.MOLD_INGOTS.get(), "CCC", "CBC", "CCC");
        mold(out, "nugget", ModItems.MOLD_NUGGET.get(), "BC");
        mold(out, "block", ModItems.MOLD_BLOCK.get(), "CCC", " B ", "CCC");
        mold(out, "pipe", ModItems.MOLD_PIPE.get(), " C ", " B ", " C ");
        mold(out, "wire", ModItems.MOLD_WIRE.get(), "CBC");
        mold(out, "wire_dense", ModItems.MOLD_WIRE_DENSE.get(), "CCC", " B ");
        mold(out, "wires_dense", ModItems.MOLD_WIRES_DENSE.get(), " B ", "CCC");
        mold(out, "plate", ModItems.MOLD_PLATE.get(), "CCC", "CBC");
        mold(out, "plates", ModItems.MOLD_PLATES.get(), "CBC", "CCC");
        mold(out, "plate_cast", ModItems.MOLD_PLATE_CAST.get(), "C C", "CBC");
        mold(out, "plates_cast", ModItems.MOLD_PLATES_CAST.get(), "CBC", "C C");
        mold(out, "shell", ModItems.MOLD_SHELL.get(), "CCC", "CBC", " C ");
        mold(out, "billet", ModItems.MOLD_BILLET.get(), " C ", "CBC", "CCC");
    }

    private static void mold(Consumer<FinishedRecipe> out, String name, ItemLike item, String... pattern) {
        var recipe = ShapedRecipeBuilder.shaped(RecipeCategory.MISC, item)
                .define('C', Items.CLAY_BALL).define('B', ModItems.MOLD_BASE.get())
                .unlockedBy("has_mold_base", has(ModItems.MOLD_BASE.get()));
        for (var row : pattern) recipe.pattern(row);
        recipe.save(out, id("mold_" + name));
    }
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("hbm_m", "progression/" + path); }
    private static TagKey<Item> tag(String path) { return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("forge", path)); }
    private static InventoryChangeTrigger.TriggerInstance has(ItemLike item) { return InventoryChangeTrigger.TriggerInstance.hasItems(item); }
}
