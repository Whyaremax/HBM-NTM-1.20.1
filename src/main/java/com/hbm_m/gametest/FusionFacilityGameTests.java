package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.fusion.FusionComponentBlock;
import com.hbm_m.block.machines.fusion.FusionAttachmentBlock;
import com.hbm_m.block.machines.fusion.MachineFusionKlystronBlock;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.blockentity.machines.fusion.*;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.multiblock.PartRole;
import java.util.EnumMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Original components, real cryogen and paid ignition; no direct heat/plasma/ignition setters. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class FusionFacilityGameTests {
    public static final BlockPos CORE=new BlockPos(14,1,22),KLY=CORE.north(12);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    public static ResourceLocation phase(String name){return ResourceLocation.fromNamespaceAndPath("hbm_m","fusion/"+name);}
    public static MachineFusionTorusBlockEntity buildTorus(GameTestHelper h,BlockPos relative){
        FusionTorusAssembly.mutate(()->{h.setBlock(relative,Blocks.AIR);for(var cell:FusionTorusAssembly.layout())if(cell.kind()!=FusionTorusAssembly.Kind.CORE)h.setBlock(relative.offset(cell.offset()),FusionTorusAssembly.component(cell.kind()));h.setBlock(relative,ModBlocks.STRUCT_TORUS_CORE.get());});
        h.assertTrue(FusionTorusAssembly.assemble(h.getLevel(),h.absolutePos(relative)),"Actual925paid source components failed torus formation");var be=(MachineFusionTorusBlockEntity)h.getBlockEntity(relative);h.assertTrue(be.isFacilityReady(),"Formed source torus ownership is incomplete");return be;
    }
    public static MachineFusionKlystronBlockEntity buildKlystron(GameTestHelper h,BlockPos relative,Direction facing){h.setBlock(relative,ModBlocks.KLYSTRON.get().defaultBlockState().setValue(MachineFusionKlystronBlock.FACING,facing));var be=(MachineFusionKlystronBlockEntity)h.getBlockEntity(relative);h.assertTrue(be.isFacilityReady(),"Source184cell ignition facility failed formation");return be;}
    private static IFluidHandler fluids(MachineFusionTorusBlockEntity be){return be.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);}
    private static IEnergyStorage torusPower(MachineFusionTorusBlockEntity be){return be.getCapability(ForgeCapabilities.ENERGY,Direction.DOWN).orElseThrow(AssertionError::new);}
    public static IEnergyStorage klyPower(MachineFusionKlystronBlockEntity be){var facing=be.getBlockState().getValue(MachineFusionKlystronBlock.FACING);var at=be.getBlockPos().relative(facing.getCounterClockWise(),2);return be.getLevel().getBlockEntity(at).getCapability(ForgeCapabilities.ENERGY,facing.getCounterClockWise()).orElseThrow(AssertionError::new);}
    public static IFluidHandler klyAir(MachineFusionKlystronBlockEntity be){var facing=be.getBlockState().getValue(MachineFusionKlystronBlock.FACING);var at=be.getBlockPos().relative(facing.getClockWise(),2);return be.getLevel().getBlockEntity(at).getCapability(ForgeCapabilities.FLUID_HANDLER,facing.getClockWise()).orElseThrow(AssertionError::new);}
    public static void cool(GameTestHelper h,MachineFusionTorusBlockEntity be){h.assertTrue(fluids(be).fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),4000),EXECUTE)==4000,"Real coldPFC cannot enter original torus bottom port");}
    public static void fuel(GameTestHelper h,MachineFusionTorusBlockEntity be,String phase){fuel(h,be,phase,10_000_000);}
    static void fuel(GameTestHelper h,MachineFusionTorusBlockEntity be,String phase,int energy){h.assertTrue(be.setSelectedRecipeId(phase(phase)),"Cannot select original unpooled phase"+phase);for(var input:be.getCurrentRecipe().inputs())h.assertTrue(fluids(be).fill(new FluidStack(input.fluid(),4000),EXECUTE)==4000,"Real source fuel tank rejected selected input"+input.fluid());h.assertTrue(torusPower(be).receiveEnergy(energy,false)==energy,"Actual torus FE port rejected the solenoid charge");}
    public static void ignite(GameTestHelper h,MachineFusionKlystronBlockEntity be,long target,long energy,int air){h.assertTrue(be.setOutputTarget(target)&&klyPower(be).receiveEnergy((int)energy,false)==energy&&klyAir(be).fill(new FluidStack(ModFluids.AIR.getSource(),air),EXECUTE)==air,"Actual paid air/HE ignition setup failed");}

    @GameTest(template="fusion_facility",batch="fusion")
    public static void exactOriginal925CellBillAndTwentySixAutomationFacesAreOwnedPhysicalMaterials(GameTestHelper h){
        var counts=new EnumMap<FusionTorusAssembly.Kind,Integer>(FusionTorusAssembly.Kind.class);for(var cell:FusionTorusAssembly.layout())counts.merge(cell.kind(),1,Integer::sum);
        h.assertTrue(counts.get(FusionTorusAssembly.Kind.CORE)==1&&counts.get(FusionTorusAssembly.Kind.BSCCO)==484&&counts.get(FusionTorusAssembly.Kind.BLANKET)==160&&counts.get(FusionTorusAssembly.Kind.MOTOR)==280,"Source literal925-cell material bill changed");var be=buildTorus(h,CORE);int ports=1;
        for(var cell:FusionTorusAssembly.layout()){if(cell.kind()==FusionTorusAssembly.Kind.CORE)continue;var at=be.getBlockPos().offset(cell.offset());var state=h.getLevel().getBlockState(at);h.assertTrue(state.is(FusionTorusAssembly.component(cell.kind()))&&state.getValue(FusionComponentBlock.ASSEMBLED),"Assembly erased visible source material identity");var part=(FusionComponentBlockEntity)h.getLevel().getBlockEntity(at);if(part.getPartRole()!=PartRole.UNIVERSAL_CONNECTOR)continue;ports++;var face=part.getAllowedFluidSides().iterator().next();h.assertTrue(part.getCapability(ForgeCapabilities.FLUID_HANDLER,face).isPresent()&&part.getCapability(ForgeCapabilities.ENERGY,face).isPresent()&&!part.getCapability(ForgeCapabilities.FLUID_HANDLER,face.getOpposite()).isPresent(),"Real torus automation face missing or leaks inward");}
        h.assertTrue(ports==26&&!be.getCapability(ForgeCapabilities.ENERGY,Direction.NORTH).isPresent(),"Original26top/bottom ports changed or boltbecameFE");h.succeed();
    }

    @GameTest(template="fusion_facility",batch="fusion",timeoutTicks=100)
    public static void coldPfcActuallyCoolsFromAmbientAndEmptyFuelOrAbsentIgnitionNeverProducesPlasma(GameTestHelper h){
        var be=buildTorus(h,CORE);cool(h,be);h.assertTrue(be.getTemperature()==293,"New reactor did not start at ambient293K");
        h.runAfterDelay(36,()->{h.assertTrue(be.getTemperature()<=123&&be.getCoolantTanks()[0].getFill()+be.getCoolantTanks()[1].getFill()==4000&&be.getCoolantTanks()[1].getFill()>=510,"Real cryogenic startup did not preserve0.5K/mB/15mBmax cooling");h.assertTrue(be.setSelectedRecipeId(phase("dd")),"Default unpooled source phase cannot be selected");torusPower(be).receiveEnergy(10000000,false);});
        h.runAfterDelay(45,()->{h.assertTrue(!be.isActive()&&be.getPlasmaEnergy()==0&&be.getProgress()==0&&be.getEnergyStored()==10000000&&be.getProcessTanks()[0].isEmpty(),"Empty fuel or missing paid ignition created plasma/consumedsolenoid");h.succeed();});
    }

    @GameTest(template="fusion_facility",batch="fusion",timeoutTicks=230)
    public static void oneHundredRealPaidTicksProduceSourceCoproductAndCollectorBonusAndActualBoilerSteam(GameTestHelper h){
        var torus=buildTorus(h,CORE);var kly=buildKlystron(h,KLY,Direction.NORTH);cool(h,torus);
        h.setBlock(CORE.east(12),ModBlocks.BOILER_FUSION.get().defaultBlockState().setValue(FusionAttachmentBlock.FACING,Direction.EAST));var boiler=(MachineFusionBoilerBlockEntity)h.getBlockEntity(CORE.east(12));h.assertTrue(boiler.isFacilityReady()&&boiler.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(Fluids.WATER,32000),EXECUTE)==32000,"Actual source fusion boiler water input failed");
        h.setBlock(CORE.west(10),ModBlocks.COLLECTOR.get().defaultBlockState().setValue(FusionAttachmentBlock.FACING,Direction.WEST));h.setBlock(CORE.south(10),ModBlocks.COLLECTOR.get().defaultBlockState().setValue(FusionAttachmentBlock.FACING,Direction.SOUTH));
        boolean[] started={false};long[] seen={Long.MIN_VALUE},paid={0},airFed={0};int[] ticks={0};
        h.runAfterDelay(37,()->{h.assertTrue(torus.getTemperature()<=123,"Real cryogen startup not complete");fuel(h,torus,"do");ignite(h,kly,250000,13000000,80000);paid[0]=13000000;airFed[0]=80000;started[0]=true;});
        h.onEachTick(()->{if(!started[0])return;long epoch=torus.getLastFusionTick();if(epoch!=seen[0]){seen[0]=epoch;if(torus.isActive()){ticks[0]++;h.assertTrue(torus.getFuelConsumption()==1&&torus.getPlasmaEnergy()==1250000&&torus.getConnectionMask()==15,"Actual attached source multiplier/nozzle count changed");}}
            if(ticks[0]==100){torus.setRecoveryPaused(true);kly.setOutputTarget(0);h.assertTrue(torus.getEnergyStored()==5_525_000&&torus.getProcessTanks()[0].getFill()==3000&&torus.getProcessTanks()[1].getFill()==3000&&torus.getInventory().getStackInSlot(2).is(ModItems.PELLET_CHARGED.get())&&torus.getInventory().getStackInSlot(2).getCount()==2&&Math.abs(torus.getProgress())<1e-9&&Math.abs(torus.getBonus())<1e-9,"Startup plus 99 running ticks did not match the solenoid, fuel and coproduct bill");h.assertTrue(paid[0]-kly.getEnergyStored()==25000000&&airFed[0]-kly.getAirTank().getFill()==250000,"Klystron did not pay exact250kHE+2500AIR for each of100real pulses");h.assertTrue(boiler.getTanks()[0].isEmpty()&&boiler.getTanks()[1].getFill()==32000&&boiler.getTanks()[1].getStoredFluid()==ModFluids.SUPERHOTSTEAM.getSource()&&boiler.getPlasmaEnergySync()==1250000,"Actual boiler did not preserve source200TU/mB superhot conversion without countingcollectorsasconsumers");started[0]=false;h.succeed();return;}
            int energy=klyPower(kly).receiveEnergy(250000,false);int air=klyAir(kly).fill(new FluidStack(ModFluids.AIR.getSource(),2500),EXECUTE);paid[0]+=energy;airFed[0]+=air;
        });
    }

    @GameTest(template="fusion_facility",batch="fusion",timeoutTicks=150)
    public static void realCouplerTransfersPreviousEpochPlasmaToHigherIgnitionPhaseAndRemovalCannotReplayIt(GameTestHelper h){
        var first=buildTorus(h,CORE);var second=buildTorus(h,CORE.east(18));var kly=buildKlystron(h,KLY,Direction.NORTH);cool(h,first);cool(h,second);var coupling=CORE.east(9);h.setBlock(coupling,ModBlocks.COUPLER.get().defaultBlockState().setValue(FusionAttachmentBlock.FACING,Direction.SOUTH));var coupler=(MachineFusionCouplerBlockEntity)h.getBlockEntity(coupling);
        boolean[] started={false},firstSeen={false},removed={false};long[] epoch={Long.MIN_VALUE},removalEpoch={Long.MIN_VALUE};
        h.runAfterDelay(37,()->{fuel(h,first,"dt");fuel(h,second,"tcl");ignite(h,kly,750000,75000000,150000);started[0]=true;});
        h.onEachTick(()->{if(!started[0]||first.getLastFusionTick()==epoch[0])return;epoch[0]=first.getLastFusionTick();if(!first.isActive())return;
            if(!firstSeen[0]){firstSeen[0]=true;h.assertTrue(!second.isActive()&&second.getKlystronEnergy()==0,"Coupler recursively ignited a second torus in the same transaction");return;}
            if(!removed[0]){h.assertTrue(coupler.isConnected()&&second.isActive()&&second.getKlystronEnergy()==3750000&&second.getPlasmaEnergy()==6250000,"Physical source coupler did not deliver realDT plasma into higher2.5M ignition phase");h.getLevel().removeBlock(h.absolutePos(coupling),false);removalEpoch[0]=epoch[0];removed[0]=true;return;}
            if(epoch[0]>removalEpoch[0]){h.assertTrue(!second.isActive()&&second.getKlystronEnergy()==0&&second.getPlasmaEnergy()==0,"Removed coupling replayed a stale ignition pulse");first.setRecoveryPaused(true);second.setRecoveryPaused(true);kly.setOutputTarget(0);h.succeed();}
        });
    }

    @GameTest(template="fusion_facility",batch="fusion",timeoutTicks=120)
    public static void actualSolenoidBlackoutAndFullCoproductBuffersPausePaidProgressWithoutInventedMeltdown(GameTestHelper h){
        var torus=buildTorus(h,CORE);var kly=buildKlystron(h,KLY,Direction.NORTH);cool(h,torus);boolean[] started={false};int[] stage={0};double[] saved={0};long[] epoch={Long.MIN_VALUE};
        h.runAfterDelay(37,()->{fuel(h,torus,"dd");ignite(h,kly,750000,75000000,150000);started[0]=true;});
        h.onEachTick(()->{if(!started[0]||epoch[0]==torus.getLastFusionTick())return;epoch[0]=torus.getLastFusionTick();if(stage[0]==0&&torus.isActive()){saved[0]=torus.getProgress();torus.setEnergyStored(0);stage[0]=1;return;}
            if(stage[0]==1){h.assertTrue(!torus.isActive()&&torus.getProgress()==saved[0]&&torus.getProcessTanks()[0].getFill()==3980,"Blackout erased paid progress or consumed fuel");torusPower(torus).receiveEnergy(10000000,false);torus.getProcessTanks()[3].fillNativeMb(ModFluids.HELIUM4.getSource(),0,4000);stage[0]=2;return;}
            if(stage[0]==2){h.assertTrue(!torus.isActive()&&torus.getProgress()==saved[0]&&torus.getEnergyStored()==10000000&&torus.getProcessTanks()[3].getFill()==4000,"Full product tank erased work or chargedmoreHE");h.assertTrue(fluids(torus).drain(new FluidStack(ModFluids.HELIUM4.getSource(),4000),EXECUTE).getAmount()==4000,"Actual coproduct output cannot be safely recovered");stage[0]=3;return;}
            if(stage[0]==3){h.assertTrue(torus.isActive()&&torus.getProgress()>saved[0]&&torus.isFacilityReady(),"Recovered output/solenoid could not resume actual paid fusion");torus.setRecoveryPaused(true);kly.setOutputTarget(0);h.succeed();}
        });
    }

    @GameTest(template="fusion_facility",batch="fusion")
    public static void retainedRecipeFluidsRejectRetargetAndRecoverySimulationNeverDeletesOrRelabelsAnything(GameTestHelper h){
        var torus=buildTorus(h,CORE);h.assertTrue(torus.setSelectedRecipeId(phase("dt")),"OriginalDT selection rejected");fluids(torus).fill(new FluidStack(ModFluids.DEUTERIUM.getSource(),1000),EXECUTE);fluids(torus).fill(new FluidStack(ModFluids.TRITIUM.getSource(),2000),EXECUTE);var before=torus.saveWithoutMetadata();h.assertTrue(!torus.setSelectedRecipeId(phase("dd"))&&before.equals(torus.saveWithoutMetadata()),"Unused retainedtritium was erased by retarget");torus.setRecoveryPaused(true);var handler=fluids(torus);before=torus.saveWithoutMetadata();h.assertTrue(handler.drain(new FluidStack(ModFluids.TRITIUM.getSource(),2000),SIMULATE).getAmount()==2000&&before.equals(torus.saveWithoutMetadata()),"Recovery simulation mutated retained phase resources");h.assertTrue(handler.drain(new FluidStack(ModFluids.TRITIUM.getSource(),2000),EXECUTE).getAmount()==2000&&torus.setSelectedRecipeId(phase("dd")),"Explicit safe recovery did not unblock compatible phase selection");h.succeed();
    }

    @GameTest(template="fusion_facility",batch="fusion")
    public static void rawTorusItemCannotCreateComponentsAndUnloadedDetachedFacilitiesCannotLoadOrBurnAnything(GameTestHelper h){
        h.setBlock(CORE,ModBlocks.TORUS.get());var fake=(MachineFusionTorusBlockEntity)h.getBlockEntity(CORE);h.assertTrue(!fake.isFacilityReady(),"Placing admin torus item fabricated925component facility");var at=new BlockPos(24000000,200,-24000000);h.assertTrue(!h.getLevel().hasChunkAt(at),"Unloaded fusion boundary fixture already loaded");var detached=new MachineFusionTorusBlockEntity(at,ModBlocks.TORUS.get().defaultBlockState());detached.setLevel(h.getLevel());detached.setEnergyStored(10000000);MachineFusionTorusBlockEntity.tick(h.getLevel(),at,detached.getBlockState(),detached);h.assertTrue(!h.getLevel().hasChunkAt(at)&&!detached.isFacilityReady()&&detached.getEnergyStored()==10000000&&!detached.isActive(),"Detached tick forced terrain or spent untracked fuel/HE");h.succeed();
    }

    @GameTest(template="fusion_facility",batch="fusion")
    public static void sourceKlystronBodyAndStaleRawPhysicalCapsCannotExportEnergyOrReviveAfterInvalidation(GameTestHelper h){
        var be=buildKlystron(h,KLY,Direction.NORTH);var block=(MachineFusionKlystronBlock)be.getBlockState().getBlock();h.assertTrue(block.getStructureHelper().getStructureMap().size()==183,"Original compound184-cell klystron footprint changed");var power=klyPower(be);var fluid=klyAir(be);h.assertTrue(power.receiveEnergy(1000,true)==1000&&be.getEnergyStored()==0&&fluid.fill(new FluidStack(ModFluids.AIR.getSource(),1000),SIMULATE)==1000&&be.getAirTank().isEmpty(),"Simulated physical ignition input mutated resources");be.invalidateCaps();be.reviveCaps();h.assertTrue(power.receiveEnergy(1000,false)==0&&fluid.fill(new FluidStack(ModFluids.AIR.getSource(),1000),EXECUTE)==0,"Old physical rawcaps revived after controllergenerationchanged");power=klyPower(be);h.assertTrue(power.receiveEnergy(1000,false)==1000&&!power.canExtract()&&power.extractEnergy(1000,false)==0,"Klystron secretly exports Forge energy");h.succeed();
    }
}
