package com.hbm_m.datagen.recipes.custom;
//? if forge {
import java.util.function.Consumer;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;

import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.item.Items;

/**
 * Groups all chemical plant recipes (ported from 1.7.10 {@code ChemicalPlantRecipes.registerDefaults()}).
 *
 * <p>Рецепты пишутся в data-pack как custom recipes {@code hbm_m:chemical_plant}.</p>
 */
public final class ChemicalPlantRecipeGenerator {

    private ChemicalPlantRecipeGenerator() {}

    public static void generate(Consumer<FinishedRecipe> writer) {
        registerRegularFluids(writer);
        registerParticleFeedstock(writer);
        registerRadawayFeedstock(writer);
        registerOils(writer);
        registerAcids(writer);
        registerCoolants(writer);
        registerSteam(writer);
        registerOxyhydrogen(writer);
        registerDeuterium(writer);
        registerUf6(writer);
        registerSchrabidium(writer);
        registerBombMaterials(writer);
        registerProcessingBridges(writer);
        registerBombCells(writer);
        registerKevlar(writer);
        registerBasicBlocks(writer);
        registerExplosives(writer);
        registerDhc(writer);
        registerConstructionMaterials(writer);
        registerFuelsAndElectrodes(writer);
        registerPolymers(writer);
        registerMisc(writer);

        // Genuinely blocked — missing item/tag/enum system in this port (see class javadoc history):
        // chem.hydrogencoke, chem.tel, chem.deicer, chem.ducrete,
        // chem.batterylead, chem.batterylithium, chem.batterysodium, chem.batteryschrabidium,
        // chem.cordite, chem.coltancleaning, chem.coltanpain, chem.yellowcake, chem.meth
    }

    private static void registerRadawayFeedstock(Consumer<FinishedRecipe> writer) {
        // Paid game-only route: no player health writes or limb bypass.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(40, 100)
                .withIconFluid(ModFluids.BLOOD.getSource())
                .addItemInput(Ingredient.of(Items.BEEF, Items.PORKCHOP, Items.MUTTON), 1)
                .addFluidOutput(ModFluids.BLOOD.getSource(), 100)
                .save(writer, "chemplant/radaway_blood");
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(20, 100)
                .withIconItem(ModItems.IV_BLOOD.get())
                .addItemInput(ModItems.IV_EMPTY.get(), 1)
                .addFluidInput(ModFluids.BLOOD.getSource(), 100)
                .addItemOutput(new ItemStack(ModItems.IV_BLOOD.get()))
                .save(writer, "chemplant/radaway_fill_iv_bag");
    }

    private static void registerParticleFeedstock(Consumer<FinishedRecipe> writer) {
        // The source container registry assigns a full 1000 mB to each capsule.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 1_000)
                .withIconItem(ModItems.PARTICLE_HYDROGEN.get())
                .addItemInput(ModItems.PARTICLE_EMPTY.get(), 1)
                .addFluidInput(ModFluids.HYDROGEN.getSource(), 1_000)
                .addItemOutput(new ItemStack(ModItems.PARTICLE_HYDROGEN.get()))
                .save(writer, "accelerator/fill_hydrogen_capsule");
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(200, 10_000)
                .withIconItem(ModItems.PARTICLE_AMAT.get())
                .addItemInput(ModItems.PARTICLE_EMPTY.get(), 1)
                .addFluidInput(ModFluids.AMAT.getSource(), 1_000)
                .addItemOutput(new ItemStack(ModItems.PARTICLE_AMAT.get()))
                .save(writer, "accelerator/fill_antimatter_capsule");
    }

    /** Legacy processing routes hosted in the working plant until their dedicated machines are ported. */
    private static void registerProcessingBridges(Consumer<FinishedRecipe> writer) {
        // Solvent supplies bedrock light-ore byproducts, including chlorocalcite:
        // this upstream step must not itself require chlorine.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(50, 100)
                .addFluidInput(ModFluids.NAPHTHA.getSource(), 500)
                .addFluidInput(ModFluids.AROMATICS.getSource(), 500)
                .addFluidOutput(ModFluids.SOLVENT.getSource(), 1000)
                .save(writer, "chemplant/processing_solvent");
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(50, 100)
                .addFluidInput(ModFluids.REFORMGAS.getSource(), 750)
                .addFluidInput(ModFluids.CHLORINE.getSource(), 250)
                .addFluidOutput(ModFluids.RADIOSOLVENT.getSource(), 1000)
                .save(writer, "chemplant/processing_radiosolvent");
        // Legacy MixerRecipes -> FractionRecipes -> chem_cccentrifuge -> electrolysis.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(50, 100)
                .addItemInput(ModItems.POWDER_CHLOROCALCITE.get(), 1)
                .addFluidInput(Fluids.WATER, 250)
                .addFluidInput(ModFluids.NITRIC_ACID.getSource(), 250)
                .addFluidOutput(ModFluids.CHLOROCALCITE_SOLUTION.getSource(), 500)
                .save(writer, "chemplant/processing_chlorocalcite_solution");
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(50, 100)
                .addItemInput(ModItems.POWDER_FLUX.get(), 1)
                .addFluidInput(ModFluids.CHLOROCALCITE_SOLUTION.getSource(), 500)
                .addFluidInput(ModFluids.SULFURIC_ACID.getSource(), 500)
                .addFluidOutput(ModFluids.CHLOROCALCITE_MIX.getSource(), 1000)
                .save(writer, "chemplant/processing_chlorocalcite_mix");
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 1000)
                .addFluidInput(ModFluids.CHLOROCALCITE_MIX.getSource(), 1000)
                .addFluidOutput(ModFluids.CHLOROCALCITE_CLEANED.getSource(), 500)
                .addFluidOutput(ModFluids.COLLOID.getSource(), 500)
                .save(writer, "chemplant/processing_chlorocalcite_fractionation");
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 1000)
                .addFluidInput(ModFluids.CALCIUM_CHLORIDE.getSource(), 250)
                .addFluidOutput(ModFluids.CHLORINE.getSource(), 125)
                .addFluidOutput(ModFluids.CALCIUM_SOLUTION.getSource(), 125)
                .save(writer, "chemplant/processing_calcium_chloride_electrolysis");
        // Original MixerRecipes game conversion; petroleum reforming supplies unsaturateds.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(20, 100)
                .addFluidInput(ModFluids.UNSATURATEDS.getSource(), 500)
                .addFluidInput(ModFluids.CHLORINE.getSource(), 500)
                .addFluidOutput(ModFluids.PHOSGENE.getSource(), 1000)
                .save(writer, "chemplant/processing_phosgene");
        // Refinery naphtha -> legacy reformer -> fractionator. No creative-only input.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(200, 2500)
                .addFluidInput(ModFluids.NAPHTHA.getSource(), 1000)
                .addFluidOutput(ModFluids.REFORMATE.getSource(), 500)
                .addFluidOutput(ModFluids.PETROLEUM.getSource(), 150)
                .addFluidOutput(ModFluids.HYDROGEN.getSource(), 100)
                .save(writer, "chemplant/processing_naphtha_reforming");
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 1000)
                .addFluidInput(ModFluids.REFORMATE.getSource(), 1000)
                .addFluidOutput(ModFluids.AROMATICS.getSource(), 400)
                .addFluidOutput(ModFluids.XYLENE.getSource(), 600)
                .save(writer, "chemplant/processing_reformate_fractionation");
    }

    /** Concrete/asphalt/aggregate/obsidian family — port of 1.7.10 chem.concrete/concreteasbestos/liquidconk/asphalt/aggregate/obsidian. */
    private static void registerConstructionMaterials(Consumer<FinishedRecipe> writer) {
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(60, 500)
            .withIconItem(new ItemStack(Items.OBSIDIAN))
            .addFluidInput(Fluids.WATER, 1_000)
            .addFluidInput(ModFluids.LAVA.getSource(), 500)
            .addFluidInput(ModFluids.AIR.getSource(), 4_000)
            .addItemOutput(new ItemStack(Items.OBSIDIAN))
            .withBlueprintPool("discover.stone")
            .save(writer, "chemplant/chem_obsidian");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(320, 500)
            .withIconItem(new ItemStack(Items.GRAVEL))
            .addItemInput(Items.COBBLESTONE, 16)
            .addItemOutput(new ItemStack(Items.GRAVEL, 8))
            .addItemOutput(new ItemStack(Items.SAND, 8))
            .save(writer, "chemplant/chem_aggregate");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 100)
            .withIconItem(new ItemStack(ModBlocks.CONCRETE.get()))
            .addItemInput(ModItems.getPowders(ModPowders.CEMENT).get(), 1)
            .addItemInput(Items.GRAVEL, 8)
            .addItemInput(Items.SAND, 8)
            .addFluidInput(Fluids.WATER, 2_000)
            .addItemOutput(new ItemStack(ModBlocks.CONCRETE.get(), 16))
            .save(writer, "chemplant/chem_concrete");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 100)
            .withIconItem(new ItemStack(ModBlocks.CONCRETE_ASBESTOS.get()))
            .addItemInput(ModItems.getPowders(ModPowders.CEMENT).get(), 4)
            .addItemInput(ModItems.getIngot(ModIngots.ASBESTOS).get(), 4)
            .addItemInput(Items.SAND, 8)
            .addFluidInput(Fluids.WATER, 2_000)
            .addItemOutput(new ItemStack(ModBlocks.CONCRETE_ASBESTOS.get(), 16))
            .save(writer, "chemplant/chem_concreteasbestos");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 100)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.CONCRETE.getSource())
            .addItemInput(ModItems.getPowders(ModPowders.CEMENT).get(), 1)
            .addItemInput(Items.GRAVEL, 8)
            .addItemInput(Items.SAND, 8)
            .addFluidInput(Fluids.WATER, 2_000)
            .addFluidOutput(ModFluids.CONCRETE.getSource(), 16_000)
            .save(writer, "chemplant/chem_liquidconk");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 100)
            .withIconItem(new ItemStack(ModBlocks.ASPHALT.get()))
            .addItemInput(Items.GRAVEL, 2)
            .addItemInput(Items.SAND, 6)
            .addFluidInput(ModFluids.BITUMEN.getSource(), 1_000)
            .addItemOutput(new ItemStack(ModBlocks.ASPHALT.get(), 16))
            .save(writer, "chemplant/chem_asphalt");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(40, 100)
            .withIconItem(new ItemStack(ModBlocks.DECO_RUSTY_STEEL.get()))
            .addItemInput(ModBlocks.DECO_STEEL.get().asItem(), 8)
            .addFluidInput(Fluids.WATER, 1_000)
            .addItemOutput(new ItemStack(ModBlocks.DECO_RUSTY_STEEL.get(), 8))
            .save(writer, "chemplant/chem_rustysteel");
    }

    /** Solid/liquid fuel and arc-electrode chains — port of 1.7.10 chem.biosolidfuel/biooilsolidfuel/oilelectrodes/lubeelectrodes/biogas/rocketfuel. */
    private static void registerFuelsAndElectrodes(Consumer<FinishedRecipe> writer) {
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(40, 100)
            .withIconItem(ModItems.SOLID_FUEL.get())
            .addItemInput(ModItems.BIOMASS_COMPRESSED.get(), 4)
            .addItemOutput(new ItemStack(ModItems.SOLID_FUEL.get(), 1))
            .withBlueprintPool("alt.biosolidfuel")
            .save(writer, "chemplant/chem_biosolidfuel");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(40, 100)
            .withIconItem(ModItems.SOLID_FUEL.get())
            .addItemInput(ModItems.BIOMASS_COMPRESSED.get(), 2)
            .addFluidInput(ModFluids.HEATINGOIL.getSource(), 100)
            .addItemOutput(new ItemStack(ModItems.SOLID_FUEL.get(), 1))
            .withBlueprintPool("alt.biosolidfuel")
            .save(writer, "chemplant/chem_biooilsolidfuel");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(600, 100)
            .withIconItem(ModItems.ARC_ELECTRODE.get())
            .addFluidInput(ModFluids.HEATINGOIL.getSource(), 4_000)
            .addItemOutput(new ItemStack(ModItems.ARC_ELECTRODE.get(), 1))
            .withBlueprintPool("alt.electrodes")
            .save(writer, "chemplant/chem_oilelectrodes");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(600, 100)
            .withIconItem(ModItems.ARC_ELECTRODE.get())
            .addFluidInput(ModFluids.LUBRICANT.getSource(), 8_000)
            .addItemOutput(new ItemStack(ModItems.ARC_ELECTRODE.get(), 1))
            .withBlueprintPool("alt.electrodes")
            .save(writer, "chemplant/chem_lubeelectrodes");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(60, 100)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.BIOGAS.getSource())
            .addItemInput(ModItems.BIOMASS.get(), 16)
            .addFluidInput(ModFluids.AIR.getSource(), 4_000)
            .addFluidOutput(ModFluids.BIOGAS.getSource(), 2_000)
            .save(writer, "chemplant/chem_biogas");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(200, 100)
            .withIconItem(ModItems.ROCKET_FUEL.get())
            .addItemInput(ModItems.SOLID_FUEL.get(), 2)
            .addFluidInput(ModFluids.PETROLEUM.getSource(), 200)
            .addFluidInput(ModFluids.NITRIC_ACID.getSource(), 100)
            .addItemOutput(new ItemStack(ModItems.ROCKET_FUEL.get(), 4))
            .save(writer, "chemplant/chem_rocketfuel");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(50, 100)
            .withIconItem(ModItems.BALL_DYNAMITE.get())
            .addItemInput(Items.SUGAR, 1)
            .addItemInput(ModItems.CRYSTAL_NITER.get(), 1)
            .addItemInput(Items.SAND, 1)
            .addItemOutput(new ItemStack(ModItems.BALL_DYNAMITE.get(), 2))
            .save(writer, "chemplant/chem_dynamite");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(50, 5_000)
            .withIconItem(ModItems.BALL_TATB.get())
            .addItemInput(ModItems.BALL_TNT.get(), 1)
            .addFluidInput(ModFluids.SOURGAS.getSource(), 200)
            .addFluidInput(ModFluids.NITRIC_ACID.getSource(), 10)
            .addItemOutput(new ItemStack(ModItems.BALL_TATB.get(), 1))
            .save(writer, "chemplant/chem_tatb");
    }

    /** Polymer/plastic chain — port of 1.7.10 chem.polymer/bakelite/rubber/hardplastic/pvc/desh/deshcracked. */
    private static void registerPolymers(Consumer<FinishedRecipe> writer) {
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 100)
            .withIconItem(ModItems.getIngot(ModIngots.POLYMER).get())
            .addItemInput(ModItems.getPowders(ModPowders.COAL).get(), 2)
            .addItemInput(ModItems.FLUORITE.get(), 1)
            .addFluidInput(ModFluids.PETROLEUM.getSource(), 1_000)
            .addItemOutput(new ItemStack(ModItems.getIngot(ModIngots.POLYMER).get(), 4))
            .save(writer, "chemplant/chem_polymer");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 100)
            .withIconItem(ModItems.getIngot(ModIngots.BAKELITE).get())
            .addFluidInput(ModFluids.AROMATICS.getSource(), 500)
            .addFluidInput(ModFluids.PETROLEUM.getSource(), 500)
            .addItemOutput(new ItemStack(ModItems.getIngot(ModIngots.BAKELITE).get(), 1))
            .save(writer, "chemplant/chem_bakelite");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 200)
            .withIconItem(ModItems.getIngot(ModIngots.RUBBER).get())
            .addItemInput(ModItems.SULFUR.get(), 1)
            .addFluidInput(ModFluids.UNSATURATEDS.getSource(), 500)
            .addItemOutput(new ItemStack(ModItems.getIngot(ModIngots.RUBBER).get(), 2))
            .save(writer, "chemplant/chem_rubber");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 100)
            .withIconItem(ModItems.getIngot(ModIngots.DESH).get())
            .addItemInput(ModItems.POWDER_DESH_MIX.get(), 1)
            .addFluidInput(ModFluids.LIGHTOIL.getSource(), 200)
            .addFluidInput(ModFluids.MERCURY.getSource(), 200)
            .addItemOutput(new ItemStack(ModItems.getIngot(ModIngots.DESH).get(), 1))
            .save(writer, "chemplant/chem_desh");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 100)
            .withIconItem(ModItems.getIngot(ModIngots.DESH).get())
            .addItemInput(ModItems.POWDER_DESH_MIX.get(), 1)
            .addFluidInput(ModFluids.LIGHTOIL_CRACK.getSource(), 500)
            .addFluidInput(ModFluids.MERCURY.getSource(), 100)
            .addItemOutput(new ItemStack(ModItems.getIngot(ModIngots.DESH).get(), 1))
            .save(writer, "chemplant/chem_deshcracked");
    }

    /** Miscellaneous late additions — port of 1.7.10 chem.laminate/polarized/epearl/meatprocessing/schrabidate/coltancrystal. */
    private static void registerMisc(Consumer<FinishedRecipe> writer) {
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(20, 100)
            .withIconItem(new ItemStack(ModBlocks.REINFORCED_LAMINATE.get()))
            .addItemInput(Items.GLASS, 1)
            .addItemInput(ModItems.BOLT_STEEL.get(), 4)
            .addFluidInput(ModFluids.XYLENE.getSource(), 50)
            .addFluidInput(ModFluids.PHOSGENE.getSource(), 50)
            .addItemOutput(new ItemStack(ModBlocks.REINFORCED_LAMINATE.get(), 1))
            .save(writer, "chemplant/chem_laminate");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 500)
            .withIconItem(new ItemStack(ModBlocks.GLASS_POLARIZED.get()))
            .addItemInput(Items.GLASS_PANE, 1)
            .addFluidInput(ModFluids.PETROLEUM.getSource(), 1_000)
            .addItemOutput(new ItemStack(ModBlocks.GLASS_POLARIZED.get(), 16))
            .save(writer, "chemplant/chem_polarized");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 300)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.ENDERJUICE.getSource())
            .addItemInput(ModItems.DIAMOND_POWDER.get(), 1)
            .addFluidInput(ModFluids.XPJUICE.getSource(), 500)
            .addFluidOutput(ModFluids.ENDERJUICE.getSource(), 100)
            .save(writer, "chemplant/chem_epearl");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(200, 200)
            .withIconItem(ModItems.GLYPHID_MEAT.get())
            .addItemInput(ModItems.GLYPHID_MEAT.get(), 3)
            .addFluidInput(Fluids.WATER, 1_000)
            .addItemOutput(new ItemStack(ModItems.SULFUR.get(), 4))
            .addItemOutput(new ItemStack(ModItems.CRYSTAL_NITER.get(), 3))
            .addFluidOutput(ModFluids.SALIENT.getSource(), 250)
            .save(writer, "chemplant/chem_meatprocessing");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(150, 5_000)
            .withIconItem(ModItems.getIngot(ModIngots.SCHRABIDATE).get())
            .addItemInput(ModItems.getPowders(ModPowders.IRON).get(), 1)
            .addFluidInput(ModFluids.SCHRABIDIC.getSource(), 250)
            .addItemOutput(new ItemStack(ModItems.getIngot(ModIngots.SCHRABIDATE).get(), 1))
            .save(writer, "chemplant/chem_schrabidate");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(80, 100)
            .withIconItem(ModItems.GEM_TANTALIUM.get())
            .addFluidInput(ModFluids.PAIN.getSource(), 1_000)
            .addFluidInput(ModFluids.PEROXIDE.getSource(), 500)
            .addItemOutput(new ItemStack(ModItems.GEM_TANTALIUM.get(), 1))
            .addItemOutput(new ItemStack(ModItems.DUST.get(), 3))
            .addFluidOutput(Fluids.WATER, 250)
            .save(writer, "chemplant/chem_coltancrystal");
    }

    private static void registerRegularFluids(Consumer<FinishedRecipe> writer) {
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(20, 100)
            .withIconItem(ModItems.JETPACK_TANK.get())
            .addItemInput(ForgeMaterialCompat.ingredient(ModItems.PLATE_STEEL.get()), 2)
            .addItemInput(ModItems.BOLT_STEEL.get(), 2)
            .addFluidInput(ModFluids.KEROSENE.getSource(), 1_000)
            .addItemOutput(new ItemStack(ModItems.JETPACK_TANK.get()))
            .save(writer, "chemplant/fill_jetpack_reserve");

        // The original handheld tank used by Lunar armor holds one bucket, not a storage drum.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(20, 100)
            .withIconItem(ModItems.TANK_XENON.get())
            .addItemInput(ModItems.TANK_STEEL.get(), 1)
            .addFluidInput(ModFluids.XENON.getSource(), 1_000)
            .addItemOutput(new ItemStack(ModItems.TANK_XENON.get()))
            .save(writer, "chemplant/fill_tank_xenon");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(20, 400)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.HYDROGEN.getSource())
            .addItemInput(ModItems.getPowders(ModPowders.COAL).get(), 1)
            .addFluidInput(Fluids.WATER, 8_000)
            .addFluidOutput(ModFluids.HYDROGEN.getSource(), 500)
            .save(writer, "chemplant/chem_hydrogen");

        // TODO: chem.hydrogencoke (1.7.10: ANY_COKE.gem()) — нет аналога тега/предмета в Modernized.

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(20, 400)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.OXYGEN.getSource())
            .addFluidInput(ModFluids.AIR.getSource(), 8_000)
            .addFluidOutput(ModFluids.OXYGEN.getSource(), 500)
            .save(writer, "chemplant/chem_oxygen");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(300, 1_000)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.XENON.getSource())
            .addFluidInput(ModFluids.AIR.getSource(), 16_000)
            .addFluidOutput(ModFluids.XENON.getSource(), 50)
            .save(writer, "chemplant/chem_xenon");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(20, 1_000)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.XENON.getSource())
            .addFluidInput(ModFluids.AIR.getSource(), 8_000)
            .addFluidInput(ModFluids.OXYGEN.getSource(), 250)
            .addFluidOutput(ModFluids.XENON.getSource(), 50)
            .withBlueprintPool("alt.xenonoxy")
            .save(writer, "chemplant/chem_xenonoxy");

        // TODO: chem.helium3 (1.7.10: ModBlocks.moon_turf) — нет блока/предмета в Modernized.

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(60, 100)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.CARBONDIOXIDE.getSource())
            .addFluidInput(ModFluids.GAS.getSource(), 1_000)
            .addFluidOutput(ModFluids.CARBONDIOXIDE.getSource(), 1_000)
            .save(writer, "chemplant/chem_co2");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(200, 100)
            .addFluidInput(ModFluids.CHLOROCALCITE_CLEANED.getSource(), 500)
            .addFluidInput(ModFluids.SULFURIC_ACID.getSource(), 8_000)
            .addFluidOutput(ModFluids.POTASSIUM_CHLORIDE.getSource(), 250)
            .addFluidOutput(ModFluids.CALCIUM_CHLORIDE.getSource(), 250)
            .save(writer, "chemplant/chem_cccentrifuge");
    }

    private static void registerOils(Consumer<FinishedRecipe> writer) {
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(50, 100)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.ETHANOL.getSource())
            .addItemInput(Items.SUGAR, 10)
            .addFluidOutput(ModFluids.ETHANOL.getSource(), 1_000)
            .save(writer, "chemplant/chem_ethanol");

        // TODO: chem.biogas (1.7.10: ModItems.biomass) — нет предмета в Modernized.

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(60, 100)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.BIOFUEL.getSource())
            .addFluidInput(ModFluids.BIOGAS.getSource(), 1_500)
            .addFluidInput(ModFluids.ETHANOL.getSource(), 250)
            .addFluidOutput(ModFluids.BIOFUEL.getSource(), 1_000)
            .save(writer, "chemplant/chem_biofuel");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(40, 100)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.RECLAIMED.getSource())
            .addFluidInput(ModFluids.SLOP.getSource(), 1_000)
            .addFluidOutput(ModFluids.RECLAIMED.getSource(), 800)
            .save(writer, "chemplant/chem_reoil");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(40, 100)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.GASOLINE.getSource())
            .addFluidInput(ModFluids.NAPHTHA.getSource(), 1_000)
            .addFluidOutput(ModFluids.GASOLINE.getSource(), 800)
            .save(writer, "chemplant/chem_gasoline");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(40, 100)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.LUBRICANT.getSource())
            .addFluidInput(ModFluids.COALCREOSOTE.getSource(), 1_000)
            .addFluidOutput(ModFluids.LUBRICANT.getSource(), 1_000)
            .withBlueprintPool("alt.lube")
            .save(writer, "chemplant/chem_coallube");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(40, 100)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.LUBRICANT.getSource())
            .addFluidInput(ModFluids.HEAVYOIL.getSource(), 2_000)
            .addFluidOutput(ModFluids.LUBRICANT.getSource(), 1_000)
            .withBlueprintPool("alt.lube")
            .save(writer, "chemplant/chem_heavylube");

        // TODO: chem.tarsand (1.7.10: ModBlocks.ore_oil_sand, ANY_TAR) — нет блоков/тегов в Modernized.
        // TODO: chem.tel / chem.deicer (1.7.10: fuel_additive) — нет предметов/enum в Modernized.
    }

    private static void registerAcids(Consumer<FinishedRecipe> writer) {
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(50, 100)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.PEROXIDE.getSource())
            .addFluidInput(Fluids.WATER, 1_000)
            .addFluidOutput(ModFluids.PEROXIDE.getSource(), 1_000)
            .save(writer, "chemplant/chem_peroxide");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(50, 100)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.SULFURIC_ACID.getSource())
            .addItemInput(ModItems.SULFUR.get(), 1)
            .addFluidInput(ModFluids.PEROXIDE.getSource(), 1_000)
            .addFluidInput(Fluids.WATER, 1_000)
            .addFluidOutput(ModFluids.SULFURIC_ACID.getSource(), 2_000)
            .save(writer, "chemplant/chem_sulfuricacid");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(50, 100)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.NITRIC_ACID.getSource())
            .addItemInput(ModItems.CRYSTAL_NITER.get(), 1)
            .addFluidInput(ModFluids.SULFURIC_ACID.getSource(), 500)
            .addFluidOutput(ModFluids.NITRIC_ACID.getSource(), 1_000)
            .save(writer, "chemplant/chem_nitricacid");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(200, 5_000)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.NITRIC_ACID.getSource())
            .addFluidInput(ModFluids.AIR.getSource(), 8_000)
            .addFluidInput(Fluids.WATER, 2_000)
            .addFluidOutput(ModFluids.NITRIC_ACID.getSource(), 1_000)
            .withBlueprintPool("alt.birkeland")
            .save(writer, "chemplant/chem_birkeland");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(60, 5_000)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.SCHRABIDIC.getSource())
            .addFluidInput(ModFluids.SAS3.getSource(), 2_000)
            .addFluidInput(ModFluids.PEROXIDE.getSource(), 2_000)
            .addFluidOutput(ModFluids.SCHRABIDIC.getSource(), 2_000)
            .save(writer, "chemplant/chem_schrabidic");

        // TODO: chem.schrabidate (1.7.10: IRON.dust, powder_schrabidate) — нет порошка/предмета.
    }

    private static void registerCoolants(Consumer<FinishedRecipe> writer) {
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(20, 100)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.PERFLUOROMETHYL.getSource())
            .addItemInput(ModItems.FLUORITE.get(), 1)
            .addFluidInput(ModFluids.PETROLEUM.getSource(), 1_000)
            .addFluidInput(ModFluids.UNSATURATEDS.getSource(), 500)
            .addFluidOutput(ModFluids.PERFLUOROMETHYL.getSource(), 1_000)
            .save(writer, "chemplant/chem_perfluoromethyl");
    }

    private static void registerSteam(Consumer<FinishedRecipe> writer) {
        // Modern electrical bridge, not an original chemical reaction:
        // 10water→1000steam has2000TU/FE recoverable value. Pay the same
        // conservative2FE/TU floor as the actual electrical boiler.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(10, 400)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.STEAM.getSource())
            .addFluidInput(Fluids.WATER, 10)
            .addFluidOutput(ModFluids.STEAM.getSource(), 1_000)
            .save(writer, "chemplant/chem_steam");
    }

    private static void registerOxyhydrogen(Consumer<FinishedRecipe> writer) {
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(20, 100)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.OXYHYDROGEN.getSource())
            .addFluidInput(ModFluids.HYDROGEN.getSource(), 500)
            .addFluidInput(ModFluids.OXYGEN.getSource(), 250)
            .addFluidOutput(ModFluids.OXYHYDROGEN.getSource(), 500)
            .save(writer, "chemplant/chem_oxyhydrogen");
    }

    private static void registerDeuterium(Consumer<FinishedRecipe> writer) {
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 1_000)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.DEUTERIUM.getSource())
            .addFluidInput(ModFluids.HEAVYWATER.getSource(), 2_000)
            .addFluidOutput(ModFluids.DEUTERIUM.getSource(), 500)
            .save(writer, "chemplant/chem_deuterium");
    }

    private static void registerUf6(Consumer<FinishedRecipe> writer) {
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(250, 500)
            .withIconItem(ModItems.POWDER_YELLOWCAKE.get())
            .addItemInput(ModItems.BILLET_URANIUM.get(), 2)
            .addItemInput(ModItems.SULFUR.get(), 2)
            .addFluidInput(ModFluids.PEROXIDE.getSource(), 500)
            .addItemOutput(new ItemStack(ModItems.POWDER_YELLOWCAKE.get()))
            .save(writer, "chemplant/chem_yellowcake");
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 500)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.UF6.getSource())
            .addItemInput(ModItems.POWDER_YELLOWCAKE.get(), 1)
            .addItemInput(ModItems.FLUORITE.get(), 4)
            .addFluidInput(Fluids.WATER, 1_000)
            .addItemOutput(new ItemStack(ModItems.SULFUR.get(), 2))
            .addFluidOutput(ModFluids.UF6.getSource(), 1_200)
            .save(writer, "chemplant/chem_uf6");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(200, 500)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.PUF6.getSource())
            .addItemInput(ModItems.getPowder(ModIngots.PLUTONIUM).get(), 1)
            .addItemInput(ModItems.FLUORITE.get(), 3)
            .addFluidInput(Fluids.WATER, 1_000)
            .addFluidOutput(ModFluids.PUF6.getSource(), 900)
            .save(writer, "chemplant/chem_puf6");
    }

    private static void registerSchrabidium(Consumer<FinishedRecipe> writer) {
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(200, 5_000)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.SAS3.getSource())
            .addItemInput(ModItems.getPowder(ModIngots.SCHRABIDIUM).get(), 1)
            .addItemInput(ModItems.SULFUR.get(), 2)
            .addFluidInput(ModFluids.PEROXIDE.getSource(), 2_000)
            .addFluidOutput(ModFluids.SAS3.getSource(), 1_000)
            .save(writer, "chemplant/chem_sas3");

    }

    /**
     * Missing upstream stages needed by the eleven placeable bombs. These are
     * intentionally deterministic datapack recipes so JEI and ProjectE see the
     * same graph the server executes.
     */
    private static void registerBombMaterials(Consumer<FinishedRecipe> writer) {
        // The dedicated crucible/rotary-furnace alloy systems are not yet
        // active in the modern port. Preserve their legacy material ratios in
        // the chemical plant so Mike cooling units, Little Boy igniters and
        // other bomb parts do not terminate at unobtainable alloy ingots.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(600, 5_000)
                .withIconItem(ModItems.getIngot(ModIngots.DURA_STEEL).get())
                .addItemInput(Ingredient.of(forgeItemTag("ingots/steel")), 5)
                .addItemInput(Ingredient.of(forgeItemTag("ingots/tungsten")), 3)
                .addItemInput(Ingredient.of(forgeItemTag("ingots/cobalt")), 1)
                .addItemOutput(new ItemStack(ModItems.getIngot(ModIngots.DURA_STEEL).get(), 9))
                .save(writer, "chemplant/bomb_dura_steel_alloy");

        // Legacy gunsteel used one steel ingot, two flux and 100 mB of coker
        // gas. The coker processing recipe type is not ported yet, so this
        // deterministic fallback consumes coal directly instead of depending
        // on a creative-only fluid. It still runs through a powered machine and
        // cannot form the old powder <-> ingot EMC loop.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(200, 4_000)
                .withIconItem(ModItems.getIngot(ModIngots.GUNSTEEL).get())
                .addItemInput(Ingredient.of(forgeItemTag("ingots/steel")), 1)
                .addItemInput(ModItems.POWDER_FLUX.get(), 2)
                .addItemInput(Ingredient.of(forgeItemTag("dusts/coal")), 1)
                .addItemOutput(new ItemStack(ModItems.getIngot(ModIngots.GUNSTEEL).get()))
                .save(writer, "chemplant/bomb_gunsteel_alloy");

        // The refinery currently consumes the legacy heated/base oil variants,
        // while the working derrick and fracking tower produce crude oil. Give
        // the bomb chemistry a datapack-visible fractionation bridge using the
        // refinery's original 15% light-oil and 10% petroleum fractions. The
        // Recover naphtha too, for the restored xylene chain; discard heavy oil.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(300, 2_500)
                .withIconItem(ModItems.FLUID_IDENTIFIER.get())
                .withIconFluid(ModFluids.LIGHTOIL.getSource())
                .addFluidInput(ModFluids.CRUDE_OIL.getSource(), 1_000)
                .addFluidOutput(ModFluids.LIGHTOIL.getSource(), 150)
                .addFluidOutput(ModFluids.PETROLEUM.getSource(), 100)
                .addFluidOutput(ModFluids.NAPHTHA.getSource(), 250)
                .save(writer, "chemplant/bomb_crude_oil_fractionation");

        // Preserve the useful outputs and ratios of the legacy reformer. These
        // two paths feed TNT/TATB, polymer and rubber/C4 instead of leaving the
        // recipes dependent on an unported standalone reformer.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(200, 2_500)
                .withIconItem(ModItems.FLUID_IDENTIFIER.get())
                .withIconFluid(ModFluids.AROMATICS.getSource())
                .addFluidInput(ModFluids.LIGHTOIL.getSource(), 1_000)
                .addFluidOutput(ModFluids.AROMATICS.getSource(), 500)
                .addFluidOutput(ModFluids.REFORMGAS.getSource(), 100)
                .addFluidOutput(ModFluids.HYDROGEN.getSource(), 150)
                .save(writer, "chemplant/bomb_light_oil_reforming");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(200, 2_500)
                .withIconItem(ModItems.FLUID_IDENTIFIER.get())
                .withIconFluid(ModFluids.UNSATURATEDS.getSource())
                .addFluidInput(ModFluids.PETROLEUM.getSource(), 1_000)
                .addFluidOutput(ModFluids.UNSATURATEDS.getSource(), 850)
                .addFluidOutput(ModFluids.REFORMGAS.getSource(), 100)
                .addFluidOutput(ModFluids.HYDROGEN.getSource(), 50)
                .save(writer, "chemplant/bomb_petroleum_reforming");

        // Combination-oven mercury extraction is not populated in this port.
        // This keeps the legacy cinnabar -> sulfur + 100 mB mercury conversion
        // available to Desh without inventing a creative-only mercury source.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 1_000)
                .withIconItem(ModItems.FLUID_IDENTIFIER.get())
                .withIconFluid(ModFluids.MERCURY.getSource())
                .addItemInput(ModItems.CINNABAR.get(), 1)
                .addItemOutput(new ItemStack(ModItems.SULFUR.get()))
                .addFluidOutput(ModFluids.MERCURY.getSource(), 100)
                .save(writer, "chemplant/bomb_mercury_extraction");

        // Sour gas normally comes from the unported hydrotreating slice. A
        // sulfur/hydrogen synthesis keeps TATB obtainable and provides a safe,
        // deterministic ProjectE edge until that machinery is restored.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 1_000)
                .withIconItem(ModItems.FLUID_IDENTIFIER.get())
                .withIconFluid(ModFluids.SOURGAS.getSource())
                .addItemInput(ModItems.SULFUR.get(), 1)
                .addFluidInput(ModFluids.HYDROGEN.getSource(), 1_000)
                .addFluidOutput(ModFluids.SOURGAS.getSource(), 1_000)
                .save(writer, "chemplant/bomb_sourgas_synthesis");

        // The legacy deuterium extractor retained about 2% of ordinary water as
        // heavy water. Keep that ratio while using the already-functional plant.
        // Each input tank holds 24,000 mB: scale time and both fluids together.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(80, 2_000)
                .withIconItem(ModItems.FLUID_IDENTIFIER.get())
                .withIconFluid(ModFluids.HEAVYWATER.getSource())
                .addFluidInput(Fluids.WATER, 20_000)
                .addFluidOutput(ModFluids.HEAVYWATER.getSource(), 400)
                .save(writer, "chemplant/bomb_heavy_water_extraction");

        // Nether quartz was the legacy lithium-bearing feedstock. Using an
        // eight-item batch avoids a free quartz/lithium by-product loop.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(200, 1_000)
                .withIconItem(ModItems.getPowder(ModIngots.LITHIUM_INGOT).get())
                .addItemInput(Items.QUARTZ, 8)
                .addFluidInput(Fluids.WATER, 2_000)
                .addItemOutput(new ItemStack(ModItems.getPowder(ModIngots.LITHIUM_INGOT).get()))
                .save(writer, "chemplant/bomb_lithium_extraction");

        // Modern fallback for the unported exposure chamber: cyclotron
        // antimatter and ionized particles expose Pu-239 into euphemium.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(1_200, 100_000)
                .withIconItem(ModItems.getIngot(ModIngots.EUPHEMIUM).get())
                .addItemInput(Ingredient.of(forgeItemTag("nuggets/pu239")), 9)
                .addItemInput(ModItems.PARTICLE_SPARKTICLE.get(), 4)
                .addFluidInput(ModFluids.AMAT.getSource(), 1_000)
                .addItemOutput(new ItemStack(ModItems.getIngot(ModIngots.EUPHEMIUM).get()))
                .save(writer, "chemplant/bomb_euphemium_synthesis");

        // Dineutronium is used by the Balefire power source. It remains an
        // intentionally expensive post-euphemium material rather than a cheap
        // crafting-table shortcut.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(2_400, 250_000)
                .withIconItem(ModItems.getIngot(ModIngots.DINEUTRONIUM).get())
                .addItemInput(Ingredient.of(forgeItemTag("ingots/euphemium")), 2)
                .addItemInput(ModItems.PARTICLE_SPARKTICLE.get(), 8)
                .addFluidInput(ModFluids.AMAT.getSource(), 4_000)
                .addItemOutput(new ItemStack(ModItems.getIngot(ModIngots.DINEUTRONIUM).get()))
                .save(writer, "chemplant/bomb_dineutronium_synthesis");

        // Gives Custom Nuke's dirty module a real reactor-backed waste source.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(400, 2_000)
                .withIconItem(ModItems.NUCLEAR_WASTE.get())
                .addItemInput(ModItems.ROD_ZIRNOX_URANIUM_FUEL_DEPLETED.get(), 1)
                .addItemOutput(new ItemStack(ModItems.ROD_ZIRNOX_EMPTY.get()))
                .addItemOutput(new ItemStack(ModItems.NUCLEAR_WASTE.get(), 6))
                .save(writer, "chemplant/bomb_reprocess_zirnox_uranium");
    }

    private static void registerKevlar(Consumer<FinishedRecipe> writer) {
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(60, 300)
            .withIconItem(ModItems.PLATE_KEVLAR.get())
            .addFluidInput(ModFluids.AROMATICS.getSource(), 200)
            .addFluidInput(ModFluids.NITRIC_ACID.getSource(), 100)
            .addFluidInput(ModFluids.CHLORINE.getSource(), 100)
            .addItemOutput(new ItemStack(ModItems.PLATE_KEVLAR.get(), 4))
            .save(writer, "chemplant/chem_kevlar");
    }

    private static void registerBasicBlocks(Consumer<FinishedRecipe> writer) {
        // 1.7.10: chem.cobble
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(20, 100)
            .withIconItem(new ItemStack(Items.COBBLESTONE))
            .addFluidInput(Fluids.WATER, 1_000)
            .addFluidInput(ModFluids.LAVA.getSource(), 25)
            .addItemOutput(new ItemStack(Items.COBBLESTONE))
            .save(writer, "chemplant/chem_cobble");

        // 1.7.10: chem.stone (discover pool)
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(60, 500)
            .withIconItem(new ItemStack(Items.STONE))
            .addFluidInput(Fluids.WATER, 1_000)
            .addFluidInput(ModFluids.LAVA.getSource(), 25)
            .addFluidInput(ModFluids.AIR.getSource(), 4_000)
            .addItemOutput(new ItemStack(Items.STONE))
            .withBlueprintPool("discover")
            .save(writer, "chemplant/chem_stone");
    }

    private static void registerDhc(Consumer<FinishedRecipe> writer) {
        // 1.7.10: chem.dhc
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(400, 500)
            .withIconItem(ModItems.FLUID_IDENTIFIER.get())
            .withIconFluid(ModFluids.DHC.getSource())
            .addFluidInput(ModFluids.DEUTERIUM.getSource(), 500)
            .addFluidInput(ModFluids.REFORMGAS.getSource(), 250)
            .addFluidInput(ModFluids.SYNGAS.getSource(), 250)
            .addFluidOutput(ModFluids.DHC.getSource(), 500)
            .save(writer, "chemplant/chem_dhc");
    }

    private static void registerExplosives(Consumer<FinishedRecipe> writer) {
        // 1.7.10: chem.tnt
        // KNO.dust() маппим на CRYSTAL_NITER (пока другого аналога в Modernized нет).
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 1_000)
            .withIconItem(ModItems.BALL_TNT.get())
            .addItemInput(ModItems.CRYSTAL_NITER.get(), 1)
            .addFluidInput(ModFluids.AROMATICS.getSource(), 500)
            .addItemOutput(new ItemStack(ModItems.BALL_TNT.get(), 4))
            .save(writer, "chemplant/chem_tnt");

        // 1.7.10: chem.c4
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 1_000)
            .withIconItem(ModItems.getIngot(ModIngots.C4).get())
            .addItemInput(ModItems.CRYSTAL_NITER.get(), 1)
            .addFluidInput(ModFluids.UNSATURATEDS.getSource(), 500)
            .addItemOutput(new ItemStack(ModItems.getIngot(ModIngots.C4).get(), 4))
            .save(writer, "chemplant/chem_c4");

        // TODO: chem.cordite (нет sawdust/cordite items)
        // chem.rocketfuel is generated above now that both propellant stages exist.
        // TODO: chem.dynamite (нет ball_dynamite)
        // TODO: chem.tatb (нет ball_tatb)
    }

    /**
     * Fill the portable cells required by the placeable bombs and Custom Nuke.
     * Keeping these as ordinary datapack recipes makes them visible to JEI and
     * ensures the item stage is reachable from the already-ported fluid chains.
     */
    private static void registerBombCells(Consumer<FinishedRecipe> writer) {
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 250)
                .withIconItem(ModItems.CELL_DEUTERIUM.get())
                .addItemInput(ModItems.CELL_EMPTY.get(), 1)
                .addFluidInput(ModFluids.DEUTERIUM.getSource(), 1_000)
                .addItemOutput(new ItemStack(ModItems.CELL_DEUTERIUM.get()))
                .save(writer, "chemplant/bomb_cell_deuterium");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 500)
                .withIconItem(ModItems.CELL_TRITIUM.get())
                .addItemInput(ModItems.CELL_EMPTY.get(), 1)
                .addFluidInput(ModFluids.TRITIUM.getSource(), 1_000)
                .addItemOutput(new ItemStack(ModItems.CELL_TRITIUM.get()))
                .save(writer, "chemplant/bomb_cell_tritium");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100, 1_000)
                .withIconItem(ModItems.CELL_SAS3.get())
                .addItemInput(ModItems.CELL_EMPTY.get(), 1)
                .addFluidInput(ModFluids.SAS3.getSource(), 1_000)
                .addItemOutput(new ItemStack(ModItems.CELL_SAS3.get()))
                .save(writer, "chemplant/bomb_cell_sas3");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(200, 10_000)
                .withIconItem(ModItems.CELL_ANTIMATTER.get())
                .addItemInput(ModItems.CELL_EMPTY.get(), 1)
                .addFluidInput(ModFluids.AMAT.getSource(), 1_000)
                .addItemOutput(new ItemStack(ModItems.CELL_ANTIMATTER.get()))
                .save(writer, "chemplant/bomb_cell_antimatter");

        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(200, 500)
                .withIconItem(ModItems.ROD_ZIRNOX_TRITIUM.get())
                .addItemInput(ModItems.ROD_ZIRNOX_TRITIUM.get(), 1)
                .addItemOutput(new ItemStack(ModItems.ROD_ZIRNOX_EMPTY.get()))
                .addFluidOutput(ModFluids.TRITIUM.getSource(), 2_000)
                .save(writer, "chemplant/extract_zirnox_tritium");
    }

    private static TagKey<Item> forgeItemTag(String path) {
        return TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("forge", path));
    }

    // TODO: дальше в 1.7.10 идут большие блоки рецептов (бетон/взрывчатка/стекло/и т.д.) —
    // переносим по мере появления контента в Modernized.
}
//?}
