package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineChungusBlock;
import com.hbm_m.blockentity.machines.MachineChungusBlockEntity;
import com.hbm_m.blockentity.machines.MachineChungusBlockEntity.SteamGrade;
import com.hbm_m.blockentity.machines.MachineIndustrialBoilerBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamCondenserBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Steam/energy conservation and player-operated Leviathan selector. */
@GameTestHolder("hbm_m_extended") @PrefixGameTestTemplate(false)
public final class ChungusSteamSafetyGameTests {
    private static final BlockPos POS = new BlockPos(15, 1, 5);
    private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE;
    private static final IFluidHandler.FluidAction SIMULATE = IFluidHandler.FluidAction.SIMULATE;
    private static MachineChungusBlockEntity place(GameTestHelper h) {
        h.setBlock(POS, Blocks.AIR);
        // Its existing long footprint lies along the40-wide template axis.
        h.setBlock(POS, ModBlocks.MACHINE_CHUNGUS.get().defaultBlockState().setValue(MachineChungusBlock.FACING, Direction.EAST));
        return (MachineChungusBlockEntity) h.getBlockEntity(POS);
    }
    private static IFluidHandler fluids(MachineChungusBlockEntity be) {
        return be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
    }
    private static void tick(MachineChungusBlockEntity be) {
        MachineChungusBlockEntity.tick(be.getLevel(), be.getBlockPos(), be.getBlockState(), be);
    }
    private static long energy(MachineChungusBlockEntity be) { return be.getEnergyStored() + be.getFlywheelEnergy(); }

    @GameTest(template = "silex_beam", batch = "chungus_steam_safety")
    public static void pressureLeverOnRotatedProxySelectsFeedWithoutRetypingLoadedTanks(GameTestHelper h) throws Exception {
        var be = place(h);
        var player = h.makeMockPlayer();
        var inlet = fluids(be);
        var steam = ModFluids.STEAM.getSource(); var hot = ModFluids.HOTSTEAM.getSource();
        var spent = ModFluids.SPENTSTEAM.getSource(); var superhot = ModFluids.SUPERHOTSTEAM.getSource();
        var lever = be.getBlockPos().offset(MultiblockStructureHelper.rotate(new BlockPos(2, 1, 1), Direction.EAST));
        h.assertTrue(h.getLevel().getBlockState(lever).is(ModBlocks.UNIVERSAL_MACHINE_PART.get()), "Physical control is not a real linked part");
        h.assertTrue(inlet.fill(new FluidStack(steam, 200), EXECUTE) == 200 && be.getSelectedGrade() == SteamGrade.AUTOMATIC,
                "Legacy automatic inlet rejected regular steam");
        var hit = new BlockHitResult(Vec3.atCenterOf(lever), Direction.SOUTH, lever, false);
        h.getLevel().getBlockState(lever).use(h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(be.getSelectedGrade() == SteamGrade.STEAM && be.getPressureLeverAngle() == 15F && !be.isOperational(),
                "Clicking the rotated lever toggled the turbine rather than its grade");
        be.toggleOperational(); tick(be);
        h.assertTrue(be.getSpentSteamTank().getFill() == 2 && energy(be) == 340, "First paid steam batch failed");
        h.assertTrue(inlet.fill(new FluidStack(steam, 100), EXECUTE) == 100, "Selected feed backpressured compatible steam");
        h.getLevel().getBlockState(lever).use(h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(be.getSelectedGrade() == SteamGrade.HOT && be.getPressureLeverAngle() == 5F && be.isGradeSwitchPending()
                && be.getSteamTank().getFill() == 100 && be.getSteamTank().getStoredFluid() == steam
                && be.getSpentSteamTank().getFill() == 2 && be.getSpentSteamTank().getStoredFluid() == spent
                && energy(be) == 340, "Switching grade rewrote fluid or energy");
        h.assertTrue(inlet.fill(new FluidStack(steam, 100), SIMULATE) == 0 && be.transferFluid(hot, 0, 10) == 10,
                "A queued grade admitted the wrong feed or mixed tanks");
        var saved = be.saveWithoutMetadata();
        be.load(saved); tick(be);
        h.assertTrue(be.getSelectedGrade() == SteamGrade.HOT && be.getSteamTank().isEmpty()
                && be.getSpentSteamTank().getFill() == 3 && be.getSpentSteamTank().getStoredFluid() == spent
                && energy(be) == 510 && be.isGradeSwitchPending(), "Restored selection failed to process the retained lower-grade steam");
        h.assertTrue(inlet.drain(3, EXECUTE).getFluid() == spent && !be.isGradeSwitchPending()
                && inlet.fill(new FluidStack(superhot, 10), SIMULATE) == 0 && be.getDemand(steam, 0) == 0
                && be.transferFluid(hot, 0, 10) == 0, "Selected grade filter or output recovery failed");
        tick(be);
        h.assertTrue(inlet.drain(100, EXECUTE).getFluid() == steam && energy(be) == 527, "Hot grade's actual conversion was altered");
        h.assertTrue(be.cycleSteamGrade() && be.getPressureLeverAngle() == -5F
                && be.cycleSteamGrade() && be.getPressureLeverAngle() == -15F
                && be.cycleSteamGrade() && be.getPressureLeverAngle() == 15F, "Physical four-position lever did not wrap");
        player.setShiftKeyDown(true);
        h.getLevel().getBlockState(lever).use(h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(be.getSelectedGrade() == SteamGrade.AUTOMATIC && inlet.fill(new FluidStack(superhot, 10), SIMULATE) == 10,
                "Sneaking on the physical lever did not restore automatic feed");
        try (var audio = ChungusSteamSafetyGameTests.class.getResourceAsStream("/assets/hbm_m/sounds/block/chungus_lever.ogg")) {
            h.assertTrue(audio != null && HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(audio.readAllBytes()))
                    .equals("eae25289afc29334eafe8d8a9dbf289254723addf90fd21aaec537cc9abd0589"), "Lever sound differs from the pinned source recording");
        }
        h.succeed();
    }

    @GameTest(template = "silex_beam", batch = "chungus_steam_safety")
    public static void allFourCoolingStagesUseTrueQuantaAndOriginalEfficiencyWithoutBypassingTheLever(GameTestHelper h) {
        var inputs = List.of(ModFluids.STEAM.getSource(), ModFluids.HOTSTEAM.getSource(), ModFluids.SUPERHOTSTEAM.getSource(), ModFluids.ULTRAHOTSTEAM.getSource());
        var outputs = List.of(ModFluids.SPENTSTEAM.getSource(), ModFluids.STEAM.getSource(), ModFluids.HOTSTEAM.getSource(), ModFluids.SUPERHOTSTEAM.getSource());
        int[] amount = {100, 10, 10, 10}, product = {1, 100, 100, 100};
        long[] generated = {170, 17, 153, 1020};
        for (int stage = 0; stage < inputs.size(); stage++) {
            var be = place(h); var fluid = fluids(be);
            h.assertTrue(fluid.fill(new FluidStack(inputs.get(stage), amount[stage]), EXECUTE) == amount[stage], "Chungus refused an actual cooling stage");
            tick(be);
            h.assertTrue(!be.isOperational() && be.getSteamTank().getFill() == amount[stage] && energy(be) == 0, "Off Chungus consumed steam or generated energy");
            be.toggleOperational(); tick(be);
            h.assertTrue(be.getSteamTank().isEmpty() && be.getSpentSteamTank().getFill() == product[stage]
                    && be.getSpentSteamTank().getStoredFluid() == outputs.get(stage) && energy(be) == generated[stage],
                    "Chungus retained the explosive old per-mB conversion: stage=" + stage + ", energy=" + energy(be));
            var actual = fluid.drain(product[stage], EXECUTE);
            h.assertTrue(actual.getFluid() == outputs.get(stage) && actual.getAmount() == product[stage]
                    && be.getSpentSteamTank().isEmpty(), "Final output drain lost the actual intermediate steam identity");
        }
        h.succeed();
    }

    @GameTest(template = "silex_beam", batch = "chungus_steam_safety")
    public static void retainedInvalidOutputsAndBothFullEnergyBuffersApplyLosslessBackpressure(GameTestHelper h) {
        var be = place(h); var fluid = fluids(be); be.toggleOperational();
        be.getSpentSteamTank().conform(Fluids.LAVA); be.getSpentSteamTank().fillMb(Fluids.LAVA, 100);
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.STEAM.getSource(), 100), EXECUTE) == 0
                && be.transferFluid(ModFluids.STEAM.getSource(), 0, 100) == 100, "New feed erased incompatible retained fluid");
        be.getSteamTank().fillMb(ModFluids.STEAM.getSource(), 100); tick(be);
        h.assertTrue(be.getSteamTank().getFill() == 100 && be.getSpentSteamTank().getFill() == 100
                && be.getSpentSteamTank().getStoredFluid() == Fluids.LAVA && energy(be) == 0, "Corrupt/legacy retained output was converted or voided");
        var recovered = fluid.drain(100, EXECUTE);
        h.assertTrue(recovered.getFluid() == Fluids.LAVA && recovered.getAmount() == 100, "Retained output cannot be recovered honestly");
        var state = be.saveWithoutMetadata();
        state.putLong("energy", MachineChungusBlockEntity.ENERGY_CAPACITY);
        state.putLong("flywheelEnergy", MachineChungusBlockEntity.FLYWHEEL_MAX_ENERGY);
        state.putLong("maxPower", 170); be.load(state); tick(be);
        h.assertTrue(be.getSteamTank().getFill() == 100 && be.getSpentSteamTank().isEmpty()
                && energy(be) == 40_000_000, "Full flywheel/FE buffers consumed steam or lost stored energy");
        var power = be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(power.extractEnergy(170, false) == 170, "Generator cannot release backpressure");
        tick(be); tick(be);
        h.assertTrue(be.getSteamTank().isEmpty() && be.getSpentSteamTank().getFill() == 1 && energy(be) == 40_000_000,
                "Released buffer room failed to conserve a whole170HE operation");
        fluid.drain(1, EXECUTE); be.getSpentSteamTank().fillMb(ModFluids.SPENTSTEAM.getSource(), MachineChungusBlockEntity.SPENT_STEAM_CAPACITY);
        be.getSteamTank().fillMb(ModFluids.STEAM.getSource(), 100); tick(be);
        h.assertTrue(be.getSteamTank().getFill() == 100 && be.getSpentSteamTank().getFill() == MachineChungusBlockEntity.SPENT_STEAM_CAPACITY,
                "Full output voided a steam batch");
        h.succeed();
    }

    @GameTest(template = "silex_beam", batch = "chungus_steam_safety")
    public static void simulatedAndNativeTransfersPreserveMassAndRawCapabilityGenerationsStayDead(GameTestHelper h) {
        var be = place(h); var input = be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.DOWN).orElseThrow(AssertionError::new);
        var output = be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
        var combined = fluids(be); var snapshot = be.saveWithoutMetadata();
        h.assertTrue(input.fill(new FluidStack(ModFluids.HOTSTEAM.getSource(), 10), SIMULATE) == 10
                && snapshot.equals(be.saveWithoutMetadata()), "Simulated stage selection changed saved fluids");
        h.assertTrue(be.transferFluid(ModFluids.HOTSTEAM.getSource(), 1, 10) == 10
                && be.transferFluid(Fluids.WATER, 0, 10) == 10
                && be.transferFluid(ModFluids.HOTSTEAM.getSource(), 0, 10) == 0, "Native stage selection accepted wrong pressure/substance or lost feed");
        be.toggleOperational(); tick(be);
        var visible = combined.getFluidInTank(1); visible.setAmount(1);
        h.assertTrue(be.getSpentSteamTank().getFill() == 100 && output.drain(100, SIMULATE).getAmount() == 100
                && input.drain(100, EXECUTE).isEmpty() && output.fill(new FluidStack(ModFluids.STEAM.getSource(), 100), EXECUTE) == 0,
                "Side roles, simulation or defensive fluid views changed material");
        var forge = be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        var nativePower = be.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).orElseThrow(AssertionError::new);
        h.assertTrue(forge.receiveEnergy(100, false) == 0 && !be.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER).isPresent(), "Generator accepts energy input");
        var old = be.getCapability(ForgeCapabilities.FLUID_HANDLER); be.invalidateCaps(); be.reviveCaps();
        h.assertTrue(!old.isPresent() && input.fill(new FluidStack(ModFluids.HOTSTEAM.getSource(), 1), EXECUTE) == 0
                && output.drain(100, EXECUTE).isEmpty() && combined.getFluidInTank(1).isEmpty()
                && forge.extractEnergy(100, false) == 0 && nativePower.extractEnergy(100, false) == 0,
                "Stale raw Chungus adapter revived after invalidateCaps");
        h.assertTrue(fluids(be).drain(100, EXECUTE).getAmount() == 100, "Revived output capability lost the real batch");
        h.succeed();
    }

    @GameTest(template = "silex_beam", batch = "chungus_steam_safety")
    public static void legacyFilledCapacitiesStoredEnergyAndOperationalToggleSurviveReload(GameTestHelper h) {
        var be = place(h); be.toggleOperational();
        be.getSteamTank().changeTankSize(2_000_000); be.getSteamTank().conform(ModFluids.HOTSTEAM.getSource());
        be.getSteamTank().fillMb(ModFluids.HOTSTEAM.getSource(), 1_500_000);
        be.getSpentSteamTank().changeTankSize(3_000_000); be.getSpentSteamTank().conform(ModFluids.STEAM.getSource());
        be.getSpentSteamTank().fillMb(ModFluids.STEAM.getSource(), 2_000_000);
        var saved = be.saveWithoutMetadata(); saved.putLong("energy", 9_000_000); saved.putLong("flywheelEnergy", 48_000_000);
        var restored = new MachineChungusBlockEntity(be.getBlockPos(), be.getBlockState()); restored.setLevel(h.getLevel()); restored.load(saved);
        h.assertTrue(restored.isOperational() && restored.getEnergyStored() == 9_000_000 && restored.getFlywheelEnergy() == 48_000_000
                && restored.getMaxEnergyStored() >= 9_000_000 && restored.getSteamTank().getCapacityMb() == 2_000_000
                && restored.getSteamTank().getFill() == 1_500_000 && restored.getSpentSteamTank().getCapacityMb() == 3_000_000
                && restored.getSpentSteamTank().getFill() == 2_000_000 && restored.getSpentSteamTank().getStoredFluid() == ModFluids.STEAM.getSource(),
                "Upgrade/reload erased existing flywheel energy or resized/retyped filled tanks");
        tick(restored);
        h.assertTrue(energy(restored) == 57_000_000 && restored.getSteamTank().getFill() == 1_500_000
                && restored.getSpentSteamTank().getFill() == 2_000_000, "Over-capacity retained flywheel converted fresh material");
        restored.toggleOperational(); var after = restored.saveWithoutMetadata(); restored.load(after);
        h.assertTrue(!restored.isOperational(), "Saved manual-off switch reset itself"); h.succeed();
    }

    private static int transfer(IFluidHandler source, IFluidHandler target, int amount) {
        var offered = source.drain(amount, SIMULATE); if (offered.isEmpty()) return 0;
        int accepted = target.fill(offered, EXECUTE); var paid = offered.copy(); paid.setAmount(accepted);
        var actual = source.drain(paid, EXECUTE);
        if (actual.getAmount() != accepted || accepted > 0 && actual.getFluid() != offered.getFluid()) throw new AssertionError("Closed Chungus loop lost fluid");
        return accepted;
    }
    @GameTest(template = "silex_beam", batch = "chungus_steam_safety")
    public static void finiteElectricBoilerChungusCondenserLoopReturnsAllWaterBelowEightyPercent(GameTestHelper h) {
        var be = place(h); be.toggleOperational();
        var boilerPos = new BlockPos(2, 1, 5); var condenserPos = new BlockPos(32, 1, 5);
        h.setBlock(boilerPos, ModBlocks.INDUSTRIAL_BOILER.get()); var boiler = (MachineIndustrialBoilerBlockEntity) h.getBlockEntity(boilerPos);
        h.setBlock(condenserPos, ModBlocks.STEAM_CONDENSER.get()); var condenser = (MachineSteamCondenserBlockEntity) h.getBlockEntity(condenserPos);
        var water = boiler.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElseThrow(AssertionError::new);
        var steam = boiler.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
        var turbine = fluids(be); var condensed = condenser.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var power = be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(water.fill(new FluidStack(Fluids.WATER, 1000), EXECUTE) == 1000
                && boiler.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(10_000, false) == 10_000,
                "Actual closed loop rejected its finite initial resources");
        long exported = 0; int totalSteam = 0, returnedWater = 0;
        for (int time = 0; time < 200; time++) {
            MachineIndustrialBoilerBlockEntity.tick(h.getLevel(), boiler.getBlockPos(), boiler.getBlockState(), boiler);
            totalSteam += transfer(steam, turbine, 24_000); tick(be);
            transfer(turbine, condensed, 8000);
            MachineSteamCondenserBlockEntity.tick(h.getLevel(), condenser.getBlockPos(), condenser.getBlockState(), condenser);
            returnedWater += transfer(condensed, water, 8000); exported += power.extractEnergy(160_000, false);
        }
        long totalEnergy = exported + energy(be);
        h.assertTrue(totalSteam == 2500 && returnedWater == 25 && totalEnergy == 4250 && totalEnergy * 5 <= 10_000 * 4
                && boiler.getEnergyStored() == 0 && boiler.getThermalUnits() == 0 && boiler.getWaterAmount() == 1000
                && boiler.getSteamAmount() == 0 && be.getSteamTank().isEmpty() && be.getSpentSteamTank().isEmpty()
                && condenser.getTanks()[0].isEmpty() && condenser.getTanks()[1].isEmpty(),
                "Boiler→Chungus→condenser created energy or lost water: steam=" + totalSteam + ", returned=" + returnedWater + ", energy=" + totalEnergy);
        h.succeed();
    }
}
