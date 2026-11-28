package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachinePoweredCondenserBlock;
import com.hbm_m.blockentity.machines.MachinePoweredCondenserBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamCondenserBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CondenserGameTests {
    private static final BlockPos POS = new BlockPos(8, 1, 5);
    private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE, SIMULATE = IFluidHandler.FluidAction.SIMULATE;
    private static MachinePoweredCondenserBlockEntity place(GameTestHelper h, Direction facing) {
        h.setBlock(POS, Blocks.AIR);
        h.setBlock(POS, ModBlocks.CONDENSER_POWERED.get().defaultBlockState().setValue(MachinePoweredCondenserBlock.FACING, facing));
        return (MachinePoweredCondenserBlockEntity) h.getBlockEntity(POS);
    }
    private static IFluidHandler fluids(MachineSteamCondenserBlockEntity be) { return be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new); }
    private static void tick(MachineSteamCondenserBlockEntity be) { MachineSteamCondenserBlockEntity.tick(be.getLevel(), be.getBlockPos(), be.getBlockState(), be); }

    @GameTest(template = "silex_beam", batch = "condensers")
    public static void passiveAndPoweredCondensationConserveEachPaidMillibucket(GameTestHelper h) {
        var passivePos = new BlockPos(18, 1, 5); h.setBlock(passivePos, Blocks.AIR); h.setBlock(passivePos, ModBlocks.STEAM_CONDENSER.get());
        var passive = (MachineSteamCondenserBlockEntity) h.getBlockEntity(passivePos);
        h.assertTrue(passive.getTanks()[0].getCapacityMb() == 8000 && !passive.getCapability(ForgeCapabilities.ENERGY).isPresent(), "Published passive buffer changed or gained invented power");
        var port = fluids(passive);
        h.assertTrue(port.fill(new FluidStack(ModFluids.SPENTSTEAM.getSource(), 1234), EXECUTE) == 1234, "Passive condenser rejected exhaust");
        tick(passive);
        var returned = port.drain(1234, EXECUTE);
        h.assertTrue(returned.getFluid() == Fluids.WATER && returned.getAmount() == 1234 && passive.getTanks()[0].isEmpty(), "Passive condensation lost exhaust or did not return vanilla water");
        var powered = place(h, Direction.NORTH); var fluid = fluids(powered);
        h.assertTrue(powered.isFacilityReady() && powered.getMaxEnergyStored() == 10_000_000 && powered.getTanks()[0].getCapacityMb() == 1_000_000, "Original powered facility/capacities were not restored");
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.SPENTSTEAM.getSource(), 1234), EXECUTE) == 1234, "Powered condenser rejected real exhaust");
        var energy = powered.getCapability(ForgeCapabilities.ENERGY, Direction.EAST).orElseThrow(AssertionError::new);
        h.assertTrue(energy.receiveEnergy(12_330, false) == 12_330, "Powered condenser rejected exact finite FE");
        tick(powered);
        h.assertTrue(powered.getTanks()[0].getFill() == 1 && powered.getTanks()[1].getFill() == 1233 && powered.getEnergyStored() == 0, "Powered condenser used the old unpaid95% tolerance or discarded a remainder");
        tick(powered);
        h.assertTrue(powered.getTanks()[0].getFill() == 1 && powered.getTanks()[1].getFill() == 1233 && powered.getThroughput() == 0, "Unpowered remainder converted itself");
        energy.receiveEnergy(10, false); tick(powered);
        h.assertTrue(powered.getTanks()[0].isEmpty() && powered.getTanks()[1].getFill() == 1234 && powered.getEnergyStored() == 0, "Final paid condensation batch failed");
        h.succeed();
    }

    @GameTest(template = "silex_beam", batch = "condensers")
    public static void originalSixCombinedPortsWorkOnEveryRotatedSevenByThreeFootprint(GameTestHelper h) {
        for (Direction facing : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            var be = place(h, facing); var core = be.getBlockPos(); var right = facing.getClockWise();
            var block = (MachinePoweredCondenserBlock) be.getBlockState().getBlock(); int parts = 0;
            for (var local : block.getStructureHelper().getStructureMap().keySet()) {
                var at = block.getStructureHelper().getRotatedPos(core, local, facing); if (at.equals(core)) continue;
                h.assertTrue(h.getLevel().getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part && core.equals(part.getControllerPos()), "Powered condenser lacks an owned original footprint part: " + facing + "/" + local);
                parts++;
            }
            h.assertTrue(parts == 62 && be.isFacilityReady(), "Powered condenser is not a full7x3x3 facility");
            var ports = new java.util.ArrayList<MachineSteamCondenserBlockEntity.Connection>();
            ports.add(new MachineSteamCondenserBlockEntity.Connection(core.above().relative(right, 3), right));
            ports.add(new MachineSteamCondenserBlockEntity.Connection(core.above().relative(right, -3), right.getOpposite()));
            for (int sign : new int[]{-1, 1}) for (int side : new int[]{-1, 1}) ports.add(new MachineSteamCondenserBlockEntity.Connection(core.above().relative(facing, sign).relative(right, side), sign == 1 ? facing : facing.getOpposite()));
            for (var connection : ports) {
                var part = h.getLevel().getBlockEntity(connection.position());
                var fluid = part.getCapability(ForgeCapabilities.FLUID_HANDLER, connection.outward()).orElseThrow(AssertionError::new);
                var power = part.getCapability(ForgeCapabilities.ENERGY, connection.outward()).orElseThrow(AssertionError::new);
                h.assertTrue(fluid.fill(new FluidStack(ModFluids.SPENTSTEAM.getSource(), 1), EXECUTE) == 1 && power.receiveEnergy(10, false) == 10, "Rotated combined port did not forward real material/power");
                h.assertTrue(!part.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).isPresent() && !part.getCapability(ForgeCapabilities.ENERGY, Direction.DOWN).isPresent(), "A lateral port opened an unauthorized vertical face");
            }
            tick(be);
            h.assertTrue(be.getTanks()[0].isEmpty() && be.getTanks()[1].getFill() == 6 && be.getEnergyStored() == 0, "Six physical combined ports failed their exact paid transaction");
        }
        h.succeed();
    }

    @GameTest(template = "silex_beam", batch = "condensers")
    public static void fullOutputAndUnsupportedStoredInputsNeverVoidOrConvertMaterial(GameTestHelper h) {
        var be = place(h, Direction.NORTH); var fluid = fluids(be);
        be.getTanks()[1].fillMb(Fluids.WATER, 1_000_000); fluid.fill(new FluidStack(ModFluids.SPENTSTEAM.getSource(), 100), EXECUTE); be.setEnergyStored(1000); tick(be);
        h.assertTrue(be.getTanks()[0].getFill() == 100 && be.getTanks()[1].getFill() == 1_000_000 && be.getEnergyStored() == 1000 && be.getThroughput() == 0, "Full condenser output voided steam or spent power");
        h.assertTrue(fluid.drain(100, EXECUTE).getAmount() == 100, "Full output cannot be recovered"); tick(be);
        h.assertTrue(be.getTanks()[0].isEmpty() && be.getTanks()[1].getFill() == 1_000_000 && be.getEnergyStored() == 0, "Unblocking output did not resume exact paid processing");
        h.assertTrue(fluid.fill(new FluidStack(Fluids.WATER, 100), EXECUTE) == 0 && fluid.fill(new FluidStack(ModFluids.STEAM.getSource(), 100), EXECUTE) == 0 && be.transferFluid(ModFluids.SPENTSTEAM.getSource(), 1, 100) == 100, "Condenser accepted wrong input substance or pressure");
        be.getTanks()[0].conform(Fluids.WATER); be.getTanks()[0].fillMb(Fluids.WATER, 100); be.setEnergyStored(1000); tick(be);
        h.assertTrue(be.getTanks()[0].getFill() == 100 && be.getTanks()[1].getFill() == 1_000_000 && be.getEnergyStored() == 1000, "Invalid retained save state was silently revalued");
        h.succeed();
    }

    @GameTest(template = "silex_beam", batch = "condensers")
    public static void readOnlySimulationsRawStaleViewsAndRestartSnapshotsAreIndependent(GameTestHelper h) {
        var be = place(h, Direction.NORTH); var fluid = fluids(be); var power = be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        fluid.fill(new FluidStack(ModFluids.SPENTSTEAM.getSource(), 100), EXECUTE); power.receiveEnergy(990, false);
        var snapshot = be.saveWithoutMetadata();
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.SPENTSTEAM.getSource(), 100), SIMULATE) == 100 && snapshot.equals(be.saveWithoutMetadata()), "Fluid simulation changed saved condenser state");
        var copiedView = fluid.getFluidInTank(0); copiedView.setAmount(1);
        h.assertTrue(be.getTanks()[0].getFill() == 100, "Forge query exposes mutable internal fluid storage");
        tick(be); be.load(snapshot);
        h.assertTrue(be.getTanks()[0].getFill() == 100 && be.getTanks()[1].isEmpty() && be.getEnergyStored() == 990, "Saved condenser snapshot aliased later processing");
        tick(be);
        h.assertTrue(be.getTanks()[0].getFill() == 1 && be.getTanks()[1].getFill() == 99 && be.getEnergyStored() == 0, "Reload did not restore exact remaining input and paid budget");
        var nativePower = be.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER).orElseThrow(AssertionError::new);
        var fluidOptional = be.getCapability(ForgeCapabilities.FLUID_HANDLER); be.invalidateCaps(); be.reviveCaps();
        h.assertTrue(!fluidOptional.isPresent() && fluid.fill(new FluidStack(ModFluids.SPENTSTEAM.getSource(), 1), EXECUTE) == 0 && fluid.drain(1, EXECUTE).isEmpty()
                && power.receiveEnergy(10, false) == 0 && nativePower.receiveEnergy(10, false) == 0, "Old condenser capability generation revived after invalidation");
        h.assertTrue(fluids(be).drain(99, EXECUTE).getAmount() == 99 && !be.getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent(), "Fresh output capability failed or invented item storage");
        h.succeed();
    }

    @GameTest(template = "silex_beam", batch = "condensers")
    public static void topologyValidationNeverForcesUnloadedTerrain(GameTestHelper h) {
        var be = place(h, Direction.NORTH); var pos = new BlockPos(23_000_000, 200, -23_000_000);
        h.assertTrue(!h.getLevel().hasChunkAt(pos), "No-force condenser fixture unexpectedly loaded");
        var detached = new MachinePoweredCondenserBlockEntity(pos, be.getBlockState()); detached.setLevel(h.getLevel());
        MachineSteamCondenserBlockEntity.tick(h.getLevel(), pos, detached.getBlockState(), detached);
        h.assertTrue(!detached.isFacilityReady() && !h.getLevel().hasChunkAt(pos), "Condenser topology discovery loaded distant terrain");
        h.succeed();
    }
}
