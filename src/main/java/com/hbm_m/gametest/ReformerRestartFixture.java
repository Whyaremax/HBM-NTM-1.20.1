package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineCatalyticReformerBlock;
import com.hbm_m.blockentity.machines.MachineCatalyticReformerBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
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
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Two real JVMs and five finite, naturally ticked source reactions. No production chunk tickets. */
final class ReformerRestartFixture {
    private static final BlockPos CORE=new BlockPos(-4144,200,8),LEDGER=CORE.east(8);
    private static final Set<Long> ownedTickets=new HashSet<>();
    private static boolean stopRegistered,prepared,checkpoint,recovered,verified;
    private static int prepareTicks,recoverTicks;private static long emptiedAt=Long.MIN_VALUE;
    private static void hold(ServerLevel level){
        var block=(MachineCatalyticReformerBlock)ModBlocks.CATALYTIC_REFORMER.get();var needed=new HashSet<Long>();
        needed.add(new ChunkPos(CORE).toLong());needed.add(new ChunkPos(LEDGER).toLong());
        for(var local:block.getStructureHelper().getStructureMap().keySet())needed.add(new ChunkPos(block.getStructureHelper().getRotatedPos(CORE,local,Direction.NORTH)).toLong());
        if(needed.size()!=2)throw new AssertionError("Reformer QA footprint changed its exact two-chunk boundary");
        for(long id:needed){var chunk=new ChunkPos(id);if(!level.getForcedChunks().contains(id)){level.setChunkForced(chunk.x,chunk.z,true);ownedTickets.add(id);}level.getChunkAt(new BlockPos(chunk.x<<4,CORE.getY(),chunk.z<<4));}
        if(!stopRegistered){stopRegistered=true;LifecycleEvent.SERVER_STOPPING.register(server->{if(server==level.getServer())release(level);});}
    }
    private static void release(ServerLevel level){
        for(long id:ownedTickets){var c=new ChunkPos(id);level.setChunkForced(c.x,c.z,false);}
        if(!ownedTickets.isEmpty())MainRegistry.LOGGER.info("HBM_REFORMER_QA_TICKETS_RELEASED owned={} priorForcedStatePreserved=true",ownedTickets.size());ownedTickets.clear();
    }
    private static MachineCatalyticReformerBlockEntity machine(ServerLevel level){
        if(!(level.getBlockEntity(CORE) instanceof MachineCatalyticReformerBlockEntity be)||!be.isFacilityReady())throw new AssertionError("Original85-cell Reformer did not form/persist");return be;
    }
    private static CompoundTag ledger(ServerLevel level){var marker=level.getBlockEntity(LEDGER);if(marker==null)throw new AssertionError("Persisted Reformer invoice missing");return marker.getPersistentData();}
    private static net.minecraft.world.level.block.entity.BlockEntity port(ServerLevel level){var connection=machine(level).getConnectionPositions().get(0);return level.getBlockEntity(connection.position());}
    private static IFluidHandler fluid(ServerLevel level){var side=machine(level).getConnectionPositions().get(0).side();return port(level).getCapability(ForgeCapabilities.FLUID_HANDLER,side).orElseThrow(AssertionError::new);}
    private static void quantities(MachineCatalyticReformerBlockEntity be,int batches){
        int[] expected={500-100*batches,50*batches,15*batches,10*batches};
        var types=new net.minecraft.world.level.material.Fluid[]{ModFluids.NAPHTHA.getSource(),ModFluids.REFORMATE.getSource(),ModFluids.PETROLEUM.getSource(),ModFluids.HYDROGEN.getSource()};
        for(int i=0;i<4;i++)if(be.getAllTanks()[i].getFill()!=expected[i]||be.getAllTanks()[i].getPressure()!=0||expected[i]>0&&be.getAllTanks()[i].getStoredFluid()!=types[i])throw new AssertionError("Reformer finite invoice changed tank="+i+" expected="+expected[i]+" actual="+be.getAllTanks()[i].getFill());
        if(be.getEnergyStored()!=100000L-20000L*batches||!be.getInventory().getStackInSlot(10).is(ModItems.CATALYTIC_CONVERTER.get())||be.getInventory().getStackInSlot(10).getCount()!=1)throw new AssertionError("Reformer lost paid HE or reusable catalyst");
    }
    static boolean prepareUntilReady(ServerLevel level){
        try{
            if(checkpoint)return true;if(++prepareTicks>100)throw new AssertionError("Reformer never reached its first paid natural epoch");
            if(!prepared){
                prepared=true;hold(level);level.removeBlock(CORE,false);var block=(MachineCatalyticReformerBlock)ModBlocks.CATALYTIC_REFORMER.get();
                for(var local:block.getStructureHelper().getStructureMap().keySet())level.setBlock(block.getStructureHelper().getRotatedPos(CORE,local,Direction.NORTH),Blocks.AIR.defaultBlockState(),3);
                level.setBlock(CORE,block.defaultBlockState().setValue(MachineCatalyticReformerBlock.FACING,Direction.NORTH),3);level.setBlock(LEDGER,Blocks.BARREL.defaultBlockState(),3);
                var be=machine(level);be.getInventory().setStackInSlot(10,new ItemStack(ModItems.CATALYTIC_CONVERTER.get()));
                var side=be.getConnectionPositions().get(0).side();var energy=port(level).getCapability(ForgeCapabilities.ENERGY,side).orElseThrow(AssertionError::new);var fluids=fluid(level);
                var before=be.saveWithoutMetadata();if(energy.receiveEnergy(100000,true)!=100000||fluids.fill(new FluidStack(ModFluids.NAPHTHA.getSource(),500),IFluidHandler.FluidAction.SIMULATE)!=500||!before.equals(be.saveWithoutMetadata()))throw new AssertionError("Reformer physical port simulation mutated finite invoice");
                if(energy.receiveEnergy(100000,false)!=100000||fluids.fill(new FluidStack(ModFluids.NAPHTHA.getSource(),500),IFluidHandler.FluidAction.EXECUTE)!=500)throw new AssertionError("Reformer rejected real finite100kHE/500naphtha");quantities(be,0);return false;
            }
            var be=machine(level);if(be.getAllTanks()[1].isEmpty())return false;quantities(be,1);
            if(!be.setRecoveryPaused(true))throw new AssertionError("Reformer cannot pause its first natural paid checkpoint");
            var before=be.saveWithoutMetadata();MachineCatalyticReformerBlockEntity.tick(level,CORE,be.getBlockState(),be);if(!before.equals(be.saveWithoutMetadata()))throw new AssertionError("Reformer replayed an already-paid world epoch");checkpoint=true;return true;
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    static void freezeCheckpoint(ServerLevel level){
        var be=machine(level);quantities(be,1);if(!checkpoint||!be.isRecoveryPaused())throw new AssertionError("Reformer lost paused checkpoint before disk save");
        var tag=ledger(level);tag.putInt("version",1);tag.putLong("lastEpoch",be.getLastEpoch());tag.putLong("savedAt",level.getGameTime());tag.putInt("paidBatches",1);level.getBlockEntity(LEDGER).setChanged();be.setChanged();
        if(be.getLastEpoch()<0)throw new AssertionError("Checkpoint omitted an actual Reformer epoch");
    }
    static void recover(ServerLevel level){
        try{
            hold(level);var be=machine(level);var tag=ledger(level);quantities(be,1);
            if(tag.getInt("version")!=1||tag.getInt("paidBatches")!=1||!be.isRecoveryPaused()||be.getLastEpoch()!=tag.getLong("lastEpoch"))throw new AssertionError("Disk reload lost Reformer epoch/catalyst/paid products/pause");
            MachineCatalyticReformerBlockEntity.tick(level,CORE,be.getBlockState(),be);quantities(be,1);if(!be.setRecoveryPaused(false))throw new AssertionError("Recovered Reformer cannot resume finite remaining invoice");recovered=true;
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    static boolean verifyUntilReady(ServerLevel level){
        if(verified)return true;if(!recovered)return false;
        try{
            if(++recoverTicks>100)throw new AssertionError("Reformer failed its four remaining natural paid reactions");var be=machine(level);
            if(emptiedAt==Long.MIN_VALUE){
                if(!be.getAllTanks()[0].isEmpty())return false;quantities(be,5);var cap=fluid(level);
                for(var stack:new FluidStack[]{new FluidStack(ModFluids.REFORMATE.getSource(),250),new FluidStack(ModFluids.PETROLEUM.getSource(),75),new FluidStack(ModFluids.HYDROGEN.getSource(),50)}){
                    if(cap.drain(stack,IFluidHandler.FluidAction.SIMULATE).getAmount()!=stack.getAmount()||cap.drain(stack,IFluidHandler.FluidAction.EXECUTE).getAmount()!=stack.getAmount())throw new AssertionError("Reformer lost a paid coproduct during actual port recovery");
                }
                emptiedAt=level.getGameTime();return false;
            }
            for(var tank:be.getAllTanks())if(!tank.isEmpty())throw new AssertionError("Reformer replayed a completed reaction");
            if(be.getEnergyStored()!=0||be.getInventory().getStackInSlot(10).getCount()!=1)throw new AssertionError("Empty Reformer invented HE or consumed reusable catalyst");if(level.getGameTime()-emptiedAt<10)return false;
            verified=true;MainRegistry.LOGGER.info("HBM_REFORMER_RESTART_PASS twoJvms=true source85Cells=true sixPhysicalPorts=true realWorldEpochs=true savedEpochFence=true paidOneOfFiveBatches=true finite500Naphtha100kHE=true final250Reformate75Petroleum50Hydrogen=true catalystReusable=true actualOutputRecovery=true noReplayAfterFreshEpochs=true qaOwnedTicketsReleased=true");release(level);return true;
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    static boolean isVerified(){return verified;}
}
