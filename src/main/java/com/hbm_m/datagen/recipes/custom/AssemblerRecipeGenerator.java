package com.hbm_m.datagen.recipes.custom;
//? if forge {
import java.util.function.Consumer;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.datagen.recipes.ModRecipeProvider;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;

import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.Tags;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * Groups all assembler recipes so they can be maintained separately from {@link ModRecipeProvider}.
 */
public final class AssemblerRecipeGenerator {

    private AssemblerRecipeGenerator() {
    }

    private static Ingredient forgeWire(String material) {
        return forgeIngredient("wires", material);
    }

    private static Ingredient forgeIngot(String material) {
        return forgeIngredient("ingots", material);
    }

    private static Ingredient forgeNugget(String material) {
        return forgeIngredient("nuggets", material);
    }

    private static Ingredient forgeCircuit(String tier) {
        return forgeIngredient("circuits", tier);
    }

    private static Ingredient forgeDye(String color) {
        return forgeIngredient("dyes", color);
    }

    private static Ingredient forgeIngredient(String form, String material) {
        return Ingredient.of(TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("forge", form + "/" + material)));
    }

    public static void generate(Consumer<FinishedRecipe> writer) {
        registerMainRecipes(writer);
        registerElectronics(writer);
        registerPlateRecipes(writer);
        registerCastPlateRecipes(writer);
        registerDoorRecipes(writer);
        registerMissileRecipes(writer);
        registerMachineParts(writer);
        registerMachines(writer);
        registerGenerators(writer);
        registerAccelerators(writer);
        registerReactors(writer);
        registerFusionReactor(writer);
        registerUpgrades(writer);
        registerBombParts(writer);
        registerBombRecipes(writer);
        registerMissileParts(writer);
        registerCustomMissilePartRecipes(writer);
        registerAmmo(writer);
        registerSpace(writer);
        registerTurrets(writer);
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SPAWN_WORM.get()), 1200, 100)
                .addIngredient(ModItems.PLATE_WELDED_TITANIUM.get(), 32)
                .addIngredient(ModItems.getIngot(ModIngots.RUBBER).get(), 64)
                .addIngredient(ModItems.MOTOR.get(), 64)
                .addIngredient(ModItems.WIRE_DENSE_GOLD.get(), 64)
                .addIngredient(ModBlocks.getIngotBlock(ModIngots.URANIUM238).get().asItem(), 10)
                .addIngredient(ModItems.MECH_KEY.get(), 1)
                .save(writer, "ballsotron");

        // Genuinely blocked — original recipe needs an item/block/enum system that doesn't exist in this
        // port yet (ItemExpensive, colored keys, BLOCK_CAP, modular missile parts, nuke output
        // blocks, ore-dict-style tag aggregates like ANY_RESISTANTALLOY/ANY_HIGHEXPLOSIVE, PA_COIL, etc.).
        // See AssemblerRecipeGenerator gap-analysis notes for the full skipped list.
    }

    /**
     * MVP-Turret-Varianten (Original: Assembly-Machine-Rezepte in AssemblyMachineRecipes.java,
     * ass.turretX). Exakte Original-Zutaten nicht 1:1 uebernommen (das Original nutzt materialspezifische
     * Formen wie GUNMETAL.mechanism(), die es in diesem Port nicht gibt) - stattdessen plausible,
     * nach Tier skalierte Annaeherung mit vorhandenen Items.
     */
    private static void registerTurrets(Consumer<FinishedRecipe> writer) {
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.TURRET_CHEKHOV.get()), 200, 100)
                .addIngredient(ModItems.PLATE_STEEL.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 1)
                .addIngredient(ModItems.PART_MECHANISM.get(), 1)
                .addIngredient(Ingredient.of(ModBlocks.STEEL_SCAFFOLD.get().asItem()), 1)
                .addIngredient(ModItems.SILICON_CIRCUIT.get(), 1)
                .addIngredient(ModItems.CRT_DISPLAY.get(), 1)
                .save(writer, "turret_chekhov");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.TURRET_FRIENDLY.get()), 200, 100)
                .addIngredient(ModItems.PLATE_STEEL.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 1)
                .addIngredient(ModItems.PART_MECHANISM.get(), 1)
                .addIngredient(Ingredient.of(ModBlocks.STEEL_SCAFFOLD.get().asItem()), 1)
                .addIngredient(ModItems.SILICON_CIRCUIT.get(), 1)
                .addIngredient(ModItems.CRT_DISPLAY.get(), 1)
                .save(writer, "turret_friendly");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.TURRET_JEREMY.get()), 200, 100)
                .addIngredient(ModItems.PLATE_STEEL.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 1)
                .addIngredient(ModItems.PART_MECHANISM.get(), 1)
                .addIngredient(Ingredient.of(ModBlocks.STEEL_SCAFFOLD.get().asItem()), 1)
                .addIngredient(ModItems.SILICON_CIRCUIT.get(), 1)
                .addIngredient(ModItems.CRT_DISPLAY.get(), 1)
                .save(writer, "turret_jeremy");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.TURRET_TAUON.get()), 240, 150)
                .addIngredient(ModItems.PLATE_TITANIUM.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 1)
                .addIngredient(ModItems.PART_MECHANISM.get(), 2)
                .addIngredient(Ingredient.of(ModBlocks.STEEL_SCAFFOLD.get().asItem()), 1)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 1)
                .addIngredient(ModItems.CRT_DISPLAY.get(), 1)
                .save(writer, "turret_tauon");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.TURRET_RICHARD.get()), 240, 150)
                .addIngredient(ModItems.PLATE_TITANIUM.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 1)
                .addIngredient(ModItems.PART_MECHANISM.get(), 2)
                .addIngredient(Ingredient.of(ModBlocks.STEEL_SCAFFOLD.get().asItem()), 1)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 1)
                .addIngredient(ModItems.CRT_DISPLAY.get(), 1)
                .save(writer, "turret_richard");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.TURRET_HOWARD.get()), 280, 200)
                .addIngredient(ModItems.PLATE_ADVANCED_ALLOY.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 2)
                .addIngredient(ModItems.PART_MECHANISM.get(), 2)
                .addIngredient(Ingredient.of(ModBlocks.STEEL_SCAFFOLD.get().asItem()), 2)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 2)
                .addIngredient(ModItems.CRT_DISPLAY.get(), 1)
                .save(writer, "turret_howard");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.TURRET_MAXWELL.get()), 280, 200)
                .addIngredient(ModItems.PLATE_ADVANCED_ALLOY.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 2)
                .addIngredient(ModItems.PART_MECHANISM.get(), 2)
                .addIngredient(Ingredient.of(ModBlocks.STEEL_SCAFFOLD.get().asItem()), 2)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 2)
                .addIngredient(ModItems.CRT_DISPLAY.get(), 1)
                .save(writer, "turret_maxwell");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.TURRET_FRITZ.get()), 320, 250)
                .addIngredient(ModItems.PLATE_DESH.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 2)
                .addIngredient(ModItems.PART_MECHANISM.get(), 2)
                .addIngredient(Ingredient.of(ModBlocks.STEEL_SCAFFOLD.get().asItem()), 2)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 2)
                .addIngredient(ModItems.CRT_DISPLAY.get(), 2)
                .save(writer, "turret_fritz");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.TURRET_ARTY.get()), 400, 300)
                .addIngredient(ModItems.PLATE_DESH.get(), 6)
                .addIngredient(ModItems.MOTOR.get(), 3)
                .addIngredient(ModItems.PART_MECHANISM.get(), 3)
                .addIngredient(Ingredient.of(ModBlocks.STEEL_SCAFFOLD.get().asItem()), 3)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 3)
                .addIngredient(ModItems.CRT_DISPLAY.get(), 2)
                .save(writer, "turret_arty");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.TURRET_HIMARS.get()), 480, 350)
                .addIngredient(ModItems.PLATE_DESH.get(), 8)
                .addIngredient(ModItems.MOTOR.get(), 4)
                .addIngredient(ModItems.PART_MECHANISM.get(), 4)
                .addIngredient(Ingredient.of(ModBlocks.STEEL_SCAFFOLD.get().asItem()), 4)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 4)
                .addIngredient(ModItems.CRT_DISPLAY.get(), 3)
                .save(writer, "turret_himars");
    }

    /** Cloth / small parts — port of 1.7.10 ass.platemixed, ass.hazcloth, ass.firecloth, ass.filtercoal. */
    private static void registerMachineParts(Consumer<FinishedRecipe> writer) {
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_MIXED.get(), 4), 50, 100)
                .addIngredient(ModItems.PLATE_COPPER.get(), 2)
                .addIngredient(ModItems.NEUTRON_REFLECTOR.get(), 1)
                .addIngredient(ModItems.PLATE_SATURNITE.get(), 1)
                .save(writer, "platemixed");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.HAZMAT_CLOTH.get(), 4), 50, 100)
                .addIngredient(ModItems.getPowder(ModIngots.LEAD).get(), 4)
                .addIngredient(Items.STRING, 8)
                .save(writer, "hazcloth");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.ASBESTOS_CLOTH.get(), 4), 50, 100)
                .addIngredient(ModItems.getIngot(ModIngots.ASBESTOS).get(), 1)
                .addIngredient(Items.STRING, 8)
                .save(writer, "firecloth");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.FILTER_COAL.get(), 1), 50, 100)
                .addIngredient(ModItems.getPowders(com.hbm_m.item.tags_and_tiers.ModPowders.COAL).get(), 4)
                .addIngredient(Items.STRING, 2)
                .addIngredient(Items.PAPER, 1)
                .save(writer, "filtercoal");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.DRILL_TITANIUM.get(), 1), 100, 100)
                .addIngredient(ModItems.PLATE_CAST_DURA_STEEL.get(), 1)
                .addIngredient(ModItems.PLATE_TITANIUM.get(), 8)
                .save(writer, "titaniumdrill");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.ENTANGLEMENT_KIT.get(), 1), 200, 100)
                .addIngredient(ModItems.PLATE_CAST_DURA_STEEL.get(), 4)
                .addIngredient(ModItems.PLATE_COPPER.get(), 24)
                .addIngredient(ModItems.WIRE_DENSE_GOLD.get(), 16)
                .save(writer, "entanglementkit");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PART_LITHIUM.get(), 8), 40, 100)
                .addIngredient(ModItems.getPowder(ModIngots.LITHIUM_INGOT).get(), 1)
                .save(writer, "partlith");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PART_BERYLLIUM.get(), 8), 40, 100)
                .addIngredient(ModItems.getPowder(ModIngots.BERYLLIUM).get(), 1)
                .save(writer, "partberyl");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PART_CARBON.get(), 8), 40, 100)
                .addIngredient(ModItems.getPowders(com.hbm_m.item.tags_and_tiers.ModPowders.COAL).get(), 1)
                .save(writer, "partcoal");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PART_PLUTONIUM.get(), 8), 40, 100)
                .addIngredient(ModItems.getPowder(ModIngots.PLUTONIUM).get(), 1)
                .save(writer, "partplut");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PART_COPPER.get(), 8), 40, 100)
                .addIngredient(forgeIngot("copper"), 1)
                .save(writer, "partcopper");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.CMB_BRICK.get(), 8), 100, 100)
                .addIngredient(Ingredient.of(ModBlocks.CONCRETE.get().asItem()), 4)
                .addIngredient(ModItems.PLATE_COMBINE_STEEL.get(), 4)
                .save(writer, "cmbtile");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.CMB_BRICK_REINFORCED.get(), 8), 100, 100)
                .addIngredient(ModItems.getIngot(ModIngots.MAGNETIZED_TUNGSTEN).get(), 8)
                .addIngredient(ModBlocks.DUCRETE.get().asItem(), 4)
                .addIngredient(ModBlocks.CMB_BRICK.get().asItem(), 8)
                .save(writer, "cmbbrick");
    }

    /** Standalone machines — port of 1.7.10 pumpjack/flarestack/crackingtower/coker/compressor/silex/drillbits/slopper/mininglaser/strandcaster. */
    private static void registerMachines(Consumer<FinishedRecipe> writer) {
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.PUMPJACK.get(), 1), 400, 100)
                .addIngredient(ModItems.PLATE_DURA_STEEL.get(), 8)
                .addIngredient(ModItems.PLATE_WELDED_STEEL.get(), 8)
                .addIngredient(ModItems.PIPE_STEEL.get(), 12)
                .addIngredient(ModItems.MOTOR_DESH.get(), 1)
                .addIngredient(ModItems.DRILL_TITANIUM.get(), 1)
                .save(writer, "pumpjack");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.FLARE_STACK.get(), 1), 100, 100)
                .addIngredient(ModItems.PLATE_STEEL.get(), 12)
                .addIngredient(ModItems.PLATE_COPPER.get(), 4)
                .addIngredient(ModItems.SHELL_STEEL.get(), 4)
                .addIngredient(ModItems.THERMO_ELEMENT.get(), 3)
                .save(writer, "flarestack");

        // crackingtower keeps its published recipe ID in OilAcquisitionRecipes,
        // with the original four-ingot shell bill normalized to current mold mass.

        // coker's existing producer ID is restored with exact source form mass
        // in CokerFoundationRecipes (12modern welds +16modern shells).

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.COMPRESSOR.get(), 1), 200, 100)
                // Original8cast*3 +2shell*4 =32steel ingots. Modern
                // casts hold2 and shells1, so12casts+8shells preserve it.
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(), 12)
                .addIngredient(ModItems.PLATE_COPPER.get(), 4)
                .addIngredient(ModItems.SHELL_STEEL.get(), 8)
                .addIngredient(ModItems.MOTOR.get(), 3)
                .addIngredient(ModItems.ANALOG_CIRCUIT.get(), 1)
                .save(writer, "compressor");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.SILEX.get(), 1), 400, 100)
                .addIngredient(ModBlocks.GLASS_QUARTZ.get().asItem(), 16)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(), 8)
                .addIngredient(ModItems.getIngot(ModIngots.DESH).get(), 4)
                .addIngredient(ModItems.getIngot(ModIngots.RUBBER).get(), 8)
                .addIngredient(ModItems.PIPE_STEEL.get(), 8)
                .save(writer, "silex");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.DRILLBIT_STEEL.get(), 1), 100, 100)
                .addIngredient(ModItems.getIngot(ModIngots.STEEL).get(), 12)
                .addIngredient(ModItems.getIngot(ModIngots.TUNGSTEN).get(), 4)
                .save(writer, "drillsteel");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.DRILLBIT_HSS.get(), 1), 100, 100)
                .addIngredient(ModItems.getIngot(ModIngots.DURA_STEEL).get(), 12)
                .addIngredient(Ingredient.of(
                        ModItems.getIngot(ModIngots.POLYMER).get(),
                        ModItems.getIngot(ModIngots.BAKELITE).get()), 12)
                .addIngredient(ModItems.getIngot(ModIngots.TITANIUM).get(), 8)
                .save(writer, "drilldura");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.DRILLBIT_DESH.get(), 1), 100, 100)
                .addIngredient(ModItems.getIngot(ModIngots.DESH).get(), 16)
                .addIngredient(ModItems.getIngot(ModIngots.RUBBER).get(), 12)
                .addIngredient(ModItems.getIngot(ModIngots.NIOBIUM).get(), 4)
                .save(writer, "drilldesh");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.ORE_SLOPPER.get(), 1), 200, 100)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(), 6)
                .addIngredient(ModItems.PLATE_TITANIUM.get(), 8)
                .addIngredient(ModItems.PIPE_COPPER.get(), 3)
                .addIngredient(ModItems.MOTOR.get(), 3)
                .addIngredient(ModItems.ANALOG_CIRCUIT.get(), 1)
                .save(writer, "slopper");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.MINING_LASER.get(), 1), 400, 100)
                .addIngredient(ModItems.PLATE_STEEL.get(), 16)
                .addIngredient(ModItems.SHELL_TITANIUM.get(), 4)
                .addIngredient(ModItems.PLATE_DURA_STEEL.get(), 4)
                .addIngredient(ModItems.CRYSTAL_REDSTONE.get(), 3)
                .addIngredient(Items.DIAMOND, 3)
                .addIngredient(Ingredient.of(
                        ModItems.getIngot(ModIngots.POLYMER).get(),
                        ModItems.getIngot(ModIngots.BAKELITE).get()), 8)
                .addIngredient(ModItems.MOTOR.get(), 3)
                .save(writer, "mininglaser");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.STRAND_CASTER.get(), 1), 200, 100)
                .addIngredient(ModItems.FIREBRICK.get(), 16)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(), 6)
                .addIngredient(ModItems.PLATE_WELDED_COPPER.get(), 2)
                .addIngredient(ModItems.SHELL_STEEL.get(), 2)
                .addIngredient(Ingredient.of(ModBlocks.CONCRETE.get().asItem()), 8)
                .save(writer, "strandcaster");
    }

    /** Generators / pistons — port of 1.7.10 dieselgen, pistonset(steel/desh/starmetal), hephaestus. */
    private static void registerGenerators(Consumer<FinishedRecipe> writer) {
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.DIESELGEN.get(), 1), 200, 100)
                .addIngredient(ModItems.SHELL_STEEL.get(), 1)
                .addIngredient(ModItems.PLATE_CAST_COPPER.get(), 2)
                .addIngredient(ModItems.COIL_COPPER.get(), 4)
                .save(writer, "dieselgen");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PISTON_SET_STEEL.get(), 1), 200, 100)
                .addIngredient(ModItems.PLATE_STEEL.get(), 16)
                .addIngredient(ModItems.PLATE_COPPER.get(), 4)
                .addIngredient(ModItems.getIngot(ModIngots.TUNGSTEN).get(), 8)
                .addIngredient(ModItems.BOLT_TUNGSTEN.get(), 16)
                .save(writer, "pistonsetsteel");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PISTON_SET_DESH.get(), 1), 200, 100)
                .addIngredient(ModItems.getIngot(ModIngots.DESH).get(), 24)
                .addIngredient(Ingredient.of(
                        ModItems.getIngot(ModIngots.POLYMER).get(),
                        ModItems.getIngot(ModIngots.BAKELITE).get()), 12)
                .addIngredient(ModItems.PLATE_COPPER.get(), 24)
                .addIngredient(ModItems.getIngot(ModIngots.TUNGSTEN).get(), 16)
                .addIngredient(ModItems.PIPE_DURA_STEEL.get(), 4)
                .save(writer, "pistonsetdesh");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PISTON_SET_STARMETAL.get(), 1), 200, 100)
                .addIngredient(ModItems.getIngot(ModIngots.STARMETAL).get(), 24)
                .addIngredient(ModItems.getIngot(ModIngots.RUBBER).get(), 16)
                .addIngredient(ModItems.PLATE_SATURNITE.get(), 24)
                .addIngredient(ModItems.getIngot(ModIngots.NIOBIUM).get(), 16)
                .addIngredient(ModItems.PIPE_DURA_STEEL.get(), 4)
                .save(writer, "pistonsetstar");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.HEPHAESTUS.get(), 1), 200, 100)
                .addIngredient(ModItems.PIPE_STEEL.get(), 12)
                .addIngredient(ModItems.getIngot(ModIngots.STEEL).get(), 24)
                .addIngredient(ModItems.PLATE_COPPER.get(), 24)
                .addIngredient(ModItems.getIngot(ModIngots.NIOBIUM).get(), 4)
                .addIngredient(ModItems.getIngot(ModIngots.RUBBER).get(), 12)
                .addIngredient(ModBlocks.GLASS_QUARTZ.get().asItem(), 16)
                .save(writer, "hephaestus");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.CAPACITOR_GOLD_PACK.get()), 100, 100)
                .addIngredient(forgePlate("steel"), 8)
                .addIngredient(packMaterial("wires/dense/gold"), 16)
                .save(writer, "capacitor_gold_pack");
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.CAPACITOR_NIOBIUM_PACK.get()), 100, 1_000)
                .addIngredient(packMaterial("ingots/plastic"), 12)
                .addIngredient(packMaterial("wires/dense/niobium"), 24)
                .save(writer, "capacitor_niobium_pack");
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.CAPACITOR_TANTALUM_PACK.get()), 100, 10_000)
                .addIngredient(packMaterial("ingots/hard_plastic"), 16)
                .addIngredient(ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.TANTALIUM).get()), 24)
                .save(writer, "capacitor_tantalum_pack");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.CAPACITOR_TANTALUM.get(), 1), 100, 10_000)
                .addIngredient(Ingredient.of(
                        ModItems.getIngot(ModIngots.PVC).get(),
                        ModItems.getIngot(ModIngots.POLYMER_COMPOSITE).get()), 16)
                .addIngredient(ModItems.getIngot(ModIngots.TANTALIUM).get(), 24)
                .save(writer, "capacitortantalum");
    }

    private static Ingredient packMaterial(String path) {
        return Ingredient.of(ForgeMaterialCompat.itemTag(ResourceLocation.fromNamespaceAndPath("forge", path)));
    }

    /** Particle accelerator components — port of 1.7.10 beamline/rfc/quadrupole/dipole/source/detector/exposurechamber. */
    private static void registerAccelerators(Consumer<FinishedRecipe> writer) {
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.PA_COIL_GOLD.get()), 400, 100)
                .addIngredient(ModItems.WIRE_DENSE_GOLD.get(), 64).addIngredient(ModItems.WIRE_DENSE_GOLD.get(), 64)
                .save(writer, "pa_coil_gold");
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.PA_COIL_NIOBIUM.get()), 400, 100)
                .addIngredient(ModItems.WIRE_DENSE_NIOBIUM.get(), 64).addIngredient(ModItems.WIRE_DENSE_TITANIUM.get(), 64)
                .save(writer, "pa_coil_niobium");
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.PA_COIL_BSCCO.get()), 400, 100)
                .addIngredient(ModItems.WIRE_DENSE_BSCCO.get(), 64)
                .addIngredient(Ingredient.of(ModItems.getIngot(ModIngots.POLYMER).get(), ModItems.getIngot(ModIngots.BAKELITE).get()), 64)
                .save(writer, "pa_coil_bscco");
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.PA_COIL_CHLOROPHYTE.get()), 400, 100)
                .addIngredient(ModItems.WIRE_DENSE_COPPER.get(), 64).addIngredient(ModItems.WIRE_DENSE_COPPER.get(), 64)
                .addIngredient(ModItems.POWDER_CHLOROPHYTE.get(), 16).save(writer, "pa_coil_chlorophyte");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.BEAMLINE.get(), 1), 200, 100)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(), 8)
                .addIngredient(ModItems.PLATE_COPPER.get(), 16)
                .addIngredient(ModItems.WIRE_DENSE_GOLD.get(), 4)
                .save(writer, "beamline");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.RFC.get(), 1), 400, 100)
                .addIngredient(ModBlocks.BEAMLINE.get().asItem(), 3)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(), 16)
                .addIngredient(ModItems.PLATE_COPPER.get(), 64)
                .addIngredient(Ingredient.of(
                        ModItems.getIngot(ModIngots.PVC).get(),
                        ModItems.getIngot(ModIngots.POLYMER_COMPOSITE).get()), 16)
                .addIngredient(ModItems.MAGNETRON.get(), 16)
                .save(writer, "rfc");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.QUADRUPOLE.get(), 1), 400, 100)
                .addIngredient(ModBlocks.BEAMLINE.get().asItem(), 1)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(), 16)
                .addIngredient(Ingredient.of(
                        ModItems.getIngot(ModIngots.PVC).get(),
                        ModItems.getIngot(ModIngots.POLYMER_COMPOSITE).get()), 16)
                .addIngredient(ModItems.BISMOID_CIRCUIT.get(), 1)
                .save(writer, "quadrupole");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.DIPOLE.get(), 1), 400, 100)
                .addIngredient(ModBlocks.BEAMLINE.get().asItem(), 2)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(), 16)
                .addIngredient(Ingredient.of(
                        ModItems.getIngot(ModIngots.PVC).get(),
                        ModItems.getIngot(ModIngots.POLYMER_COMPOSITE).get()), 32)
                .addIngredient(ModItems.BISMOID_CIRCUIT.get(), 4)
                .save(writer, "dipole");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.SOURCE.get(), 1), 400, 100)
                .addIngredient(ModBlocks.BEAMLINE.get().asItem(), 3)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(), 16)
                .addIngredient(Ingredient.of(
                        ModItems.getIngot(ModIngots.PVC).get(),
                        ModItems.getIngot(ModIngots.POLYMER_COMPOSITE).get()), 16)
                .addIngredient(ModItems.MAGNETRON.get(), 16)
                .addIngredient(ModItems.QUANTUM_CIRCUIT.get(), 1)
                .save(writer, "source");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.DETECTOR.get(), 1), 400, 100)
                .addIngredient(ModBlocks.BEAMLINE.get().asItem(), 3)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(), 24)
                .addIngredient(ModItems.WIRE_DENSE_GOLD.get(), 16)
                .addIngredient(Ingredient.of(
                        ModItems.getIngot(ModIngots.PVC).get(),
                        ModItems.getIngot(ModIngots.POLYMER_COMPOSITE).get()), 16)
                .addIngredient(ModItems.QUANTUM_CIRCUIT.get(), 4)
                .save(writer, "detector");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.EXPOSURE_CHAMBER.get(), 1), 200, 100)
                .addIngredient(ModItems.PLATE_CAST_ALUMINIUM.get(), 12)
                .addIngredient(ModItems.getIngot(ModIngots.ADVANCED_ALLOY).get(), 4)
                .addIngredient(Ingredient.of(
                        ModItems.getIngot(ModIngots.PVC).get(),
                        ModItems.getIngot(ModIngots.POLYMER_COMPOSITE).get()), 12)
                .addIngredient(ModItems.WIRE_DENSE_GOLD.get(), 32)
                .addIngredient(ModItems.MOTOR_DESH.get(), 2)
                .addIngredient(ModItems.BISMOID_CIRCUIT.get(), 4)
                .addIngredient(ModItems.CAPACITOR_TANTALUM.get(), 1)
                .addIngredient(ModBlocks.GLASS_QUARTZ.get().asItem(), 16)
                .save(writer, "exposurechamber");
    }

    /** RBMK / PWR reactor components — port of 1.7.10 ass.rbmk and the pwr* family. */
    private static void registerReactors(Consumer<FinishedRecipe> writer) {
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.RBMK_BLANK.get(), 1), 100, 100)
                .addIngredient(ModBlocks.CONCRETE_ASBESTOS.get().asItem(), 4)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(), 2)
                .addIngredient(ModItems.PLATE_COPPER.get(), 4)
                .addIngredient(ModItems.getIngot(ModIngots.RUBBER).get(), 2)
                .save(writer, "rbmk");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.PWR_CONTROL.get(), 4), 200, 500)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(), 2)
                .addIngredient(ModItems.getIngot(ModIngots.BORON).get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 1)
                .save(writer, "pwrcontrol");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.PWR_CHANNEL.get(), 4), 200, 500)
                .addIngredient(ModItems.PIPE_STEEL.get(), 4)
                .addIngredient(ModItems.PLATE_COPPER.get(), 4)
                .save(writer, "pwrchannel");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.PWR_HEATEX.get(), 4), 200, 500)
                .addIngredient(ModItems.PLATE_CAST_COPPER.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 1)
                .save(writer, "pwrheatex");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.PWR_HEATSINK.get(), 4), 200, 500)
                .addIngredient(ModItems.PLATE_CAST_SATURNITE.get(), 4)
                .addIngredient(ModItems.PLATE_CAST_COPPER.get(), 4)
                .save(writer, "pwrheatsink");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.PWR_REFLECTOR.get(), 4), 200, 500)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(), 2)
                .addIngredient(ModItems.NEUTRON_REFLECTOR.get(), 4)
                .save(writer, "pwrreflector");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.PWR_CASING.get(), 4), 200, 500)
                .addIngredient(ModItems.PLATE_LEAD.get(), 4)
                .addIngredient(Ingredient.of(ModBlocks.CONCRETE.get().asItem()), 4)
                .save(writer, "pwrcasing");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.PWR_PORT.get(), 4), 200, 500)
                .addIngredient(ModItems.PLATE_LEAD.get(), 4)
                .addIngredient(Ingredient.of(ModBlocks.CONCRETE.get().asItem()), 4)
                .addIngredient(ModItems.PIPE_STEEL.get(), 4)
                .save(writer, "pwrport");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.PWR_NEUTRON_SOURCE.get(), 1), 200, 500)
                .addIngredient(ModItems.PLATE_WELDED_ZIRCONIUM.get(), 1)
                .addIngredient(ModItems.BILLET_RA226BE.get(), 3)
                .save(writer, "pwrneutronsource");
    }

    /** Fusion reactor components — port of 1.7.10 fusionblanket/fusionpipes/fusioncollector/fusionbreeder/fusionboiler. */
    private static void registerFusionReactor(Consumer<FinishedRecipe> writer) {
        com.hbm_m.datagen.recipes.FusionConstructionRecipes.generate(writer);
    }

    /** Upgrade recipes; WATZ's mass-normalized original bills live in WatzRecipes. */
    private static void registerUpgrades(Consumer<FinishedRecipe> writer) {

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.UPGRADE_OVERDRIVE_1.get(), 1), 200, 100)
                .addIngredient(ModItems.UPGRADE_SPEED_3.get(), 1)
                .addIngredient(ModItems.UPGRADE_EFFECT_3.get(), 1)
                .addIngredient(ModItems.getIngot(ModIngots.SATURNITE).get(), 16)
                .addIngredient(Ingredient.of(
                        ModItems.getIngot(ModIngots.PVC).get(),
                        ModItems.getIngot(ModIngots.POLYMER_COMPOSITE).get()), 16)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 16)
                .save(writer, "overdrive1");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.UPGRADE_OVERDRIVE_2.get(), 1), 600, 100)
                .addIngredient(ModItems.UPGRADE_OVERDRIVE_1.get(), 1)
                .addIngredient(ModItems.UPGRADE_SPEED_3.get(), 1)
                .addIngredient(ModItems.UPGRADE_EFFECT_3.get(), 1)
                .addIngredient(ModItems.getIngot(ModIngots.SATURNITE).get(), 16)
                .addIngredient(ModItems.getIngot(ModIngots.CFT).get(), 8)
                .addIngredient(ModItems.CAPACITOR_BOARD.get(), 16)
                .save(writer, "overdrive2");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.UPGRADE_OVERDRIVE_3.get(), 1), 1200, 100)
                .addIngredient(ModItems.UPGRADE_OVERDRIVE_2.get(), 1)
                .addIngredient(ModItems.UPGRADE_SPEED_3.get(), 1)
                .addIngredient(ModItems.UPGRADE_EFFECT_3.get(), 1)
                .addIngredient(ModItems.getIngot(ModIngots.BISMUTH_BRONZE).get(), 16)
                .addIngredient(ModItems.getIngot(ModIngots.CFT).get(), 16)
                .addIngredient(ModItems.BISMOID_CIRCUIT.get(), 16)
                .save(writer, "overdrive3");
    }

    /** Nuclear bomb components — port of 1.7.10 wiring/core1/boyshield/boytarget/boybullet/manigniter/mancore/mikecore/mikedeut/mikecooler/fleijacore/soliniumcore. */
    private static void registerBombParts(Consumer<FinishedRecipe> writer) {
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.GADGET_WIREING.get(), 1), 200, 100)
                .addIngredient(forgeWire("gold"), 24)
                .save(writer, "wiring");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.GADGET_CORE.get(), 1), 1200, 100)
                .addIngredient(ModItems.NUGGET_PU239.get(), 7)
                .addIngredient(ModItems.NUGGET_U238.get(), 3)
                .save(writer, "core1");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.BOY_SHIELDING.get(), 1), 200, 100)
                .addIngredient(ModItems.NEUTRON_REFLECTOR.get(), 12)
                .addIngredient(ModItems.PLATE_STEEL.get(), 4)
                .save(writer, "boyshield");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.BOY_TARGET.get(), 1), 200, 100)
                .addIngredient(ModItems.NUGGET_U235.get(), 18)
                .save(writer, "boytarget");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.BOY_BULLET.get(), 1), 200, 100)
                .addIngredient(ModItems.NUGGET_U235.get(), 9)
                .save(writer, "boybullet");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MAN_IGNITER.get(), 1), 200, 100)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 3)
                .addIngredient(forgeWire("gold"), 24)
                .save(writer, "manigniter");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MAN_CORE.get(), 1), 1200, 100)
                .addIngredient(ModItems.NUGGET_PU239.get(), 8)
                .addIngredient(ModItems.NUGGET_BERYLLIUM.get(), 2)
                .save(writer, "mancore");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MIKE_CORE.get(), 1), 1200, 100)
                .addIngredient(ModItems.NUGGET_U238.get(), 24)
                .addIngredient(ModItems.PLATE_LEAD.get(), 6)
                .save(writer, "mikecore");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MIKE_DEUT.get(), 1), 600, 100)
                .addIngredient(ModItems.PLATE_GUNSTEEL.get(), 16)
                .addIngredient(ModItems.PLATE_TITANIUM.get(), 16)
                .addIngredient(ModItems.CELL_DEUTERIUM.get(), 10)
                .save(writer, "mikedeut");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MIKE_COOLING_UNIT.get(), 1), 300, 100)
                .addIngredient(ModItems.PLATE_DURA_STEEL.get(), 8)
                .addIngredient(ModItems.COIL_COPPER.get(), 5)
                .addIngredient(ModItems.COIL_TUNGSTEN.get(), 5)
                .addIngredient(ModItems.MOTOR.get(), 2)
                .save(writer, "mikecooler");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.FLEIJA_CORE.get(), 1), 600, 100)
                .addIngredient(ModItems.NUGGET_U235.get(), 8)
                .addIngredient(ModItems.NUGGET_NEPTUNIUM.get(), 2)
                .addIngredient(ModItems.NUGGET_BERYLLIUM.get(), 4)
                .addIngredient(ModItems.COIL_COPPER.get(), 2)
                .save(writer, "fleijacore");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.SOLINIUM_CORE.get(), 1), 600, 100)
                .addIngredient(ModItems.NUGGET_SOLINIUM.get(), 9)
                .addIngredient(ModItems.NUGGET_EUPHEMIUM.get(), 1)
                .save(writer, "soliniumcore");
    }

    /** Missile warheads/thrusters — port of 1.7.10 warheadhe1/warheadcl1-3/thrusternerva. */
    private static void registerMissileParts(Consumer<FinishedRecipe> writer) {
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.WARHEAD_GENERIC_SMALL.get(), 1), 100, 100)
                .addIngredient(ModItems.PLATE_TITANIUM.get(), 4)
                .addIngredient(ModItems.BALL_DYNAMITE.get(), 2)
                .addIngredient(ModItems.MICROCHIP.get(), 1)
                .save(writer, "warheadhe1");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.WARHEAD_CLUSTER_SMALL.get(), 1), 100, 100)
                .addIngredient(ModItems.WARHEAD_GENERIC_SMALL.get(), 1)
                .addIngredient(ModItems.PELLET_CLUSTER.get(), 2)
                .save(writer, "warheadcl1");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.WARHEAD_CLUSTER_MEDIUM.get(), 1), 200, 100)
                .addIngredient(ModItems.WARHEAD_GENERIC_MEDIUM.get(), 1)
                .addIngredient(ModItems.PELLET_CLUSTER.get(), 4)
                .save(writer, "warheadcl2");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.WARHEAD_CLUSTER_LARGE.get(), 1), 400, 100)
                .addIngredient(ModItems.WARHEAD_GENERIC_LARGE.get(), 1)
                .addIngredient(ModItems.PELLET_CLUSTER.get(), 8)
                .save(writer, "warheadcl3");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.THRUSTER_NUCLEAR.get(), 1), 600, 100)
                .addIngredient(ModItems.getIngot(ModIngots.DURA_STEEL).get(), 32)
                .addIngredient(ModItems.getIngot(ModIngots.BORON).get(), 8)
                .addIngredient(ModItems.PLATE_LEAD.get(), 16)
                .addIngredient(ModItems.PIPE_STEEL.get(), 4)
                .save(writer, "thrusternerva");
    }

    /**
     * Complete HBM-only survival fallback for the 122 data-driven custom-missile parts.
     * Structural plates use Forge material tags, so equivalent Mekanism/Thermal/IC2-port
     * plates may substitute without inheriting any HBM hazard metadata.
     */
    private static void registerCustomMissilePartRecipes(Consumer<FinishedRecipe> writer) {
        ModItems.MISSILE_PART_ITEMS.forEach((path, item) -> {
            int size = path.contains("_20") ? 20 : path.contains("_15") ? 15 : 10;
            int duration = size >= 20 ? 240 : size >= 15 ? 160 : 100;
            int power = size >= 20 ? 400 : size >= 15 ? 250 : 150;
            AssemblerRecipeBuilder recipe = AssemblerRecipeBuilder.assemblerRecipe(
                    new ItemStack(item.get(), 1), duration, power);

            if (path.startsWith("mp_c_")) {
                int tier = Integer.parseInt(path.substring("mp_c_".length()));
                Item circuit = switch (tier) {
                    case 1 -> ModItems.ANALOG_CIRCUIT.get();
                    case 2 -> ModItems.INTEGRATED_CIRCUIT.get();
                    case 3 -> ModItems.ADVANCED_CIRCUIT.get();
                    case 4 -> ModItems.BISMOID_CIRCUIT.get();
                    default -> ModItems.QUANTUM_CIRCUIT.get();
                };
                recipe.addIngredient(circuit, 1)
                        .addIngredient(Items.REDSTONE, tier * 2)
                        .addIngredient(forgeWire("gold"), Math.max(1, tier));
            } else if (path.startsWith("mp_warhead_")) {
                recipe.addIngredient(forgePlate(size >= 15 ? "titanium" : "steel"), size >= 15 ? 8 : 4)
                        .addIngredient(ModItems.MICROCHIP.get(), 1);
                if (path.contains("incendiary")) {
                    recipe.addIngredient(Items.BLAZE_POWDER, size >= 15 ? 8 : 4)
                            .addIngredient(Items.FIRE_CHARGE, 2);
                } else if (path.contains("buster")) {
                    recipe.addIngredient(Items.IRON_BLOCK, 2)
                            .addIngredient(ModItems.BALL_TNT.get(), 2);
                } else if (path.contains("nuclear")) {
                    recipe.addIngredient(ModItems.BILLET_PLUTONIUM.get(), path.contains("large") ? 3 : 2)
                            .addIngredient(ModItems.BALL_TNT.get(), 4);
                } else if (path.contains("balefire")) {
                    recipe.addIngredient(ModItems.POWDER_BALEFIRE.get(), 8)
                            .addIngredient(ModItems.FLEIJA_CORE.get(), 1);
                } else if (path.endsWith("_n2")) {
                    recipe.addIngredient(ModItems.N2_CHARGE.get(), 4)
                            .addIngredient(ModItems.BALL_TNT.get(), 4);
                } else if (path.contains("boxcar")) {
                    recipe.addIngredient(ModItems.BALL_TNT.get(), 8)
                            .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 1);
                } else if (path.contains("turbine")) {
                    recipe.addIngredient(ModItems.TURBINE_TUNGSTEN.get(), 1)
                            .addIngredient(ModItems.BALL_TNT.get(), 2);
                } else if (path.contains("taint")) {
                    recipe.addIngredient(Items.ROTTEN_FLESH, 16)
                            .addIngredient(ModItems.BALL_DYNAMITE.get(), 2);
                } else if (path.contains("cloud")) {
                    recipe.addIngredient(Items.FERMENTED_SPIDER_EYE, 8)
                            .addIngredient(ModItems.BALL_DYNAMITE.get(), 2);
                } else {
                    recipe.addIngredient(ModItems.BALL_TNT.get(), size >= 15 ? 6 : 3);
                }
            } else if (path.startsWith("mp_fuselage_")) {
                recipe.addIngredient(forgePlate(size >= 15 ? "titanium" : "steel"), size >= 20 ? 16 : size >= 15 ? 10 : 6)
                        .addIngredient(ModItems.PIPE_STEEL.get(), size >= 15 ? 4 : 2)
                        .addIngredient(ModItems.INSULATOR.get(), size >= 15 ? 4 : 2);
                addPropellantConstructionIngredient(recipe, path, size);
            } else if (path.startsWith("mp_stability_") || path.equals("mp_s_20")) {
                recipe.addIngredient(forgePlate("aluminum"), size >= 20 ? 8 : size >= 15 ? 6 : 4)
                        .addIngredient(ModItems.BOLT_STEEL.get(), size >= 15 ? 8 : 4);
            } else if (path.startsWith("mp_thruster_")) {
                recipe.addIngredient(forgePlate(size >= 15 ? "titanium" : "steel"), size >= 20 ? 12 : size >= 15 ? 8 : 4)
                        .addIngredient(ModItems.MOTOR.get(), size >= 20 ? 3 : size >= 15 ? 2 : 1)
                        .addIngredient(ModItems.PIPE_TITANIUM.get(), size >= 15 ? 4 : 2);
                addPropellantConstructionIngredient(recipe, path, size);
            } else {
                throw new IllegalStateException("Unclassified custom missile part recipe: " + path);
            }

            recipe.withBlueprintPool("missile_parts")
                    .save(writer, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "missile_parts/" + path));
        });
    }

    private static void addPropellantConstructionIngredient(AssemblerRecipeBuilder recipe, String path, int size) {
        int count = size >= 20 ? 8 : size >= 15 ? 4 : 2;
        if (path.contains("balefire")) {
            recipe.addIngredient(ModItems.POWDER_BALEFIRE.get(), count);
        } else if (path.contains("hydrogen")) {
            recipe.addIngredient(ModItems.PLATE_COPPER.get(), count);
        } else if (path.contains("xenon")) {
            recipe.addIngredient(Items.ENDER_PEARL, count);
        } else if (path.contains("solid")) {
            recipe.addIngredient(ModItems.ROCKET_FUEL.get(), count);
        } else {
            recipe.addIngredient(Items.COAL, count);
        }
    }

    private static Ingredient forgePlate(String material) {
        return forgeIngredient("plates", material);
    }

    /** Chemical artillery shells — port of 1.7.10 shellchlorine/shellphosgene/shellmustard.
     * NOTE: original recipes also consumed 4000mB of the respective gas fluid; the assembler recipe
     * system in this port has no fluid-input support, so the fluid cost is omitted here. */
    private static void registerAmmo(Consumer<FinishedRecipe> writer) {
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.AMMO_ARTY_CHLORINE.get(), 1), 100, 1_000)
                .addIngredient(ModItems.AMMO_ARTY.get(), 1)
                .addIngredient(ModItems.getIngot(ModIngots.POLYMER).get(), 1)
                .save(writer, "shellchlorine");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.AMMO_ARTY_PHOSGENE.get(), 1), 100, 1_000)
                .addIngredient(ModItems.AMMO_ARTY.get(), 1)
                .addIngredient(ModItems.getIngot(ModIngots.POLYMER).get(), 1)
                .save(writer, "shellphosgene");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.AMMO_ARTY_MUSTARD_GAS.get(), 1), 100, 1_000)
                .addIngredient(ModItems.AMMO_ARTY.get(), 1)
                .addIngredient(ModItems.getIngot(ModIngots.POLYMER).get(), 1)
                .save(writer, "shellmustard");
    }

    /** Complete Soyuz launch and orbital-payload production slice. */
    private static void registerSpace(Consumer<FinishedRecipe> writer) {
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.STRUCT_SOYUZ_CORE.get(), 1), 1200, 100)
                .addIngredient(ModItems.PLATE_WELDED_STEEL.get(), 16)
                .addIngredient(ModItems.UPGRADE_SPEED_3.get(), 1)
                .addIngredient(ModItems.UPGRADE_POWER_3.get(), 1)
                .addIngredient(ModItems.CONTROLLER.get(), 4)
                .addIngredient(ModItems.BATTERY_LITHIUM.get(), 1)
                .save(writer, "soyuzcore");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.SOYUZ_LAUNCHER.get(), 1), 2_400, 2_500)
                .addIngredient(ModBlocks.STRUCT_SOYUZ_CORE.get().asItem(), 4)
                .addIngredient(forgePlate("steel"), 32)
                .addIngredient(ModItems.MOTOR.get(), 8)
                .addIngredient(ModItems.CONTROLLER_ADVANCED.get(), 4)
                .save(writer, "soyuz_launcher");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.LAUNCHPAD_SOYUZ.get(), 1), 1_200, 5_000)
                .addIngredient(ModBlocks.CONCRETE_REBAR.get().asItem(), 64)
                .addIngredient(ModItems.PLATE_WELDED_STEEL.get(), 48)
                .addIngredient(Ingredient.of(ModItems.PLATE_WELDED_TCALLOY.get(), ModItems.PLATE_WELDED_CDALLOY.get()), 12)
                .addIngredient(Ingredient.of(ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.BAKELITE).get(),
                        ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.POLYMER).get()), 24)
                .addIngredient(ModItems.MOTOR.get(), 24)
                .addIngredient(ModItems.CONTROLLER_ADVANCED.get(), 1)
                .save(writer, "launchpad_soyuz");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.DECO_SOYUZ_ROCKET.get(), 1), 6_000, 25_000)
                .addIngredient(ModItems.SHELL_TITANIUM.get(), 32)
                .addIngredient(Ingredient.of(TagKey.create(Registries.ITEM,
                        ResourceLocation.fromNamespaceAndPath("forge", "ingots/rubber"))), 64)
                .addIngredient(ModItems.ROCKET_FUEL.get(), 64)
                .addIngredient(ModItems.THRUSTER_SMALL.get(), 12)
                .addIngredient(ModItems.THRUSTER_MEDIUM.get(), 12)
                .addIngredient(ModItems.CONTROLLER.get(), 4)
                .addIngredient(ModItems.LOW_DENSITY_ELEMENT.get(), 32)
                .save(writer, "soyuz_rocket");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_SOYUZ_LANDER.get(), 1), 2_400, 25_000)
                .addIngredient(ModItems.SHELL_ALUMINUM.get(), 4)
                .addIngredient(Ingredient.of(TagKey.create(Registries.ITEM,
                        ResourceLocation.fromNamespaceAndPath("forge", "ingots/rubber"))), 16)
                .addIngredient(ModItems.ROCKET_FUEL.get(), 16)
                .addIngredient(ModItems.THRUSTER_SMALL.get(), 3)
                .addIngredient(ModItems.CONTROLLER_ADVANCED.get(), 3)
                .addIngredient(ModItems.LOW_DENSITY_ELEMENT.get(), 12)
                .save(writer, "soyuz_lander");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SAT_BASE.get()), 1_200, 1_000)
                .addIngredient(forgePlate("aluminum"), 16)
                .addIngredient(ModItems.PHOTO_PANEL.get(), 16)
                .addIngredient(ModItems.LOW_DENSITY_ELEMENT.get(), 8)
                .addIngredient(ModItems.CONTROLLER.get(), 2)
                .save(writer, "satellite_base");

        // Frequency-bearing controls are intentionally ordinary machine
        // outputs. ProjectE excludes their NBT-bearing result stacks, but it
        // must never be required to enter or operate the Soyuz progression.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SAT_CHIP.get()), 200, 250)
                .addIngredient(forgePlate("gold"), 2)
                .addIngredient(Items.REDSTONE, 4)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 1)
                .save(writer, "satellite_frequency_chip");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SAT_DESIGNATOR.get()), 300, 500)
                .addIngredient(ModItems.SAT_CHIP.get(), 1)
                .addIngredient(forgePlate("gold"), 3)
                .addIngredient(Items.REDSTONE, 2)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 1)
                .save(writer, "satellite_designator");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SAT_COORD.get()), 300, 500)
                .addIngredient(ModItems.SAT_CHIP.get(), 1)
                .addIngredient(forgePlate("steel"), 4)
                .addIngredient(ModItems.getIngot(ModIngots.STARMETAL).get(), 2)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 1)
                .save(writer, "satellite_coordinate_terminal");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SAT_INTERFACE.get()), 300, 500)
                .addIngredient(ModItems.SAT_CHIP.get(), 1)
                .addIngredient(forgePlate("steel"), 4)
                .addIngredient(ModItems.MAGNETRON.get(), 2)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 2)
                .save(writer, "satellite_status_interface");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SAT_HEAD_LASER.get()), 1_200, 5_000)
                .addIngredient(ModItems.SHELL_TITANIUM.get(), 8)
                .addIngredient(ModItems.CAPACITOR_TANTALUM.get(), 4)
                .addIngredient(Items.EMERALD, 16)
                .addIngredient(ModItems.CONTROLLER_ADVANCED.get(), 4)
                .save(writer, "satellite_death_ray_head");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.SAT_HEAD_MAPPER.get(), 1), 600, 100)
                .addIngredient(ModItems.SHELL_STEEL.get(), 3)
                .addIngredient(ModItems.PLATE_DESH.get(), 4)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 4)
                .addIngredient(ModBlocks.GLASS_QUARTZ.get().asItem(), 8)
                .save(writer, "satellitemapper");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.SAT_HEAD_SCANNER.get(), 1), 600, 100)
                .addIngredient(ModItems.SHELL_STEEL.get(), 3)
                .addIngredient(ModItems.PLATE_CAST_TITANIUM.get(), 8)
                .addIngredient(ModItems.PLATE_DESH.get(), 4)
                .addIngredient(ModItems.MAGNETRON.get(), 8)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 8)
                .save(writer, "satellitescanner");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.SAT_HEAD_RADAR.get(), 1), 600, 100)
                .addIngredient(ModItems.SHELL_STEEL.get(), 3)
                .addIngredient(ModItems.PLATE_CAST_TITANIUM.get(), 12)
                .addIngredient(ModItems.MAGNETRON.get(), 12)
                .addIngredient(ModItems.COIL_GOLD.get(), 16)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 4)
                .save(writer, "satelliteradar");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.SAT_HEAD_RESONATOR.get(), 1), 600, 100)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(), 6)
                .addIngredient(ModItems.getIngot(ModIngots.STARMETAL).get(), 12)
                .addIngredient(ModItems.getIngot(ModIngots.POLYMER).get(), 48)
                .addIngredient(ModItems.CRYSTAL_XEN.get(), 1)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 16)
                .save(writer, "satelliteresonator");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SAT_MINER.get()), 1_200, 25_000)
                .addIngredient(ModItems.SAT_BASE.get(), 1)
                .addIngredient(ModItems.THRUSTER_MEDIUM.get(), 1)
                .addIngredient(ModItems.MOTOR_BISMUTH.get(), 4)
                .addIngredient(ModItems.CONTROLLER_ADVANCED.get(), 2)
                .save(writer, "satellite_asteroid_miner");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SAT_LUNAR_MINER.get()), 1_200, 25_000)
                .addIngredient(ModItems.SAT_BASE.get(), 1)
                .addIngredient(ModItems.THRUSTER_MEDIUM.get(), 2)
                .addIngredient(ModItems.MOTOR_BISMUTH.get(), 4)
                .addIngredient(ModItems.CONTROLLER_ADVANCED.get(), 3)
                .save(writer, "satellite_lunar_miner");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SAT_RELAY.get()), 1_200, 25_000)
                .addIngredient(ModItems.SAT_BASE.get(), 1)
                .addIngredient(ModItems.MAGNETRON.get(), 8)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 12)
                .save(writer, "satellite_relay");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SAT_PRECISION_LASER.get()), 1_200, 25_000)
                .addIngredient(ModItems.SAT_BASE.get(), 1)
                .addIngredient(ModItems.SAT_HEAD_LASER.get(), 1)
                .addIngredient(ModItems.CRYSTAL_REDSTONE.get(), 16)
                .addIngredient(ModItems.CAPACITOR_TANTALUM.get(), 1)
                .save(writer, "satellite_precision_laser");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SAT_DETECTOR.get()), 1_200, 25_000)
                .addIngredient(ModItems.SAT_BASE.get(), 1)
                .addIngredient(ModItems.SAT_HEAD_RADAR.get(), 1)
                .addIngredient(ModItems.GEIGER_COUNTER.get(), 4)
                .addIngredient(ModItems.CONTROLLER_ADVANCED.get(), 2)
                .save(writer, "satellite_detector");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SAT_RAY_SCAN.get()), 1_200, 25_000)
                .addIngredient(ModItems.SAT_BASE.get(), 1)
                .addIngredient(ModItems.SAT_HEAD_SCANNER.get(), 1)
                .addIngredient(ModItems.MAGNETRON.get(), 16)
                .addIngredient(ModItems.CONTROLLER_ADVANCED.get(), 3)
                .save(writer, "satellite_ray_scan");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SAT_SCIENCE.get()), 1_200, 25_000)
                .addIngredient(ModItems.SAT_BASE.get(), 1)
                .addIngredient(ModItems.SAT_HEAD_MAPPER.get(), 1)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 16)
                .save(writer, "satellite_science");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SAT_SCIENCE_ASSEMBLER.get()), 600, 25_000)
                .addIngredient(ModItems.PLATE_WELDED_ALUMINIUM.get(), 4)
                .addIngredient(Ingredient.of(ModItems.PLATE_CAST_BBRONZE.get(), ModItems.PLATE_CAST_ABRONZE.get()), 4)
                .addIngredient(ModItems.BILLET_PLUTONIUM.get(), 16)
                .addIngredient(ModItems.MOTOR_BISMUTH.get(), 4)
                .addIngredient(ModItems.QUANTUM_CIRCUIT.get(), 4)
                .addIngredient(ModItems.THRUSTER_SMALL.get(), 4)
                .save(writer, "satellite_science_assembler");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SAT_SCIENCE_SENSOR.get()), 600, 25_000)
                .addIngredient(ModItems.PLATE_WELDED_ALUMINIUM.get(), 1)
                .addIngredient(ModItems.COIL_GOLD.get(), 4)
                .addIngredient(ModItems.QUANTUM_CIRCUIT.get(), 1)
                .addIngredient(ModItems.THRUSTER_SMALL.get(), 1)
                .save(writer, "satellite_science_sensor");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.DISK_EMPTY.get()), 200, 250)
                .addIngredient(ModItems.getIngot(ModIngots.POLYMER).get(), 8)
                .addIngredient(ModItems.INTEGRATED_CIRCUIT.get(), 1)
                .addIngredient(ModItems.WIRE_DENSE_NEODYMIUM.get(), 1)
                .save(writer, "satellite_data_disk");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.ORBITAL_ASSEMBLY_CRYSTAL_CIRCUIT.get()), 600, 20_000)
                .addIngredient(ModItems.QUANTUM_CHIP.get(), 4)
                .addIngredient(forgeIngot("cft"), 4)
                .addIngredient(ModItems.PCB.get(), 16)
                .addIngredient(ModItems.WIRE_GOLD.get(), 32)
                .save(writer, "orbital_assembly_crystal_circuit");

        // Gerald/Horizons remains intentionally extreme, but has an HBM-only
        // fallback until the Plasma Forge vertical slice is ported. This keeps
        // every Soyuz payload obtainable without an optional technology mod.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SAT_GERALD.get()), 12_000, 50_000_000)
                .addIngredient(ModItems.PLATE_CAST_SCHRABIDIUM.get(), 64)
                .addIngredient(ModItems.WIRE_DENSE_SCHRABIDIUM.get(), 64)
                .addIngredient(ModBlocks.DET_NUKE.get().asItem(), 64)
                .addIngredient(ModItems.QUANTUM_CIRCUIT.get(), 64)
                .addIngredient(ModItems.COIN_UFO.get(), 1)
                .save(writer, "satellite_horizons_fallback");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.MACHINE_SATLINKER.get()), 200, 1_000)
                .addIngredient(forgePlate("steel"), 8)
                .addIngredient(ModItems.MAGNETRON.get(), 3)
                .addIngredient(ModItems.CONTROLLER.get(), 1)
                .save(writer, "satellite_linker");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.SAT_DOCK.get()), 400, 1_000)
                .addIngredient(forgePlate("steel"), 16)
                .addIngredient(ModItems.CONTROLLER.get(), 2)
                .addIngredient(ModItems.SAT_CHIP.get(), 1)
                .save(writer, "satellite_cargo_dock");
    }


    private static void registerMainRecipes(Consumer<FinishedRecipe> writer) {
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.MAGNETRON.get()), 40, 100)
                .addIngredient(forgePlate("copper"), 3)
                .addIngredient(forgeWire("tungsten"), 4)
                .save(writer, "magnetron");

        // Bootstrap machines for the bomb-production slice. The Advanced
        // Assembly Machine remains obtainable at a steel anvil, so neither of
        // these recipes is self-referential.
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MACHINE_ASSEMBLER.get(), 1), 160, 250)
                .addIngredient(forgeIngot("steel"), 8)
                .addIngredient(forgePlate("copper"), 4)
                .addIngredient(ModItems.MOTOR.get(), 2)
                .addIngredient(forgeCircuit("basic"), 1)
                .save(writer, "machine_assembler");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.CYCLOTRON.get(), 1), 1_200, 25_000)
                .addIngredient(forgePlate("steel"), 24)
                .addIngredient(forgePlate("advanced_alloy"), 16)
                .addIngredient(ModItems.COIL_TUNGSTEN.get(), 12)
                .addIngredient(ModItems.MOTOR.get(), 8)
                .addIngredient(ModItems.CONTROLLER.get(), 4)
                .save(writer, "cyclotron");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.ROD_ZIRNOX_EMPTY.get(), 1), 80, 250)
                .addIngredient(forgePlate("steel"), 4)
                .addIngredient(forgeIngot("aluminum"), 2)
                .save(writer, "bomb_zirnox_rod_empty");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.ROD_ZIRNOX_LITHIUM.get(), 1), 160, 500)
                .addIngredient(ModItems.ROD_ZIRNOX_EMPTY.get(), 1)
                .addIngredient(forgeIngot("les"), 6)
                .save(writer, "bomb_zirnox_rod_lithium");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL.get(), 1), 160, 500)
                .addIngredient(ModItems.ROD_ZIRNOX_EMPTY.get(), 1)
                .addIngredient(forgeIngot("uranium"), 6)
                .save(writer, "bomb_zirnox_rod_natural_uranium");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.SHREDDER.get(), 1), 80, 150)
                .addIngredient(ModItems.MOTOR.get(), 2)
                .addIngredient(ModItems.PLATE_STEEL.get(), 8)
                .addIngredient(ModItems.PLATE_COPPER.get(), 4)
                .save(writer, "shredder");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.FAT_MAN_CORE.get(), 1), 160, 250)
                .addIngredient(ModItems.BILLET_PLUTONIUM.get(), 16)
                .addIngredient(ModItems.getIngot(ModIngots.BERYLLIUM).get(), 4)
                .save(writer, "man_core");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.GRENADE_NUC.get(), 3), 160, 250)
                .addIngredient(ModItems.BILLET_PLUTONIUM.get(), 1)
                .addIngredient(ModItems.WIRE_RED_COPPER.get(), 6)
                .addIngredient(ModItems.PLATE_STEEL.get(), 3)
                .addIngredient(ModItems.PLATE_TITANIUM.get(), 3)
                .save(writer, "grenade_nuc");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.CHEMICAL_PLANT.get(), 1), 200, 300)
                .addIngredient(ModItems.getIngot(ModIngots.STEEL).get(), 8)
                .addIngredient(ModItems.PIPE_COPPER.get(), 2)
                .addIngredient(ModItems.INSULATOR.get(), 16)
                .addIngredient(ModItems.MOTOR.get(), 2)
                .addIngredient(ModItems.COIL_TUNGSTEN.get(), 2)
                .addIngredient(ModItems.ANALOG_CIRCUIT.get(), 1)
                .save(writer, "chemical_plant");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.CENTRIFUGE.get(), 1), 40, 125)
                .addIngredient(ModItems.CENTRIFUGE_ELEMENT.get(), 1)
                .addIngredient(Ingredient.of(
                        ModItems.getIngot(ModIngots.POLYMER).get(),
                        ModItems.getIngot(ModIngots.BAKELITE).get()), 4)
                .addIngredient(ModItems.PLATE_STEEL.get(), 8)
                .addIngredient(ModItems.PLATE_COPPER.get(), 4)
                .addIngredient(ModItems.ANALOG_CIRCUIT.get(), 1)
                .save(writer, "centrifuge");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.GAS_CENTRIFUGE.get(), 1), 80, 150)
                .addIngredient(ModItems.CENTRIFUGE_ELEMENT.get(), 4)
                .addIngredient(ModItems.getIngot(ModIngots.POLYMER).get(), 8)
                .addIngredient(ModItems.getIngot(ModIngots.DESH).get(), 2)
                .addIngredient(ModItems.PLATE_STEEL.get(), 8)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 1)
                .save(writer, "gas_centrifuge");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.FLUID_TANK.get(), 1), 40, 100)
                .addIngredient(ModItems.PLATE_STEEL.get(), 8)
                .addIngredient(ModItems.SHELL_STEEL.get(), 4)
                .save(writer, "fluid_tank");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.CRYSTALLIZER.get(), 1), 40, 100)
                .addIngredient(ModItems.PLATE_WELDED_STEEL.get(), 2)
                .addIngredient(ModItems.SHELL_TITANIUM.get(), 3)
                .addIngredient(ModItems.getIngot(ModIngots.DESH).get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 1)
                .addIngredient(ModItems.INTEGRATED_CIRCUIT.get(), 2)
                .save(writer, "ore_acidizer");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.REFINERY.get(), 1), 160, 250)
                .addIngredient(ModItems.PLATE_WELDED_STEEL.get(), 3)
                .addIngredient(ModItems.PLATE_COPPER.get(), 8)
                .addIngredient(ModItems.SHELL_STEEL.get(), 4)
                .addIngredient(ModItems.PIPE_STEEL.get(), 12)
                .addIngredient(ModItems.INSULATOR.get(), 8)
                .addIngredient(ModItems.ANALOG_CIRCUIT.get(), 3)
                .save(writer, "refinery");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.ZIRNOX.get(), 1), 240, 400)
                .addIngredient(ModItems.SHELL_STEEL.get(), 4)
                .addIngredient(ModItems.PIPE_STEEL.get(), 8)
                .addIngredient(ModItems.getIngot(ModIngots.BORON).get(), 8)
                .addIngredient(ModItems.getIngot(ModIngots.GRAPHITE).get(), 16)
                .addIngredient(ModItems.getIngot(ModIngots.RUBBER).get(), 16)
                .addIngredient(Ingredient.of(ModBlocks.CONCRETE.get()), 16)
                .addIngredient(ModItems.INTEGRATED_CIRCUIT.get(), 4)
                .save(writer, "zirnox");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.TURBINE.get(), 1), 160, 250)
                .addIngredient(ModItems.PLATE_STEEL.get(), 8)
                .addIngredient(forgeIngot("rubber"), 4)
                .addIngredient(ModItems.TURBINE_TITANIUM.get(), 2)
                .addIngredient(ModItems.WIRE_DENSE_GOLD.get(), 4)
                .addIngredient(ModItems.PIPE_COPPER.get(), 4)
                .addIngredient(ModItems.INTEGRATED_CIRCUIT.get(), 1)
                .save(writer, "turbine");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.INDUSTRIAL_TURBINE.get(), 1), 240, 400)
                .addIngredient(ModItems.PLATE_STEEL.get(), 16)
                .addIngredient(ModItems.getIngot(ModIngots.RUBBER).get(), 4)
                .addIngredient(ModItems.TURBINE_TITANIUM.get(), 2)
                .addIngredient(ModItems.WIRE_DENSE_GOLD.get(), 4)
                .addIngredient(ModItems.PIPE_DURA_STEEL.get(), 4)
                .addIngredient(ModItems.INTEGRATED_CIRCUIT.get(), 2)
                .save(writer, "industrial_turbine");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.RADAR.get(), 1), 160, 250)
                .addIngredient(ModItems.PLATE_STEEL.get(), 12)
                .addIngredient(ModItems.getIngot(ModIngots.RUBBER).get(), 12)
                .addIngredient(ModItems.MAGNETRON.get(), 5)
                .addIngredient(ModItems.MOTOR.get(), 1)
                .addIngredient(ModItems.INTEGRATED_CIRCUIT.get(), 8)
                .addIngredient(ModItems.CRT_DISPLAY.get(), 4)
                .save(writer, "radar");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.LARGE_RADAR.get(), 1), 240, 400)
                .addIngredient(ModItems.PLATE_WELDED_STEEL.get(), 6)
                .addIngredient(Ingredient.of(
                        ModItems.getIngot(ModIngots.CADMIUM).get(),
                        ModItems.getIngot(ModIngots.TECHNETIUM).get()), 4)
                .addIngredient(Ingredient.of(
                        ModItems.getIngot(ModIngots.RUBBER).get(),
                        ModItems.getIngot(ModIngots.BIORUBBER).get()), 24)
                .addIngredient(ModItems.MAGNETRON.get(), 16)
                .addIngredient(ModItems.getIngot(ModIngots.DESH).get(), 1)
                .addIngredient(ModItems.CRT_DISPLAY.get(), 4)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 4)
                .save(writer, "large_radar");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.DERRICK.get(), 1), 80, 150)
                .addIngredient(ModItems.PLATE_STEEL.get(), 8)
                .addIngredient(ModItems.PLATE_CAST_COPPER.get(), 2)
                .addIngredient(ModItems.PIPE_STEEL.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 1)
                .addIngredient(ModItems.DRILL_TITANIUM.get(), 1)
                .save(writer, "derrick");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.SOLDERING_STATION.get(), 1), 80, 150)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(), 2)
                .addIngredient(ModItems.COIL_COPPER.get(), 4)
                .addIngredient(ModItems.BOLT_TUNGSTEN.get(), 4)
                .addIngredient(ModItems.VACUUM_TUBE.get(), 2)
                .save(writer, "soldering_station");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.TOWER_SMALL.get(), 1), 240, 400)
                .addIngredient(Ingredient.of(ModBlocks.BRICK_CONCRETE.get()), 64)
                .addIngredient(Items.IRON_BARS, 128)
                .addIngredient(Ingredient.of(ModBlocks.STEAM_CONDENSER.get()), 4)
                .save(writer, "tower_small");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.COOLING_TOWER.get(), 1), 240, 400)
                .addIngredient(Ingredient.of(ModBlocks.CONCRETE.get()), 128)
                .addIngredient(Ingredient.of(ModBlocks.DECO_STEEL_SCAFFOLD.get()), 32)
                .addIngredient(Ingredient.of(ModBlocks.STEAM_CONDENSER.get()), 16)
                .addIngredient(ModItems.PIPE_STEEL.get(), 8)
                .save(writer, "cooling_tower");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.HYDRAULIC_FRACKINING_TOWER.get(), 1), 240, 400)
                .addIngredient(ModItems.SHELL_STEEL.get(), 24)
                .addIngredient(ModItems.PIPE_STEEL.get(), 12)
                .addIngredient(Ingredient.of(ModBlocks.CONCRETE.get()), 64)
                .addIngredient(ModItems.DRILL_TITANIUM.get(), 1)
                .addIngredient(ModItems.MOTOR_DESH.get(), 2)
                .addIngredient(ModItems.PLATE_DESH.get(), 24)
                .addIngredient(ModItems.CAPACITOR.get(), 16)
                .save(writer, "hydraulic_frackining_tower");
    }

    private static void registerDoorRecipes(Consumer<FinishedRecipe> writer) {
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.LARGE_VEHICLE_DOOR.get(), 1), 80, 150)
                .addIngredient(ModItems.PLATE_CAST_DARK.get(), 16)
                .addIngredient(ModItems.INSULATOR.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 4)
                .addIngredient(ModItems.BOLT_HIGHSPEED_STEEL.get(), 16)
                .addIngredient(Ingredient.of(Tags.Items.DYES_GREEN), 4)
                .save(writer, "large_vehicle_door");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.SILO_HATCH.get(), 1), 40, 125)
                .addIngredient(ModItems.PLATE_STEEL.get(), 4) //Welded Plate needs added.
                .addIngredient(ModItems.INSULATOR.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 2)
                .addIngredient(ModItems.BOLT_STEEL.get(), 16)
                .addIngredient(Ingredient.of(Tags.Items.DYES_GREEN), 4)
                .save(writer, "silo_hatch");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.SILO_HATCH_LARGE.get(), 1), 60, 125)
                .addIngredient(ModItems.PLATE_STEEL.get(), 6) //Welded Plate needs added.
                .addIngredient(ModItems.INSULATOR.get(), 8)
                .addIngredient(ModItems.MOTOR.get(), 2)
                .addIngredient(ModItems.BOLT_STEEL.get(), 16)
                .addIngredient(Ingredient.of(Tags.Items.DYES_GREEN), 8)
                .save(writer, "silo_hatch_large");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.WATER_DOOR.get(), 1), 40, 125)
                .addIngredient(ModItems.PLATE_STEEL.get(), 16)
                .addIngredient(ModItems.BOLT_STEEL.get(), 4) //NEEDS DURA-STEEL BOLT
                .addIngredient(Ingredient.of(Tags.Items.DYES_RED), 1)
                .save(writer, "water_door");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.QE_CONTAINMENT.get(), 1), 80, 125)
                .addIngredient(ModItems.PLATE_STEEL.get(), 4) //CAST STEEL PLATE NEEDED
                .addIngredient(ModItems.PLATE_ADVANCED_ALLOY.get(), 4)
                .addIngredient(ModItems.INSULATOR.get(), 8)
                .addIngredient(ModItems.MOTOR.get(), 2)
                .addIngredient(ModItems.BOLT_HIGHSPEED_STEEL.get(), 32)
                .addIngredient(Ingredient.of(Tags.Items.DYES_BLACK), 4)
                .save(writer, "door_qe_containment");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.QE_SLIDING.get(), 1), 40, 125)
                .addIngredient(ModItems.PLATE_STEEL.get(), 4)
                .addIngredient(ModItems.INSULATOR.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 4)
                .addIngredient(ModItems.BOLT_HIGHSPEED_STEEL.get(), 4)
                .addIngredient(ModItems.FLUORITE.get(), 4)
                .addIngredient(Items.GLASS, 4)
                .save(writer, "door_qe_sliding");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.ROUND_AIRLOCK_DOOR.get(), 1), 80, 125)
                .addIngredient(ModItems.PLATE_STEEL.get(), 12) //CAST STEEL PLATE NEEDED
                .addIngredient(ModItems.PLATE_ADVANCED_ALLOY.get(), 8)
                .addIngredient(ModItems.INSULATOR.get(), 16)
                .addIngredient(ModItems.MOTOR.get(), 4)
                .addIngredient(ModItems.BOLT_HIGHSPEED_STEEL.get(), 16)
                .addIngredient(Ingredient.of(Tags.Items.DYES_GREEN), 4)
                .save(writer, "round_airlock_door");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.SECURE_ACCESS_DOOR.get(), 1), 80, 125)
                .addIngredient(ModItems.PLATE_STEEL.get(), 12) //CAST STEEL PLATE NEEDED
                .addIngredient(ModItems.PLATE_ADVANCED_ALLOY.get(), 16)
                .addIngredient(ModItems.INSULATOR.get(), 8)
                .addIngredient(ModItems.MOTOR.get(), 4)
                .addIngredient(ModItems.BOLT_HIGHSPEED_STEEL.get(), 32)
                .addIngredient(Ingredient.of(Tags.Items.DYES_RED), 4)
                .save(writer, "secure_access_door");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.FIRE_DOOR.get(), 1), 60, 125)
                .addIngredient(ModItems.PLATE_STEEL.get(), 16)
                .addIngredient(ModItems.PLATE_ADVANCED_ALLOY.get(), 8)
                .addIngredient(ModItems.MOTOR.get(), 2)
                .addIngredient(ModItems.BOLT_HIGHSPEED_STEEL.get(), 8)
                .save(writer, "fire_door");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.VAULT_DOOR.get(), 1), 120, 150)
                .addIngredient(ModItems.getIngot(ModIngots.STEEL).get(), 32)
                .addIngredient(ModItems.getIngot(ModIngots.DURA_STEEL).get(), 32)
                .addIngredient(ModItems.PLATE_LEAD.get(), 8) //PLATE_CAST_LEAD NEEDED
                .addIngredient(ModItems.MOTOR.get(), 3)
                .addIngredient(ModItems.BOLT_HIGHSPEED_STEEL.get(), 32)
                .addIngredient(ModItems.getIngot(ModIngots.RUBBER).get(), 12)
                .save(writer, "door_vault_tech");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.SLIDING_SEAL_DOOR.get(), 1), 40, 125)
                .addIngredient(ModItems.PLATE_STEEL.get(), 12)
                .addIngredient(ModItems.INSULATOR.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 2)
                .addIngredient(ModItems.BOLT_HIGHSPEED_STEEL.get(), 4)
                .addIngredient(Ingredient.of(Tags.Items.DYES_WHITE), 2)
                .save(writer, "door_sliding_seal");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.TRANSITION_SEAL.get(), 1), 100, 300)
                .addIngredient(ModItems.PLATE_STEEL.get(), 30)
                .addIngredient(ModItems.INSULATOR.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 8)
                .addIngredient(Items.IRON_BLOCK, 10)
                .addIngredient(Ingredient.of(Tags.Items.DYES_GRAY), 8)
                .save(writer, "door_transition_seal");

        // Cargo door: оригинал 1.7.10 — ass.cargodoor (200 тиков, 100 power):
        // steel_beam×32, STEEL.plate()×4, DURA.bolt()×4, motor×2, KEY_GRAY×1.
        // steel_beam отсутствует в Modernized → заменяем на стальной слиток (32).
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.CARGO_DOOR.get(), 1), 200, 100)
                .addIngredient(ModItems.getIngot(ModIngots.STEEL).get(), 32)
                .addIngredient(ModItems.PLATE_STEEL.get(), 4)
                .addIngredient(ModItems.BOLT_HIGHSPEED_STEEL.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 2)
                .addIngredient(Ingredient.of(Tags.Items.DYES_GRAY), 1)
                .save(writer, "cargo_door");
    }

    private static void registerElectronics(Consumer<FinishedRecipe> writer) {
        AssemblerRecipeBuilder.assemblerRecipe(

                        new ItemStack(ModItems.ANALOG_CIRCUIT.get(), 1), 80, 150)
                .addIngredient(ModItems.CAPACITOR.get(), 2)
                .addIngredient(ModItems.VACUUM_TUBE.get(), 3)
                .addIngredient(ModItems.WIRE_CARBON.get(), 4)
                .addIngredient(ModItems.PCB.get(), 4)
                .save(writer, "analog_circuit");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.INTEGRATED_CIRCUIT.get(), 1), 80, 150)
                .addIngredient(ModItems.WIRE_CARBON.get(), 4)
                .addIngredient(ModItems.CAPACITOR.get(), 2)
                .addIngredient(ModItems.MICROCHIP.get(), 4)
                .addIngredient(ModItems.PCB.get(), 4)
                .save(writer, "integrated_circuit");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.CAPACITOR_BOARD.get(), 1), 80, 150)
                .addIngredient(ModItems.CAPACITOR.get(), 3)
                .addIngredient(ModItems.WIRE_CARBON.get(), 3)
                .addIngredient(ModItems.PCB.get(), 1)
                .save(writer, "capacitor_board");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.ADVANCED_CIRCUIT.get(), 1), 120, 250)
                .addIngredient(ModItems.WIRE_CARBON.get(), 8)
                .addIngredient(ModItems.CAPACITOR.get(), 4)
                .addIngredient(ModItems.MICROCHIP.get(), 32)
                .addIngredient(ModItems.PCB.get(), 8)
                .save(writer, "advanced_circuit");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.CONTROLLER.get(), 1), 120, 250)
                .addIngredient(ModItems.WIRE_CARBON.get(), 16)
                .addIngredient(ModItems.CAPACITOR.get(), 64)
                .addIngredient(ModItems.MICROCHIP.get(), 32)
                .addIngredient(ModItems.CONTROLLER_CHASSIS.get(), 1)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 1)
                .addIngredient(ModItems.PCB.get(), 16)
                .save(writer, "controller");

        // The legacy advanced controller lived in the precision assembler,
        // whose bismoid/atomic-clock recipe family has not been ported yet.
        // Keep the bomb and launch-system progression honest with a costly,
        // fully obtainable advanced-assembler fallback instead of leaving the
        // registered item as an uncraftable creative-only dependency.
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.CONTROLLER_ADVANCED.get(), 1), 600, 25_000)
                .addIngredient(ModItems.CONTROLLER.get(), 1)
                .addIngredient(forgeCircuit("advanced"), 16)
                .addIngredient(forgeIngot("desh"), 2)
                .addIngredient(ModItems.WIRE_MAGNETIZED_TUNGSTEN.get(), 8)
                .addIngredient(Items.DIAMOND, 4)
                .save(writer, "controller_advanced");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModBlocks.MACHINE_BATTERY.get(), 1), 80, 150)
                .addIngredient(ModItems.PLATE_STEEL.get(), 12)
                .addIngredient(ModItems.SULFUR.get(), 12)
                .addIngredient(ModItems.getPowder(ModIngots.LEAD).get(), 12)
                .save(writer, "battery");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.CENTRIFUGE_ELEMENT.get(), 1), 20, 100)
                .addIngredient(ModItems.PLATE_DURA_STEEL.get(), 4)
                .addIngredient(ModItems.PLATE_TITANIUM.get(), 4)
                .addIngredient(ModItems.MOTOR.get(), 1)
                .save(writer, "centrifuge_element");
    }
    /** Complete empty-shell and loadable-component recipes for the eleven placeable bombs. */
    private static void registerBombRecipes(Consumer<FinishedRecipe> writer) {
        // Loadable bomb components. These use Forge tags only for equivalent
        // materials; the resulting component remains an HBM-owned item.
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.GADGET_EXPLOSIVE.get()), 400, 100)
                .addIngredient(forgePlate("aluminum"), 8)
                .addIngredient(ModBlocks.DET_CORD.get().asItem(), 8)
                .addIngredient(forgePlate("advanced_alloy"), 2)
                .addIngredient(forgeIngot("high_explosive"), 20)
                .addIngredient(forgeIngot("plastic"), 4)
                .save(writer, "explosivelenses1");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.FAT_MAN_EXPLOSIVE.get(), 1), 400, 100)
                .addIngredient(forgePlate("aluminum"), 8)
                .addIngredient(forgeIngot("plastic_explosive"), 4)
                .addIngredient(ModItems.NEUTRON_REFLECTOR.get(), 2)
                .addIngredient(ModItems.BALL_TATB.get(), 16)
                .addIngredient(forgeIngot("rubber"), 2)
                .save(writer, "explosivelenses2");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.FAT_MAN_IGNITER.get(), 1), 200, 100)
                .addIngredient(forgeCircuit("advanced"), 3)
                .addIngredient(forgeWire("gold"), 24)
                .save(writer, "fat_man_igniter");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.BOY_PROPELLANT.get()), 200, 100)
                .addIngredient(ModItems.CORDITE.get(), 8)
                .addIngredient(forgePlate("iron"), 8)
                .addIngredient(forgePlate("aluminum"), 4)
                .addIngredient(forgeWire("copper"), 4)
                .save(writer, "boypropellant");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.BOY_IGNITER.get()), 200, 100)
                .addIngredient(ModItems.SHELL_ALUMINUM.get(), 3)
                .addIngredient(ModItems.PLATE_CAST_DURA_STEEL.get(), 1)
                .addIngredient(forgeCircuit("advanced"), 1)
                .addIngredient(forgeWire("copper"), 16)
                .save(writer, "boyigniter");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.TSAR_CORE.get()), 1_200, 250)
                .addIngredient(ModItems.MIKE_DEUT.get(), 1)
                .addIngredient(ModItems.CELL_TRITIUM.get(), 4)
                .addIngredient(forgeNugget("pu239"), 15)
                .addIngredient(forgePlate("titanium"), 8)
                .save(writer, "tsarcore");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.FLEIJA_IGNITER.get()), 200, 100)
                .addIngredient(forgePlate("titanium"), 6)
                .addIngredient(forgeWire("schrabidium"), 2)
                .addIngredient(forgeCircuit("advanced"), 1)
                .save(writer, "fleijaigniter");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.FLEIJA_PROPELLANT.get()), 300, 100)
                .addIngredient(forgeIngot("high_explosive"), 3)
                .addIngredient(forgePlate("schrabidium"), 8)
                .save(writer, "fleijacharge");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SOLINIUM_IGNITER.get()), 200, 100)
                .addIngredient(forgePlate("titanium"), 4)
                .addIngredient(forgeWire("tungsten"), 8)
                .addIngredient(forgeCircuit("advanced"), 1)
                .addIngredient(ModItems.COIL_GOLD.get(), 1)
                .save(writer, "soliniumigniter");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.SOLINIUM_PROPELLANT.get()), 300, 100)
                .addIngredient(forgeIngot("high_explosive"), 3)
                .addIngredient(ModItems.NEUTRON_REFLECTOR.get(), 2)
                .addIngredient(forgePlate("polymer"), 6)
                .addIngredient(forgeWire("tungsten"), 6)
                .addIngredient(ModItems.BIOMASS_COMPRESSED.get(), 4)
                .save(writer, "soliniumcharge");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.ROD_QUAD_URANIUM.get()), 300, 250)
                .addIngredient(forgeIngot("uranium"), 4)
                .addIngredient(forgePlate("steel"), 2)
                .save(writer, "prototype_rod_quad_uranium");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.ROD_QUAD_LEAD.get()), 300, 250)
                .addIngredient(forgeIngot("lead"), 4)
                .addIngredient(forgePlate("steel"), 2)
                .save(writer, "prototype_rod_quad_lead");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.ROD_QUAD_NP237.get()), 600, 500)
                .addIngredient(forgeIngot("neptunium"), 4)
                .addIngredient(forgePlate("titanium"), 2)
                .save(writer, "prototype_rod_quad_np237");

        // Empty placeable shells. Components are loaded and validated after placement.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.NUKE_GADGET.get()), 300, 100)
                .addIngredient(ModItems.SPHERE_STEEL.get(), 1)
                .addIngredient(ModItems.FINS_FLAT.get(), 2)
                .addIngredient(ModItems.PEDESTAL_STEEL.get(), 1)
                .addIngredient(ModItems.CONTROLLER.get(), 3)
                .addIngredient(forgeDye("gray"), 8)
                .save(writer, "nuke_gadget");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.NUKE_BOY.get()), 300, 100)
                .addIngredient(ModItems.SHELL_STEEL.get(), 2)
                .addIngredient(ModItems.FINS_SMALL_STEEL.get(), 1)
                .addIngredient(ModItems.CONTROLLER.get(), 2)
                .addIngredient(forgeDye("blue"), 4)
                .save(writer, "nuke_boy");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.NUKE_FAT_MAN.get()), 300, 100)
                .addIngredient(ModItems.SPHERE_STEEL.get(), 1)
                .addIngredient(ModItems.SHELL_STEEL.get(), 2)
                .addIngredient(ModItems.FINS_BIG_STEEL.get(), 1)
                .addIngredient(ModItems.CONTROLLER.get(), 3)
                .addIngredient(forgeDye("yellow"), 6)
                .save(writer, "nuke_fat_man");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.NUKE_MIKE.get()), 600, 100)
                .addIngredient(ModItems.SPHERE_STEEL.get(), 1)
                .addIngredient(ModItems.SHELL_ALUMINUM.get(), 4)
                .addIngredient(ModItems.CONTROLLER_ADVANCED.get(), 8)
                .addIngredient(forgeDye("light_gray"), 16)
                .save(writer, "nuke_mike");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.NUKE_TSAR.get()), 1_200, 100)
                .addIngredient(ModItems.SPHERE_STEEL.get(), 1)
                .addIngredient(ModItems.SHELL_TITANIUM.get(), 6)
                .addIngredient(ModItems.SHELL_STEEL.get(), 2)
                .addIngredient(ModItems.FINS_TRI_STEEL.get(), 1)
                .addIngredient(ModItems.CONTROLLER_ADVANCED.get(), 16)
                .addIngredient(forgeDye("black"), 8)
                .save(writer, "nuke_tsar");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.NUKE_PROTOTYPE.get()), 600, 500)
                .addIngredient(ModItems.CELL_SAS3.get(), 1)
                .addIngredient(ModItems.SHELL_STEEL.get(), 2)
                .addIngredient(forgeIngot("euphemium"), 3)
                .addIngredient(ModItems.CONTROLLER_ADVANCED.get(), 8)
                .save(writer, "nuke_prototype");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.NUKE_FLEIJA.get()), 300, 100)
                .addIngredient(ModItems.SHELL_ALUMINUM.get(), 1)
                .addIngredient(ModItems.FINS_QUAD_TITANIUM.get(), 1)
                .addIngredient(ModItems.CONTROLLER.get(), 1)
                .addIngredient(forgeDye("white"), 4)
                .save(writer, "nuke_fleija");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.NUKE_SOLINIUM.get()), 300, 100)
                .addIngredient(ModItems.SHELL_STEEL.get(), 2)
                .addIngredient(ModItems.FINS_QUAD_TITANIUM.get(), 1)
                .addIngredient(ModItems.CONTROLLER.get(), 1)
                .addIngredient(forgeDye("gray"), 8)
                .save(writer, "nuke_solinium");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.NUKE_N2.get()), 200, 100)
                .addIngredient(ModItems.SHELL_STEEL.get(), 6)
                .addIngredient(ModItems.WIRE_MAGNETIZED_TUNGSTEN.get(), 12)
                .addIngredient(ModItems.CONTROLLER.get(), 2)
                .addIngredient(forgeDye("green"), 8)
                .save(writer, "nuke_n2");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.NUKE_FSTBMB.get()), 400, 100)
                .addIngredient(ModItems.SPHERE_STEEL.get(), 1)
                .addIngredient(ModItems.SHELL_TITANIUM.get(), 6)
                .addIngredient(ModItems.FINS_BIG_STEEL.get(), 1)
                .addIngredient(ModItems.POWDER_MAGIC.get(), 8)
                .addIngredient(ModItems.CONTROLLER_ADVANCED.get(), 4)
                .addIngredient(forgeDye("gray"), 8)
                .save(writer, "nuke_fstbmb");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.NUKE_CUSTOM.get()), 300, 100)
                .addIngredient(ModItems.SHELL_STEEL.get(), 2)
                .addIngredient(ModItems.FINS_SMALL_STEEL.get(), 1)
                .addIngredient(ModItems.CONTROLLER_ADVANCED.get(), 8)
                .addIngredient(forgeDye("gray"), 4)
                .save(writer, "nuke_custom");
    }

    private static void registerCastPlateRecipes(Consumer<FinishedRecipe> writer) {
        // 2 regular plates → 1 cast plate (pressing / pouring into mold)
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.PLATE_CAST_IRON.get(), 1), 60, 100)
                .addIngredient(ModItems.PLATE_IRON.get(), 2)
                .save(writer, "plate_cast_iron_from_plates");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.PLATE_CAST_STEEL.get(), 1), 60, 100)
                .addIngredient(ModItems.PLATE_STEEL.get(), 2)
                .save(writer, "plate_cast_steel_from_plates");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.PLATE_CAST_COPPER.get(), 1), 60, 100)
                .addIngredient(ModItems.PLATE_COPPER.get(), 2)
                .save(writer, "plate_cast_copper_from_plates");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.PLATE_CAST_GOLD.get(), 1), 60, 100)
                .addIngredient(ModItems.PLATE_GOLD.get(), 2)
                .save(writer, "plate_cast_gold_from_plates");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.PLATE_CAST_TITANIUM.get(), 1), 80, 150)
                .addIngredient(ModItems.PLATE_TITANIUM.get(), 2)
                .save(writer, "plate_cast_titanium_from_plates");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.PLATE_CAST_ALUMINIUM.get(), 1), 60, 100)
                .addIngredient(ModItems.PLATE_ALUMINUM.get(), 2)
                .save(writer, "plate_cast_aluminium_from_plates");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.PLATE_CAST_DURA_STEEL.get(), 1), 100, 200)
                .addIngredient(ModItems.PLATE_DURA_STEEL.get(), 2)
                .save(writer, "plate_cast_dura_steel_from_plates");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.PLATE_CAST_DESH.get(), 1), 100, 200)
                .addIngredient(ModItems.PLATE_DESH.get(), 2)
                .save(writer, "plate_cast_desh_from_plates");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.PLATE_CAST_SCHRABIDIUM.get(), 1), 120, 300)
                .addIngredient(ModItems.PLATE_SCHRABIDIUM.get(), 2)
                .save(writer, "plate_cast_schrabidium_from_plates");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.PLATE_CAST_SATURNITE.get(), 1), 80, 150)
                .addIngredient(ModItems.PLATE_SATURNITE.get(), 2)
                .save(writer, "plate_cast_saturnite_from_plates");
    }

    private static void registerPlateRecipes(Consumer<FinishedRecipe> writer) {

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_IRON.get(), 2), 60, 100)
                .addIngredient(Items.IRON_INGOT, 3)
                .withBlueprintPool("plates")
                .save(writer, "plate_iron_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_GOLD.get(), 2), 60, 100)
                .addIngredient(Items.GOLD_INGOT, 3)
                .withBlueprintPool("plates")
                .save(writer, "plate_gold_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_STEEL.get(), 2), 60, 100)
                .addIngredient(ModItems.getIngot(ModIngots.STEEL).get(), 3)
                .withBlueprintPool("plates")
                .save(writer, "plate_steel_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_SATURNITE.get(), 2), 60, 100)
                .addIngredient(ModItems.getIngot(ModIngots.SATURNITE).get(), 3)
                .withBlueprintPool("plates")
                .save(writer, "plate_saturnite_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_SCHRABIDIUM.get(), 2), 60, 100)
                .addIngredient(ModItems.getIngot(ModIngots.SCHRABIDIUM).get(), 3)
                .withBlueprintPool("plates")
                .save(writer, "plate_schrabidium_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_TITANIUM.get(), 2), 60, 100)
                .addIngredient(ModItems.getIngot(ModIngots.TITANIUM).get(), 3)
                .withBlueprintPool("plates")
                .save(writer, "plate_titanium_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_GUNMETAL.get(), 2), 60, 100)
                .addIngredient(ModItems.getIngot(ModIngots.GUNMETAL).get(), 3)
                .withBlueprintPool("plates")
                .save(writer, "plate_gunmetal_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_GUNSTEEL.get(), 2), 60, 100)
                .addIngredient(ModItems.getIngot(ModIngots.GUNSTEEL).get(), 3)
                .withBlueprintPool("plates")
                .save(writer, "plate_gunsteel_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_LEAD.get(), 2), 60, 100)
                .addIngredient(ModItems.getIngot(ModIngots.LEAD).get(), 3)
                .withBlueprintPool("plates")
                .save(writer, "plate_lead_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_COPPER.get(), 2), 60, 100)
                .addIngredient(Items.COPPER_INGOT, 3)
                .withBlueprintPool("plates")
                .save(writer, "plate_copper_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_ADVANCED_ALLOY.get(), 2), 60, 100)
                .addIngredient(ModItems.getIngot(ModIngots.ADVANCED_ALLOY).get(), 3)
                .withBlueprintPool("plates")
                .save(writer, "plate_advanced_alloy_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_ALUMINUM.get(), 2), 60, 100)
                .addIngredient(ModItems.getIngot(ModIngots.ALUMINUM).get(), 3)
                .withBlueprintPool("plates")
                .save(writer, "plate_aluminum_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_CAST_BISMUTH.get()), 60, 100)
                .addIngredient(ModItems.getIngot(ModIngots.BISMUTH).get(), 2)
                .withBlueprintPool("plates")
                .save(writer, "plate_bismuth_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.PLATE_BISMUTH.get()), 200, 100)
                .addIngredient(ModItems.NUGGET_BISMUTH.get(), 2)
                .addIngredient(ModItems.BILLET_U238.get(), 2)
                .addIngredient(ModItems.getPowder(ModIngots.NIOBIUM).get(), 1)
                .save(writer, "armor/bismuth_plate_composite");

        AssemblerRecipeBuilder.assemblerRecipe(
                    new ItemStack(ModItems.PLATE_COMBINE_STEEL.get(), 2), 80, 150)
                .addIngredient(ModItems.getIngot(ModIngots.COMBINE_STEEL).get(), 3)
                .withBlueprintPool("plates")
                .save(writer, "plate_combine_steel_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_DURA_STEEL.get(), 2), 80, 150)
                .addIngredient(ModItems.getIngot(ModIngots.DURA_STEEL).get(), 3)
                .withBlueprintPool("plates")
                .save(writer, "plate_dura_steel_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_DALEKANIUM.get(), 2), 100, 200)
                .addIngredient(ModItems.getIngot(ModIngots.DIGAMMA).get(), 3)
                .withBlueprintPool("plates")
                .save(writer, "plate_dalekanium_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_DESH.get(), 2), 100, 200)
                .addIngredient(ModItems.getIngot(ModIngots.DESH).get(), 3)
                .withBlueprintPool("plates")
                .save(writer, "plate_desh_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_DINEUTRONIUM.get(), 1), 200, 500)
                .addIngredient(ModItems.getIngot(ModIngots.DINEUTRONIUM).get(), 2)
                .withBlueprintPool("plates")
                .save(writer, "plate_dineutronium_from_ingots");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.PLATE_EUPHEMIUM.get(), 2), 120, 250)
                .addIngredient(ModItems.getIngot(ModIngots.EUPHEMIUM).get(), 3)
                .withBlueprintPool("plates")
                .save(writer, "plate_euphemium_from_ingots");

    }

    /** Fixed ballistic-missile survival slice. Common structural plates use Forge tags with HBM fallbacks. */
    private static void registerMissileRecipes(Consumer<FinishedRecipe> writer) {
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.LAUNCH_PAD.get(), 1), 200, 100)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(), 6)
                .addIngredient(Ingredient.of(ModBlocks.CONCRETE.get(),
                                             Blocks.WHITE_CONCRETE), 64)
                .addIngredient(Ingredient.of(
                        ModItems.getIngot(ModIngots.POLYMER).get(),
                        ModItems.getIngot(ModIngots.BAKELITE).get(),
                        ModItems.PLATE_IRON.get()), 16)
                .addIngredient(Ingredient.of(ModBlocks.DECO_STEEL_SCAFFOLD.get()), 24)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 2)
                .save(writer, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "assembler/launch_pad"));

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.WARHEAD_GENERIC_MEDIUM.get(), 1), 200, 100)
                .addIngredient(forgePlate("titanium"), 8)
                .addIngredient(ModItems.BALL_TNT.get(), 4)
                .addIngredient(ModItems.ANALOG_CIRCUIT.get(), 1)
                .save(writer, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "assembler/warhead_generic_medium"));

        // Tier 0 — micro / ABM
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_TEST.get(), 1), 60, 100)
                .addIngredient(forgePlate("steel"), 2)
                .addIngredient(Items.IRON_INGOT, 4)
                .addIngredient(Items.REDSTONE, 2)
                .addIngredient(Items.GUNPOWDER, 4)
                .save(writer, "missile_test");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_ABM.get(), 1), 60, 100)
                .addIngredient(forgePlate("steel"), 3)
                .addIngredient(Items.IRON_INGOT, 4)
                .addIngredient(Items.REDSTONE, 4)
                .addIngredient(Items.GUNPOWDER, 2)
                .save(writer, "missile_abm");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_ANTI_BALLISTIC.get(), 1), 60, 100)
                .addIngredient(forgePlate("steel"), 3)
                .addIngredient(Items.IRON_INGOT, 4)
                .addIngredient(Items.REDSTONE, 4)
                .addIngredient(Items.GUNPOWDER, 2)
                .save(writer, "missile_anti_ballistic");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_MICRO.get(), 1), 60, 100)
                .addIngredient(forgePlate("steel"), 2)
                .addIngredient(ModItems.BILLET_PLUTONIUM.get(), 1)
                .addIngredient(Items.IRON_INGOT, 2)
                .addIngredient(Items.GUNPOWDER, 4)
                .save(writer, "missile_micro");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_SCHRABIDIUM.get(), 1), 60, 100)
                .addIngredient(ModItems.PLATE_SCHRABIDIUM.get(), 2)
                .addIngredient(forgePlate("steel"), 2)
                .addIngredient(Items.REDSTONE, 4)
                .addIngredient(Items.GUNPOWDER, 4)
                .save(writer, "missile_schrabidium");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_BHOLE.get(), 1), 60, 100)
                .addIngredient(forgePlate("steel"), 4)
                .addIngredient(Items.OBSIDIAN, 4)
                .addIngredient(Items.IRON_INGOT, 4)
                .addIngredient(Items.ENDER_PEARL, 2)
                .save(writer, "missile_bhole");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_TAINT.get(), 1), 60, 100)
                .addIngredient(forgePlate("steel"), 2)
                .addIngredient(Items.ROTTEN_FLESH, 8)
                .addIngredient(Items.GUNPOWDER, 4)
                .addIngredient(Items.REDSTONE, 2)
                .save(writer, "missile_taint");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_EMP.get(), 1), 60, 100)
                .addIngredient(forgePlate("copper"), 4)
                .addIngredient(forgePlate("steel"), 2)
                .addIngredient(Items.REDSTONE, 8)
                .addIngredient(ModItems.CAPACITOR.get(), 2)
                .save(writer, "missile_emp");

        // Tier 1 — V2 / stealth
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_GENERIC.get(), 1), 80, 150)
                .addIngredient(forgePlate("steel"), 4)
                .addIngredient(Items.GUNPOWDER, 8)
                .addIngredient(ModItems.MOTOR.get(), 1)
                .addIngredient(Items.IRON_INGOT, 4)
                .save(writer, "missile_generic");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_INCENDIARY.get(), 1), 80, 150)
                .addIngredient(forgePlate("steel"), 4)
                .addIngredient(Items.BLAZE_POWDER, 4)
                .addIngredient(Items.GUNPOWDER, 6)
                .addIngredient(Items.FIRE_CHARGE, 4)
                .save(writer, "missile_incendiary");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_CLUSTER.get(), 1), 80, 150)
                .addIngredient(forgePlate("steel"), 4)
                .addIngredient(ModItems.GRENADE.get(), 2)
                .addIngredient(Items.GUNPOWDER, 4)
                .addIngredient(Items.IRON_INGOT, 2)
                .save(writer, "missile_cluster");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_BUSTER.get(), 1), 80, 150)
                .addIngredient(forgePlate("steel"), 6)
                .addIngredient(Items.IRON_BLOCK, 2)
                .addIngredient(Items.GUNPOWDER, 8)
                .addIngredient(ModItems.MOTOR.get(), 1)
                .save(writer, "missile_buster");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_DECOY.get(), 1), 80, 150)
                .addIngredient(forgePlate("aluminum"), 4)
                .addIngredient(forgePlate("steel"), 2)
                .addIngredient(Items.REDSTONE, 4)
                .addIngredient(Items.PAPER, 4)
                .save(writer, "missile_decoy");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_STEALTH.get(), 1), 80, 150)
                .addIngredient(ModItems.PLATE_ADVANCED_ALLOY.get(), 2)
                .addIngredient(forgePlate("steel"), 4)
                .addIngredient(Items.COAL, 8)
                .addIngredient(Items.GUNPOWDER, 4)
                .save(writer, "missile_stealth");

        // Tier 2 — strong (missile_strong собирается в дуговой сварке из warhead/fuel_tank/thruster)

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_INCENDIARY_STRONG.get(), 1), 100, 200)
                .addIngredient(forgePlate("steel"), 4)
                .addIngredient(forgePlate("titanium"), 2)
                .addIngredient(Items.BLAZE_POWDER, 8)
                .addIngredient(Items.GUNPOWDER, 8)
                .save(writer, "missile_incendiary_strong");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_CLUSTER_STRONG.get(), 1), 100, 200)
                .addIngredient(forgePlate("steel"), 4)
                .addIngredient(forgePlate("titanium"), 2)
                .addIngredient(ModItems.GRENADEHE.get(), 2)
                .addIngredient(Items.GUNPOWDER, 6)
                .save(writer, "missile_cluster_strong");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_BUSTER_STRONG.get(), 1), 100, 200)
                .addIngredient(forgePlate("titanium"), 6)
                .addIngredient(forgePlate("steel"), 4)
                .addIngredient(Items.IRON_BLOCK, 4)
                .addIngredient(Items.GUNPOWDER, 12)
                .save(writer, "missile_buster_strong");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_EMP_STRONG.get(), 1), 100, 200)
                .addIngredient(forgePlate("titanium"), 4)
                .addIngredient(forgePlate("copper"), 4)
                .addIngredient(Items.REDSTONE, 16)
                .addIngredient(ModItems.CAPACITOR.get(), 4)
                .save(writer, "missile_emp_strong");

        // Tier 3 — huge / shuttle
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_BURST.get(), 1), 120, 250)
                .addIngredient(forgePlate("steel"), 8)
                .addIngredient(ModItems.PLATE_DESH.get(), 2)
                .addIngredient(ModItems.BALL_TNT.get(), 2)
                .addIngredient(ModItems.MOTOR.get(), 2)
                .save(writer, "missile_burst");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_INFERNO.get(), 1), 120, 250)
                .addIngredient(forgePlate("steel"), 6)
                .addIngredient(ModItems.PLATE_DESH.get(), 2)
                .addIngredient(Items.BLAZE_POWDER, 16)
                .addIngredient(Items.GUNPOWDER, 8)
                .save(writer, "missile_inferno");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_RAIN.get(), 1), 120, 250)
                .addIngredient(forgePlate("steel"), 6)
                .addIngredient(ModItems.PLATE_DESH.get(), 2)
                .addIngredient(ModItems.GRENADE.get(), 4)
                .addIngredient(Items.GUNPOWDER, 8)
                .save(writer, "missile_rain");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_DRILL.get(), 1), 120, 250)
                .addIngredient(forgePlate("titanium"), 8)
                .addIngredient(forgePlate("steel"), 4)
                .addIngredient(ModItems.DRILL_TITANIUM.get(), 1)
                .addIngredient(Items.GUNPOWDER, 8)
                .save(writer, "missile_drill");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_SHUTTLE.get(), 1), 120, 250)
                .addIngredient(forgePlate("aluminum"), 8)
                .addIngredient(forgePlate("titanium"), 4)
                .addIngredient(ModItems.MOTOR.get(), 2)
                .addIngredient(ModItems.ANALOG_CIRCUIT.get(), 2)
                .save(writer, "missile_shuttle");

        // Tier 4 — atlas / doomsday
        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_NUCLEAR.get(), 1), 160, 300)
                .addIngredient(forgePlate("steel"), 8)
                .addIngredient(ModItems.BILLET_PLUTONIUM.get(), 2)
                .addIngredient(ModItems.BALL_TNT.get(), 4)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 1)
                .save(writer, "missile_nuclear");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_NUCLEAR_CLUSTER.get(), 1), 160, 300)
                .addIngredient(forgePlate("steel"), 6)
                .addIngredient(ModItems.BILLET_PLUTONIUM.get(), 2)
                .addIngredient(ModItems.GRENADE_NUC.get(), 1)
                .addIngredient(Items.GUNPOWDER, 8)
                .save(writer, "missile_nuclear_cluster");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_VOLCANO.get(), 1), 160, 300)
                .addIngredient(forgePlate("steel"), 8)
                .addIngredient(forgePlate("titanium"), 4)
                .addIngredient(Items.MAGMA_BLOCK, 4)
                .addIngredient(ModItems.BALL_TNT.get(), 4)
                .save(writer, "missile_volcano");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_DOOMSDAY.get(), 1), 160, 300)
                .addIngredient(ModItems.BILLET_PLUTONIUM.get(), 4)
                .addIngredient(ModItems.PLATE_SCHRABIDIUM.get(), 4)
                .addIngredient(ModItems.BALL_TNT.get(), 8)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(), 2)
                .save(writer, "missile_doomsday");

        AssemblerRecipeBuilder.assemblerRecipe(
                        new ItemStack(ModItems.MISSILE_DOOMSDAY_RUSTED.get(), 1), 160, 300)
                .addIngredient(forgePlate("steel"), 8)
                .addIngredient(ModItems.BILLET_PLUTONIUM.get(), 2)
                .addIngredient(Items.IRON_NUGGET, 16)
                .addIngredient(ModItems.BALL_TNT.get(), 2)
                .save(writer, "missile_doomsday_rusted");
    }
}
//?}
