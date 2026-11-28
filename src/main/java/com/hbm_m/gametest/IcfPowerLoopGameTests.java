package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.MachineBatteryBlockEntity;
import com.hbm_m.blockentity.machines.MachineIndustrialBoilerBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamCondenserBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.industrial.IcfPelletItem;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.IcfFuel;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Actual physical laser payment -> finite pellet reaction -> closed primary/secondary useful-power loops. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class IcfPowerLoopGameTests {
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    private static int transfer(IFluidHandler source,IFluidHandler target,Fluid type,int limit){
        var offered=source.drain(new FluidStack(type,limit),SIMULATE);if(offered.isEmpty())return 0;int accepted=target.fill(offered,SIMULATE);if(accepted<=0)return 0;
        var paid=source.drain(new FluidStack(type,accepted),EXECUTE);if(paid.getFluid()!=type||paid.getAmount()!=accepted||target.fill(paid,EXECUTE)!=accepted)throw new AssertionError("ICF actual primary/secondary port transfer lost material");return accepted;
    }
    @GameTest(template="fusion_facility",batch="icf_useful_power",timeoutTicks=300)
    public static void actualPaidOpticsAndFreshPelletDriveClosedSodiumSteamAndExportableTurbinePower(GameTestHelper h){
        var vessel=IcfVesselGameTests.build(h,new BlockPos(24,1,32),Direction.NORTH);
        vessel.getInventory().setStackInSlot(0,IcfPelletItem.create(IcfFuel.DEUTERIUM,IcfFuel.TRITIUM,false));
        var primary=vessel.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);
        h.assertTrue(primary.fill(new FluidStack(ModFluids.SODIUM.getSource(),64000),EXECUTE)==64000,"Actual ICF port rejected finite cold sodium");
        var north=IcfLaserFixtures.build(h.getLevel(),vessel.getBlockPos().north(13).above(3),Direction.SOUTH);
        var south=IcfLaserFixtures.build(h.getLevel(),vessel.getBlockPos().south(13).above(3),Direction.NORTH);
        var heatPos=new BlockPos(42,1,32);h.setBlock(heatPos,ModBlocks.HEATEX.get());var exchanger=(HeatExBlockEntity)h.getBlockEntity(heatPos);
        h.assertTrue(exchanger.configureFluid(ModFluids.SODIUM_HOT.getSource())&&exchanger.configure(1000,1),"Actual exchanger cannot select source hot-sodium cooling trait");
        h.setBlock(heatPos.above(),ModBlocks.INDUSTRIAL_BOILER.get());var boiler=(MachineIndustrialBoilerBlockEntity)h.getBlockEntity(heatPos.above());
        var turbinePos=new BlockPos(50,1,32);h.setBlock(turbinePos,ModBlocks.STEAM_TURBINE.get());var turbine=(MachineSteamTurbineBlockEntity)h.getBlockEntity(turbinePos);
        var condenserPos=new BlockPos(56,1,44);h.setBlock(condenserPos,ModBlocks.STEAM_CONDENSER.get());var condenser=(MachineSteamCondenserBlockEntity)h.getBlockEntity(condenserPos);
        var exchangePort=exchanger.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var water=boiler.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.NORTH).orElseThrow(AssertionError::new);var steam=boiler.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).orElseThrow(AssertionError::new);
        var turbinePort=turbine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var condenserPort=condenser.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var electrical=turbine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(water.fill(new FluidStack(Fluids.WATER,32000),EXECUTE)==32000&&vessel.getHeat()==0&&vessel.getTanks()[1].isEmpty()&&exchanger.getHeatStored()==0&&boiler.getThermalUnits()==0&&boiler.getEnergyStored()==0&&boiler.getSteamAmount()==0&&turbine.getEnergyStored()==0,"ICF useful-power fixture injected heat, steam or electricity");
        for(var laser:new com.hbm_m.blockentity.machines.icf.MachineIcfControllerBlockEntity[]{north,south})h.assertTrue(h.getLevel().getBlockEntity(IcfLaserFixtures.port(laser)).getCapability(ForgeCapabilities.ENERGY,Direction.DOWN).orElseThrow(AssertionError::new).receiveEnergy(15000000,false)==15000000,"Actual optical PORT rejected finite15MHE");
        long[] flows=new long[5],last={Long.MIN_VALUE};int[] ticks={0};boolean[] finished={false};
        h.onEachTick(()->{
            if(finished[0]||last[0]==h.getLevel().getGameTime())return;last[0]=h.getLevel().getGameTime();ticks[0]++;
            flows[0]+=transfer(primary,exchangePort,ModFluids.SODIUM_HOT.getSource(),1000);
            flows[1]+=transfer(exchangePort,primary,ModFluids.SODIUM.getSource(),1000);
            flows[2]+=transfer(steam,turbinePort,ModFluids.STEAM.getSource(),1000);
            flows[3]+=transfer(turbinePort,condenserPort,ModFluids.SPENTSTEAM.getSource(),1000);
            transfer(condenserPort,water,Fluids.WATER,8000);flows[4]+=electrical.extractEnergy(100000,false);
            long sodium=(long)vessel.getTanks()[0].getFill()+vessel.getTanks()[1].getFill()+exchanger.getTanks()[0].getFill()+exchanger.getTanks()[1].getFill();
            long secondary=100L*boiler.getWaterAmount()+boiler.getSteamAmount()+turbine.getTanks()[0].getFill()+100L*(turbine.getTanks()[1].getFill()+condenser.getTanks()[0].getFill()+condenser.getTanks()[1].getFill());
            h.assertTrue(sodium==64000&&secondary==3200000&&exchanger.getEnergyStored()==0&&boiler.getEnergyStored()==0&&!vessel.canReceive(),"ICF primary/secondary inventory lost mass or consumed hidden electric heating: sodium="+sodium+", waterEquivalent="+secondary);
            if(ticks[0]>=100){
                h.assertTrue(north.getEnergyStored()==0&&south.getEnergyStored()==0&&IcfPelletItem.getDepletion(vessel.getInventory().getStackInSlot(5))==30000000&&vessel.getTanks()[2].getFill()==1&&flows[0]>0&&flows[1]>0&&flows[2]>0&&flows[3]>0&&flows[4]>0,"Genuine paid ICF fuel did not export useful turbine power: hot="+flows[0]+", cold="+flows[1]+", steam="+flows[2]+", spent="+flows[3]+", FE="+flows[4]);
                finished[0]=true;vessel.setRecoveryPaused(true);north.setRecoveryPaused(true);south.setRecoveryPaused(true);
                MainRegistry.LOGGER.info("HBM_ICF_POWER_LOOP_PASS actualOptics30M=true freshDt=true depletion30M=true injectedHeat=false primarySodium64000=true secondaryWater32000=true hot={} returned={} steam={} spent={} exportedFE={}",flows[0],flows[1],flows[2],flows[3],flows[4]);h.succeed();
            }
        });
    }

    @GameTest(template = "fusion_facility", batch = "icf_rated_power", timeoutTicks = 100)
    public static void cooledFusionExportsOneTrillionThroughTheBottomCableInOneTick(GameTestHelper h) {
        long rated = 1_000_000_000_000L;
        var core = new BlockPos(24, 2, 32);
        var vessel = IcfVesselGameTests.build(h, core, Direction.NORTH);
        var port = vessel.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER, Direction.DOWN).orElseThrow(AssertionError::new);
        var fe = vessel.getCapability(ForgeCapabilities.ENERGY, Direction.DOWN).orElseThrow(AssertionError::new);
        h.assertTrue(!fe.canReceive() && fe.receiveEnergy(1, false) == 0
                && !vessel.getCapability(ForgeCapabilities.ENERGY, Direction.NORTH).isPresent()
                && port.getProvideSpeed() == rated && port.getEnergyStored() == 0, "ICF bottom port is not an empty, output-only connection");
        vessel.getInventory().setStackInSlot(0, IcfPelletItem.create(IcfFuel.DEUTERIUM, IcfFuel.TRITIUM, false));
        var coolant = vessel.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.DOWN).orElseThrow(AssertionError::new);
        h.assertTrue(coolant.fill(new FluidStack(ModFluids.SODIUM.getSource(), 64_000), EXECUTE) == 64_000,
                "Rated ICF fixture rejected cold sodium");
        var north = IcfLaserFixtures.build(h.getLevel(), vessel.getBlockPos().north(13).above(3), Direction.SOUTH);
        var south = IcfLaserFixtures.build(h.getLevel(), vessel.getBlockPos().south(13).above(3), Direction.NORTH);
        var banks = new ArrayList<MachineBatteryBlockEntity>();
        for (int x = 0; x <= 10; x++) {
            var wire = core.below().east(x);
            h.setBlock(wire, ModBlocks.WIRE_COATED.get());
            if (x == 0) continue;
            var bankPos = wire.below();
            h.setBlock(bankPos, ModBlocks.MACHINE_BATTERY_DINEUTRONIUM.get());
            var bank = (MachineBatteryBlockEntity) h.getBlockEntity(bankPos);
            bank.modeOnNoSignal = 1;
            banks.add(bank);
        }
        h.runAfterDelay(3, () -> {
            for (var laser : java.util.List.of(north, south)) {
                var input = h.getLevel().getBlockEntity(IcfLaserFixtures.port(laser))
                        .getCapability(ForgeCapabilities.ENERGY, Direction.DOWN).orElseThrow(AssertionError::new);
                h.assertTrue(input.receiveEnergy(15_000_000, false) == 15_000_000, "Physical laser port rejected its paid pulse");
            }
        });
        h.succeedWhen(() -> {
            long delivered = banks.stream().mapToLong(MachineBatteryBlockEntity::getEnergyStored).sum();
            h.assertTrue(delivered > 0, "Waiting for native ICF output");
            h.assertTrue(delivered == rated && port.getEnergyStored() == 0
                    && north.getEnergyStored() == 0 && south.getEnergyStored() == 0
                    && IcfPelletItem.getDepletion(vessel.getInventory().getStackInSlot(5)) == 30_000_000
                    && vessel.getTanks()[1].getFill() > 0, "A cooled, paid ICF pulse did not deliver the full rating on its first cable tick");
            MainRegistry.LOGGER.info("HBM_ICF_RATED_POWER_PASS firstCableTickFE={} physicalLaserPaymentFE=30000000", delivered);
        });
    }
}

