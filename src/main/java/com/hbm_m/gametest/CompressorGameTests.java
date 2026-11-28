package com.hbm_m.gametest;

import com.hbm_m.api.fluids.FluidNet;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineCompressorBlock;
import com.hbm_m.block.machines.FluidDuctBlock;
import com.hbm_m.blockentity.machines.MachineCompressorBlockEntity;
import com.hbm_m.blockentity.machines.FluidDuctBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.multiblock.PartRole;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Genuine source pressure stages, paid work, physical ports and immutable restart snapshots. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CompressorGameTests {
    private static final BlockPos CORE=new BlockPos(12,1,10);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    public static void tick(MachineCompressorBlockEntity be,int count){for(int i=0;i<count;i++)MachineCompressorBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static MachineCompressorBlockEntity build(GameTestHelper h){return build(h,CORE,Direction.NORTH);}
    private static MachineCompressorBlockEntity build(GameTestHelper h,BlockPos at,Direction facing){h.setBlock(at,ModBlocks.COMPRESSOR.get().defaultBlockState().setValue(MachineCompressorBlock.FACING,facing));var be=(MachineCompressorBlockEntity)h.getBlockEntity(at);h.assertTrue(be.isFacilityReady(),"Original60-cell standard compressor failed assembly");return be;}
    private static void pay(MachineCompressorBlockEntity be,int amount){var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);if(power.receiveEnergy(amount,false)!=amount)throw new AssertionError("Finite external compressor FE payment rejected");}

    @GameTest(template="solar_facility",batch="compressor")
    public static void genuineTwoStageColdPfcConsumesExactlyTwoHundredFiftyThousandHeAndRetainsPressure(GameTestHelper h){
        var first=build(h);var second=build(h,new BlockPos(24,1,10),Direction.NORTH);var fluid=ModFluids.PERFLUOROMETHYL.getSource();
        var input=first.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(input.fill(new FluidStack(fluid,1000),SIMULATE)==1000&&first.getTanks()[0].isEmpty(),"Simulated actual input fill changed mass");
        h.assertTrue(input.fill(new FluidStack(fluid,1000),EXECUTE)==1000,"Compressor cannot accept ordinary PFC");pay(first,100000);tick(first,40);
        h.assertTrue(first.getProgress()==40&&first.getEnergyStored()==0&&first.getTanks()[0].getFill()==1000&&first.getTanks()[1].isEmpty(),"First PFC batch bypassed source50tick/125kHE bill");
        pay(first,25000);tick(first,10);
        h.assertTrue(first.getProgress()==0&&first.getEnergyStored()==0&&first.getTanks()[0].isEmpty()&&first.getTanks()[1].getFill()==1000&&first.getOutputPressure()==1,"Exact-equality final power tick failed or compressed volume/pressure changed");
        h.assertTrue(input.getFluidInTank(1).isEmpty()&&input.drain(1000,EXECUTE).isEmpty()&&first.getTanks()[1].getFill()==1000,"Forge laundered pressure-one intermediate PFC");
        h.assertTrue(second.setInputPressure(1)&&second.setSelectedFluid(fluid),"Second source stage cannot select real pressure-one input");
        var net=new FluidNet(fluid);net.addProvider(first);net.addReceiver(second);net.update();
        h.assertTrue(first.getTanks()[1].isEmpty()&&second.getTanks()[0].getFill()==1000&&second.getInputPressure()==1,"Actual native pressure channel failed to preserve intermediate PFC");
        pay(second,100000);tick(second,40);pay(second,25000);tick(second,10);var output=second.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).drain(1000,EXECUTE);
        h.assertTrue(output.getAmount()==1000&&output.getFluid()==ModFluids.PERFLUOROMETHYL_COLD.getSource()&&second.getOutputPressure()==0&&second.getEnergyStored()==0&&second.getTanks()[0].isEmpty()&&second.getTanks()[1].isEmpty(),"Genuine two-stage fusion cryogen chain failed exact250kHE/1000mB contract");h.succeed();
    }

    @GameTest(template="solar_facility",batch="compressor_network",timeoutTicks=260)
    public static void realPhysicalDuctMovesEarnedPressureOnePfcIntoASecondCompressorWithoutForgeConversion(GameTestHelper h){
        var first=build(h);var second=build(h,new BlockPos(20,1,10),Direction.NORTH);var fluid=ModFluids.PERFLUOROMETHYL.getSource();
        h.assertTrue(second.setInputPressure(1)&&second.setSelectedFluid(fluid),"Second physical compressor cannot configure pressure-one demand");
        for(int x=14;x<=18;x++){var at=new BlockPos(x,1,10);h.setBlock(at,ModBlocks.FLUID_DUCT.get());((FluidDuctBlockEntity)h.getBlockEntity(at)).setFluidType(fluid);}
        var pipeBlock=(FluidDuctBlock)ModBlocks.FLUID_DUCT.get();for(int x=14;x<=18;x++){var at=h.absolutePos(new BlockPos(x,1,10));h.getLevel().setBlockAndUpdate(at,pipeBlock.getConnectionState(h.getLevel(),at));}
        var sourcePort=h.getLevel().getBlockEntity(first.getBlockPos().east());var input=sourcePort.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.EAST).orElseThrow(AssertionError::new);
        h.assertTrue(input.fill(new FluidStack(fluid,1000),EXECUTE)==1000,"Actual source port rejected ordinary PFC");pay(first,100000);
        h.runAfterDelay(45,()->{h.assertTrue(first.getProgress()==40&&first.getEnergyStored()==0,"Finite first compressor did not pause after40paidticks");pay(first,25000);pay(second,100000);});
        h.runAfterDelay(120,()->{h.assertTrue(first.getTanks()[0].isEmpty()&&first.getTanks()[1].isEmpty()&&second.getTanks()[0].getFill()==1000&&second.getInputPressure()==1&&second.getProgress()==40,"Actual ducts did not transport earned pressure-one intermediate: source="+first.getTanks()[1].getFill()+", target="+second.getTanks()[0].getFill()+", progress="+second.getProgress());pay(second,25000);});
        h.runAfterDelay(180,()->{var output=second.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).drain(1000,EXECUTE);h.assertTrue(output.getFluid()==ModFluids.PERFLUOROMETHYL_COLD.getSource()&&output.getAmount()==1000&&first.getEnergyStored()==0&&second.getEnergyStored()==0&&second.getTanks()[0].isEmpty()&&second.getTanks()[1].isEmpty(),"Actual paid compressor→duct→compressor cryogen loop lost/created volume or energy");h.succeed();});
    }

    @GameTest(template="solar_facility",batch="compressor")
    public static void genericFivePressureStagesKeepWholeBatchQuantaAndRejectIllicitRetargets(GameTestHelper h){
        var be=build(h);
        for(int pressure=0;pressure<=4;pressure++){
            h.assertTrue(be.setInputPressure(pressure)&&be.setSelectedFluid(Fluids.WATER),"Cannot configure source generic pressure"+pressure);
            h.assertTrue(be.transferFluid(Fluids.WATER,pressure,1000)==0&&be.transferFluid(Fluids.WATER,(pressure+1)%6,1)==1,"Native input guessed or ignored pressure");
            pay(be,100000);tick(be,40);pay(be,100000);tick(be,40);pay(be,50000);tick(be,20);
            h.assertTrue(be.getProgress()==0&&be.getTanks()[0].isEmpty()&&be.getTanks()[1].getFill()==1000&&be.getOutputPressure()==pressure+1&&be.getEnergyStored()==0,"Generic100t/250kHE pressure stage changed at"+pressure);
            be.useUpFluid(Fluids.WATER,pressure+1,1000);
        }
        h.assertTrue(!be.setInputPressure(-1)&&!be.setInputPressure(5)&&!be.setInputPressure(Integer.MAX_VALUE),"Invalid input pressure entered compressor state");h.succeed();
    }

    @GameTest(template="solar_facility",batch="compressor")
    public static void paidWorkSurvivesBlackoutRecoveryAndFreshInstanceReloadWithoutRetaggingRetainedBuffers(GameTestHelper h){
        var be=build(h);var fluid=ModFluids.PERFLUOROMETHYL.getSource();be.transferFluid(fluid,0,1000);pay(be,100000);tick(be,40);tick(be,3);
        var saved=be.saveWithoutMetadata();h.assertTrue(be.getProgress()==40&&!be.setInputPressure(1)&&!be.setSelectedFluid(Fluids.WATER),"Power loss/reset or setting change reused paid source material");
        var next=build(h,new BlockPos(24,1,10),Direction.NORTH);next.load(saved);h.assertTrue(next.isFacilityReady()&&next.getProgress()==40&&next.getTanks()[0].getFill()==1000&&next.getInputPressure()==0,"Fresh BE disk reload lost paid work or flat tank NBT");
        next.setRecoveryPaused(true);var forge=next.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var before=next.saveWithoutMetadata();h.assertTrue(forge.drain(new FluidStack(fluid,1000),SIMULATE).getAmount()==1000&&before.equals(next.saveWithoutMetadata()),"Paused recovery simulation mutated real paid state");tick(next,3);h.assertTrue(next.getProgress()==40,"Recovery pause erased already-paid source work");next.setRecoveryPaused(false);pay(next,25000);tick(next,10);
        h.assertTrue(next.getTanks()[1].getFill()==1000&&next.getOutputPressure()==1&&saved.getInt("progress")==40&&saved.getInt("input_amount")==1000,"Reload/snapshot aliased or duplicated material");
        h.assertTrue(!next.setSelectedFluid(Fluids.WATER)&&next.getSelectedFluid()==fluid&&next.getTanks()[1].getFill()==1000,"Retarget silently deleted incompatible retained output");h.succeed();
    }

    @GameTest(template="solar_facility",batch="compressor")
    public static void blockedOutputDoesNotSpendMorePowerAndPressureRecoveryNeverUsesForgeLaundering(GameTestHelper h){
        var be=build(h);var fluid=ModFluids.PERFLUOROMETHYL.getSource();be.transferFluid(fluid,0,1000);pay(be,100000);tick(be,5);be.getTanks()[1].fillNativeMb(fluid,1,16000);long energy=be.getEnergyStored();tick(be,10);
        h.assertTrue(be.getProgress()==5&&be.getEnergyStored()==energy&&be.getTanks()[0].getFill()==1000,"Output backpressure charged more work or deleted input");
        be.setRecoveryPaused(true);var handler=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);h.assertTrue(handler.drain(new FluidStack(fluid,17000),SIMULATE).getAmount()==1000,"Recovery Forge view exposed pressure-one output as pressure zero");
        be.useUpFluid(fluid,0,1000);be.useUpFluid(fluid,1,16000);h.assertTrue(be.getTanks()[0].isEmpty()&&be.getTanks()[1].isEmpty()&&be.getProgress()==5,"Native recovery lost pressure-specific material or paused work");h.succeed();
    }

    @GameTest(template="solar_facility",batch="compressor")
    public static void originalUpgradeCurvesRequireInstalledUpgradesAndMovingOneSetCannotMultiplyPaidBenefits(GameTestHelper h){
        var be=build(h);be.getInventory().setStackInSlot(2,new ItemStack(ModItems.UPGRADE_SPEED_3.get()));be.getInventory().setStackInSlot(3,new ItemStack(ModItems.UPGRADE_POWER_3.get()));be.transferFluid(Fluids.WATER,0,1000);pay(be,6250);tick(be,5);
        h.assertTrue(be.getProgress()==5&&be.getMaxProgress()==10&&be.getConsumption()==625,"Original generic speed3/POWER3 curve changed");
        // Reproduce the actual exploit: physically move the one installed set
        // into a second real machine after starting the first cheap batch.
        var second=build(h,new BlockPos(24,1,10),Direction.NORTH);for(int slot=2;slot<=3;slot++)second.getInventory().setStackInSlot(slot,be.getInventory().extractItem(slot,1,false));tick(be,1);
        h.assertTrue(be.getProgress()==1&&be.getEnergyStored()==625&&be.getMaxProgress()==100&&be.getConsumption()==2500&&be.getTanks()[0].getFill()==1000&&be.getTanks()[1].isEmpty(),"Removed upgrades left cheap/fast work latched or refunded already-spent3125HE");
        second.transferFluid(Fluids.WATER,0,1000);pay(second,6250);tick(second,10);tick(be,5);
        h.assertTrue(second.getTanks()[1].getFill()==1000&&second.getEnergyStored()==0&&be.getProgress()==1&&be.getTanks()[1].isEmpty()&&be.getTanks()[0].getFill()==1000,"One moved upgrade set multiplied its benefits across two compressors");
        be.setRecoveryPaused(true);be.useUpFluid(Fluids.WATER,0,1000);h.assertTrue(be.setSelectedFluid(ModFluids.PERFLUOROMETHYL.getSource()),"Cannot retarget recovered empty source tanks");be.setRecoveryPaused(false);
        be.getInventory().setStackInSlot(2,new ItemStack(ModItems.UPGRADE_SPEED_3.get()));be.getInventory().setStackInSlot(3,new ItemStack(ModItems.UPGRADE_OVERDRIVE_3.get()));h.assertTrue(be.getMaxProgress()==3&&be.getConsumption()==17500,"Original custom50/(3+1)/(3+1) floor or OVERDRIVE power changed");
        for(int slot=1;slot<4;slot++)be.getInventory().setStackInSlot(slot,new ItemStack(ModItems.UPGRADE_OVERDRIVE_3.get()));h.assertTrue(be.getOverdriveLevel()==9&&be.getMaxProgress()==5&&be.getConsumption()==47500,"Battery-slot upgrade support or OVERDRIVE9 cap changed");h.succeed();
    }

    @GameTest(template="solar_facility",batch="compressor")
    public static void originalCompoundBodyRotatesAndAllThreePortsEnforceLifecycleAndSingletonInsertion(GameTestHelper h){
        for(var facing:Direction.Plane.HORIZONTAL){
            var be=build(h);var block=(MachineCompressorBlock)be.getBlockState().getBlock();
            // Rotate the live facility by ordinary break/rebuild, never by retagging parts.
            if(facing!=Direction.NORTH){h.getLevel().removeBlock(be.getBlockPos(),false);h.setBlock(CORE,ModBlocks.COMPRESSOR.get().defaultBlockState().setValue(MachineCompressorBlock.FACING,facing));be=(MachineCompressorBlockEntity)h.getBlockEntity(CORE);}
            h.assertTrue(be.isFacilityReady()&&block.getStructureHelper().getStructureMap().size()==59,"Source compound60-cell geometry failed orientation"+facing);int ports=0;
            for(var local:block.getStructureHelper().getStructureMap().keySet()){
                var at=block.getStructureHelper().getRotatedPos(be.getBlockPos(),local,facing);var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(at);if(part.getPartRole()!=PartRole.UNIVERSAL_CONNECTOR)continue;ports++;var face=part.getAllowedFluidSides().iterator().next();
                var fluid=part.getCapability(ForgeCapabilities.FLUID_HANDLER,face).orElseThrow(AssertionError::new);var power=part.getCapability(ForgeCapabilities.ENERGY,face).orElseThrow(AssertionError::new);var items=part.getCapability(ForgeCapabilities.ITEM_HANDLER,face).orElseThrow(AssertionError::new);
                h.assertTrue(!part.getCapability(ForgeCapabilities.FLUID_HANDLER,face.getOpposite()).isPresent()&&!part.getCapability(ForgeCapabilities.ENERGY,Direction.UP).isPresent(),"Physical compressor port leaked opposite/vertical access");
                var upgrades=new ItemStack(ModItems.UPGRADE_SPEED_1.get(),64);h.assertTrue(items.insertItem(2,upgrades,true).getCount()==63&&be.getInventory().getStackInSlot(2).isEmpty()&&items.insertItem(2,upgrades,false).getCount()==63&&items.insertItem(2,upgrades,false).getCount()==64,"Singleton automation voided/stored excess upgrade stack");items.extractItem(2,1,false);
                part.invalidateCaps();part.reviveCaps();h.assertTrue(fluid.fill(new FluidStack(Fluids.WATER,1),EXECUTE)==0&&power.receiveEnergy(1,false)==0&&items.getStackInSlot(2).isEmpty()&&items.insertItem(2,upgrades,false).getCount()==64,"Stale raw physical-port capability revived");
                var fresh=part.getCapability(ForgeCapabilities.ENERGY,face).orElseThrow(AssertionError::new);h.assertTrue(fresh.receiveEnergy(1,false)==1&&fresh.extractEnergy(1,false)==0&&!fresh.canExtract(),"Fresh port failed receive-only energy contract");be.setEnergyStored(0);
            }
            h.assertTrue(ports==3&&!be.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).isPresent(),"Source three ports or local-controller boundary changed");h.getLevel().removeBlock(be.getBlockPos(),false);
        }h.succeed();
    }

    @GameTest(template="solar_facility",batch="compressor")
    public static void rootAndPartCapabilityHandlesCannotMutateAfterRootInvalidationAndRevival(GameTestHelper h){
        var be=build(h);var fluid=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var energy=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);var items=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);be.invalidateCaps();be.reviveCaps();
        h.assertTrue(fluid.fill(new FluidStack(Fluids.WATER,1000),EXECUTE)==0&&energy.receiveEnergy(1000,false)==0&&items.insertItem(2,new ItemStack(ModItems.UPGRADE_SPEED_1.get()),false).getCount()==1,"Stale root raw capability mutated revived compressor");
        h.assertTrue(be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(Fluids.WATER,1000),EXECUTE)==1000,"Fresh root cap failed after lifecycle recovery");h.succeed();
    }

    @GameTest(template="solar_facility",batch="compressor")
    public static void portablePressureBuffersPersistOnceWithoutCopyingDroppedInventoryEnergyOrPaidWork(GameTestHelper h){
        var be=build(h);var fluid=ModFluids.PERFLUOROMETHYL.getSource();be.transferFluid(fluid,0,1000);pay(be,100000);tick(be,5);be.getInventory().setStackInSlot(2,new ItemStack(ModItems.UPGRADE_SPEED_1.get()));be.getTanks()[1].fillNativeMb(fluid,1,123);
        var at=be.getBlockPos();var bounds=new AABB(at).inflate(5);var baseline=h.getLevel().getEntitiesOfClass(ItemEntity.class,bounds).stream().map(ItemEntity::getUUID).collect(Collectors.toSet());h.getLevel().destroyBlock(at,true);var items=h.getLevel().getEntitiesOfClass(ItemEntity.class,bounds).stream().filter(e->!baseline.contains(e.getUUID())).toList();
        try{int machines=0,upgrades=0;ItemStack portable=ItemStack.EMPTY;for(var entity:items){var item=entity.getItem();if(item.is(ModBlocks.COMPRESSOR.get().asItem())){machines+=item.getCount();portable=item.copy();}if(item.is(ModItems.UPGRADE_SPEED_1.get()))upgrades+=item.getCount();}
            h.assertTrue(machines==1&&upgrades==1&&portable.hasTag(),"Compressor break duplicated/lost portable or inventory: machines="+machines+", upgrades="+upgrades+", baseline="+baseline.size());var tag=portable.getTag().getCompound("BlockEntityTag");h.assertTrue(!tag.contains("inventory")&&tag.getLong("energy")==0&&tag.getInt("progress")==0,"Portable contains duplicated inventory/FE/paid work");var restored=build(h);restored.load(tag);
            h.assertTrue(restored.getTanks()[0].getFill()==1000&&restored.getTanks()[1].getFill()==123&&restored.getOutputPressure()==1&&restored.getEnergyStored()==0&&restored.getInventory().getStackInSlot(2).isEmpty(),"Actual portable tank pressure/material failed fresh-BE restoration");h.succeed();
        }finally{for(var entity:items)entity.discard();}
    }

    @GameTest(template="solar_facility",batch="compressor")
    public static void corruptPaidTimingCannotCreateOneHeBatchesAndFutureSchemasRemainRecoveryOnly(GameTestHelper h){
        var be=build(h);var fluid=ModFluids.PERFLUOROMETHYL.getSource();be.transferFluid(fluid,0,1000);pay(be,100000);tick(be,5);var paid=be.saveWithoutMetadata();
        var corrupt=paid.copy();corrupt.putInt("progress",1);corrupt.putInt("cycleDuration",2);corrupt.putLong("cycleCost",1);var next=build(h,new BlockPos(24,1,10),Direction.NORTH);next.load(corrupt);long before=next.getEnergyStored();tick(next,1);
        h.assertTrue(next.getProgress()==1&&next.getMaxProgress()==50&&next.getConsumption()==2500&&next.getEnergyStored()==before-2500&&next.getTanks()[0].getFill()==1000&&next.getTanks()[1].isEmpty(),"Corrupt matching-fingerprint latch produced a nearly-free batch");
        var future=paid.copy();future.putInt("compressor_version",99);next.load(future);before=next.getEnergyStored();tick(next,5);
        h.assertTrue(!next.isProcessingStateValid()&&next.getEnergyStored()==before&&next.getProgress()==0&&next.getTanks()[0].getFill()==1000&&next.getTanks()[1].isEmpty()&&next.saveWithoutMetadata().getInt("compressor_version")==99,"Unknown save schema silently reinterpreted into current paid work");next.setRecoveryPaused(true);
        h.assertTrue(next.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).drain(1000,EXECUTE).getAmount()==1000,"Quarantined future-state source fluid cannot be safely recovered");
        var legacy=paid.copy();legacy.putInt("compressor_version",1);legacy.remove("cycleSpeed");legacy.remove("cyclePower");legacy.remove("cycleOverdrive");next.load(legacy);h.assertTrue(next.getProgress()==5&&next.getMaxProgress()==50&&next.getConsumption()==2500,"Valid first-schema paid work lost best-effort upgrade migration");h.succeed();
    }

    @GameTest(template="solar_facility",batch="compressor")
    public static void malformedCapacitiesCannotExpandTheMachineAndOversizedFluidIsHeldForRecoveryWithoutTruncation(GameTestHelper h){
        var be=build(h);var fluid=ModFluids.PERFLUOROMETHYL.getSource();be.transferFluid(fluid,0,1000);var saved=be.saveWithoutMetadata();saved.putLong("capacity",Long.MAX_VALUE);saved.putLong("energy",Long.MAX_VALUE);saved.putInt("input_max",Integer.MAX_VALUE);saved.putInt("input_amount",20000);saved.putInt("output_max",Integer.MAX_VALUE);saved.putInt("output_amount",16001);saved.putString("output_type","hbm_m:perfluoromethyl");saved.putShort("output_p",(short)1);be.load(saved);tick(be,3);
        h.assertTrue(be.getMaxEnergyStored()==100000&&be.getEnergyStored()==100000&&be.getTanks()[0].getCapacityMb()==16000&&be.getTanks()[1].getCapacityMb()==16000&&be.getTanks()[0].getFill()==20000&&be.getTanks()[1].getFill()==16001&&be.getProgress()==0,"Malformed capacity created expandable storage, work, or silently truncated retained fluid");
        be.setRecoveryPaused(true);be.useUpFluid(fluid,0,20000);be.useUpFluid(fluid,1,16001);h.assertTrue(be.getTanks()[0].isEmpty()&&be.getTanks()[1].isEmpty(),"Oversized historical material cannot be drained at actual pressure");h.succeed();
    }
}
