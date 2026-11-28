package com.hbm_m.gametest;

import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineCompressorBlock;
import com.hbm_m.block.machines.PressureOilFacilityBlock;
import com.hbm_m.blockentity.machines.MachineCompressorBlockEntity;
import com.hbm_m.blockentity.machines.MachineHydrotreaterBlockEntity;
import com.hbm_m.blockentity.machines.MachineVacuumDistillBlockEntity;
import com.hbm_m.blockentity.machines.PressureOilFacilityBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.main.MainRegistry;
import dev.architectury.event.events.common.LifecycleEvent;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Two JVMs, three genuinely paid compression stages, and both pressure-oil facilities. */
final class PressureOilRestartFixture {
    private static final BlockPos VAC=new BlockPos(-4400,200,8),HYDRO=VAC.east(16),LEDGER=VAC.offset(8,0,8);
    private static final BlockPos[] COMPRESSORS={VAC.south(16),VAC.offset(8,0,16),VAC.offset(16,0,16)};
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    private static final Set<Long> ownedTickets=new HashSet<>();
    private static final long[] compressorPayments=new long[3];
    private static boolean stopRegistered,prepared,stageOneTransferred,funded,checkpoint,recovered,verified;
    private static int prepareTicks,recoverTicks;private static long drainedAt=Long.MIN_VALUE;

    private static Set<BlockPos> footprint(IMultiblockController block,BlockPos core){
        var cells=new HashSet<BlockPos>();cells.add(core);
        for(var local:block.getStructureHelper().getStructureMap().keySet())cells.add(block.getStructureHelper().getRotatedPos(core,local,Direction.NORTH));return cells;
    }
    private static void hold(ServerLevel level){
        var needed=new HashSet<Long>();needed.add(new ChunkPos(LEDGER).toLong());
        for(var at:footprint((IMultiblockController)ModBlocks.VACUUM_DISTILL.get(),VAC))needed.add(new ChunkPos(at).toLong());
        for(var at:footprint((IMultiblockController)ModBlocks.HYDROTREATER.get(),HYDRO))needed.add(new ChunkPos(at).toLong());
        for(var core:COMPRESSORS)for(var at:footprint((IMultiblockController)ModBlocks.COMPRESSOR.get(),core))needed.add(new ChunkPos(at).toLong());
        if(needed.isEmpty()||needed.size()>12)throw new AssertionError("Pressure-oil QA footprint exceeded its bounded twelve chunks: "+needed.size());
        for(long id:needed){var chunk=new ChunkPos(id);if(!level.getForcedChunks().contains(id)){level.setChunkForced(chunk.x,chunk.z,true);ownedTickets.add(id);}level.getChunkAt(new BlockPos(chunk.x<<4,VAC.getY(),chunk.z<<4));}
        if(!stopRegistered){stopRegistered=true;LifecycleEvent.SERVER_STOPPING.register(server->{if(server==level.getServer())release(level);});}
    }
    private static void release(ServerLevel level){
        for(long id:ownedTickets){var chunk=new ChunkPos(id);level.setChunkForced(chunk.x,chunk.z,false);}
        if(!ownedTickets.isEmpty())MainRegistry.LOGGER.info("HBM_PRESSURE_OIL_QA_TICKETS_RELEASED owned={} priorForcedStatePreserved=true",ownedTickets.size());ownedTickets.clear();
    }
    private static void clear(ServerLevel level,IMultiblockController block,BlockPos core){level.removeBlock(core,false);for(var at:footprint(block,core))level.setBlock(at,Blocks.AIR.defaultBlockState(),3);}
    private static MachineVacuumDistillBlockEntity vacuum(ServerLevel level){if(!(level.getBlockEntity(VAC) instanceof MachineVacuumDistillBlockEntity be)||!be.isFacilityReady())throw new AssertionError("Actual81-cell restart Vacuum missing");return be;}
    private static MachineHydrotreaterBlockEntity hydro(ServerLevel level){if(!(level.getBlockEntity(HYDRO) instanceof MachineHydrotreaterBlockEntity be)||!be.isFacilityReady())throw new AssertionError("Actual63-cell restart Hydro missing");return be;}
    private static MachineCompressorBlockEntity compressor(ServerLevel level,int i){if(!(level.getBlockEntity(COMPRESSORS[i]) instanceof MachineCompressorBlockEntity be)||!be.isFacilityReady())throw new AssertionError("Actual restart compressor absent stage="+i);return be;}
    private static CompoundTag ledger(ServerLevel level){var marker=level.getBlockEntity(LEDGER);if(marker==null)throw new AssertionError("Pressure-oil source invoice barrel missing");return marker.getPersistentData();}
    private static IEnergyStorage compressorPower(ServerLevel level,int i){return level.getBlockEntity(COMPRESSORS[i].west()).getCapability(ForgeCapabilities.ENERGY,Direction.WEST).orElseThrow(AssertionError::new);}
    private static IFluidHandler compressorFluid(ServerLevel level,int i){return level.getBlockEntity(COMPRESSORS[i].east()).getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.EAST).orElseThrow(AssertionError::new);}
    private static net.minecraft.world.level.block.entity.BlockEntity port(PressureOilFacilityBlockEntity be){return be.getLevel().getBlockEntity(be.getConnectionPositions().get(0).position());}
    private static IFluidHandler fluid(PressureOilFacilityBlockEntity be){return port(be).getCapability(ForgeCapabilities.FLUID_HANDLER,be.getConnectionPositions().get(0).side()).orElseThrow(AssertionError::new);}
    private static void pay(PressureOilFacilityBlockEntity be,int amount){if(port(be).getCapability(ForgeCapabilities.ENERGY,be.getConnectionPositions().get(0).side()).orElseThrow(AssertionError::new).receiveEnergy(amount,false)!=amount)throw new AssertionError("Actual oil facility port rejected finiteHE="+amount);}
    private static void handoff(IFluidStandardTransceiverMK2 source,IFluidStandardTransceiverMK2 target,Fluid fluid,int pressure,int amount){
        if(source.getFluidAvailable(fluid,pressure)<amount||target.getDemand(fluid,pressure)<amount)throw new AssertionError("Earned native-pressure handoff unavailable p="+pressure+" amount="+amount);
        long rejected=target.transferFluid(fluid,pressure,amount);long accepted=amount-rejected;source.useUpFluid(fluid,pressure,accepted);
        if(accepted!=amount)throw new AssertionError("Actual pressure transfer accepted only "+accepted+" of "+amount);
    }
    private static void setId(PressureOilFacilityBlockEntity be,int slot,Fluid fluid){var id=new ItemStack(ModItems.FLUID_IDENTIFIER.get());FluidIdentifierItem.setType(id,fluid,true);be.getInventory().setStackInSlot(slot,id);}
    private static void compressionInvoice(ServerLevel level){
        for(int i=0;i<3;i++){var be=compressor(level,i);int output=i==2?950:0;if(be.getEnergyStored()!=0||be.getProgress()!=0||!be.getTanks()[0].isEmpty()||be.getTanks()[1].getFill()!=output||i==2&&(be.getTanks()[1].getStoredFluid()!=ModFluids.HYDROGEN.getSource()||be.getOutputPressure()!=1))throw new AssertionError("Earned three-stage750kHE pressure invoice changed stage="+i+" input="+be.getTanks()[0].getFill()+" output="+be.getTanks()[1].getFill()+" HE="+be.getEnergyStored()+" work="+be.getProgress());}
    }
    private static void quantities(ServerLevel level,int batches){
        var vacuum=vacuum(level);var hydro=hydro(level);int[] vac={1000-100*batches,40*batches,25*batches,20*batches,15*batches};int[] hyd={1000-100*batches,50-5*batches,90*batches,15*batches};
        Fluid[] vacTypes={ModFluids.CRUDE_OIL.getSource(),ModFluids.HEAVYOIL_VACUUM.getSource(),ModFluids.REFORMATE.getSource(),ModFluids.LIGHTOIL_VACUUM.getSource(),ModFluids.SOURGAS.getSource()};
        Fluid[] hydTypes={ModFluids.CRUDE_OIL.getSource(),ModFluids.HYDROGEN.getSource(),ModFluids.OIL_DS.getSource(),ModFluids.SOURGAS.getSource()};
        for(int i=0;i<vac.length;i++)if(vacuum.getAllTanks()[i].getFill()!=vac[i]||vacuum.getAllTanks()[i].getPressure()!=(i==0?2:0)||vac[i]>0&&vacuum.getAllTanks()[i].getStoredFluid()!=vacTypes[i])throw new AssertionError("Vacuum disk invoice tank="+i+" expected="+vac[i]+" actual="+vacuum.getAllTanks()[i].getFill());
        for(int i=0;i<hyd.length;i++)if(hydro.getAllTanks()[i].getFill()!=hyd[i]||hydro.getAllTanks()[i].getPressure()!=(i==1?1:0)||hyd[i]>0&&hydro.getAllTanks()[i].getStoredFluid()!=hydTypes[i])throw new AssertionError("Hydro disk invoice tank="+i+" expected="+hyd[i]+" actual="+hydro.getAllTanks()[i].getFill());
        if(vacuum.getEnergyStored()!=100000L-10000L*batches||hydro.getEnergyStored()!=200000L-20000L*batches||vacuum.getCompletedBatches()!=batches||hydro.getCompletedBatches()!=batches||!hydro.getInventory().getStackInSlot(10).is(ModItems.CATALYTIC_CONVERTER.get())||hydro.getInventory().getStackInSlot(10).getCount()!=1||!vacuum.getInventory().getStackInSlot(11).is(ModItems.FLUID_IDENTIFIER.get())||!hydro.getInventory().getStackInSlot(9).is(ModItems.FLUID_IDENTIFIER.get()))throw new AssertionError("Pressure-oil source HE, paid batch count, identifier or reusable catalyst changed");compressionInvoice(level);
    }
    static boolean prepareUntilReady(ServerLevel level){
        try{
            if(checkpoint)return true;if(++prepareTicks>900)throw new AssertionError("Actual source pressure preparation exceeded900epochs: payments="+java.util.Arrays.toString(compressorPayments)+" funded="+funded);
            if(!prepared){
                prepared=true;hold(level);clear(level,(IMultiblockController)ModBlocks.VACUUM_DISTILL.get(),VAC);clear(level,(IMultiblockController)ModBlocks.HYDROTREATER.get(),HYDRO);for(var at:COMPRESSORS)clear(level,(IMultiblockController)ModBlocks.COMPRESSOR.get(),at);
                level.setBlock(VAC,ModBlocks.VACUUM_DISTILL.get().defaultBlockState().setValue(PressureOilFacilityBlock.FACING,Direction.NORTH),3);level.setBlock(HYDRO,ModBlocks.HYDROTREATER.get().defaultBlockState().setValue(PressureOilFacilityBlock.FACING,Direction.NORTH),3);level.setBlock(LEDGER,Blocks.BARREL.defaultBlockState(),3);
                for(var at:COMPRESSORS)level.setBlock(at,ModBlocks.COMPRESSOR.get().defaultBlockState().setValue(MachineCompressorBlock.FACING,Direction.NORTH),3);
                vacuum(level).setRecoveryPaused(true);hydro(level).setRecoveryPaused(true);setId(vacuum(level),11,ModFluids.CRUDE_OIL.getSource());setId(hydro(level),9,ModFluids.CRUDE_OIL.getSource());hydro(level).getInventory().setStackInSlot(10,new ItemStack(ModItems.CATALYTIC_CONVERTER.get()));
                if(!compressor(level,0).setSelectedFluid(ModFluids.CRUDE_OIL.getSource())||!compressor(level,1).setInputPressure(1)||!compressor(level,1).setSelectedFluid(ModFluids.CRUDE_OIL.getSource())||!compressor(level,2).setSelectedFluid(ModFluids.HYDROGEN.getSource())||compressorFluid(level,0).fill(new FluidStack(ModFluids.CRUDE_OIL.getSource(),1000),EXECUTE)!=1000||compressorFluid(level,2).fill(new FluidStack(ModFluids.HYDROGEN.getSource(),1000),EXECUTE)!=1000)throw new AssertionError("Real pressure-source compressor setup failed");return false;
            }
            for(int i=0;i<3;i++){int payment=(int)Math.min(250000-compressorPayments[i],Math.max(0,compressor(level,i).getMaxEnergyStored()-compressor(level,i).getEnergyStored()));if(payment>0){int paid=compressorPower(level,i).receiveEnergy(payment,false);if(paid!=payment)throw new AssertionError("Physical compressor port rejected streamed finiteHE");compressorPayments[i]+=paid;}}
            if(!stageOneTransferred&&compressor(level,0).getTanks()[1].getFill()==1000){handoff(compressor(level,0),compressor(level,1),ModFluids.CRUDE_OIL.getSource(),1,1000);stageOneTransferred=true;}
            if(!funded&&compressor(level,1).getTanks()[1].getFill()==1000&&compressor(level,2).getTanks()[1].getFill()==1000){
                for(long paid:compressorPayments)if(paid!=250000)throw new AssertionError("Compressed source appeared before its actual250kHE bill");
                var vacuum=vacuum(level);var hydro=hydro(level);vacuum.setRecoveryPaused(false);hydro.setRecoveryPaused(false);handoff(compressor(level,1),vacuum,ModFluids.CRUDE_OIL.getSource(),2,1000);handoff(compressor(level,2),hydro,ModFluids.HYDROGEN.getSource(),1,50);
                if(fluid(hydro).fill(new FluidStack(ModFluids.CRUDE_OIL.getSource(),1000),EXECUTE)!=1000)throw new AssertionError("Hydro physical port rejected finite rawP0oil");pay(vacuum,100000);pay(hydro,200000);funded=true;quantities(level,0);return false;
            }
            if(!funded)return false;var vacuum=vacuum(level);var hydro=hydro(level);
            if(vacuum.getCompletedBatches()==1&&!vacuum.isRecoveryPaused())vacuum.setRecoveryPaused(true);if(hydro.getCompletedBatches()==1&&!hydro.isRecoveryPaused())hydro.setRecoveryPaused(true);
            if(vacuum.getCompletedBatches()>1||hydro.getCompletedBatches()>1)throw new AssertionError("Natural pressure-oil checkpoint missed its first paid batch");if(vacuum.getCompletedBatches()!=1||hydro.getCompletedBatches()!=1)return false;
            quantities(level,1);checkpoint=true;return true;
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    static void freezeCheckpoint(ServerLevel level){
        quantities(level,1);var vacuum=vacuum(level);var hydro=hydro(level);if(!checkpoint||!vacuum.isRecoveryPaused()||!hydro.isRecoveryPaused()||vacuum.getLastProcessingEpoch()<0||hydro.getLastProcessingEpoch()<0||(hydro.getLastProcessingEpoch()&1)!=0)throw new AssertionError("Pressure-oil paid source cadence/checkpoint missing");
        var tag=ledger(level);tag.putInt("version",1);tag.put("vacuum",vacuum.saveWithoutMetadata());tag.put("hydro",hydro.saveWithoutMetadata());tag.putLongArray("compressorPayments",compressorPayments.clone());for(int i=0;i<3;i++){tag.put("compressor"+i,compressor(level,i).saveWithoutMetadata());compressor(level,i).setChanged();}level.getBlockEntity(LEDGER).setChanged();vacuum.setChanged();hydro.setChanged();
    }
    static void recover(ServerLevel level){
        try{
            hold(level);var tag=ledger(level);var vacuum=vacuum(level);var hydro=hydro(level);quantities(level,1);
            if(tag.getInt("version")!=1||!vacuum.isRecoveryPaused()||!hydro.isRecoveryPaused()||!tag.getCompound("vacuum").equals(vacuum.saveWithoutMetadata())||!tag.getCompound("hydro").equals(hydro.saveWithoutMetadata())||!java.util.Arrays.equals(tag.getLongArray("compressorPayments"),new long[]{250000,250000,250000}))throw new AssertionError("Real pressure-oil disk restart changed paid state: vacuumExpected="+tag.getCompound("vacuum")+" vacuumActual="+vacuum.saveWithoutMetadata()+" hydroExpected="+tag.getCompound("hydro")+" hydroActual="+hydro.saveWithoutMetadata());
            for(int i=0;i<3;i++)if(!tag.getCompound("compressor"+i).equals(compressor(level,i).saveWithoutMetadata()))throw new AssertionError("Disk restart changed actual paid pressure-source stage="+i);
            var beforeVac=vacuum.saveWithoutMetadata();var beforeHydro=hydro.saveWithoutMetadata();MachineVacuumDistillBlockEntity.tick(level,VAC,vacuum.getBlockState(),vacuum);MachineHydrotreaterBlockEntity.tick(level,HYDRO,hydro.getBlockState(),hydro);quantities(level,1);var afterVac=vacuum.saveWithoutMetadata();var afterHydro=hydro.saveWithoutMetadata();beforeVac.remove("lastEpoch");beforeHydro.remove("lastEpoch");afterVac.remove("lastEpoch");afterHydro.remove("lastEpoch");if(!beforeVac.equals(afterVac)||!beforeHydro.equals(afterHydro))throw new AssertionError("Paused disk checkpoint replayed input, energy, work or outputs");
            vacuum.setRecoveryPaused(false);hydro.setRecoveryPaused(false);recovered=true;
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    static boolean verifyUntilReady(ServerLevel level){
        if(verified)return true;if(!recovered)return false;
        try{
            if(++recoverTicks>100)throw new AssertionError("Pressure facilities failed their nine remaining paid natural reactions");var vacuum=vacuum(level);var hydro=hydro(level);
            if(drainedAt==Long.MIN_VALUE){
                if(vacuum.getCompletedBatches()!=10||hydro.getCompletedBatches()!=10)return false;quantities(level,10);
                for(var be:new PressureOilFacilityBlockEntity[]{vacuum,hydro})for(var tank:be.getOutputTanks()){var stack=new FluidStack(tank.getStoredFluid(),tank.getFill());var cap=fluid(be);var snapshot=be.saveWithoutMetadata();if(cap.drain(stack,SIMULATE).getAmount()!=stack.getAmount()||!snapshot.equals(be.saveWithoutMetadata())||cap.drain(stack,EXECUTE).getAmount()!=stack.getAmount())throw new AssertionError("Actual outward port lost a paid pressure-oil coproduct");}
                if(!compressorFluid(level,2).drain(950,EXECUTE).isEmpty())throw new AssertionError("Recovery laundered retained950nativeP1H2 into ForgeP0");drainedAt=level.getGameTime();return false;
            }
            compressionInvoice(level);for(var be:new PressureOilFacilityBlockEntity[]{vacuum,hydro}){for(var tank:be.getAllTanks())if(!tank.isEmpty())throw new AssertionError("Empty pressure-oil facility replayed source material");if(be.getEnergyStored()!=0||be.getCompletedBatches()!=10)throw new AssertionError("Empty pressure-oil facility invented HE or a paid reaction");}if(hydro.getInventory().getStackInSlot(10).getCount()!=1||level.getGameTime()-drainedAt<10)return false;
            verified=true;MainRegistry.LOGGER.info("HBM_PRESSURE_OIL_RESTART_PASS twoJvms=true source81And63Cells=true eightPhysicalFacesEach=true actualThreeCompressionStages750kHE=true genuineP2OilAndP1Hydrogen=true paidOneOfTenBatches=true exactEpochAndCadence=true total1050000FiniteHE=true final400Heavy250Reformate200Light150SourVacuum=true final900OilDs150SourHydro=true retained950HydrogenP1=true catalystReusable=true actualAllP0ProductRecovery=true noReplayTenFreshEpochs=true qaOwnedTicketsReleased=true");release(level);return true;
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    static boolean isVerified(){return verified;}
}
