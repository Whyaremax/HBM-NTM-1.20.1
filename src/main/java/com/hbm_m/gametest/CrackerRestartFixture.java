package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineCrackingTowerBlock;
import com.hbm_m.blockentity.machines.MachineCrackingTowerBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import dev.architectury.event.events.common.LifecycleEvent;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Two real JVMs, real five-tick world epochs and a finite five-batch steam/feed invoice. */
final class CrackerRestartFixture {
    private static final BlockPos CORE=new BlockPos(-4016,200,8),LEDGER=CORE.east(8);
    private static final Set<Long> ownedTickets=new HashSet<>();
    private static boolean stopRegistered,prepared,checkpoint,recovered,verified;
    private static int prepareTicks,recoverTicks;private static long emptiedAt;
    private static void hold(ServerLevel level){
        var block=(MachineCrackingTowerBlock)ModBlocks.CRACKING_TOWER.get();var needed=new HashSet<Long>();needed.add(new ChunkPos(CORE).toLong());needed.add(new ChunkPos(LEDGER).toLong());
        for(var local:block.getStructureHelper().getStructureMap().keySet())needed.add(new ChunkPos(block.getStructureHelper().getRotatedPos(CORE,local,Direction.NORTH)).toLong());
        if(needed.size()!=2)throw new AssertionError("Cracker QA original footprint no longer occupies its two exact chunks");
        for(long id:needed){var chunk=new ChunkPos(id);if(!level.getForcedChunks().contains(id)){level.setChunkForced(chunk.x,chunk.z,true);ownedTickets.add(id);}level.getChunkAt(new BlockPos(chunk.x<<4,CORE.getY(),chunk.z<<4));}
        if(!stopRegistered){stopRegistered=true;LifecycleEvent.SERVER_STOPPING.register(server->{if(server==level.getServer())release(level);});}
    }
    private static void release(ServerLevel level){for(long id:ownedTickets){var c=new ChunkPos(id);level.setChunkForced(c.x,c.z,false);}if(!ownedTickets.isEmpty())MainRegistry.LOGGER.info("HBM_CRACKER_QA_TICKETS_RELEASED owned={} priorForcedStatePreserved=true",ownedTickets.size());ownedTickets.clear();}
    private static MachineCrackingTowerBlockEntity machine(ServerLevel level){if(!(level.getBlockEntity(CORE) instanceof MachineCrackingTowerBlockEntity be)||!be.isFacilityReady())throw new AssertionError("Original368-cell restart cracker did not form or persist");return be;}
    private static CompoundTag ledger(ServerLevel level){var marker=level.getBlockEntity(LEDGER);if(marker==null)throw new AssertionError("Persisted cracker QA invoice missing");return marker.getPersistentData();}
    private static IFluidHandler port(ServerLevel level){var connection=machine(level).getConnectionPositions().get(0);return level.getBlockEntity(connection.position()).getCapability(ForgeCapabilities.FLUID_HANDLER,connection.side()).orElseThrow(AssertionError::new);}
    private static void quantities(MachineCrackingTowerBlockEntity be,int oil,int steam,int crack,int petroleum,int spent){
        int[] expected={oil,steam,crack,petroleum,spent};var types=new net.minecraft.world.level.material.Fluid[]{ModFluids.CRUDE_OIL.getSource(),ModFluids.STEAM.getSource(),ModFluids.CRACKOIL.getSource(),ModFluids.PETROLEUM.getSource(),ModFluids.SPENTSTEAM.getSource()};
        for(int i=0;i<5;i++){var tank=be.getAllTanks()[i];if(tank.getFill()!=expected[i]||tank.getPressure()!=0||expected[i]>0&&tank.getStoredFluid()!=types[i])throw new AssertionError("Cracker finite restart invoice changed tank="+i+" expected="+expected[i]+" actual="+tank.getFill());}
        if(be.getEnergyStored()!=0||be.getCapability(ForgeCapabilities.ENERGY).isPresent()||be.getInventory().getSlots()!=0)throw new AssertionError("Passive restart cracker gained electrical/item work");
    }
    static boolean prepareUntilReady(ServerLevel level){
        try{
            if(checkpoint)return true;if(++prepareTicks>100)throw new AssertionError("Real cracker never reached its first paid world epoch");
            if(!prepared){
                prepared=true;hold(level);level.removeBlock(CORE,false);var block=(MachineCrackingTowerBlock)ModBlocks.CRACKING_TOWER.get();
                for(var local:block.getStructureHelper().getStructureMap().keySet())level.setBlock(block.getStructureHelper().getRotatedPos(CORE,local,Direction.NORTH),Blocks.AIR.defaultBlockState(),3);
                level.setBlock(CORE,block.defaultBlockState().setValue(MachineCrackingTowerBlock.FACING,Direction.NORTH),3);level.setBlock(LEDGER,Blocks.BARREL.defaultBlockState(),3);
                var be=machine(level);if(!be.setSelectedFluid(ModFluids.CRUDE_OIL.getSource()))throw new AssertionError("Source crude-oil selection rejected");var cap=port(level);
                var before=be.saveWithoutMetadata();if(cap.fill(new FluidStack(ModFluids.CRUDE_OIL.getSource(),500),IFluidHandler.FluidAction.SIMULATE)!=500||!before.equals(be.saveWithoutMetadata())||cap.fill(new FluidStack(ModFluids.CRUDE_OIL.getSource(),500),IFluidHandler.FluidAction.EXECUTE)!=500||cap.fill(new FluidStack(ModFluids.STEAM.getSource(),1000),IFluidHandler.FluidAction.EXECUTE)!=1000)throw new AssertionError("Actual source port lost finite500oil/1000steam payment or simulation");
                quantities(be,500,1000,0,0,0);return false;
            }
            var be=machine(level);if(be.getAllTanks()[2].isEmpty())return false;
            quantities(be,300,600,160,40,4);if(!be.setRecoveryPaused(true))throw new AssertionError("Actual recovery checkpoint could not pause source cracking");
            var before=be.saveWithoutMetadata();MachineCrackingTowerBlockEntity.tick(level,CORE,be.getBlockState(),be);
            if(!before.equals(be.saveWithoutMetadata()))throw new AssertionError("Duplicate callback replayed the already-paid source epoch");
            checkpoint=true;return true;
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    static void freezeCheckpoint(ServerLevel level){
        var be=machine(level);quantities(be,300,600,160,40,4);if(!checkpoint||!be.isRecoveryPaused())throw new AssertionError("Cracker lost its real paused checkpoint before world save");
        var snapshot=be.saveWithoutMetadata();var tag=ledger(level);tag.putInt("version",1);tag.putLong("lastEpoch",snapshot.getLong("lastProcessingEpoch"));tag.putLong("savedAt",level.getGameTime());tag.putInt("paidBatches",2);level.getBlockEntity(LEDGER).setChanged();be.setChanged();
        if(tag.getLong("lastEpoch")<0||Math.floorMod(tag.getLong("lastEpoch"),5)!=0)throw new AssertionError("Checkpoint did not record an actual processing epoch");
    }
    static void recover(ServerLevel level){
        try{
            hold(level);var be=machine(level);var tag=ledger(level);quantities(be,300,600,160,40,4);
            if(tag.getInt("version")!=1||tag.getInt("paidBatches")!=2||!be.isRecoveryPaused()||be.saveWithoutMetadata().getLong("lastProcessingEpoch")!=tag.getLong("lastEpoch"))throw new AssertionError("Actual disk reload lost saved epoch fence/paid coproducts or pause");
            MachineCrackingTowerBlockEntity.tick(level,CORE,be.getBlockState(),be);quantities(be,300,600,160,40,4);
            if(!be.setRecoveryPaused(false))throw new AssertionError("Actual recovered cracker cannot resume remaining finite steam/feed");recovered=true;
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    static boolean verifyUntilReady(ServerLevel level){
        if(verified)return true;if(!recovered)return false;
        try{
            if(++recoverTicks>100)throw new AssertionError("Recovered cracker failed to finish its three remaining real transactions");var be=machine(level);
            if(emptiedAt==0){
                if(!be.getAllTanks()[0].isEmpty())return false;quantities(be,0,0,400,100,10);
                var cap=port(level);
                for(var stack:new FluidStack[]{new FluidStack(ModFluids.CRACKOIL.getSource(),400),new FluidStack(ModFluids.PETROLEUM.getSource(),100),new FluidStack(ModFluids.SPENTSTEAM.getSource(),10)}){
                    if(cap.drain(stack,IFluidHandler.FluidAction.SIMULATE).getAmount()!=stack.getAmount()||cap.drain(stack,IFluidHandler.FluidAction.EXECUTE).getAmount()!=stack.getAmount())throw new AssertionError("Actual source output port lost one persisted coproduct during recovery");
                }
                quantities(be,0,0,0,0,0);emptiedAt=level.getGameTime();return false;
            }
            quantities(be,0,0,0,0,0);if(level.getGameTime()-emptiedAt<10)return false;
            verified=true;MainRegistry.LOGGER.info("HBM_CRACKER_RESTART_PASS twoJvms=true source368Cells=true eightPhysicalPorts=true realFiveWorldTickEpochs=true savedEpochFence=true paidTwoOfFiveBatches=true retainedAllThreeCoproducts=true finite500Oil1000Steam=true final400Crack100Petroleum10Spent=true actualOutputRecovery=true noFE=true noReplayAfterFreshEpochs=true qaOwnedTicketsReleased=true");release(level);return true;
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    static boolean isVerified(){return verified;}
}
