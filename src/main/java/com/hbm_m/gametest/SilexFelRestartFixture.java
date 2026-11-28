package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineFelBlock;
import com.hbm_m.block.machines.MachineSilexBlock;
import com.hbm_m.blockentity.machines.MachineFelBlockEntity;
import com.hbm_m.blockentity.machines.MachineSilexBlockEntity;
import com.hbm_m.blockentity.machines.MachineIntakeBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SilexRecipe;
import com.hbm_m.recipe.SilexWavelength;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Two standalone JVMs preserve paid laser work, isotope identity and cursor. */
final class SilexFelRestartFixture {
    private static final BlockPos FEL = new BlockPos(-736, 200, 8), SILEX = FEL.relative(Direction.EAST, 6);
    private static final BlockPos INTAKE = FEL.west(32);
    private static void place(ServerLevel level) {
        for (int x = -7; x <= 9; x++) for (int z = -3; z <= 3; z++) for (int y = 0; y <= 3; y++) {
            var pos = FEL.offset(x, y, z); level.getChunkAt(pos); level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        level.setBlockAndUpdate(FEL, ModBlocks.FEL.get().defaultBlockState().setValue(MachineFelBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(SILEX, ModBlocks.SILEX.get().defaultBlockState().setValue(MachineSilexBlock.FACING, Direction.EAST));
    }
    static void prepare(ServerLevel level) {
        place(level);
        var laser = (MachineFelBlockEntity) level.getBlockEntity(FEL);
        var separator = (MachineSilexBlockEntity) level.getBlockEntity(SILEX);
        var feed = new ItemStack(ModItems.getIngot(ModIngots.URANIUM).get());
        separator.getInventory().setStackInSlot(0, feed);
        separator.getAllTanks()[0].fillMb(ModFluids.PEROXIDE.getSource(), 900);
        for (int tick = 0; tick < 21; tick++) MachineSilexBlockEntity.tick(level, SILEX, separator.getBlockState(), separator);
        laser.getInventory().setStackInSlot(1, new ItemStack(ModItems.LASER_CRYSTAL_BISMUTH.get()));
        laser.setEnergyStored(2_000_000); laser.setOn(true);
        for (int tick = 0; tick < 17; tick++) pulse(level, laser, separator);
        if (separator.getProgress() != 17 || separator.getCurrentFill() != 900
                || laser.getEnergyStored() != 2_000_000 - 17 * SilexWavelength.VISIBLE.energyPerTick())
            throw new AssertionError("SILEX restart fixture did not receive exactly seventeen real paid laser pulses");
        separator.setRecoveryPaused(true); laser.setOn(false);
        separator.setChanged(); laser.setChanged();
        level.getChunkAt(INTAKE);
        level.setBlockAndUpdate(INTAKE, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(INTAKE, ModBlocks.INTAKE.get().defaultBlockState());
        var intake = (MachineIntakeBlockEntity) level.getBlockEntity(INTAKE);
        var power = intake.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY, Direction.NORTH).orElseThrow(AssertionError::new);
        if (power.receiveEnergy(2000, false) != 2000) throw new AssertionError("Intake restart fixture cannot receive finite FE");
        MachineIntakeBlockEntity.tick(level, INTAKE, intake.getBlockState(), intake);
        var output = intake.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElseThrow(AssertionError::new);
        if (output.drain(250, net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE).getAmount() != 250
                || intake.getEnergyStored() != 1900 || intake.getTank().getFill() != 750)
            throw new AssertionError("Intake restart fixture lost finite source mass");
        intake.setChanged();
    }
    static void recover(ServerLevel level) {
        level.getChunkAt(FEL); level.getChunkAt(SILEX);
        if (!(level.getBlockEntity(FEL) instanceof MachineFelBlockEntity laser)
                || !(level.getBlockEntity(SILEX) instanceof MachineSilexBlockEntity separator)
                || separator.getProgress() != 17 || separator.getCurrentFill() != 900 || !separator.isRecoveryPaused()
                || laser.isOn() || laser.getEnergyStored() != 1_808_750 || separator.getSolutionRecipeId() == null)
            throw new AssertionError("SILEX/FEL lost paid progress, dissolved feed, recovery state or energy across disk restart");
        var recipe = (SilexRecipe) level.getRecipeManager().byKey(separator.getSolutionRecipeId()).orElseThrow();
        if (!recipe.getItemInput().test(new ItemStack(ModItems.getIngot(ModIngots.URANIUM).get())))
            throw new AssertionError("Restarted SILEX changed its isotope source");
        separator.setRecoveryPaused(false); laser.setOn(true);
        for (int tick = 0; tick < 83; tick++) pulse(level, laser, separator);
        int outputs = 0;
        for (int slot = 4; slot < 11; slot++) {
            var output = separator.getInventory().getStackInSlot(slot);
            if (!output.isEmpty() && !output.is(ModItems.NUGGET_U235.get())) throw new AssertionError("Restarted weighted cursor changed first uranium outcome");
            outputs += output.getCount();
        }
        if (outputs != 1 || separator.getCurrentFill() != 800 || separator.getProgress() != 0 || laser.getEnergyStored() != 875_000)
            throw new AssertionError("Restarted SILEX repeated or failed to pay for its real laser separation");
        laser.setOn(false); separator.setRecoveryPaused(true);
        MachineSilexBlockEntity.tick(level, SILEX, separator.getBlockState(), separator);
        if (separator.getCurrentFill() != 800) throw new AssertionError("Completed SILEX replayed its consumed solution");
        MainRegistry.LOGGER.info("HBM_SILEX_FEL_RESTART_PASS paidProgress=17 resumed=83 energyExact=true solution=800 isotope=true cursor=true paused=true noReplay=true");
        level.getChunkAt(INTAKE);
        if (!(level.getBlockEntity(INTAKE) instanceof MachineIntakeBlockEntity intake)
                || intake.getEnergyStored() != 1900 || intake.getTank().getFill() != 750)
            throw new AssertionError("Intake lost partial output or remaining paid energy across actual disk restart");
        MachineIntakeBlockEntity.tick(level, INTAKE, intake.getBlockState(), intake);
        if (intake.getEnergyStored() != 1900 || intake.getTank().getFill() != 750)
            throw new AssertionError("Restarted intake overwrote/refilled a partial tank");
        var output = intake.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElseThrow(AssertionError::new);
        if (output.drain(750, net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE).getAmount() != 750)
            throw new AssertionError("Restarted intake cannot export the final partial batch");
        MachineIntakeBlockEntity.tick(level, INTAKE, intake.getBlockState(), intake);
        if (intake.getEnergyStored() != 1800 || output.drain(1000, net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE).getAmount() != 1000)
            throw new AssertionError("Restarted intake failed to resume exactly one paid air batch");
        intake.setEnergyStored(0);
        MainRegistry.LOGGER.info("HBM_INTAKE_RESTART_PASS partial750=true energy1900=true retained=true resumed=true exact100HEto1000AIR=true");
    }
    private static void pulse(ServerLevel level, MachineFelBlockEntity laser, MachineSilexBlockEntity separator) {
        MachineFelBlockEntity.tick(level, FEL, laser.getBlockState(), laser);
        MachineSilexBlockEntity.tick(level, SILEX, separator.getBlockState(), separator);
    }
}
