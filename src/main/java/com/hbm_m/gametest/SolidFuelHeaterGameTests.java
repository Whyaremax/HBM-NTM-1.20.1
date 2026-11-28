package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.SolidFuelHeaterBlock;
import com.hbm_m.blockentity.machines.MachineAshpitBlockEntity;
import com.hbm_m.blockentity.machines.MachineChimneyIndustrialBlockEntity;
import com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity;
import com.hbm_m.blockentity.machines.SolidFuelHeaterBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SolidFuelHeaterFuel.AshKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real world epochs pay all fuel/TU/ash/smoke; no process or world-clock injection. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SolidFuelHeaterGameTests {
    static SolidFuelHeaterBlockEntity place(GameTestHelper h, BlockPos local, boolean oven, Direction facing) {
        h.setBlock(local, (oven ? ModBlocks.HEATING_OVEN.get() : ModBlocks.FIREBOX.get()).defaultBlockState().setValue(SolidFuelHeaterBlock.FACING, facing));
        var be = (SolidFuelHeaterBlockEntity) h.getBlockEntity(local);
        h.assertTrue(be.isFacilityReady() && !be.isLegacyRecoveryMode(), "Real nine-cell solid heater did not form"); return be;
    }
    static void feed(GameTestHelper h, SolidFuelHeaterBlockEntity be, ItemStack fuel) {
        h.assertTrue(be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).insertItem(0, fuel, false).isEmpty(), "Actual solid heater item port refused finite fuel");
    }
    static void ledger(GameTestHelper h, SolidFuelHeaterBlockEntity be) {
        h.assertTrue(be.isProcessingStateValid() && be.getFuelPotentialTU() == be.getFuelSpentTU() + (long) be.getBurnTime() * be.getBurnHeat(), "Source fuel potential lost ignition/decrement credit");
        h.assertTrue(be.getFuelSpentTU() == be.getGeneratedTU() + be.getWastedTU()
                && be.getInitialHeatTU() + be.getGeneratedTU() + be.getPulledTU() == be.getHeatStored() + be.getLostTU() + be.getExportedTU() + be.getPullLossTU(), "Solid heater TU ledger created heat or hid cap/idle/transfer loss");
        h.assertTrue(be.getGeneratedSmoke() == be.getSmokeTank().getFill() + be.getExtractedSmoke() + be.getVentedSmoke(), "Solid heater smoke escaped its finite material ledger");
        for (var kind : AshKind.values()) h.assertTrue(be.getGeneratedAsh(kind) == be.getDeliveredAsh(kind) + be.getVentedAsh(kind), "Fuel ash source credit disappeared or duplicated");
    }
    @GameTest(template="chimney_facility", batch="solid_fuel_heater")
    public static void bothOriginalBodiesRotateWithTwoSharedFuelSlotsTwelveHorizontalExitsAndNoPower(GameTestHelper h) {
        for (int profile = 0; profile < 2; profile++) {
            int i = 0;
            for (var face : Direction.Plane.HORIZONTAL) {
                var be = place(h, new BlockPos(8 + i++ * 10, 2, 8 + profile * 12), profile == 1, face);
                var block = (SolidFuelHeaterBlock) be.getBlockState().getBlock();
                h.assertTrue(block.getOffset() == 1 && block.getStructureHelper().getStructureMap().size() == 8 && be.getConnections().size() == 12
                        && be.getConnections().stream().noneMatch(point -> point.side().getAxis() == Direction.Axis.Y)
                        && be.getInventory().getSlots() == 2 && be.getHeatCap() == (profile == 1 ? 500000 : 100000), "Source heater footprint/offset/heat cap/two-fuel contract changed");
                for (var local : block.getStructureHelper().getStructureMap().keySet()) {
                    var at = block.getStructureHelper().getRotatedPos(be.getBlockPos(), local, face);
                    var part = (UniversalMachinePartBlockEntity) h.getLevel().getBlockEntity(at);
                    h.assertTrue(part != null && be.isValidFluidPart(part) && part.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).getSlots() == 2, "Owned source proxy lost shared two-slot inventory");
                    for (var side : Direction.values()) h.assertTrue(!part.getCapability(ForgeCapabilities.ENERGY, side).isPresent()
                            && !part.getCapability(ModCapabilities.HBM_ENERGY_CONNECTOR, side).isPresent()
                            && part.getCapability(ForgeCapabilities.FLUID_HANDLER, side).isPresent() == (side != Direction.DOWN), "Solid heater proxy exposed FE or changed the source no-bottom smoke contract");
                }
                h.assertTrue(!be.getCapability(ForgeCapabilities.ENERGY).isPresent() && !be.getCapability(ModCapabilities.HBM_ENERGY_CONNECTOR).isPresent(), "Combustion heater invented electrical storage"); ledger(h, be);
            }
        }
        var far = h.absolutePos(new BlockPos(100000, 2, 100000)); var block = (SolidFuelHeaterBlock) ModBlocks.FIREBOX.get();
        h.assertTrue(!h.getLevel().hasChunkAt(far) && !block.getStructureHelper().checkPlacement(h.getLevel(), far, Direction.NORTH, null)
                && !h.getLevel().hasChunkAt(far), "Public solid-heater placement loaded an unavailable chunk");
        MainRegistry.LOGGER.info("HBM_SOLID_HEATER_GEOMETRY_PASS bothProfiles=true fourRotations=true nineCells=true offsetOne=true twoSharedFuelSlots=true twelveHorizontalNativeExits=true noFE=true noForcedChunks=true"); h.succeed();
    }
    @GameTest(template="chimney_facility", batch="solid_fuel_heater", timeoutTicks=300)
    public static void realRocketIgnitionPaysOneFuelAndFullCapHoldsBurnWhileClippedWorkIsExplicitWaste(GameTestHelper h) {
        var be = place(h, new BlockPos(12, 2, 12), false, Direction.NORTH); feed(h, be, new ItemStack(ModItems.ROCKET_FUEL.get()));
        CombinationThermalTestDriver.observe(h, () -> ledger(h, be));
        CombinationThermalTestDriver.when(h, () -> be.getHeatStored() == be.getHeatCap(), () -> {
            h.assertTrue(be.getConsumedFuelItems() == 1 && be.getMaxBurnTime() == 9600 && be.getBurnHeat() == 500
                    && be.getBurnTime() == 9401 && be.getGeneratedTU() == 100000 && be.getFuelSpentTU() == 100000 && be.getWastedTU() == 0,
                    "Source rocket fuel did not preserve one un-decremented ignition epoch and199 decrements");
            int held = be.getBurnTime(); long smoke = be.getGeneratedSmoke(), spent = be.getFuelSpentTU();
            CombinationThermalTestDriver.after(h, 5, () -> {
                h.assertTrue(be.isOn() && be.getBurnTime() == held && be.getHeatStored() == 100000 && be.getGeneratedSmoke() == smoke
                        && be.getFuelSpentTU() == spent && be.getHeldEpochs() >= 5, "Full heat bank spent fuel or created paid smoke while held");
                h.assertTrue(be.extractHeat(1, true) == 1 && be.getHeatStored() == 100000 && be.extractHeat(1, false) == 1, "Actual finite thermal recovery did not preserve simulation");
                CombinationThermalTestDriver.after(h, 1, () -> {
                    ledger(h, be);
                    h.assertTrue(be.getBurnTime() == held - 1 && be.getHeatStored() == 100000 && be.getWastedTU() == 499
                            && be.getFuelSpentTU() == spent + 500 && be.getExportedTU() == 1, "Partially fitting source heat hid its paid499TU clipping loss");
                    MainRegistry.LOGGER.info("HBM_SOLID_HEATER_CAP_HOLD_PASS finiteRocketFuel=true sourceIgnitionPlusOne=true naturalFullCap=true burnCountdownPaused=true noHeldSmoke=true actualOneTUExtraction=true paidClippedWaste499TU=true"); h.succeed();
                });
            });
        });
    }
    @GameTest(template="chimney_facility", batch="solid_fuel_heater", timeoutTicks=380)
    public static void oneCoalNaturallyBurnsInOvenAndPaysRealCoalAshAndNativeChimneySmoke(GameTestHelper h) {
        var local = new BlockPos(10, 2, 10);
        var ash = ChimneyAshpitGameTests.ashpit(h, local.below());
        var be = place(h, local, true, Direction.NORTH);
        var smokeAsh = ChimneyAshpitGameTests.ashpit(h, local.east(4).below());
        var chimney = ChimneyAshpitGameTests.chimney(h, local.east(4));
        h.setBlock(local.east(2), ModBlocks.FLUID_DUCT.get());
        // Explicit configured QA infrastructure; the fuel/world epochs alone create smoke.
        var ductPos = h.absolutePos(local.east(2));
        ((com.hbm_m.blockentity.machines.FluidDuctBlockEntity) h.getLevel().getBlockEntity(ductPos)).setFluidType(com.hbm_m.inventory.fluid.ModFluids.SMOKE.getSource());
        h.getLevel().setBlockAndUpdate(ductPos, ((com.hbm_m.block.machines.FluidDuctBlock) ModBlocks.FLUID_DUCT.get()).getConnectionState(h.getLevel(), ductPos));
        feed(h, be, new ItemStack(Items.COAL));
        long[] ignition = {Long.MIN_VALUE};
        CombinationThermalTestDriver.observe(h, () -> {
            ledger(h, be);
            if (be.getConsumedFuelItems() == 1 && ignition[0] == Long.MIN_VALUE) ignition[0] = be.getLastProcessEpoch();
        });
        CombinationThermalTestDriver.when(h, () -> be.getConsumedFuelItems() == 1 && be.getBurnTime() == 0 && !be.isOn()
                && be.getSmokeTank().isEmpty() && chimney.getAcceptedSmoke() > 0, () -> {
            ledger(h, be);
            long pulses = (ignition[0] + 250) / 20 - ignition[0] / 20;
            int actualCoalAsh = 0; for (int i = 0; i < 5; i++) if (ash.getInventory().getStackInSlot(i).is(ModItems.COAL_ASH_POWDER.get())) actualCoalAsh += ash.getInventory().getStackInSlot(i).getCount();
            h.assertTrue(be.getConsumedFuelItems() == 1 && be.getMaxBurnTime() == 250 && be.getBurnEpochs() == 251 && be.getGeneratedTU() == 251000
                    && be.getWastedTU() == 0 && be.getLostTU() > 0 && be.getGeneratedSmoke() == pulses * 12 && be.getVentedSmoke() == 0
                    && chimney.getAcceptedSmoke() == be.getExtractedSmoke() && be.getExtractedSmoke() == be.getGeneratedSmoke()
                    && chimney.getCapturedSmoke() == chimney.getAcceptedSmoke() && smokeAsh.getCapturedSmoke() == chimney.getAcceptedSmoke(),
                    "Actual Oven burn/idle loss or12mB world-phase source smoke failed native capture");
            h.assertTrue(actualCoalAsh == 1 && ash.getFuelAshReceived(AshKind.COAL) == 2000 && ash.getFuelAshRemainder(AshKind.COAL) == 0
                    && ash.getFuelAshItems(AshKind.COAL) == 1 && be.getDeliveredAsh(AshKind.COAL) == 2000, "Oven divided source ash by0.125 or invented/lost actual coal ash");
            MainRegistry.LOGGER.info("HBM_SOLID_HEATER_OVEN_ASH_SMOKE_PASS finiteCoalOne=true natural251Epochs=true generated251kTU=true sourceIdleLoss=true actual2000BaseTimeCoalAsh=true actualNativeDuctChimneyCapture=true phaseCorrectTwelveMbSmoke=true noGlobalPollution=true"); h.succeed();
        });
    }
    @GameTest(template="chimney_facility", batch="solid_fuel_heater", timeoutTicks=600)
    public static void realFiniteFireboxFuelDrivesAboveCoreCombinationWithoutElectricalOrInjectedHeat(GameTestHelper h) {
        var be = place(h, new BlockPos(12, 2, 12), false, Direction.NORTH); feed(h, be, new ItemStack(Items.COAL));
        var local = new BlockPos(12, 3, 12); h.setBlock(local, ModBlocks.COMBINATION_OVEN.get());
        var oven = (MachineCombinationOvenBlockEntity) h.getBlockEntity(local);
        h.assertTrue(oven.isFacilityReady() && oven.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new)
                .insertItem(0, new ItemStack(ModItems.CRUDE_TAR.get()), false).isEmpty(), "Actual full Combination consumer refused source tar");
        long[] paid = {0}, seen = {Long.MIN_VALUE};
        CombinationThermalTestDriver.observe(h, () -> { ledger(h, be); long epoch = oven.getLastProcessEpoch(); if (epoch > seen[0]) { seen[0] = epoch; paid[0] += oven.getLastHeatConsumed(); } });
        CombinationThermalTestDriver.when(h, () -> !oven.getInventory().getStackInSlot(1).isEmpty(), () -> {
            ledger(h, be);
            h.assertTrue(be.getConsumedFuelItems() == 1 && be.getExportedTU() > 20000 && be.getPulledTU() == 0
                    && paid[0] == 20000 && oven.getInventory().getStackInSlot(0).isEmpty() && oven.getInventory().getStackInSlot(1).is(ModItems.PETROLEUM_COKE.get())
                    && oven.getInventory().getStackInSlot(1).getCount() == 1 && oven.getTank().isEmpty() && !oven.getCapability(ForgeCapabilities.ENERGY).isPresent(), "Genuine source firebox fuel did not pay exactly one real20kTU conversion");
            MainRegistry.LOGGER.info("HBM_SOLID_HEATER_FIREBOX_CONSUMER_PASS actualFiniteCoalFuel=true fullNineCellSource=true fullEighteenCellConsumer=true actualBelowCoreHeatTransfer=true exactTwentyThousandTUWork=true actualPetroleumCoke=true noFEOrHeatInjection=true"); h.succeed();
        });
    }
}
