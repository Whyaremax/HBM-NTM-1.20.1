package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineBatteryBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.blockentity.machines.icf.IcfLaserPartBlockEntity;
import com.hbm_m.block.machines.icf.IcfLaserComponentBlock.Kind;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Optional actual Mekanism Joules/FE transport: finite HBM batteries, genuine physical source ports, world ticks only. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class IcfMekanismGameTests {
    private static boolean enabled(GameTestHelper h){if(!Boolean.getBoolean("hbm_m.expectMekanism")){h.succeed();return false;}h.assertTrue(ModList.get().isLoaded("mekanism"),"Required actual Mekanism runtime absent");return true;}
    private static MachineBatteryBlockEntity battery(GameTestHelper h,BlockPos at,long paid){h.getLevel().setBlock(at,ModBlocks.MACHINE_BATTERY.get().defaultBlockState(),3);var source=(MachineBatteryBlockEntity)h.getLevel().getBlockEntity(at);source.modeOnNoSignal=source.modeOnSignal=2;source.setEnergyStored(paid);return source;}
    @SuppressWarnings({"rawtypes","unchecked"})
    private static void cable(GameTestHelper h,BlockPos at,Direction sourceFace){
        var block=BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("mekanism","basic_universal_cable"));h.assertTrue(block!=Blocks.AIR,"Real Mekanism basic Universal Cable missing");
        h.getLevel().setBlock(at,block.defaultBlockState(),3);
        try{var tile=h.getLevel().getBlockEntity(at);Object transmitter=tile.getClass().getMethod("getTransmitter").invoke(tile);Class<? extends Enum> type=(Class<? extends Enum>)Class.forName("mekanism.common.lib.transmitter.ConnectionType");Object pull=Enum.valueOf(type,"PULL");transmitter.getClass().getMethod("setConnectionTypeRaw",Direction.class,type).invoke(transmitter,sourceFace,pull);transmitter.getClass().getMethod("onModeChange",Direction.class).invoke(transmitter,sourceFace);transmitter.getClass().getMethod("refreshConnections").invoke(transmitter);}
        catch(ReflectiveOperationException failure){throw new AssertionError("Cannot configure actual Universal Cable PULL source face",failure);}
    }

    @GameTest(template="fusion_facility",batch="pressure_oil_actual_mekanism",timeoutTicks=240)
    public static void actualUniversalCablePaysOneFiniteVacuumReactionThroughItsSourceCornerFace(GameTestHelper h){
        if(!enabled(h))return;
        var machine=PressureOilGameTests.vacuum(h,new BlockPos(12,1,12),Direction.NORTH);
        // This test isolates the actual third-party cable. Separate progression
        // tests earn this pressure through two genuine Compressor stages.
        h.assertTrue(machine.transferFluid(com.hbm_m.inventory.fluid.ModFluids.CRUDE_OIL.getSource(),2,100)==0,"Finite native P2 cable-test feed rejected");
        var at=machine.getBlockPos().offset(1,0,1);var port=h.getLevel().getBlockEntity(at);
        var power=port.getCapability(ForgeCapabilities.ENERGY,Direction.EAST).orElseThrow(AssertionError::new);
        h.assertTrue(power.canReceive()&&!power.canExtract()&&!port.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER,Direction.EAST).isPresent(),"Vacuum corner face exported its consumed power");
        var wire=at.east();var source=battery(h,wire.east(),10000);cable(h,wire,Direction.EAST);
        h.succeedWhen(()->{
            var t=machine.getAllTanks();h.assertTrue(source.getEnergyStored()==0&&machine.getEnergyStored()==0&&machine.getCompletedBatches()==1&&t[0].isEmpty()
                    &&t[1].getFill()==40&&t[2].getFill()==25&&t[3].getFill()==20&&t[4].getFill()==15,"Actual Mekanism cable did not pay the finite10kHE Vacuum invoice");
            h.assertTrue(power.extractEnergy(1,false)==0,"Vacuum leaked an electrical output after processing");
            MainRegistry.LOGGER.info("HBM_VACUUM_MEKANISM_PORT_PASS actualUniversalCable=true physicalCornerFace=true finiteBattery10000=true sourceFourCoproducts40_25_20_15=true noElectricalExport=true");
        });
    }

    @GameTest(template="fusion_facility",batch="pressure_oil_actual_mekanism",timeoutTicks=240)
    public static void actualUniversalCablePaysOneHydroReactionAndKeepsItsConverter(GameTestHelper h){
        if(!enabled(h))return;
        var machine=PressureOilGameTests.hydro(h,new BlockPos(12,1,12),Direction.NORTH);
        var at=machine.getBlockPos().offset(1,0,1);var port=h.getLevel().getBlockEntity(at);
        h.assertTrue(port.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.EAST).orElseThrow(AssertionError::new)
                .fill(new net.minecraftforge.fluids.FluidStack(com.hbm_m.inventory.fluid.ModFluids.CRUDE_OIL.getSource(),100),net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE)==100
                &&machine.transferFluid(com.hbm_m.inventory.fluid.ModFluids.HYDROGEN.getSource(),1,5)==0,"Finite actual-pressure Hydro cable-test ingredients rejected");
        machine.getInventory().setStackInSlot(10,new ItemStack(ModItems.CATALYTIC_CONVERTER.get()));
        var power=port.getCapability(ForgeCapabilities.ENERGY,Direction.EAST).orElseThrow(AssertionError::new);
        h.assertTrue(power.canReceive()&&!power.canExtract()&&!port.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER,Direction.EAST).isPresent(),"Hydro corner face exported its consumed power");
        var wire=at.east();var source=battery(h,wire.east(),20000);cable(h,wire,Direction.EAST);
        h.succeedWhen(()->{
            var t=machine.getAllTanks();h.assertTrue(source.getEnergyStored()==0&&machine.getEnergyStored()==0&&machine.getCompletedBatches()==1&&t[0].isEmpty()&&t[1].isEmpty()
                    &&t[2].getFill()==90&&t[3].getFill()==15&&machine.getInventory().getStackInSlot(10).getCount()==1,"Actual Mekanism cable did not pay20kHE with all Hydro products and retained converter");
            h.assertTrue(power.extractEnergy(1,false)==0,"Hydro leaked an electrical output after processing");
            MainRegistry.LOGGER.info("HBM_HYDRO_MEKANISM_PORT_PASS actualUniversalCable=true physicalCornerFace=true finiteBattery20000=true oil100HydrogenP1_5=true oilDs90Sour15=true converterRetained=true noElectricalExport=true");
        });
    }

    @GameTest(template="fusion_facility",batch="icf_actual_mekanism",timeoutTicks=240)
    public static void actualUniversalCablePaysFiveFiniteReformerReactionsThroughARealSidePort(GameTestHelper h){
        if(!enabled(h))return;
        var machine=ReformerGameTests.build(h,new BlockPos(12,1,12),Direction.NORTH);
        machine.getInventory().setStackInSlot(10,new ItemStack(ModItems.CATALYTIC_CONVERTER.get()));
        var at=machine.getBlockPos().east(2);var port=h.getLevel().getBlockEntity(at);
        var fluid=port.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.EAST).orElseThrow(AssertionError::new);
        h.assertTrue(fluid.fill(new net.minecraftforge.fluids.FluidStack(com.hbm_m.inventory.fluid.ModFluids.NAPHTHA.getSource(),500),net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE)==500,"Reformer rejected finite source500naphtha through physical port");
        var power=port.getCapability(ForgeCapabilities.ENERGY,Direction.EAST).orElseThrow(AssertionError::new);
        h.assertTrue(power.canReceive()&&!power.canExtract()&&power.extractEnergy(1,false)==0&&!port.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).isPresent(),"Reformer physical port exported consumed energy");
        var wire=at.east();var source=battery(h,wire.east(),100000);cable(h,wire,Direction.EAST);
        h.succeedWhen(()->{
            var tanks=machine.getAllTanks();
            h.assertTrue(source.getEnergyStored()==0&&machine.getEnergyStored()==0&&tanks[0].isEmpty()&&tanks[1].getFill()==250&&tanks[2].getFill()==75&&tanks[3].getFill()==50,"Actual Mekanism Joules/FE did not pay exact100kHE/five Reformer batches");
            h.assertTrue(machine.getInventory().getStackInSlot(10).is(ModItems.CATALYTIC_CONVERTER.get())&&machine.getInventory().getStackInSlot(10).getCount()==1,"Actual cable-driven Reformer consumed its reusable catalyst");
            MainRegistry.LOGGER.info("HBM_REFORMER_MEKANISM_PORT_PASS actualUniversalCable=true physicalSidePort=true finiteBattery100000=true naphtha500=true reformate250=true petroleum75=true hydrogen50=true reusableCatalyst=true noElectricalExport=true");
        });
    }

    @GameTest(template="fusion_facility",batch="icf_actual_mekanism",timeoutTicks=240)
    public static void realUniversalCablePaysExactlyFiniteOpticalHeThroughLaserPortAndNeverFeedsAnOrdinaryCasing(GameTestHelper h){
        if(!enabled(h))return;
        var laser=IcfLaserFixtures.build(h.getLevel(),h.absolutePos(new BlockPos(24,4,24)),Direction.NORTH);
        var portPos=IcfLaserFixtures.port(laser);var port=(IcfLaserPartBlockEntity)h.getLevel().getBlockEntity(portPos);
        var receiver=port.getCapability(ForgeCapabilities.ENERGY,Direction.DOWN).orElseThrow(AssertionError::new);
        h.assertTrue(receiver.canReceive()&&!receiver.canExtract()&&receiver.extractEnergy(1,false)==0&&!port.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).isPresent()&&!laser.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Laser PORT exported energy or controller bypassed physical source IO");
        var goodCable=portPos.below();var source=battery(h,goodCable.east(),100000);
        var badPos=laser.members().entrySet().stream().filter(entry->entry.getValue()==Kind.CASING).max(java.util.Comparator.comparingInt(entry->entry.getKey().getX())).orElseThrow().getKey();
        var badPart=(IcfLaserPartBlockEntity)h.getLevel().getBlockEntity(badPos);
        for(var side:Direction.values())h.assertTrue(!badPart.getCapability(ForgeCapabilities.ENERGY,side).isPresent()&&!badPart.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER,side).isPresent(),"Ordinary assembled casing exposed an electrical input");
        var blockedCable=badPos.east();var blockedSource=battery(h,blockedCable.east(),10000);
        h.getLevel().setBlock(laser.getBlockPos().north(),Blocks.BEDROCK.defaultBlockState(),3);
        // A real cable may buffer its own paid Joules even without an acceptor.
        // First energize ONLY the non-port network: the laser must receive/fire
        // zero, regardless of whether that unused10k stays in its battery or cable.
        cable(h,blockedCable,Direction.EAST);
        long[] epoch={Long.MIN_VALUE},spent={0};int[] ticks={0};boolean[] complete={false};
        h.onEachTick(()->{
            if(complete[0])return;ticks[0]++;long current=laser.getLastIcfTick();
            if(current!=epoch[0]){epoch[0]=current;long beam=laser.getBeamPower();spent[0]+=beam;if(beam>0)h.assertTrue(laser.getLaserLength()==1,"Finite real laser bypassed its bedrock optical obstruction");}
            h.assertTrue(h.getLevel().getBlockEntity(portPos)==port&&h.getLevel().getBlockEntity(laser.getBlockPos())==laser&&spent[0]>=0&&spent[0]+laser.getEnergyStored()+source.getEnergyStored()<=100000&&blockedSource.getEnergyStored()>=0&&blockedSource.getEnergyStored()<=10000,"Mekanism transport minted HE, lost physical ownership or fed an ordinary casing");
            if(ticks[0]<=40)h.assertTrue(spent[0]==0&&laser.getEnergyStored()==0&&source.getEnergyStored()==100000,"Actual powered non-port cable fed the laser before its real PORT was connected");
            if(ticks[0]==40)cable(h,goodCable,Direction.EAST);
            if(ticks[0]>=80&&source.getEnergyStored()==0&&laser.getEnergyStored()==0&&spent[0]==100000){
                complete[0]=true;h.assertTrue(receiver.extractEnergy(100000,false)==0&&h.getLevel().getBlockState(laser.getBlockPos().north()).is(Blocks.BEDROCK),"Mekanism charged an electrical generator or destroyed protected optics");
                MainRegistry.LOGGER.info("HBM_ICF_MEKANISM_PORT_PASS actualUniversalCable=true finitePortBattery100000=true exactPaidOptical100000=true separatelyPoweredCasingOptical0=true noElectricalExport=true");h.succeed();
            }
        });
    }

    @GameTest(template="fusion_facility",batch="pyro_actual_mekanism",timeoutTicks=340)
    public static void realUniversalCablePaysOriginalFourHundredThousandHePyroCycleThroughLateralPhysicalPort(GameTestHelper h){
        if(!enabled(h))return;
        var pyro=PyroOvenGameTests.build(h,new BlockPos(24,1,24),Direction.NORTH);pyro.getInventory().setStackInSlot(1,new ItemStack(ModItems.COAL_TAR.get(),4));
        var at=pyro.getBlockPos().west(2);var port=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(at);var power=port.getCapability(ForgeCapabilities.ENERGY,Direction.WEST).orElseThrow(AssertionError::new);
        h.assertTrue(power.canReceive()&&!power.canExtract()&&power.extractEnergy(1,false)==0&&!port.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER,Direction.WEST).isPresent(),"Pyro real lateral port exported FE or accepted the wrong electrical role");
        var blank=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(pyro.getBlockPos().east());for(var side:Direction.values())h.assertTrue(!blank.getCapability(ForgeCapabilities.ENERGY,side).isPresent(),"Pyro unmarked body gained a direct energy input");
        var wire=at.west();var source=battery(h,wire.west(),400000);cable(h,wire,Direction.WEST);
        h.succeedWhen(()->{
            h.assertTrue(h.getLevel().getBlockEntity(at)==port&&h.getLevel().getBlockEntity(pyro.getBlockPos())==pyro,"Another test replaced the actual Pyro/cable fixture");
            h.assertTrue(source.getEnergyStored()==0&&pyro.getEnergyStored()==0&&pyro.getProgressTicks()==0&&pyro.getInventory().getStackInSlot(1).isEmpty()&&pyro.getInventory().getStackInSlot(2).is(ModItems.SOOT_POWDER.get())&&pyro.getInventory().getStackInSlot(2).getCount()==1&&pyro.getTanks()[1].getFill()==1000&&pyro.getTanks()[2].getFill()==250,"Actual Mekanism Joules/FE did not pay exact400kHE physical Pyro bill: battery="+source.getEnergyStored()+", oven="+pyro.getEnergyStored()+", progress="+pyro.getProgressTicks()+", soot="+pyro.getInventory().getStackInSlot(2));
            h.assertTrue(power.extractEnergy(400000,false)==0,"Electric Pyro cycle exported power");MainRegistry.LOGGER.info("HBM_PYROOVEN_MEKANISM_PORT_PASS actualUniversalCable=true lateralPort=true finiteBattery400000=true original40Ticks=true soot1=true co2_1000=true h2_250=true noElectricalExport=true");
        });
    }

    @GameTest(template="solar_facility",batch="solidifier_actual_mekanism",timeoutTicks=340)
    public static void realUniversalCablePaysFiniteSolidifierInvoiceThroughItsPhysicalSidePort(GameTestHelper h){
        if(!enabled(h))return;
        var local=new BlockPos(18,1,18);h.setBlock(local,ModBlocks.SOLIDIFIER.get());
        var machine=(com.hbm_m.blockentity.machines.MachineSolidifierBlockEntity)h.getBlockEntity(local);
        h.assertTrue(machine.isFacilityReady(),"Actual original36-cell Solidifier failed formation");
        h.assertTrue(machine.setSelectedFluid(com.hbm_m.inventory.fluid.ModFluids.WATZ.getSource()),"Real empty Solidifier refused explicit WATZ selection");
        var fluid=machine.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);
        h.assertTrue(fluid.fill(new net.minecraftforge.fluids.FluidStack(com.hbm_m.inventory.fluid.ModFluids.WATZ.getSource(),1000),net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE)==1000,"Actual Solidifier bottom port rejected finite WATZ input");
        var at=machine.getBlockPos().west().above();var port=h.getLevel().getBlockEntity(at);
        var power=port.getCapability(ForgeCapabilities.ENERGY,Direction.WEST).orElseThrow(AssertionError::new);
        h.assertTrue(power.canReceive()&&!power.canExtract()&&power.extractEnergy(25000,false)==0,"Solidifier side port exported energy");
        var wire=at.west();var source=battery(h,wire.west(),25000);cable(h,wire,Direction.WEST);
        h.succeedWhen(()->{
            h.assertTrue(machine.getInventory().getStackInSlot(0).is(ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.MUD).get())&&machine.getInventory().getStackInSlot(0).getCount()==1&&source.getEnergyStored()==0&&machine.getEnergyStored()==0,"Actual Mekanism Joules/FE did not pay the exact25kHE Solidifier invoice");
            h.assertTrue(fluid.getFluidInTank(0).isEmpty(),"Solidifier failed to consume exactly1000mB finite WATZ");
            MainRegistry.LOGGER.info("HBM_SOLIDIFIER_MEKANISM_PORT_PASS actualUniversalCable=true physicalSidePort=true finiteBattery25000=true watz1000=true actualMud1=true noElectricalExport=true");
        });
    }
}

