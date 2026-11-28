package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineChemicalFactoryBlock;
import com.hbm_m.blockentity.machines.MachineChemicalFactoryBlockEntity;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluids;

/** All four independent lanes must resume real saved work in the second JVM. */
final class ChemicalFactoryRestartFixture {
    private static final BlockPos POS = new BlockPos(-456, 200, 8);
    private static final String[] RECIPES = {"chem_polymer", "bomb_crude_oil_fractionation", "bomb_light_oil_reforming", "processing_solvent"};
    private static ResourceLocation id(int lane) { return ResourceLocation.fromNamespaceAndPath("hbm_m", "chemplant/" + RECIPES[lane]); }
    private static long expectedEnergy(ServerLevel level) {
        long spent = 0;
        for (int lane = 0; lane < 4; lane++) spent += ((ChemicalPlantRecipe) level.getRecipeManager().byKey(id(lane)).orElseThrow()).getPowerConsumption() * 6L;
        return 500_000 - spent;
    }
    static void prepare(ServerLevel level) {
        level.getChunkAt(POS);
        level.setBlockAndUpdate(POS, ModBlocks.CHEMICAL_FACTORY.get().defaultBlockState().setValue(MachineChemicalFactoryBlock.FACING, Direction.WEST));
        var be = (MachineChemicalFactoryBlockEntity) level.getBlockEntity(POS);
        for (int lane = 0; lane < 4; lane++) {
            var recipe = (ChemicalPlantRecipe) level.getRecipeManager().byKey(id(lane)).orElseThrow();
            if (!be.setSelectedRecipe(lane, id(lane))) throw new AssertionError("Restart fixture cannot select factory lane");
            for (int input = 0; input < recipe.getItemInputs().size(); input++) {
                var ingredient = recipe.getItemInputs().get(input);
                be.getInventory().setStackInSlot(MachineChemicalFactoryBlockEntity.inputStart(lane) + input,
                        ingredient.ingredient().getItems()[0].copyWithCount(ingredient.count()));
            }
            for (int input = 0; input < recipe.getFluidInputs().size(); input++) {
                var fluid = recipe.getFluidInputs().get(input);
                be.getInputTanks()[lane * 3 + input].fillMb(BuiltInRegistries.FLUID.get(fluid.fluidId()), fluid.amount());
            }
        }
        be.setEnergyStored(500_000); be.getCoolingWater().fillMb(Fluids.WATER, 4000);
        for (int i = 0; i < 3; i++) MachineChemicalFactoryBlockEntity.tick(level, POS, be.getBlockState(), be);
        if (be.getEnergyStored() != expectedEnergy(level)) throw new AssertionError("Factory restart setup did not pay exact operating energy");
        for (int lane = 0; lane < 4; lane++) if (be.getModule(lane).getProgressInt() != 6)
            throw new AssertionError("Factory restart setup did not run all four lanes");
        be.setChanged();
    }
    static void recover(ServerLevel level) {
        level.getChunkAt(POS);
        if (!(level.getBlockEntity(POS) instanceof MachineChemicalFactoryBlockEntity be)
                || be.getBlockState().getValue(MachineChemicalFactoryBlock.FACING) != Direction.WEST
                || be.getEnergyStored() != expectedEnergy(level) || be.getCoolingWater().getFill() != 2800 || be.getSpentSteam().getFill() != 1200
                || !level.getBlockState(POS.above(2)).is(ModBlocks.UNIVERSAL_MACHINE_PART.get()))
            throw new AssertionError("Factory lost its real operating state across restart");
        for (int lane = 0; lane < 4; lane++) if (!id(lane).equals(be.getSelectedRecipeId(lane)) || be.getModule(lane).getProgressInt() != 6)
            throw new AssertionError("Factory lane selection/progress leaked or was lost across restart");
        MachineChemicalFactoryBlockEntity.tick(level, POS, be.getBlockState(), be);
        for (int lane = 0; lane < 4; lane++) if (be.getModule(lane).getProgressInt() != 8 || !be.getModule(lane).getDidProcess())
            throw new AssertionError("Factory lane did not resume work after restart");
        if (be.getCoolingWater().getFill() != 2400 || be.getSpentSteam().getFill() != 1600)
            throw new AssertionError("Factory resumed without paying coolant");
        MainRegistry.LOGGER.info("HBM_FACTORY_RESTART_PASS lanes=4 progress=true coolant=true energy=true orientation=true resumed=true");
    }
}
