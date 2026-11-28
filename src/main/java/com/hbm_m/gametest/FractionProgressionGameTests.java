package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.MachineFractionTowerBlockEntity;
import com.hbm_m.blockentity.machines.MachinePurexBlockEntity;
import com.hbm_m.blockentity.machines.MachineRefineryBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.PWRFuelDefinition;
import com.hbm_m.item.industrial.PWRFuelItem;
import com.hbm_m.item.industrial.PWRFuels;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.PurexRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Reachable petroleum feedstock must actually supply PUREX, not just satisfy a registry graph. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class FractionProgressionGameTests {
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("hbm_m", path); }
    private static int transfer(GameTestHelper h, IFluidHandler from, IFluidHandler to, net.minecraft.world.level.material.Fluid fluid, int amount) {
        var offered = from.drain(new FluidStack(fluid, amount), IFluidHandler.FluidAction.SIMULATE);
        int accepted = to.fill(offered, IFluidHandler.FluidAction.SIMULATE);
        h.assertTrue(offered.getAmount() == amount && offered.getFluid() == fluid && accepted == amount,
                "A real fluid capability cannot carry the complete solvent batch: expected=" + amount + "@" + fluid
                        + ", simulated=" + offered.getAmount() + "@" + offered.getFluid() + ", accepted=" + accepted);
        var drained = from.drain(new FluidStack(fluid, accepted), IFluidHandler.FluidAction.EXECUTE);
        int inserted = to.fill(drained, IFluidHandler.FluidAction.EXECUTE);
        h.assertTrue(drained.getAmount() == accepted && drained.getFluid() == fluid && inserted == accepted,
                "Fluid transfer lost material: expected=" + accepted + "@" + fluid + ", drained=" + drained.getAmount()
                        + "@" + drained.getFluid() + ", inserted=" + inserted);
        return accepted;
    }

    @GameTest(template = "pwr_vessel", batch = "fraction_progression")
    public static void chemicalPlantFinalOutputBatchRetainsItsFluidInBothForgeDrainOverloads(GameTestHelper h) {
        var pos = new BlockPos(3, 1, 3); h.setBlock(pos, ModBlocks.CHEMICAL_PLANT.get());
        var plant = (MachineChemicalPlantBlockEntity) h.getBlockEntity(pos);
        plant.setSelectedRecipe(id("chemplant/bomb_crude_oil_fractionation"));
        var output = plant.getOutputTanks()[0];
        var cap = plant.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        for (boolean typed : new boolean[]{true, false}) {
            h.assertTrue(output.fillMb(ModFluids.LIGHTOIL.getSource(), 900) == 900, "Final-output extraction fixture rejected its configured product");
            var before = plant.saveWithoutMetadata();
            var simulated = typed ? cap.drain(new FluidStack(ModFluids.LIGHTOIL.getSource(), 900), IFluidHandler.FluidAction.SIMULATE)
                    : cap.drain(900, IFluidHandler.FluidAction.SIMULATE);
            h.assertTrue(simulated.getAmount() == 900 && simulated.getFluid() == ModFluids.LIGHTOIL.getSource()
                    && before.equals(plant.saveWithoutMetadata()), "Full-output drain simulation changed state or lost substance identity");
            var drained = typed ? cap.drain(new FluidStack(ModFluids.LIGHTOIL.getSource(), 900), IFluidHandler.FluidAction.EXECUTE)
                    : cap.drain(900, IFluidHandler.FluidAction.EXECUTE);
            h.assertTrue(drained.getAmount() == 900 && drained.getFluid() == ModFluids.LIGHTOIL.getSource() && output.getFill() == 0,
                    "The final chemical output batch disappeared instead of leaving through Forge: typed=" + typed + ", result="
                            + drained.getAmount() + "@" + drained.getFluid() + ", retained=" + output.getFill());
        }
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "fraction_progression")
    public static void constructionKeepsLegacyWeldedPlateShapeWithAnExplicitAvailableGrateSubstitute(GameTestHelper h) {
        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
        // Original CraftingManager.java:297 is H/G/H. Steel grate is unported;
        // the existing steel scaffold costs7/8ingot instead of3/8, never less.
        grid.setItem(0, new ItemStack(ModItems.PLATE_WELDED_STEEL.get()));
        grid.setItem(3, new ItemStack(ModBlocks.DECO_STEEL_SCAFFOLD.get()));
        grid.setItem(6, new ItemStack(ModItems.PLATE_WELDED_STEEL.get()));
        var recipe = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow();
        h.assertTrue(recipe.getId().equals(id("fraction/construction"))
                && ItemStack.matches(recipe.assemble(grid, h.getLevel().registryAccess()), new ItemStack(ModItems.FRACTION_TOWER.get())),
                "Survival fraction tower cannot be crafted from the original welded-plate bill");
        h.succeed();
    }

    @GameTest(template = "pwr_facility", batch = "fraction_progression", timeoutTicks = 400)
    public static void reachableCrudeMakesLightOilThenBothFractionsAndActuallyRunsPurex(GameTestHelper h) {
        var refineryPos = new BlockPos(3, 1, 3);
        h.setBlock(refineryPos, ModBlocks.REFINERY.get());
        var refinery = (MachineRefineryBlockEntity) h.getBlockEntity(refineryPos);
        // Finite, survival-obtainable crude is the only seeded petroleum source.
        // No kerosene, diesel, light oil, reactor heat or generated FE is primed.
        // Preserve the existing modern cold OIL_BASE compatibility behavior:
        // CRUDE_OIL is another published ID for that feed, not a new global
        // fluid equivalence or a claim that legacy hot-oil heating is ported.
        var refineryFluids = refinery.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(refineryFluids.fill(new FluidStack(ModFluids.CRUDE_OIL.getSource(), 6000),
                IFluidHandler.FluidAction.EXECUTE) == 6000, "Real refinery Forge capability rejected published reachable crude oil");
        var energy = refinery.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for (int tick = 0; tick < 60; tick++) {
            h.assertTrue(energy.receiveEnergy(5, false) == 5, "Refinery rejected its existing5HE processing cost");
            MachineRefineryBlockEntity.tick(h.getLevel(), refinery.getBlockPos(), refinery.getBlockState(), refinery);
        }
        h.assertTrue(refinery.getEnergyStored() == 0 && refinery.getTank(MachineRefineryBlockEntity.TANK_INPUT).getFill() == 0
                && refinery.getTank(MachineRefineryBlockEntity.TANK_HEAVY).getFill() == 3000
                && refinery.getTank(MachineRefineryBlockEntity.TANK_NAPHTHA).getFill() == 1500
                && refinery.getTank(MachineRefineryBlockEntity.TANK_LIGHT).getFill() == 900
                && refinery.getTank(MachineRefineryBlockEntity.TANK_PETROLEUM).getFill() == 600
                && ItemStack.matches(refinery.getInventory().getStackInSlot(MachineRefineryBlockEntity.SLOT_SULFUR_OUT), new ItemStack(ModItems.SULFUR.get(), 6))
                && refinery.getSulfurProgress() == 0,
                "Real60paidrefinery batches lost the50/25/15/10fluid fractions, sulfur cycle or energy accounting");
        finishFractionAndRecovery(h, refineryFluids, () -> h.assertTrue(
                refinery.getTank(MachineRefineryBlockEntity.TANK_LIGHT).getFill() == 0
                && refinery.getTank(MachineRefineryBlockEntity.TANK_HEAVY).getFill() == 3000
                && refinery.getTank(MachineRefineryBlockEntity.TANK_NAPHTHA).getFill() == 1500
                && refinery.getTank(MachineRefineryBlockEntity.TANK_PETROLEUM).getFill() == 600,
                "Coupled refinery/fraction/PUREX loop lost upstream coproducts"));
    }

    @GameTest(template = "pwr_facility", batch = "fraction_progression", timeoutTicks = 400)
    public static void existingChemicalCrudeFallbackAlsoSuppliesRealFractionAndPurexMachines(GameTestHelper h) {
        var plantPos = new BlockPos(3, 1, 3); h.setBlock(plantPos, ModBlocks.CHEMICAL_PLANT.get());
        var plant = (MachineChemicalPlantBlockEntity) h.getBlockEntity(plantPos);
        var upstream = (ChemicalPlantRecipe) h.getLevel().getRecipeManager().byKey(id("chemplant/bomb_crude_oil_fractionation")).orElseThrow();
        plant.setSelectedRecipe(upstream.getId());
        h.assertTrue(plant.getInputTanks()[0].fillMb(ModFluids.CRUDE_OIL.getSource(), 6000) == 6000,
                "Working chemical plant refused reachable crude oil");
        var energy = plant.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for (int tick = 0; tick < upstream.getDuration() * 6; tick++) {
            h.assertTrue(energy.receiveEnergy(upstream.getPowerConsumption(), false) == upstream.getPowerConsumption(),
                    "Chemical fallback refused paid FE");
            MachineChemicalPlantBlockEntity.tick(h.getLevel(), plant.getBlockPos(), plant.getBlockState(), plant);
        }
        h.assertTrue(plant.getEnergyStored() == 0 && plant.getInputTanks()[0].getFill() == 0
                && plant.getOutputTanks()[0].getFill() == 900 && plant.getOutputTanks()[1].getFill() == 600
                && plant.getOutputTanks()[2].getFill() == 1500, "Actual chemical fallback lost its3coproducts");
        finishFractionAndRecovery(h, plant.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new),
                () -> h.assertTrue(plant.getOutputTanks()[0].getFill() == 0 && plant.getOutputTanks()[1].getFill() == 600
                        && plant.getOutputTanks()[2].getFill() == 1500, "Coupled chemical/fraction/PUREX loop lost upstream coproducts"));
    }

    private static void finishFractionAndRecovery(GameTestHelper h, IFluidHandler source, Runnable assertSourceCoproducts) {
        var towerPos = new BlockPos(9, 1, 3); var purexPos = new BlockPos(15, 1, 3);
        h.setBlock(towerPos, ModBlocks.FRACTION_TOWER.get());
        var tower = (MachineFractionTowerBlockEntity) h.getBlockEntity(towerPos);
        h.assertTrue(tower.setSelectedFluid(ModFluids.LIGHTOIL.getSource()), "Fraction tower refused original light-oil recipe");
        var fractions = tower.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        transfer(h, source, fractions, ModFluids.LIGHTOIL.getSource(), 900);
        for (int tick = 0; tick < 90; tick++)
            MachineFractionTowerBlockEntity.tick(h.getLevel(), tower.getBlockPos(), tower.getBlockState(), tower);
        h.assertTrue(tower.getInputTanks()[0].getFill() == 0 && tower.getOutputTanks()[0].getFill() == 360
                && tower.getOutputTanks()[1].getFill() == 540 && tower.getEnergyStored() == 0
                && tower.getOutputTanks()[0].getStoredFluid() == ModFluids.DIESEL.getSource()
                && tower.getOutputTanks()[1].getStoredFluid() == ModFluids.KEROSENE.getSource(),
                "Passive legacy fractionation lost the40/60coproduct split or charged invented energy");

        h.setBlock(purexPos, ModBlocks.MACHINE_PUREX.get());
        var purex = (MachinePurexBlockEntity) h.getBlockEntity(purexPos);
        var recovery = (PurexRecipe) h.getLevel().getRecipeManager().byKey(id("purex/pwr_meu")).orElseThrow();
        h.assertTrue(purex.setSelectedRecipeId(recovery.getId()), "PUREX rejected MEU recovery");
        purex.getInventory().setStackInSlot(MachinePurexBlockEntity.INPUT_START, PWRFuels.stack(PWRFuelDefinition.MEU, PWRFuelItem.State.DEPLETED, 1));
        var purexFluids = purex.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        transfer(h, fractions, purexFluids, ModFluids.KEROSENE.getSource(), 500);
        h.assertTrue(purexFluids.fill(new FluidStack(ModFluids.NITRIC_ACID.getSource(), 250), IFluidHandler.FluidAction.EXECUTE) == 250,
                "PUREX refused its second survival-obtainable solvent");
        var power = purex.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for (int tick = 0; tick < 100; tick++) {
            h.assertTrue(power.receiveEnergy(2500, false) == 2500, "PUREX refused paid processing energy");
            MachinePurexBlockEntity.tick(h.getLevel(), purex.getBlockPos(), purex.getBlockState(), purex);
        }
        h.assertTrue(purex.getEnergyStored() == 0 && purex.getInventory().getStackInSlot(MachinePurexBlockEntity.INPUT_START).isEmpty()
                && purex.getInputTanks()[0].getFill() == 0 && purex.getInputTanks()[1].getFill() == 0
                && tower.getOutputTanks()[0].getFill() == 360 && tower.getOutputTanks()[1].getFill() == 40,
                "Coupled fraction/PUREX loop lost materials or left a missing solvent edge");
        assertSourceCoproducts.run();
        for (int output = 0; output < recovery.getItemOutputs().size(); output++)
            h.assertTrue(ItemStack.matches(purex.getInventory().getStackInSlot(MachinePurexBlockEntity.OUTPUT_START + output),
                    recovery.getItemOutputs().get(output)), "Survival-produced kerosene failed actual isotope recovery");
        h.succeed();
    }
}

