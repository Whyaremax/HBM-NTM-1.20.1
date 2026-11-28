package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineArcFurnaceBlockEntity;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.MachineCrucibleBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class MachineRepairGameTests {
    @GameTest(template = "empty", batch = "chemical_bridges", timeoutTicks = 2000)
    public static void restoredChemicalStepsActuallyProcess(GameTestHelper helper) {
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.CHEMICAL_PLANT.get());
        var plant = (MachineChemicalPlantBlockEntity) helper.getBlockEntity(pos);
        plant.getInventory().setStackInSlot(0, new ItemStack(ModItems.CREATIVE_BATTERY.get()));
        // Exercise real matching, tank selection, ticking, output and consumption,
        // not just the presence of recipe JSONs. One plant, distinct consecutive jobs.
        long tick = 1;
        for (String name : java.util.List.of("bomb_crude_oil_fractionation", "processing_solvent",
                "processing_chlorocalcite_solution", "processing_chlorocalcite_mix",
                "processing_chlorocalcite_fractionation", "chem_cccentrifuge",
                "processing_calcium_chloride_electrolysis", "processing_phosgene",
                "processing_radiosolvent", "processing_naphtha_reforming", "processing_reformate_fractionation")) {
            var recipe = (ChemicalPlantRecipe) helper.getLevel().getRecipeManager()
                    .byKey(ResourceLocation.fromNamespaceAndPath("hbm_m", "chemplant/" + name)).orElseThrow();
            helper.runAfterDelay(tick, () -> {
                for (var tank : plant.getInputTanks()) tank.setFluid(Fluids.EMPTY, 0);
                for (var tank : plant.getOutputTanks()) tank.setFluid(Fluids.EMPTY, 0);
                for (int slot = 4; slot <= 9; slot++) plant.getInventory().setStackInSlot(slot, ItemStack.EMPTY);
                // Use the same explicit selection as the GUI: several petroleum
                // recipes accept subsets of these inputs, so auto-mode is ambiguous.
                plant.setSelectedRecipe(recipe.getId());
                for (int i = 0; i < recipe.getItemInputs().size(); i++) {
                    var input = recipe.getItemInputs().get(i);
                    helper.assertTrue(input.ingredient().getItems().length > 0, "Empty ingredient: " + name);
                    plant.getInventory().setStackInSlot(4 + i, input.ingredient().getItems()[0].copyWithCount(input.count()));
                }
                for (int i = 0; i < recipe.getFluidInputs().size(); i++) {
                    var input = recipe.getFluidInputs().get(i);
                    plant.getInputTanks()[i].fillMb(BuiltInRegistries.FLUID.get(input.fluidId()), input.amount());
                }
            });
            tick += recipe.getDuration() + 10;
            helper.runAfterDelay(tick, () -> {
                for (int i = 0; i < recipe.getFluidOutputs().size(); i++) {
                    var output = recipe.getFluidOutputs().get(i);
                    helper.assertTrue(plant.getOutputTanks()[i].getStoredFluid() == output.getFluid()
                            && plant.getOutputTanks()[i].getFluidAmountMb() == output.getAmount(), "Wrong/missing output: " + name);
                }
                for (var tank : plant.getInputTanks()) helper.assertTrue(tank.isEmpty(), "Fluid not consumed: " + name);
                for (int slot = 4; slot <= 6; slot++) helper.assertTrue(plant.getInventory().getStackInSlot(slot).isEmpty(), "Item not consumed: " + name);
            });
            tick += 5;
        }
        helper.runAfterDelay(tick, helper::succeed);
    }

    @GameTest(template = "empty", batch = "machine_repairs", timeoutTicks = 200)
    public static void heavyWaterBatchActuallyFitsAndRuns(GameTestHelper helper) {
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.CHEMICAL_PLANT.get());
        var plant = (MachineChemicalPlantBlockEntity) helper.getBlockEntity(pos);
        plant.getInventory().setStackInSlot(0, new ItemStack(ModItems.CREATIVE_BATTERY.get()));
        plant.getInputTanks()[0].fillMb(Fluids.WATER, 20_000);
        helper.succeedWhen(() -> {
            helper.assertTrue(plant.getOutputTanks()[0].getStoredFluid() == ModFluids.HEAVYWATER.getSource()
                    && plant.getOutputTanks()[0].getFluidAmountMb() == 400, "Water batch failed to produce 400 mB heavy water");
            helper.assertTrue(plant.getInputTanks()[0].isEmpty(), "Heavy-water recipe did not consume its batch");
        });
    }

    @GameTest(template = "empty", batch = "machine_repairs")
    public static void allChemicalPlantBatchesFitPhysicalTanks(GameTestHelper helper) {
        for (var raw : helper.getLevel().getRecipeManager().getRecipes()) {
            if (!(raw instanceof ChemicalPlantRecipe recipe)) continue;
            helper.assertTrue(recipe.getFluidInputs().size() <= 3 && recipe.getFluidOutputs().size() <= 3,
                    "Too many tanks: " + recipe.getId());
            helper.assertTrue(recipe.getItemInputs().size() <= 3 && recipe.getItemOutputs().size() <= 3,
                    "Too many item slots: " + recipe.getId());
            for (var input : recipe.getItemInputs()) {
                helper.assertTrue(java.util.Arrays.stream(input.ingredient().getItems())
                        .anyMatch(stack -> !stack.isEmpty() && input.count() > 0 && input.count() <= stack.getMaxStackSize()),
                        "Empty ingredient or impossible item batch: " + recipe.getId());
            }
            for (var output : recipe.getItemOutputs()) helper.assertTrue(!output.isEmpty() && output.getCount() <= output.getMaxStackSize(),
                    "Impossible item output batch: " + recipe.getId());
            for (var input : recipe.getFluidInputs()) helper.assertTrue(input.amount() > 0 && input.amount() <= 24_000,
                    "Impossible input batch: " + recipe.getId());
            for (var output : recipe.getFluidOutputs()) helper.assertTrue(output.getAmount() > 0 && output.getAmount() <= 24_000,
                    "Impossible output batch: " + recipe.getId());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "machine_repairs")
    public static void crucibleAcceptsForgePowerWithoutSimulationOrReloadLoss(GameTestHelper helper) {
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.CRUCIBLE.get());
        var crucible = (MachineCrucibleBlockEntity) helper.getBlockEntity(pos);
        var cap = crucible.getCapability(ForgeCapabilities.ENERGY);
        var fe = cap.orElseThrow(() -> new AssertionError("Missing crucible FE input"));
        helper.assertTrue(fe.receiveEnergy(500, true) == 500 && crucible.heat == 0, "Simulation changed heat");
        helper.assertTrue(fe.receiveEnergy(500, false) == 500 && crucible.heat == 500, "FE did not heat crucible");
        helper.assertTrue(fe.extractEnergy(500, false) == 0 && !fe.canExtract(), "Crucible exports energy");
        var saved = crucible.saveWithFullMetadata();
        var restored = new MachineCrucibleBlockEntity(crucible.getBlockPos(), crucible.getBlockState());
        restored.load(saved);
        helper.assertTrue(restored.heat == 500, "Heat did not survive reload");
        crucible.invalidateCaps();
        helper.assertFalse(cap.isPresent(), "Removed crucible retained capability");
        crucible.reviveCaps();
        helper.assertTrue(crucible.getCapability(ForgeCapabilities.ENERGY).isPresent(), "Revived crucible lost FE capability");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crucible_fe_processing", timeoutTicks = 250)
    public static void forgeHeatedCrucibleActuallySmeltsOneItem(GameTestHelper helper) {
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.CRUCIBLE.get());
        var crucible = (MachineCrucibleBlockEntity) helper.getBlockEntity(pos);
        crucible.getModItemStackHandler().setStackInSlot(0, new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 2));
        var fe = crucible.getCapability(ForgeCapabilities.ENERGY).orElseThrow(() -> new AssertionError("Missing crucible FE input"));
        fe.receiveEnergy(500, false);
        fe.receiveEnergy(500, false);
        helper.runAfterDelay(210, () -> {
            helper.assertTrue(crucible.getModItemStackHandler().getStackInSlot(0).getCount() == 1,
                    "FE-powered crucible did not consume exactly one ingot");
            helper.assertTrue(!crucible.getMoltenPool().isEmpty(), "Crucible produced no molten metal");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "machine_repairs", timeoutTicks = 200)
    public static void arcFurnaceRequiresPowerAndHonorsBlockedOutput(GameTestHelper helper) {
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.ARC_FURNACE.get());
        var furnace = (MachineArcFurnaceBlockEntity) helper.getBlockEntity(pos);
        var legacy = furnace.saveWithFullMetadata();
        legacy.putLong("capacity", 0);
        furnace.load(legacy);
        helper.assertTrue(furnace.getMaxEnergyStored() == MachineArcFurnaceBlockEntity.ENERGY_CAPACITY,
                "Already-placed arc furnace retained its old zero capacity");
        furnace.getInventory().setStackInSlot(0, new ItemStack(ModItems.BEDROCK_ORE_RAD_BYPRODUCT_ACTINIDE.get()));
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(furnace.getInventory().getStackInSlot(1).isEmpty() && furnace.getProgressScaled(100) == 0,
                    "Arc furnace runs without power");
            var fe = furnace.getCapability(ForgeCapabilities.ENERGY).orElseThrow(() -> new AssertionError("Missing arc FE input"));
            for (int i = 0; i < 20; i++) fe.receiveEnergy(10_000, false);
            helper.assertTrue(furnace.getEnergyStored() == 200_000, "Arc buffer cannot accept a complete batch worth of FE");
            furnace.getInventory().setStackInSlot(1, new ItemStack(ModItems.BEDROCK_ORE_RAD_ARC_ACTINIDE.get(), 64));
        });
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(furnace.getEnergyStored() == 200_000 && furnace.getInventory().getStackInSlot(0).getCount() == 1,
                    "Blocked output consumed energy or input");
            furnace.getInventory().setStackInSlot(1, ItemStack.EMPTY);
        });
        helper.runAfterDelay(130, () -> {
            helper.assertTrue(furnace.getInventory().getStackInSlot(1).is(ModItems.BEDROCK_ORE_RAD_ARC_ACTINIDE.get())
                    && furnace.getInventory().getStackInSlot(1).getCount() == 2, "Powered arc furnace failed its recipe");
            helper.assertTrue(furnace.getInventory().getStackInSlot(0).isEmpty() && furnace.getEnergyStored() == 0,
                    "Arc furnace did not consume exactly one input and 200,000 HE");
            helper.succeed();
        });
    }
}
