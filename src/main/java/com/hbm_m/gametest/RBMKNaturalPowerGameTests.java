package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.FluidDuctBlock;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.BarrelSteelBlockEntity;
import com.hbm_m.blockentity.machines.FluidDuctBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlManualBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKHeaterBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKRodBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.item.rbmk.RBMKRodItem;
import com.hbm_m.main.MainRegistry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Earned nuclear heat through physical water/steam/spent ducts and actual FE export; no manual machine ticks. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class RBMKNaturalPowerGameTests {
    private static final BlockPos WEST = new BlockPos(1, 1, 3), CONTROL = new BlockPos(2, 1, 3), EAST = new BlockPos(3, 1, 3);
    private static final BlockPos HEATER = new BlockPos(2, 1, 2), SOURCE = new BlockPos(1, 0, 2);
    private static final BlockPos TURBINE = new BlockPos(5, 1, 2), SINK = new BlockPos(6, 1, 3);
    private static final int WATER = 4000;
    private static void column(GameTestHelper h, BlockPos pos, net.minecraft.world.level.block.Block block) {
        h.setBlock(pos, Blocks.AIR); h.setBlock(pos, block);
        ((RBMKColumnBlock) block).setPlacedBy(h.getLevel(), h.absolutePos(pos), block.defaultBlockState(), null, new ItemStack(block));
    }
    private static void ducts(GameTestHelper h, Fluid fluid, List<BlockPos> positions) {
        for (var pos : positions) {
            h.setBlock(pos, Blocks.AIR); h.setBlock(pos, ModBlocks.FLUID_DUCT.get());
            ((FluidDuctBlockEntity) h.getBlockEntity(pos)).setFluidType(fluid);
        }
        for (var pos : positions) {
            var at = h.absolutePos(pos);
            h.getLevel().setBlockAndUpdate(at, ((FluidDuctBlock) ModBlocks.FLUID_DUCT.get()).getConnectionState(h.getLevel(), at));
        }
    }
    @GameTest(template = "pwr_vessel", batch = "rbmk_natural_power", timeoutTicks = 1600)
    public static void freshFuelColdStartsActualExchangerSteamLoopExportsPaidFEAndScrams(GameTestHelper h) {
        column(h, WEST, ModBlocks.RBMK_ROD_MOD.get()); column(h, CONTROL, ModBlocks.RBMK_CONTROL.get());
        column(h, EAST, ModBlocks.RBMK_ROD_MOD.get()); column(h, HEATER, ModBlocks.RBMK_HEATER.get());
        var west = (RBMKRodBlockEntity) h.getBlockEntity(WEST); var east = (RBMKRodBlockEntity) h.getBlockEntity(EAST);
        var control = (RBMKControlManualBlockEntity) h.getBlockEntity(CONTROL);
        var heater = (RBMKHeaterBlockEntity) h.getBlockEntity(HEATER);
        h.assertTrue(west.heat == 20 && east.heat == 20 && heater.heat == 20, "Natural reactor inherited thermal probe state");
        west.load(new ItemStack(ModItems.RBMK_FUEL_LEU235.get())); east.load(new ItemStack(ModItems.RBMK_FUEL_LEU235.get()));
        west.setLidState(1); east.setLidState(1); control.setTarget(.1);
        double initialYield = RBMKRodItem.getYield(west.fuelSlot) + RBMKRodItem.getYield(east.fuelSlot);
        var id = new ItemStack(ModItems.FLUID_IDENTIFIER.get()); FluidIdentifierItem.setType(id, Fluids.WATER, true);
        heater.inventory.setItem(0, id);
        h.setBlock(SOURCE, Blocks.AIR); h.setBlock(SOURCE, ModBlocks.BARREL_STEEL.get());
        var source = (BarrelSteelBlockEntity) h.getBlockEntity(SOURCE);
        h.assertTrue(source.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new)
                .fill(new FluidStack(Fluids.WATER, WATER), IFluidHandler.FluidAction.EXECUTE) == WATER, "Real finite water source rejected feed");
        while (source.getMode() != 0) source.handleModeButton();
        h.setBlock(TURBINE, Blocks.AIR); h.setBlock(TURBINE, ModBlocks.STEAM_TURBINE.get());
        var turbine = (MachineSteamTurbineBlockEntity) h.getBlockEntity(TURBINE);
        h.setBlock(SINK, Blocks.AIR); h.setBlock(SINK, ModBlocks.BARREL_STEEL.get());
        var sink = (BarrelSteelBlockEntity) h.getBlockEntity(SINK);
        sink.getFluidTank().conform(ModFluids.SPENTSTEAM.getSource());
        while (sink.getMode() != 2) sink.handleModeButton();
        ducts(h, Fluids.WATER, List.of(HEATER.below()));
        ducts(h, ModFluids.STEAM.getSource(), List.of(HEATER.above(4), new BlockPos(3, 5, 2), new BlockPos(4, 5, 2),
                new BlockPos(4, 4, 2), new BlockPos(4, 3, 2), new BlockPos(4, 2, 2), new BlockPos(4, 1, 2)));
        ducts(h, ModFluids.SPENTSTEAM.getSource(), List.of(new BlockPos(6, 1, 2)));
        long[] last = {Long.MIN_VALUE}, exported = {0}; int[] epochs = {0}; boolean[] stopped = {false};
        CombinationThermalTestDriver.observe(h, () -> {
            long now = h.getLevel().getGameTime(); if (last[0] == now) return; last[0] = now; epochs[0]++;
            h.assertTrue(!west.isRemoved() && !east.isRemoved() && !heater.isRemoved(), "Finite cooled natural starter melted before useful power");
            long steam = (long) heater.outputTank.getFill() + turbine.getTanks()[0].getFill();
            long spent = (long) turbine.getTanks()[1].getFill() + sink.getFluidTank().getFill();
            long cold = (long) source.getFluidTank().getFill() + heater.inputTank.getFill();
            h.assertTrue(cold * 100 + steam + spent * 100 == WATER * 100L, "Natural nuclear loop created/lost water or steam");
            exported[0] += turbine.getCapability(ForgeCapabilities.ENERGY, Direction.EAST).orElseThrow(AssertionError::new).extractEnergy(10000, false);
            h.assertTrue(exported[0] + turbine.getEnergyStored() == spent * 200,
                    "Actual turbine FE is not paid by its retained normal-steam coproduct");
            if (epochs[0] % 200 == 0) MainRegistry.LOGGER.info("HBM_RBMK_NATURAL_POWER_PROGRESS epochs={} heat={}/{}/{} FE={}",
                    epochs[0], west.heat, east.heat, heater.heat, exported[0]);
        });
        CombinationThermalTestDriver.when(h, () -> !stopped[0] && epochs[0] >= 120 && exported[0] >= 2000, () -> {
            stopped[0] = true;
            h.assertTrue(RBMKRodItem.getYield(west.fuelSlot) + RBMKRodItem.getYield(east.fuelSlot) < initialYield,
                    "Useful reactor output did not consume genuine source fuel");
            h.setBlock(new BlockPos(2, 4, 4), Blocks.REDSTONE_BLOCK);
            CombinationThermalTestDriver.after(h, 12, () -> {
                h.assertTrue(control.level == 0 && control.targetLevel == 0 && west.lastFluxQuantity == 0 && east.lastFluxQuantity == 0,
                        "Real top-level redstone SCRAM did not stop the controlled neutron path");
                MainRegistry.LOGGER.info("HBM_RBMK_NATURAL_POWER_PASS freshLeu2=true coldStart20C=true actualWorldEpochs={} actualPhysicalDucts=true finiteVanillaWater4000=true sourceFirstHeatingStep=true realTurbineExportedFE={} exactWaterSteamSpentAndEnergyLedger=true fuelDepleted=true topRedstoneScram=true noManualMachineTicksOrHeatWorkInjection=true",
                        epochs[0], exported[0]); h.succeed();
            });
        });
    }
}
