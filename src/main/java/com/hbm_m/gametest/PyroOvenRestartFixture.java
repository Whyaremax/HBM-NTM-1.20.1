package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachinePyroOvenBlock;
import com.hbm_m.blockentity.machines.MachinePyroOvenBlockEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import dev.architectury.event.events.common.LifecycleEvent;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Real two-JVM paid39/40 tar work; zero remaining energy makes the preparation checkpoint quiescent. */
final class PyroOvenRestartFixture {
    private static final BlockPos CORE=new BlockPos(-3360,200,8);
    private static final Set<Long> ownedTickets=new HashSet<>();
    private static boolean stopRegistered;
    private static void hold(ServerLevel level){
        Set<Long> needed=new HashSet<>();for(int x=-2;x<=2;x++)for(int z=-3;z<=3;z++)needed.add(new ChunkPos(CORE.offset(x,0,z)).toLong());
        if(needed.size()!=2)throw new AssertionError("Pyro QA exact two-chunk footprint changed");
        for(long id:needed){var chunk=new ChunkPos(id);if(!level.getForcedChunks().contains(id)){level.setChunkForced(chunk.x,chunk.z,true);ownedTickets.add(id);}level.getChunkAt(new BlockPos(chunk.x<<4,CORE.getY(),chunk.z<<4));}
        if(!stopRegistered){stopRegistered=true;LifecycleEvent.SERVER_STOPPING.register(server->{if(server==level.getServer())release(level);});}
    }
    private static void release(ServerLevel level){int count=ownedTickets.size();for(long id:ownedTickets){var chunk=new ChunkPos(id);level.setChunkForced(chunk.x,chunk.z,false);}ownedTickets.clear();if(count>0)MainRegistry.LOGGER.info("HBM_PYROOVEN_QA_TICKETS_RELEASED owned={} priorForcedStatePreserved=true",count);}
    static void prepare(ServerLevel level){
        try{hold(level);prepareHeld(level);}catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    private static void prepareHeld(ServerLevel level){
        for(int x=-2;x<=2;x++)for(int z=-3;z<=3;z++)for(int y=0;y<3;y++)level.getChunkAt(CORE.offset(x,y,z));
        level.setBlockAndUpdate(CORE,Blocks.AIR.defaultBlockState());
        for(int x=-2;x<=2;x++)for(int z=-3;z<=3;z++)for(int y=0;y<3;y++)level.setBlockAndUpdate(CORE.offset(x,y,z),Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(CORE,ModBlocks.PYROOVEN.get().defaultBlockState().setValue(MachinePyroOvenBlock.FACING,Direction.NORTH));
        var be=(MachinePyroOvenBlockEntity)level.getBlockEntity(CORE);
        if(be==null||!be.isFacilityReady())throw new AssertionError("Pyro restart source105-cell facility did not form");
        be.getInventory().setStackInSlot(1,new ItemStack(ModItems.COAL_TAR.get(),4));
        if(be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(390000,false)!=390000)throw new AssertionError("Pyro restart finite390kHE payment rejected");
        tick(level,be,39);
        if(be.getProgressTicks()!=39||be.getEnergyStored()!=0||be.getInventory().getStackInSlot(1).getCount()!=4||!be.getTanks()[1].isEmpty()||!be.getTanks()[2].isEmpty())throw new AssertionError("Pyro preparation failed paid39/40 atomic checkpoint");
        be.setChanged();
    }
    static void recover(ServerLevel level){
        try{hold(level);recoverHeld(level);}finally{release(level);}
    }
    private static void recoverHeld(ServerLevel level){
        for(int x=-2;x<=2;x++)for(int z=-3;z<=3;z++)level.getChunkAt(CORE.offset(x,0,z));
        if(!(level.getBlockEntity(CORE) instanceof MachinePyroOvenBlockEntity be)||!be.isFacilityReady()||be.getProgressTicks()!=39||be.getEnergyStored()!=0||be.getInventory().getStackInSlot(1).getCount()!=4||!be.getInventory().getStackInSlot(1).is(ModItems.COAL_TAR.get())||!be.getInventory().getStackInSlot(2).isEmpty()||!be.getTanks()[1].isEmpty()||!be.getTanks()[2].isEmpty())throw new AssertionError("Real restart lost paid pyro39/40 state/material identity");
        tick(level,be,2);if(be.getProgressTicks()!=39)throw new AssertionError("Unpowered pyro restart lost paid work");
        if(be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(10000,false)!=10000)throw new AssertionError("Pyro final10kHE payment rejected");
        tick(level,be,1);
        var co2=BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath("hbm_m","carbondioxide"));var h2=BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath("hbm_m","hydrogen"));
        if(be.getProgressTicks()!=0||be.getEnergyStored()!=0||!be.getInventory().getStackInSlot(1).isEmpty()||!be.getInventory().getStackInSlot(2).is(ModItems.SOOT_POWDER.get())||be.getInventory().getStackInSlot(2).getCount()!=1||be.getTanks()[1].getFill()!=1000||be.getTanks()[2].getFill()!=250)throw new AssertionError("Restarted pyro did not atomically finish exact400kHE source tar bill/all coproducts");
        var handler=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        if(handler.drain(new FluidStack(h2,250),IFluidHandler.FluidAction.EXECUTE).getAmount()!=250||be.getTanks()[1].getStoredFluid()!=co2||be.getTanks()[1].getFill()!=1000)throw new AssertionError("Restarted second-gas extraction mixed CO2/H2");
        tick(level,be,2);if(be.getTanks()[2].getFill()!=0||be.getTanks()[1].getFill()!=1000||be.getInventory().getStackInSlot(2).getCount()!=1)throw new AssertionError("Completed pyro transaction replayed");
        MainRegistry.LOGGER.info("HBM_PYROOVEN_RESTART_PASS paid39of40=true total400000HE=true soot1=true co2_1000=true hydrogen250=true noReplay=true");
    }
    private static void tick(ServerLevel level,MachinePyroOvenBlockEntity be,int count){for(int i=0;i<count;i++)MachinePyroOvenBlockEntity.tick(level,CORE,be.getBlockState(),be);}
}

