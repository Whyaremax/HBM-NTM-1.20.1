package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineLargeTurbineBlock;
import com.hbm_m.blockentity.machines.MachineIndustrialBoilerBlockEntity;
import com.hbm_m.blockentity.machines.MachineLargeTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamCondenserBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.fekal_electric.ModBatteryItem;
import com.hbm_m.item.liquids.FluidBarrelItem;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.multiblock.MultiblockBlockItem;
import com.hbm_m.multiblock.PartRole;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class LargeTurbineGameTests {
    private static final BlockPos POS=new BlockPos(9,1,5);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    private static MachineLargeTurbineBlockEntity place(GameTestHelper h){return place(h,Direction.NORTH);}
    private static MachineLargeTurbineBlockEntity place(GameTestHelper h,Direction facing){
        h.setBlock(POS,Blocks.AIR);h.setBlock(POS,ModBlocks.MACHINE_LARGE_TURBINE.get().defaultBlockState().setValue(MachineLargeTurbineBlock.FACING,facing));
        return (MachineLargeTurbineBlockEntity)h.getBlockEntity(POS);
    }
    private static IFluidHandler fluids(MachineLargeTurbineBlockEntity be){return be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);}
    private static void tick(MachineLargeTurbineBlockEntity be){MachineLargeTurbineBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}

    @GameTest(template="silex_beam",batch="large_turbine")
    public static void originalCeilingOfWholeOperationsAndAllFourCoolingStagesAreReal(GameTestHelper h){
        int[] feed={99,100,501,600},used={0,100,100,200};
        for(int i=0;i<feed.length;i++){
            var be=place(h);fluids(be).fill(new FluidStack(ModFluids.STEAM.getSource(),feed[i]),EXECUTE);tick(be);
            h.assertTrue(be.isFacilityReady()&&be.getTanks()[0].getFill()==feed[i]-used[i]&&be.getTanks()[1].getFill()==used[i]/100
                    &&be.getEnergyStored()==used[i]*2L&&be.getLastInput()==used[i]&&be.isActive()==(used[i]>0),"Large turbine did not use ceil(wholeOps/5): feed="+feed[i]);
        }
        var inputs=List.of(ModFluids.STEAM.getSource(),ModFluids.HOTSTEAM.getSource(),ModFluids.SUPERHOTSTEAM.getSource(),ModFluids.ULTRAHOTSTEAM.getSource());
        var outputs=List.of(ModFluids.SPENTSTEAM.getSource(),ModFluids.STEAM.getSource(),ModFluids.HOTSTEAM.getSource(),ModFluids.SUPERHOTSTEAM.getSource());
        int[] amount={100,1,1,1},produced={1,10,10,10};long[] power={200,2,18,120};
        for(int stage=0;stage<inputs.size();stage++){
            var be=place(h);var fluid=fluids(be);
            h.assertTrue(fluid.fill(new FluidStack(inputs.get(stage),amount[stage]),EXECUTE)==amount[stage],"Actual cooling-stage feed rejected");tick(be);
            h.assertTrue(be.getTanks()[0].isEmpty()&&be.getTanks()[1].getStoredFluid()==outputs.get(stage)&&be.getTanks()[1].getFill()==produced[stage]
                    &&be.getEnergyStored()==power[stage]&&be.getLastPower()==power[stage],"Large turbine changed a cooling ratio or original100% efficiency");
            var drained=fluid.drain(produced[stage],EXECUTE);
            h.assertTrue(drained.getFluid()==outputs.get(stage)&&drained.getAmount()==produced[stage],"Last full-stage drain lost fluid identity");
        }h.succeed();
    }

    @GameTest(template="silex_beam",batch="large_turbine")
    public static void originalOffsetFootprintAndThreeFluidRearEnergyPortsWorkInAllFourRotations(GameTestHelper h){
        for(var facing:new Direction[]{Direction.NORTH,Direction.SOUTH,Direction.EAST,Direction.WEST}){
            var be=place(h,facing);var core=be.getBlockPos();var block=(MachineLargeTurbineBlock)be.getBlockState().getBlock();int parts=0;
            h.assertTrue(block.getOffset()==1&&new ItemStack(block).getItem() instanceof MultiblockBlockItem,"Original facade offset lost or published item ID changed");
            for(var local:block.getStructureHelper().getStructureMap().keySet()){
                var at=block.getStructureHelper().getRotatedPos(core,local,facing);if(at.equals(core))continue;
                h.assertTrue(h.getLevel().getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part&&core.equals(part.getControllerPos()),"Large turbine lacks an owned physical part");parts++;
            }
            h.assertTrue(parts==29&&be.isFacilityReady()&&be.getTanks()[0].getCapacityMb()==512_000
                    &&be.getTanks()[1].getCapacityMb()==10_240_000&&be.getMaxEnergyStored()==100_000_000,"Original large-turbine body or capacities changed");
            var right=facing.getClockWise();
            for(var side:new Direction[]{facing,right,right.getOpposite()}){
                var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(core.relative(side));
                h.assertTrue(part.getPartRole()==PartRole.FLUID_CONNECTOR,"Original fluid port has wrong role");
                var fluid=part.getCapability(ForgeCapabilities.FLUID_HANDLER,side).orElseThrow(AssertionError::new);
                h.assertTrue(fluid.fill(new FluidStack(ModFluids.STEAM.getSource(),100),EXECUTE)==100
                        &&!part.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).isPresent()
                        &&!part.getCapability(ForgeCapabilities.ENERGY,side).isPresent(),"Physical fluid port lost role or sidedness");
            }
            var rear=facing.getOpposite();var part=h.getLevel().getBlockEntity(core.relative(rear,3));
            var power=part.getCapability(ForgeCapabilities.ENERGY,rear).orElseThrow(AssertionError::new);
            h.assertTrue(!part.getCapability(ForgeCapabilities.FLUID_HANDLER,rear).isPresent()
                    &&!part.getCapability(ForgeCapabilities.ENERGY,Direction.UP).isPresent(),"Rear power port gained fluid/vertical faces");
            for(int time=0;time<3;time++)tick(be);
            h.assertTrue(be.getTanks()[0].isEmpty()&&be.getTanks()[1].getFill()==3&&power.extractEnergy(600,false)==600,"Physical ports did not deliver all three finite steam bills");
            h.assertTrue(!be.getCapability(ForgeCapabilities.ITEM_HANDLER,Direction.DOWN).isPresent(),"Original non-item proxy gained an illicit item automation face");
        }h.succeed();
    }

    @GameTest(template="silex_beam",batch="large_turbine")
    public static void fullElectricalAndFluidBuffersHoldWholeBatchesAndNeverDeleteStoredPower(GameTestHelper h){
        var be=place(h);var fluid=fluids(be);fluid.fill(new FluidStack(ModFluids.STEAM.getSource(),100),EXECUTE);be.setEnergyStored(100_000_000);
        for(int time=0;time<100;time++)tick(be);
        h.assertTrue(be.getEnergyStored()==100_000_000&&be.getTanks()[0].getFill()==100&&be.getTanks()[1].isEmpty(),"Legacy5% deletion or full-buffer steam loss survived port");
        var power=be.getCapability(ForgeCapabilities.ENERGY,Direction.SOUTH).orElseThrow(AssertionError::new);
        power.extractEnergy(199,false);tick(be);
        h.assertTrue(be.getTanks()[0].getFill()==100,"Insufficient FE room consumed a partial operation");power.extractEnergy(1,false);tick(be);
        h.assertTrue(be.getEnergyStored()==100_000_000&&be.getTanks()[0].isEmpty()&&be.getTanks()[1].getFill()==1,"Exact200HE room did not admit one complete operation");
        fluid.drain(1,EXECUTE);be.getTanks()[1].fillMb(ModFluids.SPENTSTEAM.getSource(),10_240_000);
        fluid.fill(new FluidStack(ModFluids.STEAM.getSource(),100),EXECUTE);be.setEnergyStored(0);tick(be);
        h.assertTrue(be.getTanks()[0].getFill()==100&&be.getTanks()[1].getFill()==10_240_000&&be.getEnergyStored()==0,"Full output lost steam");
        fluid.drain(10_240_000,EXECUTE);be.getTanks()[1].conform(Fluids.LAVA);be.getTanks()[1].fillMb(Fluids.LAVA,250);tick(be);
        h.assertTrue(be.getTanks()[0].getFill()==100&&be.getTanks()[1].getStoredFluid()==Fluids.LAVA&&be.getTanks()[1].getFill()==250
                &&fluid.fill(new FluidStack(ModFluids.HOTSTEAM.getSource(),1),EXECUTE)==0&&!be.configureInput(ModFluids.HOTSTEAM.getSource()),"Incompatible retained output was erased/retyped");
        h.assertTrue(fluid.drain(250,EXECUTE).getFluid()==Fluids.LAVA,"Retained invalid output cannot be recovered");tick(be);
        h.assertTrue(be.getTanks()[0].isEmpty()&&be.getEnergyStored()==200,"Removing the output obstruction did not resume processing");h.succeed();
    }

    @GameTest(template="silex_beam",batch="large_turbine")
    public static void simulationNativePressureAndRawCapabilitiesRemainConservativeAcrossRevival(GameTestHelper h){
        var be=place(h);var fluid=fluids(be);var saved=be.saveWithoutMetadata();
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.HOTSTEAM.getSource(),1),SIMULATE)==1&&saved.equals(be.saveWithoutMetadata()),"Simulated selection mutated turbine state");
        h.assertTrue(be.transferFluid(ModFluids.HOTSTEAM.getSource(),1,10)==10&&be.transferFluid(Fluids.WATER,0,10)==10
                &&be.transferFluid(ModFluids.HOTSTEAM.getSource(),0,1)==0,"Native API lost/accepted invalid feed");tick(be);
        h.assertTrue(be.getFluidAvailable(ModFluids.STEAM.getSource(),0)==10&&be.getFluidAvailable(ModFluids.STEAM.getSource(),1)==0,"Native output confused pressure or stage");
        var visible=fluid.getFluidInTank(1);visible.setAmount(1);h.assertTrue(be.getTanks()[1].getFill()==10,"Fluid view leaked mutable storage");
        var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        var nativePower=be.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).orElseThrow(AssertionError::new);
        var items=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);var old=be.getCapability(ForgeCapabilities.FLUID_HANDLER);
        h.assertTrue(power.receiveEnergy(100,false)==0&&!be.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER).isPresent(),"Generator exposed energy input");
        be.invalidateCaps();be.reviveCaps();
        h.assertTrue(!old.isPresent()&&fluid.fill(new FluidStack(ModFluids.HOTSTEAM.getSource(),1),EXECUTE)==0&&fluid.drain(10,EXECUTE).isEmpty()
                &&power.extractEnergy(2,false)==0&&nativePower.extractEnergy(2,false)==0
                &&items.insertItem(4,new ItemStack(ModItems.BATTERY_LITHIUM.get()),false).getCount()==1,"Stale raw capability resurrected");
        h.assertTrue(fluids(be).drain(10,EXECUTE).getAmount()==10&&be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).extractEnergy(2,false)==2,"Fresh capability failed after revival");h.succeed();
    }

    @GameTest(template="silex_beam",batch="large_turbine")
    public static void snapshotsAndReloadPreserveFilledLegacyCapacitiesItemsAndAllExistingEnergy(GameTestHelper h){
        var be=place(h);be.getTanks()[0].changeTankSize(2_000_000);be.getTanks()[0].fillMb(ModFluids.STEAM.getSource(),1_500_000);
        be.getTanks()[1].changeTankSize(12_000_000);be.getTanks()[1].fillMb(ModFluids.SPENTSTEAM.getSource(),11_000_000);
        var battery=new ItemStack(ModItems.BATTERY_LITHIUM.get());ModBatteryItem.setEnergy(battery,1234);be.getInventory().setStackInSlot(4,battery);
        var snapshot=be.saveWithoutMetadata();snapshot.putLong("energy",150_000_000);var independent=snapshot.copy();
        tick(be);ModBatteryItem.setEnergy(battery,9999);be.getTanks()[1].drainMb(1000);
        h.assertTrue(snapshot.equals(independent),"Turbine inventory/fluid snapshot aliased later live mutation");
        var restored=new MachineLargeTurbineBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());restored.load(snapshot);
        h.assertTrue(restored.isFacilityReady()&&restored.getEnergyStored()==150_000_000&&restored.getMaxEnergyStored()>=150_000_000
                &&restored.getTanks()[0].getCapacityMb()==2_000_000&&restored.getTanks()[0].getFill()==1_500_000
                &&restored.getTanks()[1].getCapacityMb()==12_000_000&&restored.getTanks()[1].getFill()==11_000_000
                &&ModBatteryItem.getEnergy(restored.getInventory().getStackInSlot(4))==1234,"Reload clamped energy or shrank a filled pre-upgrade tank");
        long words=0;for(int i=0;i<4;i++)words|=(long)restored.getData().get(i)<<(i*16);
        h.assertTrue(words==150_000_000,"Menu telemetry truncated the actual100M-scale buffer");h.succeed();
    }

    @GameTest(template="silex_beam",batch="large_turbine")
    public static void realContainerAndBatterySlotsKeepBothFluidBillsAndNeverDischargeFuelIntoGeneration(GameTestHelper h){
        var be=place(h);var battery=new ItemStack(ModItems.BATTERY_LITHIUM.get());ModBatteryItem.setEnergy(battery,1000);be.getInventory().setStackInSlot(4,battery);tick(be);
        h.assertTrue(be.getEnergyStored()==0&&ModBatteryItem.getEnergy(battery)==1000,"Generator discharged battery into itself");
        fluids(be).fill(new FluidStack(ModFluids.STEAM.getSource(),100),EXECUTE);tick(be);
        h.assertTrue(be.getEnergyStored()==0&&ModBatteryItem.getEnergy(battery)==1200,"Actual turbine energy did not charge its item");
        be.getInventory().setStackInSlot(4,ItemStack.EMPTY);fluids(be).drain(1,EXECUTE);
        var input=new ItemStack(ModItems.FLUID_BARREL.get());FluidBarrelItem.setFluid(input,dev.architectury.fluid.FluidStack.create(ModFluids.HOTSTEAM.getSource(),1600));
        be.getInventory().setStackInSlot(2,input);be.getInventory().setStackInSlot(5,new ItemStack(ModItems.FLUID_BARREL.get()));
        for(int time=0;time<100;time++)tick(be);
        var out=FluidBarrelItem.getFluid(be.getInventory().getStackInSlot(6));
        h.assertTrue(be.getTanks()[0].isEmpty()&&be.getTanks()[1].isEmpty()&&out.getFluid()==ModFluids.STEAM.getSource()&&out.getAmount()==16_000
                &&be.getEnergyStored()==3200&&be.getInventory().getStackInSlot(3).getCount()==1
                &&FluidBarrelItem.getFluid(be.getInventory().getStackInSlot(3)).isEmpty(),"Original seven-slot container cycle changed energy or fluid mass");h.succeed();
    }

    @GameTest(template="silex_beam",batch="large_turbine")
    public static void incompleteAndUnloadedFacilitiesCannotProcessOrForceTerrain(GameTestHelper h){
        var be=place(h);var block=(MachineLargeTurbineBlock)be.getBlockState().getBlock();var core=be.getBlockPos();
        var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(core.above());part.setControllerPos(core.above(20));be.refreshStructure();
        be.getTanks()[0].fillMb(ModFluids.STEAM.getSource(),100);tick(be);
        h.assertTrue(!be.isFacilityReady()&&be.getTanks()[0].getFill()==100&&be.getTanks()[1].isEmpty()&&be.getEnergyStored()==0,"Foreign/unowned part did not inhibit real processing");
        part.setControllerPos(core);be.refreshStructure();tick(be);h.assertTrue(be.getEnergyStored()==200,"Repaired owned footprint did not resume");
        var unloaded=new BlockPos(23_000_000,200,-23_000_000);h.assertTrue(!h.getLevel().hasChunkAt(unloaded),"No-force fixture terrain unexpectedly loaded");
        var detached=new MachineLargeTurbineBlockEntity(unloaded,be.getBlockState());detached.setLevel(h.getLevel());detached.getTanks()[0].fillMb(ModFluids.STEAM.getSource(),100);tick(detached);
        h.assertTrue(!detached.isFacilityReady()&&!h.getLevel().hasChunkAt(unloaded)&&detached.getTanks()[0].getFill()==100,"Facility validation forced unloaded chunks");
        var obstructed=POS.offset(15,0,0);h.setBlock(obstructed.above(),Blocks.BEDROCK);
        h.assertTrue(!block.canSurvive(be.getBlockState(),h.getLevel(),h.absolutePos(obstructed)),"Placement did not protect an occupied negative/upper footprint cell");h.succeed();
    }

    private static int transfer(IFluidHandler from,IFluidHandler to,int amount){
        var offer=from.drain(amount,SIMULATE);if(offer.isEmpty())return 0;int accepted=to.fill(offer,EXECUTE);var requested=offer.copy();requested.setAmount(accepted);
        var paid=from.drain(requested,EXECUTE);if(paid.getAmount()!=accepted||accepted>0&&paid.getFluid()!=offer.getFluid())throw new AssertionError("Finite large turbine loop lost fluid");return accepted;
    }
    @GameTest(template="silex_beam",batch="large_turbine")
    public static void finiteElectricBoilerLoopReturnsAllWaterWithoutGeneratingFreeElectricity(GameTestHelper h){
        var be=place(h);var boilerPos=new BlockPos(2,1,5);var condenserPos=new BlockPos(20,1,5);
        h.setBlock(boilerPos,ModBlocks.INDUSTRIAL_BOILER.get());var boiler=(MachineIndustrialBoilerBlockEntity)h.getBlockEntity(boilerPos);
        h.setBlock(condenserPos,ModBlocks.STEAM_CONDENSER.get());var condenser=(MachineSteamCondenserBlockEntity)h.getBlockEntity(condenserPos);
        var water=boiler.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.NORTH).orElseThrow(AssertionError::new);var steam=boiler.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).orElseThrow(AssertionError::new);
        var fluid=fluids(be);var condensed=condenser.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var power=be.getCapability(ForgeCapabilities.ENERGY,Direction.SOUTH).orElseThrow(AssertionError::new);
        h.assertTrue(water.fill(new FluidStack(Fluids.WATER,1000),EXECUTE)==1000&&boiler.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(10_000,false)==10_000,"Closed loop rejected its finite starting bill");
        int steamTotal=0,returned=0;long exported=0;
        for(int time=0;time<200;time++){
            MachineIndustrialBoilerBlockEntity.tick(h.getLevel(),boiler.getBlockPos(),boiler.getBlockState(),boiler);steamTotal+=transfer(steam,fluid,24_000);tick(be);
            transfer(fluid,condensed,8000);MachineSteamCondenserBlockEntity.tick(h.getLevel(),condenser.getBlockPos(),condenser.getBlockState(),condenser);returned+=transfer(condensed,water,8000);exported+=power.extractEnergy(50_000,false);
        }
        h.assertTrue(steamTotal==2500&&returned==25&&boiler.getWaterAmount()==1000&&boiler.getEnergyStored()==0&&boiler.getThermalUnits()==0
                &&boiler.getSteamAmount()==0&&be.getTanks()[0].isEmpty()&&be.getTanks()[1].isEmpty()&&condenser.getTanks()[0].isEmpty()&&condenser.getTanks()[1].isEmpty()
                &&exported+be.getEnergyStored()==5000&&(exported+be.getEnergyStored())*5<=10_000*4,"Large-turbine finite boiler loop lost water or created energy: steam="+steamTotal+", returned="+returned+", HE="+(exported+be.getEnergyStored()));h.succeed();
    }
}
