package com.hbm_m.gametest;

import com.hbm_m.api.fluids.FluidNetProvider;
import com.hbm_m.api.fluids.ForgeFluidHandlerAdapter;
import com.hbm_m.api.network.UniNodespace;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.FluidDuctBlock;
import com.hbm_m.blockentity.machines.BarrelSteelBlockEntity;
import com.hbm_m.blockentity.machines.FluidDuctBlockEntity;
import com.hbm_m.blockentity.machines.pwr.PWRControllerBlockEntity;
import com.hbm_m.blockentity.machines.pwr.PWRPartBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.industrial.PWRFuelDefinition;
import com.hbm_m.item.industrial.PWRFuelItem;
import com.hbm_m.item.industrial.PWRFuels;
import com.hbm_m.main.MainRegistry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Actual two-port PWR networks must budget their shared vessel stock once, not once per face. */
@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class PWRPowerAliasGameTests {
    private static final BlockPos CORE = new BlockPos(4, 3, 1);
    private static final BlockPos FIRST = new BlockPos(3, 3, 5), SECOND = new BlockPos(5, 3, 5);
    private static final BlockPos BARREL = new BlockPos(4, 3, 8), CENTER_DUCT = new BlockPos(4, 3, 6);
    private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE;

    private record Fixture(PWRControllerBlockEntity reactor, PWRPartBlockEntity first, PWRPartBlockEntity second) {}

    private static Fixture vessel(GameTestHelper h) {
        PWRGameTests.resetFixturePending(h.getLevel(), h.absolutePos(CORE));
        h.setBlock(CORE, Blocks.AIR);
        var reactor = PWRGameTests.buildVessel(h.getLevel(), h.absolutePos(CORE), Direction.NORTH);
        // Two actual boundary ports, not two synthetic registrations of one port.
        h.setBlock(new BlockPos(4, 3, 5), ModBlocks.PWR_CASING.get());
        h.setBlock(FIRST, ModBlocks.PWR_PORT.get());
        h.setBlock(SECOND, ModBlocks.PWR_PORT.get());
        h.assertTrue(reactor.assemble(), "Two-port PWR failed assembly: " + reactor.getAssemblyError());
        // Commission the deliberately rebuilt fixture. Production repair must
        // retain its safety SCRAM until the operator explicitly acknowledges it.
        reactor.clearScram();
        var first = (PWRPartBlockEntity) h.getBlockEntity(FIRST);
        var second = (PWRPartBlockEntity) h.getBlockEntity(SECOND);
        h.assertTrue(first != second && first.getController() == reactor && second.getController() == reactor,
                "Two physically different PWR access ports did not bind the same vessel");
        return new Fixture(reactor, first, second);
    }

    private static IFluidHandler fluids(PWRPartBlockEntity port) {
        return port.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.SOUTH).orElseThrow(AssertionError::new);
    }

    private static BarrelSteelBlockEntity barrel(GameTestHelper h, Fluid fluid, boolean output) {
        h.setBlock(BARREL, Blocks.AIR);
        h.setBlock(BARREL, ModBlocks.BARREL_STEEL.get());
        var barrel = (BarrelSteelBlockEntity) h.getBlockEntity(BARREL);
        h.assertTrue(barrel.getFluidTank().isEmpty(), "Pipe test inherited old barrel contents");
        barrel.getFluidTank().setTankType(fluid); // Empty-tank identifier, never material injection.
        while (barrel.getMode() != (output ? 0 : 2)) barrel.handleModeButton();
        return barrel;
    }

    private static void network(GameTestHelper h, Fluid fluid) {
        var positions = List.of(new BlockPos(3, 3, 6), CENTER_DUCT, new BlockPos(5, 3, 6), new BlockPos(4, 3, 7));
        for (var pos : positions) {
            h.setBlock(pos, Blocks.AIR); h.setBlock(pos, ModBlocks.FLUID_DUCT.get());
            ((FluidDuctBlockEntity) h.getBlockEntity(pos)).setFluidType(fluid);
        }
        for (var pos : positions) {
            var absolute = h.absolutePos(pos);
            h.getLevel().setBlockAndUpdate(absolute, ((FluidDuctBlock) ModBlocks.FLUID_DUCT.get()).getConnectionState(h.getLevel(), absolute));
        }
    }

    private static void assertIdentities(GameTestHelper h, Fixture fixture, Fluid fluid) {
        h.assertTrue(fixture.first().fluidStorageIdentity() == fixture.reactor()
                && fixture.second().fluidStorageIdentity() == fixture.reactor(),
                "Physical PWR ports advertise independent copies of one vessel stock");
        var firstForge = new ForgeFluidHandlerAdapter(h.getLevel(), fixture.first().getBlockPos(), Direction.SOUTH, fluid);
        var secondForge = new ForgeFluidHandlerAdapter(h.getLevel(), fixture.second().getBlockPos(), Direction.SOUTH, fluid);
        h.assertTrue(firstForge.fluidStorageIdentity() == fixture.reactor() && secondForge.fluidStorageIdentity() == fixture.reactor(),
                "Forge and native PWR views disagree about their backing storage owner");
    }

    @GameTest(template = "pwr_facility", batch = "pwr_power_alias", timeoutTicks = 110)
    public static void realFreshFuelEarnsHotCoolantAndTwoPhysicalPortsCannotDuplicateItIntoOneDuctNetwork(GameTestHelper h) {
        var fixture = vessel(h); var reactor = fixture.reactor();
        h.assertTrue(reactor.coreHeat == 0 && reactor.hullHeat == 0 && reactor.getTanks()[0].isEmpty()
                && reactor.getTanks()[1].isEmpty(), "PWR alias fixture inherited heat or coolant");
        h.assertTrue(fluids(fixture.first()).fill(new FluidStack(ModFluids.COOLANT.getSource(), 128_000), EXECUTE) == 128_000,
                "Actual PWR port rejected finite cold source coolant");
        reactor.inventory.setItem(0, PWRFuels.stack(PWRFuelDefinition.HEU235, PWRFuelItem.State.FRESH, 2));
        reactor.setRodTarget(0);
        // Existing source cold-start invoice, explicitly 700 real machine calls,
        // not a claim of 700 naturally elapsed world ticks or injected heat.
        for (int step = 0; step < 700; step++)
            PWRControllerBlockEntity.tick(h.getLevel(), reactor.getBlockPos(), reactor.getBlockState(), reactor);
        h.assertTrue(reactor.progress > 0 && reactor.getTanks()[1].getFill() > 0 && reactor.coreHeat > 0 && !reactor.melted,
                "Fresh source fuel failed to earn the hot coolant used by the alias regression");
        reactor.scram();
        double stoppedBurnup = reactor.progress;
        var sink = barrel(h, ModFluids.COOLANT_HOT.getSource(), false);
        assertIdentities(h, fixture, ModFluids.COOLANT_HOT.getSource());
        network(h, ModFluids.COOLANT_HOT.getSource());
        int[] observed = {0}; long[] last = {Long.MIN_VALUE}; boolean[] sawBoth = {false};
        CombinationThermalTestDriver.observe(h, () -> {
            long now = h.getLevel().getGameTime(); if (last[0] == now) return; last[0] = now; observed[0]++;
            long total = (long) reactor.getTanks()[0].getFill() + reactor.getTanks()[1].getFill() + sink.getFluidTank().getFill();
            h.assertTrue(total == 128_000 && reactor.progress == stoppedBurnup && reactor.isOperational(),
                    "Two physical PWR outlets multiplied real primary coolant or resumed SCRAMmed fuel: total=" + total);
            var node = UniNodespace.getNode(h.getLevel(), h.absolutePos(CENTER_DUCT), FluidNetProvider.forFluid(ModFluids.COOLANT_HOT.getSource()));
            sawBoth[0] |= node != null && node.net != null && node.net.isProvider(fixture.first()) && node.net.isProvider(fixture.second());
        });
        CombinationThermalTestDriver.after(h, 65, () -> {
            h.assertTrue(observed[0] >= 65 && sawBoth[0] && sink.getFluidTank().getFill() > 0,
                    "Actual shared warm network did not observe both physical PWR outlets and recover paid output");
            MainRegistry.LOGGER.info("HBM_PWR_SHARED_OUTPUT_PASS actualTwoBoundaryPorts=true onePhysicalDuctNetwork=true actual700WarmupCalls=true freshFuelEarnedHot=true noInjectedHeat=true actual65NaturalNetworkEpochs=true primaryTotal128000=true scramBurnupHeld=true sharedNativeAndForgeOwner=true realWarmBarrel={}", sink.getFluidTank().getFill());
            h.succeed();
        });
    }

    @GameTest(template = "pwr_facility", batch = "pwr_power_alias", timeoutTicks = 110)
    public static void twoColdInputAliasesShareOneVesselAndAcceptOnlyTheFinitePhysicalBarrelSupply(GameTestHelper h) {
        var fixture = vessel(h);
        var source = barrel(h, ModFluids.COOLANT.getSource(), false);
        h.assertTrue(source.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new)
                .fill(new FluidStack(ModFluids.COOLANT.getSource(), 1000), EXECUTE) == 1000,
                "Actual finite cold source barrel rejected its material");
        while (source.getMode() != 0) source.handleModeButton();
        assertIdentities(h, fixture, ModFluids.COOLANT.getSource());
        h.assertTrue(fixture.first().transferFluid(ModFluids.COOLANT.getSource(), 1, 100) == 100,
                "Native PWR port laundered nonzero-pressure coolant");
        network(h, ModFluids.COOLANT.getSource());
        boolean[] sawBoth = {false};
        CombinationThermalTestDriver.observe(h, () -> {
            long total = (long) source.getFluidTank().getFill() + fixture.reactor().getTanks()[0].getFill() + fixture.reactor().getTanks()[1].getFill();
            h.assertTrue(total == 1000 && fixture.reactor().coreHeat == 0 && fixture.reactor().amountLoaded == 0,
                    "PWR input aliases invented coolant, fuel or useful heat");
            var node = UniNodespace.getNode(h.getLevel(), h.absolutePos(CENTER_DUCT), FluidNetProvider.forFluid(ModFluids.COOLANT.getSource()));
            sawBoth[0] |= node != null && node.net != null && node.net.isSubscribed(fixture.first()) && node.net.isSubscribed(fixture.second());
        });
        CombinationThermalTestDriver.after(h, 65, () -> {
            h.assertTrue(sawBoth[0] && source.getFluidTank().isEmpty() && fixture.reactor().getTanks()[0].getFill() == 1000,
                    "Two actual inlet ports did not retain exactly the finite 1000mB physical source supply");
            MainRegistry.LOGGER.info("HBM_PWR_SHARED_INPUT_PASS actualTwoBoundaryPorts=true actualFourDucts=true realFiniteColdBarrel1000=true noFuelOrHeat=true sharedNativeAndForgeOwner=true pressureZeroOnly=true exactPrimaryMass=true");
            h.succeed();
        });
    }

    @GameTest(template = "pwr_facility", batch = "pwr_power_alias")
    public static void portViewsStayDeadAcrossUnloadOwnershipChangeAndPhysicalReplacement(GameTestHelper h) {
        var fixture = vessel(h); var reactor = fixture.reactor(); var first = fixture.first();
        var initial = fluids(first);
        h.assertTrue(initial.fill(new FluidStack(ModFluids.COOLANT.getSource(), 100), EXECUTE) == 100, "Live PWR port rejected its genuine finite fill");
        first.onChunkUnloaded();
        h.assertTrue(!first.isLoaded() && initial.fill(new FluidStack(ModFluids.COOLANT.getSource(), 10), EXECUTE) == 0,
                "Chunk-unloaded PWR port retained an executable raw fluid view");
        first.reviveCaps(); var revived = fluids(first);
        h.assertTrue(revived.fill(new FluidStack(ModFluids.COOLANT.getSource(), 100), EXECUTE) == 100
                && initial.fill(new FluidStack(ModFluids.COOLANT.getSource(), 10), EXECUTE) == 0,
                "Same-instance revival reanimated an old PWR port generation");
        first.setControllerPos(null); first.setControllerPos(reactor.getBlockPos());
        h.assertTrue(revived.fill(new FluidStack(ModFluids.COOLANT.getSource(), 10), EXECUTE) == 0
                && fluids(first).fill(new FluidStack(ModFluids.COOLANT.getSource(), 100), EXECUTE) == 100,
                "Ownership reassignment silently retargeted a captured fluid handler");
        var unowned = new PWRPartBlockEntity(first.getBlockPos(), first.getBlockState());
        unowned.setLevel(h.getLevel()); unowned.load(first.saveWithoutMetadata());
        h.assertTrue(unowned.getOwner() == null && unowned.transferFluid(ModFluids.COOLANT.getSource(), 0, 10) == 10,
                "An unowned deserialized port object accessed another physical port's vessel");
        var beforeReplacement = fluids(first);
        h.setBlock(FIRST, Blocks.AIR); h.setBlock(FIRST, ModBlocks.PWR_PORT.get());
        h.assertTrue(reactor.assemble(), "Repaired test vessel could not reassemble");
        var replacement = (PWRPartBlockEntity) h.getBlockEntity(FIRST);
        h.assertTrue(beforeReplacement.fill(new FluidStack(ModFluids.COOLANT.getSource(), 10), EXECUTE) == 0
                && replacement.fluidStorageIdentity() == reactor
                && fluids(replacement).fill(new FluidStack(ModFluids.COOLANT.getSource(), 100), EXECUTE) == 100
                && reactor.getTanks()[0].getFill() == 400,
                "Physical port replacement reused a stale capability or changed the finite coolant invoice");
        MainRegistry.LOGGER.info("HBM_PWR_PORT_LIFECYCLE_PASS actualChunkUnload=true sameInstanceRevive=true reassignmentFenced=true unownedSnapshotRejected=true physicalReplacementFenced=true exactFiniteCold400=true");
        h.succeed();
    }
}
