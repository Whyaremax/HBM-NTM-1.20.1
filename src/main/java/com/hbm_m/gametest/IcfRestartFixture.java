package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.icf.IcfStructuralCoreBlock;
import com.hbm_m.blockentity.machines.icf.*;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.industrial.IcfPelletItem;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.IcfFuel;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Real optical payments and disk persistence. QA tickets cover only this exact physical fixture. */
final class IcfRestartFixture {
    private static final BlockPos CORE=new BlockPos(-3504,200,8),NORTH=CORE.north(13).above(3),SOUTH=CORE.south(13).above(3),MARKER=CORE.east(12);
    private static final Set<Long> ownedTickets=new HashSet<>();
    private static boolean initialized,ready,verified,stopRegistered;
    private static int waits,stage;
    private static long lastEpoch=Long.MIN_VALUE;
    private static MachineIcfBlockEntity vessel(ServerLevel level){return (MachineIcfBlockEntity)level.getBlockEntity(CORE);}
    private static MachineIcfControllerBlockEntity laser(ServerLevel level,BlockPos pos){return (MachineIcfControllerBlockEntity)level.getBlockEntity(pos);}
    private static void hold(ServerLevel level){
        Set<Long> needed=new HashSet<>();
        for(var cell:IcfVesselAssembly.layout())needed.add(new ChunkPos(IcfVesselAssembly.position(CORE,cell.offset(),Direction.NORTH)).toLong());
        for(var pos:new BlockPos[]{NORTH,SOUTH}){needed.add(new ChunkPos(pos).toLong());for(var at:IcfLaserFixtures.simpleLayout(pos,pos.equals(NORTH)?Direction.SOUTH:Direction.NORTH).keySet())needed.add(new ChunkPos(at).toLong());}
        needed.add(new ChunkPos(MARKER).toLong());
        if(needed.isEmpty()||needed.size()>8)throw new AssertionError("Bounded actual ICF QA footprint changed: "+needed);
        for(long id:needed){var chunk=new ChunkPos(id);if(!level.getForcedChunks().contains(id)){level.setChunkForced(chunk.x,chunk.z,true);ownedTickets.add(id);}level.getChunkAt(new BlockPos(chunk.x<<4,CORE.getY(),chunk.z<<4));}
        if(!stopRegistered){stopRegistered=true;LifecycleEvent.SERVER_STOPPING.register(server->{if(server==level.getServer()){if(ready&&!verified)checkpoint(level);release(level);}});}
    }
    private static void release(ServerLevel level){int count=ownedTickets.size();for(long id:ownedTickets){var chunk=new ChunkPos(id);level.setChunkForced(chunk.x,chunk.z,false);}ownedTickets.clear();if(count>0)MainRegistry.LOGGER.info("HBM_ICF_QA_TICKETS_RELEASED owned={} priorForcedStatePreserved=true",count);}
    private static void initialize(ServerLevel level){
        hold(level);
        // Disposable coordinates only. Remove the old owner before replacing its exact owned cells.
        level.removeBlock(CORE,false);for(var pos:new BlockPos[]{NORTH,SOUTH})level.removeBlock(pos,false);
        IcfVesselAssembly.mutate(()->{for(var cell:IcfVesselAssembly.layout())level.setBlock(IcfVesselAssembly.position(CORE,cell.offset(),Direction.NORTH),cell.kind()==IcfVesselAssembly.Kind.CORE?ModBlocks.STRUCT_ICF_CORE.get().defaultBlockState().setValue(IcfStructuralCoreBlock.FACING,Direction.NORTH):IcfVesselAssembly.component(cell.kind()).defaultBlockState(),3);});
        if(!IcfVesselAssembly.assemble(level,CORE))throw new AssertionError("ICF restart exact408-component vessel did not form");
        var north=IcfLaserFixtures.build(level,NORTH,Direction.SOUTH);var south=IcfLaserFixtures.build(level,SOUTH,Direction.NORTH);
        for(int distance=1;distance<=10;distance++){level.setBlock(NORTH.south(distance),Blocks.AIR.defaultBlockState(),3);level.setBlock(SOUTH.north(distance),Blocks.AIR.defaultBlockState(),3);}
        level.setBlockAndUpdate(MARKER,Blocks.BARREL.defaultBlockState());vessel(level).getInventory().setStackInSlot(0,IcfPelletItem.create(IcfFuel.DEUTERIUM,IcfFuel.TRITIUM,false));
        if(vessel(level).getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.SODIUM.getSource(),5000),IFluidHandler.FluidAction.EXECUTE)!=5000)throw new AssertionError("ICF restart finite sodium port fill failed");
        pay(level,north,15000000);pay(level,south,15000000);initialized=true;
    }
    private static void pay(ServerLevel level,MachineIcfControllerBlockEntity laser,int amount){
        var port=level.getBlockEntity(IcfLaserFixtures.port(laser));if(port==null||port.getCapability(ForgeCapabilities.ENERGY,Direction.DOWN).orElseThrow(AssertionError::new).receiveEnergy(amount,false)!=amount)throw new AssertionError("Real ICF PORT rejected finite optical payment");
    }
    static boolean prepareUntilReady(ServerLevel level){
        try{
            if(!initialized){initialize(level);return false;}
            if(!ready&&++waits>100)throw new AssertionError("Bounded actual ICF optics never reached30M paid pellet work: depletion="+IcfPelletItem.getDepletion(vessel(level).getInventory().getStackInSlot(5))+", ready="+vessel(level).isFacilityReady());
            var vessel=vessel(level);
            if(!ready){
                if(IcfPelletItem.getDepletion(vessel.getInventory().getStackInSlot(5))==0)return false;
                if(IcfPelletItem.getDepletion(vessel.getInventory().getStackInSlot(5))!=30000000||laser(level,NORTH).getEnergyStored()!=0||laser(level,SOUTH).getEnergyStored()!=0||vessel.getTanks()[0].getFill()!=0||vessel.getTanks()[1].getFill()!=5000||vessel.getTanks()[2].getFill()!=1||vessel.getHeat()<=0)throw new AssertionError("Actual first optical ICF transaction changed its30M/5000hot/1stellar bill");
                vessel.setRecoveryPaused(true);laser(level,NORTH).setRecoveryPaused(true);laser(level,SOUTH).setRecoveryPaused(true);ready=true;
            }
            // Pausing fuel/laser work does not freeze source passive thermal decay.
            // Refresh the actual completed world epoch until the whole multi-fixture driver stops.
            checkpoint(level);return true;
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    private static void checkpoint(ServerLevel level){
        if(!(level.getBlockEntity(MARKER) instanceof BarrelBlockEntity marker)||!(level.getBlockEntity(CORE) instanceof MachineIcfBlockEntity vessel))throw new AssertionError("ICF checkpoint owner/marker absent");
        var paper=new ItemStack(Items.PAPER);var tag=paper.getOrCreateTag();tag.putLong("heat",vessel.getHeat());tag.putLong("epoch",vessel.getLastIcfTick());tag.putLong("depletion",IcfPelletItem.getDepletion(vessel.getInventory().getStackInSlot(5)));tag.putLong("northEpoch",laser(level,NORTH).getLastIcfTick());tag.putLong("southEpoch",laser(level,SOUTH).getLastIcfTick());marker.setItem(0,paper);marker.setChanged();vessel.setChanged();
    }
    static void recover(ServerLevel level){
        try{
            hold(level);var vessel=vessel(level);var north=laser(level,NORTH);var south=laser(level,SOUTH);
            if(vessel==null||north==null||south==null||!vessel.isFacilityReady()||!north.isFacilityReady()||!south.isFacilityReady()||!(level.getBlockEntity(MARKER) instanceof BarrelBlockEntity marker))throw new AssertionError("Persisted physical ICF source bodies absent");
            var state=marker.getItem(0).getTag();if(state==null||vessel.getHeat()!=state.getLong("heat")||vessel.getLastIcfTick()!=state.getLong("epoch")||IcfPelletItem.getDepletion(vessel.getInventory().getStackInSlot(5))!=30000000||state.getLong("depletion")!=30000000||north.getLastIcfTick()!=state.getLong("northEpoch")||south.getLastIcfTick()!=state.getLong("southEpoch")||north.getEnergyStored()!=0||south.getEnergyStored()!=0||vessel.getTanks()[0].getFill()!=0||vessel.getTanks()[1].getFill()!=5000||vessel.getTanks()[1].getStoredFluid()!=ModFluids.SODIUM_HOT.getSource()||vessel.getTanks()[2].getFill()!=1||!vessel.isRecoveryPaused()||!north.isRecoveryPaused()||!south.isRecoveryPaused())throw new AssertionError("Real ICF disk restart lost depleted pellet, exact thermal checkpoint, fluid or paid laser state: "+diagnostic(level,state));
            if(vessel.getLaser()!=0||vessel.getMaxLaser()!=0||vessel.getHeatup()!=0||north.getBeamPower()!=0||south.getBeamPower()!=0||north.getLaserLength()!=0||south.getLaserLength()!=0)throw new AssertionError("ICF disk restored a usable saved optical pulse");
            lastEpoch=vessel.getLastIcfTick();TickEvent.SERVER_POST.register(server->{if(server.overworld()==level&&!verified)try{verifyTick(level);}catch(RuntimeException|Error failure){release(level);throw failure;}});
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    private static String diagnostic(ServerLevel level,CompoundTag expected){
        var v=vessel(level);var n=laser(level,NORTH);var s=laser(level,SOUTH);
        return "worldEpoch="+level.getGameTime()+", expected="+(expected==null?"missing":expected)
                +", actualHeat="+v.getHeat()+", actualVesselEpoch="+v.getLastIcfTick()+", actualLaserEpochs="+n.getLastIcfTick()+"/"+s.getLastIcfTick()
                +", depletion="+IcfPelletItem.getDepletion(v.getInventory().getStackInSlot(5))+", laserHE="+n.getEnergyStored()+"/"+s.getEnergyStored()
                +", tankAmounts="+v.getTanks()[0].getFill()+"/"+v.getTanks()[1].getFill()+"/"+v.getTanks()[2].getFill()
                +", hotFluid="+net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(v.getTanks()[1].getStoredFluid())
                +", paused="+v.isRecoveryPaused()+"/"+n.isRecoveryPaused()+"/"+s.isRecoveryPaused()
                +", chunkDirty="+level.getChunkAt(CORE).isUnsaved()+"/"+level.getChunkAt(NORTH).isUnsaved()+"/"+level.getChunkAt(SOUTH).isUnsaved();
    }
    private static void verifyTick(ServerLevel level){
        var vessel=vessel(level);if(vessel.getLastIcfTick()==lastEpoch)return;lastEpoch=vessel.getLastIcfTick();
        if(stage==0){
            if(vessel.getLaser()!=0||vessel.getHeatup()!=0||IcfPelletItem.getDepletion(vessel.getInventory().getStackInSlot(5))!=30000000||vessel.getTanks()[1].getFill()!=5000||vessel.getTanks()[2].getFill()!=1)throw new AssertionError("Unpowered post-restart world epoch replayed old laser/fuel/coproduct work");
            vessel.setRecoveryPaused(false);for(var pos:new BlockPos[]{NORTH,SOUTH}){laser(level,pos).setRecoveryPaused(false);pay(level,laser(level,pos),15000000);}stage=1;return;
        }
        if(vessel.getLaser()!=30000000||vessel.getHeatup()!=56250000||IcfPelletItem.getDepletion(vessel.getInventory().getStackInSlot(5))!=60000000||laser(level,NORTH).getEnergyStored()!=0||laser(level,SOUTH).getEnergyStored()!=0||vessel.getTanks()[1].getFill()!=5000||vessel.getTanks()[2].getFill()!=2)throw new AssertionError("Fresh paid30M physical lasers did not meet D/T ignition and resume exact ICF fuel work after real restart");
        vessel.setRecoveryPaused(true);laser(level,NORTH).setRecoveryPaused(true);laser(level,SOUTH).setRecoveryPaused(true);verified=true;release(level);
        MainRegistry.LOGGER.info("HBM_ICF_RESTART_PASS twoJvms=true source408Cells=true actualTwoPaid15MPorts=true pelletDepletion30MRetained=true heatCheckpointExact=true hotSodium5000=true stellar1Retained=true noSerializedPulse=true fresh30MPaid=true final60MDepletion=true finalStellar2=true qaOwnedTicketsReleased=true");
    }
    static boolean isVerified(){return verified;}
}

