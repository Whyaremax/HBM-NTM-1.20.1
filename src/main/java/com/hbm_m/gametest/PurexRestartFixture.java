package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachinePurexBlock;
import com.hbm_m.blockentity.machines.MachinePurexBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.industrial.PWRFuelDefinition;
import com.hbm_m.item.industrial.PWRFuelItem;
import com.hbm_m.item.industrial.PWRFuels;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Actual paid operation and explicit fluid recovery retained across two standalone JVMs. */
final class PurexRestartFixture {
    private static final BlockPos POS = new BlockPos(-608, 200, 8), PAUSED = POS.offset(-16, 0, 0);
    private static final ResourceLocation RECIPE = ResourceLocation.fromNamespaceAndPath("hbm_m", "purex/pwr_heu235");
    private static MachinePurexBlockEntity place(ServerLevel level, BlockPos pos) {
        level.getChunkAt(pos);
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos, ModBlocks.MACHINE_PUREX.get().defaultBlockState().setValue(MachinePurexBlock.FACING, Direction.WEST));
        var be = (MachinePurexBlockEntity) level.getBlockEntity(pos);
        if (!be.setSelectedRecipeId(RECIPE)) throw new AssertionError("PUREX restart cannot select its real recipe");
        return be;
    }
    static void prepare(ServerLevel level) {
        var be = place(level, POS);
        be.getInventory().setStackInSlot(MachinePurexBlockEntity.INPUT_START,
                PWRFuels.stack(PWRFuelDefinition.HEU235, PWRFuelItem.State.DEPLETED, 1));
        be.getInputTanks()[0].fillMb(ModFluids.KEROSENE.getSource(), 500);
        be.getInputTanks()[1].fillMb(ModFluids.NITRIC_ACID.getSource(), 250);
        be.setEnergyStored(500_000);
        for (int i = 0; i < 3; i++) MachinePurexBlockEntity.tick(level, POS, be.getBlockState(), be);
        if (be.getProgress() != 3 || be.getEnergyStored() != 492_500 || !be.isActive())
            throw new AssertionError("PUREX restart fixture did not pay exactly three operating ticks");
        var paused = place(level, PAUSED);
        paused.getInputTanks()[0].fillMb(ModFluids.KEROSENE.getSource(), 600);
        paused.getInputTanks()[1].fillMb(ModFluids.NITRIC_ACID.getSource(), 300);
        paused.setEnergyStored(123_456);
        if (!paused.setSelectedRecipeId(null) || !paused.isRecoveryPaused()) throw new AssertionError("PUREX restart cannot pause for recovery");
        be.setChanged(); paused.setChanged();
    }
    static void recover(ServerLevel level) {
        level.getChunkAt(POS); level.getChunkAt(PAUSED);
        if (!(level.getBlockEntity(POS) instanceof MachinePurexBlockEntity be)
                || !RECIPE.equals(be.getSelectedRecipeId()) || be.getProgress() != 3 || be.getEnergyStored() != 492_500
                || be.getInputTanks()[0].getFluidAmountMb() != 500 || be.getInputTanks()[1].getFluidAmountMb() != 250
                || be.getBlockState().getValue(MachinePurexBlock.FACING) != Direction.WEST
                || !level.getBlockState(POS.offset(2, 0, 0)).is(ModBlocks.UNIVERSAL_MACHINE_PART.get()))
            throw new AssertionError("PUREX lost paid work, solvents or real multiblock geometry across disk restart");
        for (int i = 0; i < 97; i++) MachinePurexBlockEntity.tick(level, POS, be.getBlockState(), be);
        var recipe = (com.hbm_m.recipe.PurexRecipe) level.getRecipeManager().byKey(RECIPE).orElseThrow();
        for (int i = 0; i < recipe.getItemOutputs().size(); i++)
            if (!ItemStack.matches(be.getInventory().getStackInSlot(MachinePurexBlockEntity.OUTPUT_START + i), recipe.getItemOutputs().get(i)))
                throw new AssertionError("Restarted PUREX lost an exact isotope coproduct");
        if (be.getEnergyStored() != 250_000 || !be.getInventory().getStackInSlot(MachinePurexBlockEntity.INPUT_START).isEmpty()
                || !be.getInputTanks()[0].isEmpty() || !be.getInputTanks()[1].isEmpty())
            throw new AssertionError("Restarted PUREX duplicated or failed to pay for processing");
        for (int i = 0; i < 10; i++) MachinePurexBlockEntity.tick(level, POS, be.getBlockState(), be);
        if (be.getEnergyStored() != 250_000 || be.getInventory().getStackInSlot(MachinePurexBlockEntity.OUTPUT_START).getCount() != 3)
            throw new AssertionError("Completed PUREX repeated its reaction without input");
        if (!(level.getBlockEntity(PAUSED) instanceof MachinePurexBlockEntity paused)
                || !paused.isRecoveryPaused() || paused.getSelectedRecipeId() != null || paused.getEnergyStored() != 123_456
                || paused.getInputTanks()[0].getFluidAmountMb() != 600 || paused.getInputTanks()[1].getFluidAmountMb() != 300)
            throw new AssertionError("PUREX lost its explicit paused recovery state");
        var port = paused.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        if (port.drain(new FluidStack(ModFluids.KEROSENE.getSource(), 600), IFluidHandler.FluidAction.EXECUTE).getAmount() != 600
                || port.drain(new FluidStack(ModFluids.NITRIC_ACID.getSource(), 300), IFluidHandler.FluidAction.EXECUTE).getAmount() != 300)
            throw new AssertionError("Restarted paused PUREX cannot return its retained solvents");
        MainRegistry.LOGGER.info("HBM_PUREX_RESTART_PASS recipe=true paidProgress=true solvents=true orientation=true coproducts=4 noReplay=true pausedRecovery=true");
    }
}
