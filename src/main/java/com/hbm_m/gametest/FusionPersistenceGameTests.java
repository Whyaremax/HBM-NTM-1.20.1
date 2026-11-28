package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.fusion.FusionComponentBlock;
import com.hbm_m.block.machines.fusion.FusionAttachmentBlock;
import com.hbm_m.block.machines.fusion.MachineFusionKlystronBlock;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.blockentity.machines.fusion.*;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.multiblock.PartRole;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class FusionPersistenceGameTests {
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE;

    @GameTest(template="fusion_facility",batch="fusion_persistence",timeoutTicks=100)
    public static void torusFutureSchemaCannotUnpauseAndOversizedCurrentFluidStaysRecoverableWithoutBurning(GameTestHelper h){
        var torus=FusionFacilityGameTests.buildTorus(h,FusionFacilityGameTests.CORE);var kly=FusionFacilityGameTests.buildKlystron(h,FusionFacilityGameTests.KLY,Direction.NORTH);FusionFacilityGameTests.cool(h,torus);CompoundTag[] original={null};
        h.runAfterDelay(37,()->{FusionFacilityGameTests.fuel(h,torus,"do");FusionFacilityGameTests.ignite(h,kly,250000,25000000,150000);original[0]=torus.saveWithoutMetadata();var future=original[0].copy();future.putInt("fusionTorusVersion",99);torus.load(future);h.assertTrue(!torus.setRecoveryPaused(false)&&torus.isRecoveryPaused(),"Unknown torus schema was allowed to become current operating state");});
        h.runAfterDelay(42,()->{h.assertTrue(!torus.isActive()&&torus.getEnergyStored()==10000000&&torus.getProcessTanks()[0].getFill()==4000&&torus.getProcessTanks()[1].getFill()==4000&&torus.saveWithoutMetadata().getInt("fusionTorusVersion")==99,"Future schema consumed resources or silently rewrote itself to supportedversion");var oversized=original[0].copy();oversized.putInt("fusionTank2_amount",20000);oversized.putInt("fusionTank2_max",Integer.MAX_VALUE);oversized.putLong("capacity",Long.MAX_VALUE);oversized.putLong("energy",Long.MAX_VALUE);torus.load(oversized);});
        h.runAfterDelay(46,()->{h.assertTrue(torus.getKlystronEnergy()>=250000&&!torus.isActive()&&torus.getProgress()==0&&torus.getEnergyStored()==10000000&&torus.getMaxEnergyStored()==10000000&&torus.getProcessTanks()[0].getCapacityMb()==4000&&torus.getProcessTanks()[0].getFill()==20000&&torus.getProcessTanks()[1].getFill()==4000,"Oversized source tank expanded/vanished or generated plasma despite real ignition");torus.setRecoveryPaused(true);var handler=torus.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);h.assertTrue(handler.drain(new FluidStack(ModFluids.DEUTERIUM.getSource(),20000),EXECUTE).getAmount()==20000,"Preserved historical overflow cannot be explicitly recovered");kly.setOutputTarget(0);h.succeed();});
    }

    @GameTest(template="fusion_facility",batch="fusion_persistence",timeoutTicks=100)
    public static void klystronFutureSchemaAndOversizedAirCannotSpendPowerButActualRecoveryResumesValidSource(GameTestHelper h){
        var kly=FusionFacilityGameTests.buildKlystron(h,FusionFacilityGameTests.KLY,Direction.NORTH);FusionFacilityGameTests.ignite(h,kly,250000,13000000,80000);var original=kly.saveWithoutMetadata();var future=original.copy();future.putInt("fusionKlystronVersion",99);kly.load(future);h.assertTrue(!kly.setRecoveryPaused(false),"Unknown ignition schema could be unpaused");
        h.runAfterDelay(4,()->{h.assertTrue(kly.getOutput()==0&&kly.getEnergyStored()==13000000&&kly.getAirTank().getFill()==80000&&kly.saveWithoutMetadata().getInt("fusionKlystronVersion")==99,"Future ignition state silently burned/rewrote paid resources");var oversized=original.copy();oversized.putInt("air_amount",160000);oversized.putInt("air_max",Integer.MAX_VALUE);oversized.putLong("capacity",Long.MAX_VALUE);oversized.putLong("energy",Long.MAX_VALUE);kly.load(oversized);});
        h.runAfterDelay(8,()->{h.assertTrue(kly.getOutput()==0&&kly.getAirTank().getFill()==160000&&kly.getAirTank().getCapacityMb()==150000&&kly.getEnergyStored()==100000000&&kly.getMaxEnergyStored()==100000000,"Malformed source capacity expanded, overfilled air vanished, or operating source bypassed safetyhold");kly.setRecoveryPaused(true);h.assertTrue(FusionFacilityGameTests.klyAir(kly).drain(new FluidStack(ModFluids.AIR.getSource(),160000),EXECUTE).getAmount()==160000,"Preserved oversized source air is unrecoverable");kly.setRecoveryPaused(false);h.assertTrue(FusionFacilityGameTests.klyAir(kly).fill(new FluidStack(ModFluids.AIR.getSource(),80000),EXECUTE)==80000,"Valid air refill failed after real recovery");});
        h.runAfterDelay(10,()->{h.assertTrue(kly.getOutput()>0&&kly.getEnergyStored()<100000000&&kly.getAirTank().getFill()<80000,"Recovered valid original klystron cannot resume real paid production");kly.setOutputTarget(0);h.succeed();});
    }

    @GameTest(template="fusion_facility",batch="fusion_persistence")
    public static void actualDismantleAndPortableCoreKeepOnePaidOwnerWhileOldPhysicalCapabilitiesStayDead(GameTestHelper h){
        var torus=FusionFacilityGameTests.buildTorus(h,FusionFacilityGameTests.CORE);torus.setSelectedRecipeId(FusionFacilityGameTests.phase("do"));var down=torus.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);down.fill(new FluidStack(ModFluids.DEUTERIUM.getSource(),1000),EXECUTE);down.fill(new FluidStack(ModFluids.OXYGEN.getSource(),1000),EXECUTE);torus.getCapability(ForgeCapabilities.ENERGY,Direction.DOWN).orElseThrow(AssertionError::new).receiveEnergy(1000000,false);
        torus.claimFusionTick(h.getLevel().getGameTime());var top=torus.getBlockPos().above(4);var part=(FusionComponentBlockEntity)h.getLevel().getBlockEntity(top);var oldFluid=part.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).orElseThrow(AssertionError::new);var oldPower=part.getCapability(ForgeCapabilities.ENERGY,Direction.UP).orElseThrow(AssertionError::new);var core=torus.getBlockPos();long epoch=torus.getLastFusionTick();
        FusionTorusAssembly.dismantle(h.getLevel(),torus,null);h.assertTrue(h.getLevel().getBlockEntity(core) instanceof FusionTorusCoreBlockEntity,"Actual normal deconstruction did not restore source structuralcore");var unformed=(FusionTorusCoreBlockEntity)h.getLevel().getBlockEntity(core);var retained=unformed.getRetainedState();h.assertTrue(retained.getLong("fusionLastTick")==epoch&&retained.getLong("energy")==1000000&&retained.getInt("fusionTank2_amount")==1000&&retained.getInt("fusionTank3_amount")==1000,"In-world detach lost single-owner paid buffers or same-epoch guard");
        h.assertTrue(oldFluid.fill(new FluidStack(ModFluids.DEUTERIUM.getSource(),1),EXECUTE)==0&&oldPower.receiveEnergy(1,false)==0,"Detached raw physical port still mutates former reactor");for(var cell:FusionTorusAssembly.layout())if(cell.kind()!=FusionTorusAssembly.Kind.CORE)h.assertTrue(!h.getLevel().getBlockState(core.offset(cell.offset())).getValue(FusionComponentBlock.ASSEMBLED),"Normal deconstruction erased component identity or left invisible assembledcells");
        h.assertTrue(FusionTorusAssembly.assemble(h.getLevel(),core),"Retained source facility cannot reassemble");var fresh=(MachineFusionTorusBlockEntity)h.getLevel().getBlockEntity(core);h.assertTrue(!fresh.claimFusionTick(epoch)&&oldFluid.fill(new FluidStack(ModFluids.DEUTERIUM.getSource(),1),EXECUTE)==0&&oldPower.receiveEnergy(1,false)==0,"Reassembly revived old caps or reset same-epoch transaction protection");
        var bounds=new AABB(core).inflate(5);var baseline=h.getLevel().getEntitiesOfClass(ItemEntity.class,bounds).stream().map(ItemEntity::getUUID).collect(Collectors.toSet());h.getLevel().destroyBlock(core,true);var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,bounds).stream().filter(e->!baseline.contains(e.getUUID())).toList();
        try{int count=0;CompoundTag portable=null;for(var entity:drops)if(entity.getItem().is(ModBlocks.STRUCT_TORUS_CORE.get().asItem())){count+=entity.getItem().getCount();portable=entity.getItem().getTag().getCompound("BlockEntityTag").getCompound("RetainedFusion");}
            h.assertTrue(count==1&&portable!=null&&!portable.contains("fusionLastTick")&&portable.getLong("energy")==1000000&&portable.getInt("fusionTank2_amount")==1000&&portable.getInt("fusionTank3_amount")==1000&&portable.getLong("klystronEnergy")==0&&portable.getLong("plasmaEnergy")==0&&!portable.getBoolean("active"),"Portable core duplicated/lost resources, inherited a foreign-world epoch, or retained usable transient output");
            h.getLevel().setBlock(core,ModBlocks.STRUCT_TORUS_CORE.get().defaultBlockState(),3);((FusionTorusCoreBlockEntity)h.getLevel().getBlockEntity(core)).setRetainedState(portable);h.assertTrue(FusionTorusAssembly.assemble(h.getLevel(),core),"Fresh portable core could not reclaim existing paid source parts");var restored=(MachineFusionTorusBlockEntity)h.getLevel().getBlockEntity(core);h.assertTrue(restored.getEnergyStored()==1000000&&restored.getProcessTanks()[0].getFill()==1000&&restored.getProcessTanks()[1].getFill()==1000&&restored.getKlystronEnergy()==0&&restored.getPlasmaEnergy()==0&&oldFluid.drain(1,EXECUTE).isEmpty()&&oldPower.receiveEnergy(1,false)==0,"Fresh item-restored owner lost buffers or revived an old handler");h.succeed();
        }finally{for(var entity:drops)entity.discard();}
    }

    @GameTest(template="fusion_facility",batch="fusion_persistence")
    public static void everyKlystronOrientationKeepsSource184CellsThreeOutwardPortsAndReciprocalRearNozzle(GameTestHelper h){
        int i=0;for(var facing:Direction.Plane.HORIZONTAL){var at=new BlockPos(10+(i%2)*18,1,10+(i/2)*18);i++;var kly=FusionFacilityGameTests.buildKlystron(h,at,facing);var block=(MachineFusionKlystronBlock)kly.getBlockState().getBlock();int ports=0;
            for(var local:block.getStructureHelper().getStructureMap().keySet()){var pos=block.getStructureHelper().getRotatedPos(kly.getBlockPos(),local,facing);var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(pos);if(part.getPartRole()!=PartRole.UNIVERSAL_CONNECTOR)continue;ports++;var side=part.getAllowedFluidSides().iterator().next();h.assertTrue(part.getCapability(ForgeCapabilities.FLUID_HANDLER,side).isPresent()&&part.getCapability(ForgeCapabilities.ENERGY,side).isPresent()&&!part.getCapability(ForgeCapabilities.FLUID_HANDLER,side.getOpposite()).isPresent(),"Rotated source input port disappeared or gained opposite-face access");}
            var nozzle=kly.getFusionPorts().get(0);h.assertTrue(ports==3&&block.getStructureHelper().getStructureMap().size()==183&&nozzle.kind()==FusionPort.Kind.IGNITION_OUTPUT&&nozzle.outward()==facing.getOpposite()&&nozzle.position().equals(kly.getBlockPos().relative(facing,-4).above(2)),"Original rotating ignition-body/nozzle geometry changed for"+facing);
        }h.succeed();
    }

    @GameTest(template="fusion_facility",batch="fusion_persistence")
    public static void passiveAttachmentsCannotAcquireEnergyBuffersOrEnergyCapabilitiesFromForeignSavedData(GameTestHelper h){
        var positions=new BlockPos[]{new BlockPos(12,1,12),new BlockPos(24,1,12),new BlockPos(36,1,12)};var blocks=new net.minecraft.world.level.block.Block[]{ModBlocks.BOILER_FUSION.get(),ModBlocks.COLLECTOR.get(),ModBlocks.COUPLER.get()};
        for(int i=0;i<positions.length;i++){h.setBlock(positions[i],blocks[i]);var be=(FusionAttachmentBlockEntity)h.getBlockEntity(positions[i]);h.assertTrue(be.isFacilityReady(),"Passive source facility failed physical assembly");var state=be.saveWithoutMetadata();state.putLong("energy",Long.MAX_VALUE);state.putLong("capacity",Long.MAX_VALUE);be.load(state);
            h.assertTrue(be.getEnergyStored()==0&&be.getMaxEnergyStored()==0&&!be.getCapability(ForgeCapabilities.ENERGY).isPresent()&&!be.getCapability(ModCapabilities.HBM_ENERGY_CONNECTOR).isPresent()&&!be.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER).isPresent()&&!be.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).isPresent(),"Passive attachment inherited an invented FE/native buffer from foreign saved state");
            if(be instanceof MachineFusionBoilerBlockEntity boiler)h.assertTrue(boiler.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,8),EXECUTE)==8,"Energy rejection also disabled actual boiler fluid operation");
        }h.succeed();
    }

    @GameTest(template="fusion_facility",batch="fusion_persistence",timeoutTicks=150)
    public static void realCouplerPulseCannotSurviveSameInstanceUnloadOrCapabilityInvalidation(GameTestHelper h){
        var core=FusionFacilityGameTests.CORE;var first=FusionFacilityGameTests.buildTorus(h,core);var second=FusionFacilityGameTests.buildTorus(h,core.east(18));var kly=FusionFacilityGameTests.buildKlystron(h,FusionFacilityGameTests.KLY,Direction.NORTH);FusionFacilityGameTests.cool(h,first);FusionFacilityGameTests.cool(h,second);var at=core.east(9);h.setBlock(at,ModBlocks.COUPLER.get().defaultBlockState().setValue(FusionAttachmentBlock.FACING,Direction.SOUTH));var coupler=(MachineFusionCouplerBlockEntity)h.getBlockEntity(at);boolean[] started={false};int[] stage={0};long[] epoch={Long.MIN_VALUE};
        h.runAfterDelay(37,()->{FusionFacilityGameTests.fuel(h,first,"dt");FusionFacilityGameTests.fuel(h,second,"tcl");FusionFacilityGameTests.ignite(h,kly,750000,75000000,150000);started[0]=true;});
        h.onEachTick(()->{if(!started[0]||epoch[0]==first.getLastFusionTick())return;epoch[0]=first.getLastFusionTick();
            if(stage[0]==0&&first.isActive()){
                h.assertTrue(!second.isActive()&&first.getPlasmaEnergy()==3750000&&coupler.getLastFusionTick()==first.getLastFusionTick()&&coupler.isConnected(),"Lifecycle fixture did not create a real first-epoch DT pulse");first.setRecoveryPaused(true);kly.setOutputTarget(0);coupler.onChunkUnloaded();coupler.reviveCaps();coupler.onLoad();h.assertTrue(coupler.isFacilityReady(),"Same-instance revived coupling never regained physical validity");stage[0]=1;return;
            }
            if(stage[0]==1){h.assertTrue(!second.isActive()&&second.getKlystronEnergy()==0&&second.getProgress()==0&&h.getBlockEntity(at)==coupler,"Same-instance unload banked an old source pulse for later ignition");first.setRecoveryPaused(false);kly.setOutputTarget(750000);stage[0]=2;return;}
            if(stage[0]==2&&first.isActive()){
                h.assertTrue(!second.isActive()&&first.getPlasmaEnergy()==3750000&&coupler.getLastFusionTick()==first.getLastFusionTick()&&coupler.isConnected(),"Second lifecycle fixture failed to earn a fresh DT pulse");first.setRecoveryPaused(true);kly.setOutputTarget(0);coupler.invalidateCaps();coupler.reviveCaps();h.assertTrue(coupler.isFacilityReady(),"Invalidated coupling did not regain actual physical validity");stage[0]=3;return;
            }
            if(stage[0]==3){h.assertTrue(!second.isActive()&&second.getKlystronEnergy()==0&&second.getProgress()==0&&h.getBlockEntity(at)==coupler,"A stale capability lifetime retained usable paid ignition across revival");second.setRecoveryPaused(true);h.succeed();}
        });
    }
}
