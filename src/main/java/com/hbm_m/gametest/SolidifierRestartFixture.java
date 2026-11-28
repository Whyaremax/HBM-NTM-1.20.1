package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineSolidifierBlock;
import com.hbm_m.blockentity.machines.MachineSolidifierBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SolidificationRecipes;
import dev.architectury.event.events.common.LifecycleEvent;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Exact paid99/100 electricity work, real fluid/physical ports, two actual server JVMs. */
final class SolidifierRestartFixture {
    private static final BlockPos CORE=new BlockPos(-3792,200,8);
    private static final BlockPos FUEL_CORE=CORE.east(5),FUEL_LEDGER=CORE.offset(5,0,5);
    private static final Set<Long> ownedTickets=new HashSet<>();
    private static boolean stopRegistered;
    private static void hold(ServerLevel level){
        var block=(MachineSolidifierBlock)ModBlocks.SOLIDIFIER.get();var needed=new HashSet<Long>();
        for(var core:new BlockPos[]{CORE,FUEL_CORE}){
            needed.add(new ChunkPos(core).toLong());
            for(var local:block.getStructureHelper().getStructureMap().keySet())needed.add(new ChunkPos(block.getStructureHelper().getRotatedPos(core,local,Direction.NORTH)).toLong());
        }
        needed.add(new ChunkPos(FUEL_LEDGER).toLong());
        if(needed.size()!=2)throw new AssertionError("Solidifier QA source36-cell footprint changed from exact2chunks");
        for(long id:needed){var chunk=new ChunkPos(id);if(!level.getForcedChunks().contains(id)){level.setChunkForced(chunk.x,chunk.z,true);ownedTickets.add(id);}level.getChunkAt(new BlockPos(chunk.x<<4,CORE.getY(),chunk.z<<4));}
        if(!stopRegistered){stopRegistered=true;LifecycleEvent.SERVER_STOPPING.register(server->{if(server==level.getServer())release(level);});}
    }
    private static void release(ServerLevel level){int count=ownedTickets.size();for(long id:ownedTickets){var chunk=new ChunkPos(id);level.setChunkForced(chunk.x,chunk.z,false);}ownedTickets.clear();if(count>0)MainRegistry.LOGGER.info("HBM_SOLIDIFIER_QA_TICKETS_RELEASED owned={} priorForcedStatePreserved=true",count);}
    static void prepare(ServerLevel level){
        try{
            hold(level);level.removeBlock(CORE,false);
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)for(int y=0;y<4;y++)level.setBlock(CORE.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
            level.setBlock(CORE,ModBlocks.SOLIDIFIER.get().defaultBlockState().setValue(MachineSolidifierBlock.FACING,Direction.NORTH),3);
            var machine=(MachineSolidifierBlockEntity)level.getBlockEntity(CORE);if(machine==null||!machine.isFacilityReady()||machine.getSpeedLevel()!=0||machine.getPowerLevel()!=0)throw new AssertionError("Original unupgraded36-cell Solidifier did not form");
            var fluid=machine.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);var power=machine.getCapability(ForgeCapabilities.ENERGY,Direction.DOWN).orElseThrow(AssertionError::new);
            var before=machine.saveWithoutMetadata();
            if(fluid.fill(new FluidStack(ModFluids.WATZ.getSource(),1000),IFluidHandler.FluidAction.SIMULATE)!=1000||!before.equals(machine.saveWithoutMetadata())
                    ||fluid.fill(new FluidStack(ModFluids.WATZ.getSource(),1000),IFluidHandler.FluidAction.EXECUTE)!=1000||power.receiveEnergy(24750,true)!=24750||machine.getEnergyStored()!=0||power.receiveEnergy(24750,false)!=24750)throw new AssertionError("Actual finite1000WATZ/24750HE port payment or simulation failed");
            tick(level,machine,99);tick(level,machine,3);assertPending(machine);machine.setChanged();
            prepareFuel(level);
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    private static void prepareFuel(ServerLevel level){
        level.removeBlock(FUEL_CORE,false);
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)for(int y=0;y<4;y++)level.setBlock(FUEL_CORE.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
        level.setBlock(FUEL_CORE,ModBlocks.SOLIDIFIER.get().defaultBlockState().setValue(MachineSolidifierBlock.FACING,Direction.NORTH),3);
        var machine=(MachineSolidifierBlockEntity)level.getBlockEntity(FUEL_CORE);
        var recipe=SolidificationRecipes.resolve(ModFluids.KEROSENE.getSource());
        if(machine==null||!machine.isFacilityReady()||recipe==null||!recipe.dynamic()||!recipe.output().is(ModItems.SOLID_FUEL.get())
                ||recipe.output().getCount()!=1||!machine.setSelectedFluid(recipe.input()))throw new AssertionError("Actual KEROSENE fuel Solidifier did not form/select its source trait row");
        level.setBlock(FUEL_LEDGER,Blocks.BARREL.defaultBlockState(),3);var marker=level.getBlockEntity(FUEL_LEDGER);
        if(marker==null)throw new AssertionError("Solidifier fuel QA ledger missing");
        var ledger=marker.getPersistentData();ledger.putInt("solidifierFuelFixtureVersion",1);ledger.putString("recipe",recipe.id().toString());
        ledger.putLong("sourceEnergyPerBucket",recipe.sourceEnergyPerBucket());ledger.putInt("inputAmount",recipe.inputAmount());ledger.putLong("paidHe",24750);marker.setChanged();
        var fluid=machine.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);
        var power=machine.getCapability(ForgeCapabilities.ENERGY,Direction.DOWN).orElseThrow(AssertionError::new);
        var before=machine.saveWithoutMetadata();
        if(fluid.fill(new FluidStack(recipe.input(),recipe.inputAmount()),IFluidHandler.FluidAction.SIMULATE)!=recipe.inputAmount()
                ||!before.equals(machine.saveWithoutMetadata())||fluid.fill(new FluidStack(recipe.input(),recipe.inputAmount()),IFluidHandler.FluidAction.EXECUTE)!=recipe.inputAmount()
                ||power.receiveEnergy(24750,true)!=24750||machine.getEnergyStored()!=0||power.receiveEnergy(24750,false)!=24750)
            throw new AssertionError("Actual finite KEROSENE source quantity/24750HE bottom-port payment or simulation failed");
        tick(level,machine,99);tick(level,machine,3);assertFuelPending(level,machine);machine.setChanged();
    }
    private static void assertFuelPending(ServerLevel level,MachineSolidifierBlockEntity machine){
        var marker=level.getBlockEntity(FUEL_LEDGER);if(marker==null)throw new AssertionError("Persisted KEROSENE recipe/heat ledger missing");
        var ledger=marker.getPersistentData();var recipe=machine.getCurrentRecipe();
        if(ledger.getInt("solidifierFuelFixtureVersion")!=1||ledger.getLong("paidHe")!=24750||recipe==null||!recipe.dynamic()
                ||!recipe.id().toString().equals(ledger.getString("recipe"))||recipe.sourceEnergyPerBucket()!=ledger.getLong("sourceEnergyPerBucket")
                ||recipe.inputAmount()!=ledger.getInt("inputAmount")||!recipe.output().is(ModItems.SOLID_FUEL.get())||recipe.output().getCount()!=1
                ||machine.getTank().getStoredFluid()!=ModFluids.KEROSENE.getSource()||machine.getTank().getFill()!=recipe.inputAmount()||machine.getTank().getPressure()!=0
                ||!machine.isFacilityReady()||machine.getProgressTicks()!=99||machine.getMaxProgress()!=100||machine.getConsumption()!=250||machine.getEnergyStored()!=0
                ||machine.getMaxEnergyStored()!=100000||machine.getSpeedLevel()!=0||machine.getPowerLevel()!=0||!machine.getInventory().getStackInSlot(0).isEmpty()
                ||machine.isRecoveryPaused()||machine.isActive()||!machine.saveWithoutMetadata().getString("paidFingerprint").contains("|heat="+recipe.sourceEnergyPerBucket()))
            throw new AssertionError("Two-JVM KEROSENE source snapshot/paid99of100 changed: recipe="+recipe+", ledger="+ledger+", progress="+machine.getProgressTicks()+", HE="+machine.getEnergyStored()+", fluid="+machine.getTank().getFill());
        for(int slot=1;slot<5;slot++)if(!machine.getInventory().getStackInSlot(slot).isEmpty())throw new AssertionError("Fuel restart fixture gained a free battery/upgrade/identifier");
    }
    private static void recoverFuel(ServerLevel level){
        if(!(level.getBlockEntity(FUEL_CORE) instanceof MachineSolidifierBlockEntity machine))throw new AssertionError("Actual persisted KEROSENE Solidifier owner missing");
        assertFuelPending(level,machine);tick(level,machine,3);assertFuelPending(level,machine);
        var recipe=machine.getCurrentRecipe();var power=machine.getCapability(ForgeCapabilities.ENERGY,Direction.DOWN).orElseThrow(AssertionError::new);
        if(power.receiveEnergy(250,false)!=250)throw new AssertionError("Fresh final250HE rejected by actual KEROSENE bottom port");tick(level,machine,1);
        if(machine.getProgressTicks()!=0||machine.getEnergyStored()!=0||!machine.getTank().isEmpty()||!machine.getInventory().getStackInSlot(0).is(ModItems.SOLID_FUEL.get())
                ||machine.getInventory().getStackInSlot(0).getCount()!=1)throw new AssertionError("Actual KEROSENE dynamic recipe failed exact one-tick completion/finite input conservation");
        var output=machine.getCapability(ForgeCapabilities.ITEM_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);
        if(output.extractItem(0,1,true).getCount()!=1||machine.getInventory().getStackInSlot(0).getCount()!=1||!output.extractItem(0,1,false).is(ModItems.SOLID_FUEL.get()))
            throw new AssertionError("Real take-only KEROSENE fuel output lost/duplicated its earned normal fuel");
        tick(level,machine,3);if(!machine.getTank().isEmpty()||!machine.getInventory().getStackInSlot(0).isEmpty()||machine.getProgressTicks()!=0||machine.getEnergyStored()!=0)
            throw new AssertionError("Completed KEROSENE restart batch replayed without paid input");
        MainRegistry.LOGGER.info("HBM_SOLIDIFIER_FUEL_RESTART_PASS twoJvms=true original36Cells=true paid24750HE99Of100=true input=KEROSENE inputAmount={} sourceEnergyPerBucket={} exactTraitSnapshotRetained=true actualFresh250HE=true exactTotal25000HE=true normalFuel1=true actualOutputRecovery=true noReplay=true sameTwoQaOwnedChunks=true",
                recipe.inputAmount(),recipe.sourceEnergyPerBucket());
    }
    private static void assertPending(MachineSolidifierBlockEntity machine){
        if(!machine.isFacilityReady()||machine.getProgressTicks()!=99||machine.getMaxProgress()!=100||machine.getConsumption()!=250||machine.getSpeedLevel()!=0||machine.getPowerLevel()!=0||machine.getEnergyStored()!=0||machine.getMaxEnergyStored()!=100000||machine.getTank().getFill()!=1000||machine.getTank().getStoredFluid()!=ModFluids.WATZ.getSource()||machine.getTank().getPressure()!=0||!machine.getInventory().getStackInSlot(0).isEmpty()||machine.isRecoveryPaused()||machine.isActive())throw new AssertionError("Paid99/100 Solidifier checkpoint changed: progress="+machine.getProgressTicks()+", energy="+machine.getEnergyStored()+", fluid="+machine.getTank().getFill()+", output="+machine.getInventory().getStackInSlot(0));
        for(int slot=1;slot<5;slot++)if(!machine.getInventory().getStackInSlot(slot).isEmpty())throw new AssertionError("Restart fixture gained a free battery/upgrade/identifier");
    }
    static void recover(ServerLevel level){
        try{
            hold(level);if(!(level.getBlockEntity(CORE) instanceof MachineSolidifierBlockEntity machine))throw new AssertionError("Actual persisted Solidifier owner missing");assertPending(machine);
            tick(level,machine,3);assertPending(machine);
            var power=machine.getCapability(ForgeCapabilities.ENERGY,Direction.DOWN).orElseThrow(AssertionError::new);
            if(power.receiveEnergy(250,false)!=250)throw new AssertionError("Fresh final250HE through original physical bottom port rejected");tick(level,machine,1);
            if(machine.getProgressTicks()!=0||machine.getEnergyStored()!=0||!machine.getTank().isEmpty()||!machine.getInventory().getStackInSlot(0).is(ModItems.getIngot(ModIngots.MUD).get())||machine.getInventory().getStackInSlot(0).getCount()!=1)throw new AssertionError("Two-JVM Solidifier did not finish exact remaining1/100 work and consume1000WATZ once");
            var output=machine.getCapability(ForgeCapabilities.ITEM_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);
            if(output.extractItem(0,1,true).getCount()!=1||machine.getInventory().getStackInSlot(0).getCount()!=1||!output.extractItem(0,1,false).is(ModItems.getIngot(ModIngots.MUD).get()))throw new AssertionError("Real take-only output recovery lost/duplicated earned MUD ingot");
            tick(level,machine,3);if(!machine.getTank().isEmpty()||!machine.getInventory().getStackInSlot(0).isEmpty()||machine.getProgressTicks()!=0||machine.getEnergyStored()!=0)throw new AssertionError("Completed restart solidification replayed without paid input");
            recoverFuel(level);
            MainRegistry.LOGGER.info("HBM_SOLIDIFIER_RESTART_PASS twoJvms=true original36Cells=true paid24750HE99Of100=true retained1000WATZ=true noUpgrades=true actualFresh250HE=true exactTotal25000HE=true mudIngot1=true actualOutputRecovery=true noReplay=true qaOwnedTicketsReleased=true");
        }finally{release(level);}
    }
    private static void tick(ServerLevel level,MachineSolidifierBlockEntity machine,int ticks){for(int i=0;i<ticks;i++)MachineSolidifierBlockEntity.tick(level,machine.getBlockPos(),machine.getBlockState(),machine);}
}

