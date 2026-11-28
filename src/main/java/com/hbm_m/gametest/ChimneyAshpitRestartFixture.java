package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.FluidDuctBlock;
import com.hbm_m.blockentity.machines.*;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.main.MainRegistry;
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

/** Two actual JVMs retain both ash residues and19 distinct paid producer epochs.
 * The explicit7988mB finite baseline is NOT advertised as oven-generated smoke.
 * Only the fresh paid20th epoch provides the final12mB through the actual duct. */
final class ChimneyAshpitRestartFixture {
    private static final BlockPos ASH=new BlockPos(-3648,201,8),STACK=ASH.above(),OVEN=STACK.west(4),SOURCE=OVEN.below(),DUCT=OVEN.east(2),MARKER=ASH.east(4);
    private static final Set<Long> ownedTickets=new HashSet<>();
    private static boolean initialized,ready,verified,stopRegistered;
    private static int waitTicks,stage;
    private static long observed=Long.MIN_VALUE;
    private static MachineAshpitBlockEntity ash(ServerLevel level){return (MachineAshpitBlockEntity)level.getBlockEntity(ASH);}
    private static MachineChimneyIndustrialBlockEntity stack(ServerLevel level){return (MachineChimneyIndustrialBlockEntity)level.getBlockEntity(STACK);}
    private static MachineCombinationOvenBlockEntity oven(ServerLevel level){return (MachineCombinationOvenBlockEntity)level.getBlockEntity(OVEN);}
    private static HeatExBlockEntity source(ServerLevel level){return (HeatExBlockEntity)level.getBlockEntity(SOURCE);}
    private static BarrelBlockEntity marker(ServerLevel level){return (BarrelBlockEntity)level.getBlockEntity(MARKER);}
    private static int count(MachineAshpitBlockEntity ash,net.minecraft.world.item.Item item){int total=0;for(int slot=0;slot<5;slot++)if(ash.getInventory().getStackInSlot(slot).is(item))total+=ash.getInventory().getStackInSlot(slot).getCount();return total;}
    private static void addFacility(Set<Long> needed,com.hbm_m.interfaces.IMultiblockController block,BlockPos core){
        needed.add(new ChunkPos(core).toLong());for(var local:block.getStructureHelper().getStructureMap().keySet())needed.add(new ChunkPos(block.getStructureHelper().getRotatedPos(core,local,Direction.NORTH)).toLong());
    }
    private static void hold(ServerLevel level){
        var needed=new HashSet<Long>();addFacility(needed,(com.hbm_m.interfaces.IMultiblockController)ModBlocks.ASHPIT.get(),ASH);addFacility(needed,(com.hbm_m.interfaces.IMultiblockController)ModBlocks.CHIMNEY_INDUSTRIAL.get(),STACK);addFacility(needed,(com.hbm_m.interfaces.IMultiblockController)ModBlocks.HEATEX.get(),SOURCE);for(var pos:new BlockPos[]{OVEN,DUCT,MARKER})needed.add(new ChunkPos(pos).toLong());
        if(needed.size()!=2)throw new AssertionError("QA smoke facility's exact2-chunk footprint changed: "+needed);
        for(long id:needed){var chunk=new ChunkPos(id);if(!level.getForcedChunks().contains(id)){level.setChunkForced(chunk.x,chunk.z,true);ownedTickets.add(id);}level.getChunkAt(new BlockPos(chunk.x<<4,ASH.getY(),chunk.z<<4));}
        if(!stopRegistered){stopRegistered=true;LifecycleEvent.SERVER_STOPPING.register(server->{if(server==level.getServer()){if(ready&&!verified)checkpoint(level);release(level);}});}
    }
    private static void release(ServerLevel level){int count=ownedTickets.size();for(long id:ownedTickets){var chunk=new ChunkPos(id);level.setChunkForced(chunk.x,chunk.z,false);}ownedTickets.clear();if(count>0)MainRegistry.LOGGER.info("HBM_CHIMNEY_ASHPIT_QA_TICKETS_RELEASED owned={} priorForcedStatePreserved=true",count);}
    private static void initialize(ServerLevel level){
        hold(level);for(var pos:new BlockPos[]{OVEN,STACK,ASH,SOURCE,DUCT})level.removeBlock(pos,false);
        level.setBlock(ASH,ModBlocks.ASHPIT.get().defaultBlockState(),3);level.setBlock(STACK,ModBlocks.CHIMNEY_INDUSTRIAL.get().defaultBlockState(),3);level.setBlock(SOURCE,ModBlocks.HEATEX.get().defaultBlockState(),3);level.setBlock(OVEN,ModBlocks.COMBINATION_OVEN.get().defaultBlockState(),3);level.setBlock(MARKER,Blocks.BARREL.defaultBlockState(),3);
        if(!ash(level).isFacilityReady()||!stack(level).isFacilityReady())throw new AssertionError("Actual207/9-cell restart capture facility did not form");
        var smoke=stack(level).getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        if(smoke.fill(new FluidStack(ModFluids.SMOKE.getSource(),7988),IFluidHandler.FluidAction.EXECUTE)!=7988)throw new AssertionError("Explicit finite7988mB external baseline did not preserve both capture residues");
        MainRegistry.LOGGER.info("HBM_CHIMNEY_RESTART_BASELINE externalFixtureSmoke7988=true notClaimedOvenGenerated=true fly3=true flyRemainder1988=true sootRemainder7988=true");
        var thermal=source(level);if(thermal.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(),1000),IFluidHandler.FluidAction.EXECUTE)!=1000)throw new AssertionError("Finite actual hot-coolant heat source fill rejected");
        HeatExBlockEntity.tick(level,SOURCE,thermal.getBlockState(),thermal);
        if(thermal.getHeatStored()!=300000||thermal.getTanks()[1].getFill()!=1000)throw new AssertionError("Actual restart heat source did not pay1000hotcoolant→300kTU+1000cold");
        oven(level).getInventory().setStackInSlot(0,new ItemStack(ModItems.getPowders(ModPowders.LIMESTONE).get(),64));
        level.setBlock(DUCT,ModBlocks.FLUID_DUCT.get().defaultBlockState(),3);((FluidDuctBlockEntity)level.getBlockEntity(DUCT)).setFluidType(ModFluids.SMOKE.getSource());
        var duct=(FluidDuctBlock)ModBlocks.FLUID_DUCT.get();level.setBlockAndUpdate(DUCT,duct.getConnectionState(level,DUCT));initialized=true;
    }
    static boolean prepareUntilReady(ServerLevel level){
        try{
            if(!initialized){initialize(level);return false;}
            if(!ready&&++waitTicks>100)throw new AssertionError("Bounded19/20 paid smoke producer preparation stalled: "+diagnostic(level));
            var producer=oven(level);
            if(!ready){
                if(producer.getSmokeWorkTicks()<19)return false;
                if(producer.getSmokeWorkTicks()!=19||producer.getGeneratedSmoke()!=0||producer.getExtractedSmoke()!=0||producer.getVentedSmoke()!=0||producer.getSmokeTank().getFill()!=0||producer.getLastHeatConsumed()<=0)throw new AssertionError("Producer did not reach actual19 DISTINCT paid/no-free-smoke epochs: "+diagnostic(level));
                var input=producer.getInventory().getStackInSlot(0).copy();if(input.getCount()!=64)throw new AssertionError("Initial19 source epochs unexpectedly consumed a full limestone recipe");
                producer.getInventory().setStackInSlot(0,ItemStack.EMPTY);marker(level).setItem(1,input);ready=true;
            }
            checkpoint(level);return true;
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    private static void checkpoint(ServerLevel level){
        var paper=new ItemStack(Items.PAPER);var data=paper.getOrCreateTag();var producer=oven(level);var thermal=source(level);
        data.putInt("workTicks",producer.getSmokeWorkTicks());data.putLong("lastPaidEpoch",producer.saveWithoutMetadata().getCompound("comboSmoke").getLong("lastEpoch"));data.putInt("producerHeat",producer.getHeat());data.putInt("producerProgress",producer.getProgress());data.putLong("sourceHeat",thermal.getHeatStored());
        data.putInt("flyRemainder",ash(level).getFlyRemainder());data.putInt("sootRemainder",ash(level).getSootRemainder());data.putLong("capturedSmoke",ash(level).getCapturedSmoke());marker(level).setItem(0,paper);marker(level).setChanged();producer.setChanged();thermal.setChanged();ash(level).setChanged();stack(level).setChanged();
    }
    static void recover(ServerLevel level){
        try{
            hold(level);
            if(!(level.getBlockEntity(ASH) instanceof MachineAshpitBlockEntity)||!(level.getBlockEntity(STACK) instanceof MachineChimneyIndustrialBlockEntity)||!(level.getBlockEntity(OVEN) instanceof MachineCombinationOvenBlockEntity)||!(level.getBlockEntity(SOURCE) instanceof HeatExBlockEntity)||!(level.getBlockEntity(MARKER) instanceof BarrelBlockEntity)||!ash(level).isFacilityReady()||!stack(level).isFacilityReady()||!(level.getBlockEntity(DUCT) instanceof FluidDuctBlockEntity))throw new AssertionError("Persisted physical smoke/thermal facility missing");
            var saved=marker(level).getItem(0).getTag();var producer=oven(level);var thermal=source(level);
            if(saved==null||saved.getInt("workTicks")!=19||producer.getSmokeWorkTicks()!=19||producer.saveWithoutMetadata().getCompound("comboSmoke").getLong("lastEpoch")!=saved.getLong("lastPaidEpoch")||producer.getGeneratedSmoke()!=0||producer.getSmokeTank().getFill()!=0||producer.getExtractedSmoke()!=0||producer.getVentedSmoke()!=0||!producer.getInventory().getStackInSlot(0).isEmpty()||producer.getHeat()!=saved.getInt("producerHeat")||producer.getProgress()!=saved.getInt("producerProgress")||thermal.getHeatStored()!=saved.getLong("sourceHeat")||thermal.getTanks()[1].getFill()!=1000||!thermal.getTanks()[0].isEmpty()||ash(level).getFlyRemainder()!=1988||ash(level).getSootRemainder()!=7988||ash(level).getCapturedSmoke()!=7988||count(ash(level),ModItems.FLY_ASH_POWDER.get())!=3||count(ash(level),ModItems.SOOT_POWDER.get())!=0||stack(level).getAcceptedSmoke()!=7988||stack(level).getCapturedSmoke()!=7988||stack(level).getVentedSmoke()!=0||!marker(level).getItem(1).is(ModItems.getPowders(ModPowders.LIMESTONE).get())||marker(level).getItem(1).getCount()!=64)throw new AssertionError("Real two-JVM producer/capture19/20 checkpoint changed: expected="+saved+", actual="+diagnostic(level));
            observed=level.getGameTime();TickEvent.SERVER_POST.register(server->{if(server.overworld()==level&&!verified)try{verifyTick(level);}catch(RuntimeException|Error failure){release(level);throw failure;}});
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    private static void verifyTick(ServerLevel level){
        long epoch=level.getGameTime();if(epoch==observed)return;observed=epoch;var producer=oven(level);
        if(stage==0){
            if(producer.getGeneratedSmoke()!=0||producer.getSmokeWorkTicks()!=19||stack(level).getCapturedSmoke()!=7988)throw new AssertionError("Idle restart replayed smoke without paid heat work: "+diagnostic(level));
            var input=marker(level).getItem(1).copy();marker(level).setItem(1,ItemStack.EMPTY);producer.getInventory().setStackInSlot(0,input);stage=1;waitTicks=0;return;
        }
        if(++waitTicks>120)throw new AssertionError("Actual fresh20th source emission/duct/capture did not finish within120epochs: "+diagnostic(level));
        if(stage==1){
            if(producer.getGeneratedSmoke()<12)return;
            if(producer.getGeneratedSmoke()!=12||producer.getSmokeWorkTicks()!=0||producer.getLastHeatConsumed()<=0)throw new AssertionError("Fresh20th epoch did not pay actual heat once: "+diagnostic(level));
            var input=producer.getInventory().getStackInSlot(0).copy();producer.getInventory().setStackInSlot(0,ItemStack.EMPTY);marker(level).setItem(1,input);stage=2;
        }
        if(stage==2){
            if(producer.getExtractedSmoke()!=12||producer.getSmokeTank().getFill()!=0)return;
            if(producer.getGeneratedSmoke()!=12||producer.getVentedSmoke()!=0||ash(level).getCapturedSmoke()!=8000||ash(level).getFlyRemainder()!=0||ash(level).getSootRemainder()!=0||count(ash(level),ModItems.FLY_ASH_POWDER.get())!=4||count(ash(level),ModItems.SOOT_POWDER.get())!=1||stack(level).getAcceptedSmoke()!=8000||stack(level).getCapturedSmoke()!=8000||stack(level).getVentedSmoke()!=0)throw new AssertionError("Fresh paid12mB did not reach physical chimney and finish BOTH exact products: "+diagnostic(level));
            stage=3;return;
        }
        if(stage==3){
            if(producer.getGeneratedSmoke()!=12||producer.getExtractedSmoke()!=12||producer.getSmokeWorkTicks()!=0||ash(level).getCapturedSmoke()!=8000||count(ash(level),ModItems.FLY_ASH_POWDER.get())!=4||count(ash(level),ModItems.SOOT_POWDER.get())!=1)throw new AssertionError("Completed producer/capture restart transaction replayed: "+diagnostic(level));
            verified=true;release(level);MainRegistry.LOGGER.info("HBM_CHIMNEY_ASHPIT_RESTART_PASS twoJvms=true actual207And9Cells=true explicitExternalBaseline7988=true actualPaidProducer19Of20=true exactHeatCheckpoint=true freshPaid20thEpoch12mB=true actualSmokeDuct=true captured8000=true soot1=true fly4=true bothRemainders0=true noReplay=true qaOwnedTicketsReleased=true");
        }
    }
    private static String diagnostic(ServerLevel level){
        var producer=oven(level);return "world="+level.getGameTime()+", smoke="+producer.saveWithoutMetadata().getCompound("comboSmoke")+", ovenHeat="+producer.getHeat()+", progress="+producer.getProgress()+", paidHeat="+producer.getLastHeatConsumed()+", sourceHeat="+source(level).getHeatStored()+", ashCredits="+ash(level).getFlyRemainder()+"/"+ash(level).getSootRemainder()+", ashCaptured="+ash(level).getCapturedSmoke()+", chimney="+stack(level).getAcceptedSmoke()+"/"+stack(level).getCapturedSmoke()+"/"+stack(level).getVentedSmoke();
    }
    static boolean isVerified(){return verified;}
}

