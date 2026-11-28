package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineCombinationOvenBlock;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.main.MainRegistry;
import dev.architectury.event.events.common.LifecycleEvent;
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
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Three real thermal facilities: retained calcium proof plus coal/lignite coke,
 * all naturally ticked across two JVMs. QA owns only their bounded chunk tickets. */
final class CombinationRestartFixture {
    private static final BlockPos[] SOURCES={new BlockPos(-2272,200,8),new BlockPos(-4544,200,8),new BlockPos(-4528,200,8)};
    private static final BlockPos MARKER=SOURCES[0].east(4);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    private static final Set<Long> ownedTickets=new HashSet<>();
    private static final long[] paid=new long[3],seen={Long.MIN_VALUE,Long.MIN_VALUE,Long.MIN_VALUE};
    private static boolean initialized,ready,recovered,verified,stopRegistered;private static int prepareTicks,recoverTicks;private static long startedAt,drainedAt=Long.MIN_VALUE;
    private static BlockPos ovenPos(int i){return SOURCES[i].above();}
    private static MachineCombinationOvenBlockEntity oven(ServerLevel level,int i){if(!(level.getBlockEntity(ovenPos(i)) instanceof MachineCombinationOvenBlockEntity be))throw new AssertionError("Actual thermal restart oven missing profile="+i);return be;}
    private static HeatExBlockEntity source(ServerLevel level,int i){if(!(level.getBlockEntity(SOURCES[i]) instanceof HeatExBlockEntity be))throw new AssertionError("Actual thermal restart donor missing profile="+i);return be;}
    private static CompoundTag ledger(ServerLevel level){var marker=level.getBlockEntity(MARKER);if(marker==null)throw new AssertionError("Persisted thermal restart invoice missing");return marker.getPersistentData();}
    private static void hold(ServerLevel level){
        var required=new HashSet<Long>();required.add(new ChunkPos(MARKER).toLong());var block=(IMultiblockController)ModBlocks.HEATEX.get();var furnace=(IMultiblockController)ModBlocks.COMBINATION_OVEN.get();
        for(int i=0;i<3;i++){required.add(new ChunkPos(ovenPos(i)).toLong());required.add(new ChunkPos(SOURCES[i]).toLong());for(var local:block.getStructureHelper().getStructureMap().keySet())required.add(new ChunkPos(block.getStructureHelper().getRotatedPos(SOURCES[i],local,Direction.NORTH)).toLong());for(var local:furnace.getStructureHelper().getStructureMap().keySet())required.add(new ChunkPos(furnace.getStructureHelper().getRotatedPos(ovenPos(i),local,Direction.NORTH)).toLong());}
        if(required.size()>12)throw new AssertionError("Thermal restart QA exceeded twelve exact footprint chunks");for(long id:required){var chunk=new ChunkPos(id);if(!level.getForcedChunks().contains(id)){level.setChunkForced(chunk.x,chunk.z,true);ownedTickets.add(id);}level.getChunkAt(new BlockPos(chunk.x<<4,200,chunk.z<<4));}
        if(!stopRegistered){stopRegistered=true;LifecycleEvent.SERVER_STOPPING.register(server->{if(server==level.getServer())release(level);});}
    }
    private static void release(ServerLevel level){for(long id:ownedTickets){var chunk=new ChunkPos(id);level.setChunkForced(chunk.x,chunk.z,false);}if(!ownedTickets.isEmpty())MainRegistry.LOGGER.info("HBM_COMBINATION_COKE_QA_TICKETS_RELEASED owned={} priorForcedStatePreserved=true",ownedTickets.size());ownedTickets.clear();}
    private static int count(int i){return i==0?1:2;}
    private static ItemStack input(int i){return i==0?new ItemStack(ModItems.getPowders(ModPowders.LIMESTONE).get()):i==1?new ItemStack(Items.COAL,2):new ItemStack(ModItems.LIGNITE.get(),2);}
    private static ItemStack output(int i){return new ItemStack(i==0?ModItems.getPowder(ModIngots.CALCIUM).get():i==1?ModItems.COAL_COKE.get():ModItems.LIGNITE_COKE.get(),count(i));}
    private static FluidStack coproduct(int i){return new FluidStack(i==0?ModFluids.CARBONDIOXIDE.getSource():ModFluids.COALCREOSOTE.getSource(),i==1?200:i==2?100:50);}
    /** Explicit fixture baselines, never counted as earned recipe products. */
    private static ItemStack containerInputBaseline(int i){return new ItemStack(Items.BUCKET,i+1);}
    private static ItemStack containerOutputBaseline(){return new ItemStack(Items.WATER_BUCKET);}
    private static void assertContainerBaselines(ServerLevel level,int i){
        var be=oven(level,i);
        if(!ItemStack.matches(be.getInventory().getStackInSlot(2),containerInputBaseline(i))||!ItemStack.matches(be.getInventory().getStackInSlot(3),containerOutputBaseline()))throw new AssertionError("Explicit non-earned container baselines changed across natural processing/restart/recovery profile="+i);
    }
    private static void assertFacility(ServerLevel level,int i){
        var be=oven(level,i);var block=(MachineCombinationOvenBlock)ModBlocks.COMBINATION_OVEN.get();var helper=block.getStructureHelper();var facing=be.getBlockState().getValue(MachineCombinationOvenBlock.FACING);
        if(!be.isFacilityReady()||be.getInventory().getSlots()!=4||helper.getStructureMap().size()!=17||be.getConnections().size()!=33||be.getConnections().stream().distinct().count()!=33||be.getConnections().stream().filter(point->point.side()==Direction.UP).count()!=9||be.getConnections().stream().anyMatch(point->point.side()==Direction.DOWN)||be.getCapability(ForgeCapabilities.ENERGY).isPresent()||be.getCapability(ModCapabilities.HBM_ENERGY_CONNECTOR).isPresent())throw new AssertionError("Full eighteen-cell thermal facility/four-slot/33face/noFE contract changed profile="+i);
        for(var local:helper.getStructureMap().keySet()){
            var at=helper.getRotatedPos(be.getBlockPos(),local,facing);
            if(!level.hasChunkAt(at)||!(level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part)||!be.getBlockPos().equals(part.getControllerPos())||!be.isValidFluidPart(part))throw new AssertionError("Restart furnace lost an actual owned source proxy profile="+i+" at="+at);
            for(var side:Direction.values())if(part.getCapability(ForgeCapabilities.ENERGY,side).isPresent()||part.getCapability(ModCapabilities.HBM_ENERGY_CONNECTOR,side).isPresent()||part.getCapability(ForgeCapabilities.ITEM_HANDLER,side).orElseThrow(AssertionError::new).getSlots()!=2)throw new AssertionError("Restart proxy exposed electrical power or GUI-only container slots profile="+i+" at="+at);
        }
    }
    private static void sample(ServerLevel level,int i){var be=oven(level,i);long epoch=be.getLastProcessEpoch();if(epoch>=0&&epoch>seen[i]){seen[i]=epoch;paid[i]+=be.getLastHeatConsumed();}}
    private static void thermalInvoice(ServerLevel level,int i){sample(level,i);var be=oven(level,i);var donor=source(level,i);long loss=300000-donor.getHeatStored()-be.getHeat()-paid[i];long elapsed=Math.max(0,level.getGameTime()-startedAt)+2;if(loss<0||loss>elapsed*400||donor.getTanks()[0].getFill()!=0||donor.getTanks()[1].getFill()!=1000||donor.getTanks()[1].getStoredFluid()!=ModFluids.COOLANT.getSource()||be.getEnergyStored()!=0||be.getCapability(ForgeCapabilities.ENERGY).isPresent())throw new AssertionError("Finite thermal restart invoice changed profile="+i+" paid="+paid[i]+" donor="+donor.getHeatStored()+" oven="+be.getHeat()+" explicitDecayLoss="+loss);}
    static boolean prepareUntilReady(ServerLevel level){
        try{
            if(!initialized){hold(level);initialized=true;startedAt=level.getGameTime();level.setBlock(MARKER,Blocks.BARREL.defaultBlockState(),3);for(int i=0;i<3;i++){level.removeBlock(ovenPos(i),false);level.removeBlock(SOURCES[i],false);for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)for(int y=0;y<=2;y++)level.setBlock(SOURCES[i].offset(x,y,z),Blocks.AIR.defaultBlockState(),3);level.setBlock(SOURCES[i],ModBlocks.HEATEX.get().defaultBlockState(),3);level.setBlock(ovenPos(i),ModBlocks.COMBINATION_OVEN.get().defaultBlockState(),3);var donor=source(level,i);if(donor.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(),1000),EXECUTE)!=1000)throw new AssertionError("Finite1000hot coolant restart input rejected");HeatExBlockEntity.tick(level,SOURCES[i],donor.getBlockState(),donor);if(donor.getHeatStored()!=300000)throw new AssertionError("Real donor did not earn its300kTU");var be=oven(level,i);be.getInventory().setStackInSlot(0,input(i));be.getInventory().setStackInSlot(2,containerInputBaseline(i));be.getInventory().setStackInSlot(3,containerOutputBaseline());assertFacility(level,i);assertContainerBaselines(level,i);}return false;}
            if(ready)return true;if(++prepareTicks>100)throw new AssertionError("Natural Combination/coke partial checkpoint stalled");boolean all=true;
            for(int i=0;i<3;i++){var be=oven(level,i);sample(level,i);if(be.getProgress()>=5000&&be.getInventory().getStackInSlot(1).isEmpty())be.getInventory().setStackInSlot(1,new ItemStack(Items.DIRT,64));if(!be.getInventory().getStackInSlot(1).is(Items.DIRT))all=false;else if(be.getProgress()!=paid[i]||paid[i]<=0||paid[i]>=20000||!be.getTank().isEmpty()||!ItemStack.matches(be.getInventory().getStackInSlot(0),input(i)))throw new AssertionError("Natural partial source checkpoint did not retain paid work/backpressure/material profile="+i);thermalInvoice(level,i);}
            ready=all;return ready;
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    static void freezeCheckpoint(ServerLevel level){
        if(!ready)throw new AssertionError("Thermal checkpoint not ready");var tag=ledger(level);tag.putInt("version",1);tag.putInt("facilitySchema",1);tag.putBoolean("containerBaselinesAreNotEarned",true);tag.putLong("startedAt",startedAt);for(int i=0;i<3;i++){assertFacility(level,i);assertContainerBaselines(level,i);thermalInvoice(level,i);tag.put("oven"+i,oven(level,i).saveWithoutMetadata());tag.putLong("sourceHeat"+i,source(level,i).getHeatStored());tag.putLong("paid"+i,paid[i]);oven(level,i).setChanged();source(level,i).setChanged();}level.getBlockEntity(MARKER).setChanged();
    }
    static void recover(ServerLevel level){
        try{
            hold(level);var tag=ledger(level);if(tag.getInt("version")!=1||tag.getInt("facilitySchema")!=1||!tag.getBoolean("containerBaselinesAreNotEarned"))throw new AssertionError("Thermal restart source/facility baseline ledger version missing");startedAt=tag.getLong("startedAt");for(int i=0;i<3;i++){var be=oven(level,i);assertFacility(level,i);assertContainerBaselines(level,i);paid[i]=tag.getLong("paid"+i);seen[i]=be.getLastProcessEpoch();if(!tag.getCompound("oven"+i).equals(be.saveWithoutMetadata())||source(level,i).getHeatStored()!=tag.getLong("sourceHeat"+i)||be.getProgress()!=paid[i]||!be.getInventory().getStackInSlot(1).is(Items.DIRT)||be.getInventory().getStackInSlot(1).getCount()!=64||!ItemStack.matches(be.getInventory().getStackInSlot(0),input(i)))throw new AssertionError("Actual two-JVM thermal state/fence/source/backpressure changed profile="+i+" expected="+tag.getCompound("oven"+i)+" actual="+be.saveWithoutMetadata());thermalInvoice(level,i);be.getInventory().setStackInSlot(1,ItemStack.EMPTY);}recovered=true;
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    static boolean verifyUntilReady(ServerLevel level){
        if(verified)return true;if(!recovered)return false;
        try{
            if(++recoverTicks>160)throw new AssertionError("Natural thermal restart work failed completion");for(int i=0;i<3;i++){assertFacility(level,i);assertContainerBaselines(level,i);thermalInvoice(level,i);}
            if(drainedAt==Long.MIN_VALUE){for(int i=0;i<3;i++)if(!oven(level,i).getInventory().getStackInSlot(0).isEmpty())return false;
                for(int i=0;i<3;i++){var be=oven(level,i);var expected=coproduct(i);if(paid[i]!=(long)count(i)*20000||be.getProgress()!=0||!ItemStack.matches(be.getInventory().getStackInSlot(1),output(i))||be.getTank().getFill()!=expected.getAmount()||be.getTank().getStoredFluid()!=expected.getFluid())throw new AssertionError("Real resumed source pyrolysis lost20k-per-item/coke/calcium or coproduct profile="+i+" paid="+paid[i]);var fluids=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var items=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);var snapshot=be.saveWithoutMetadata();if(fluids.drain(expected,SIMULATE).getAmount()!=expected.getAmount()||items.extractItem(1,count(i),true).getCount()!=count(i)||!snapshot.equals(be.saveWithoutMetadata())||fluids.drain(expected,EXECUTE).getAmount()!=expected.getAmount()||!ItemStack.matches(items.extractItem(1,count(i),false),output(i)))throw new AssertionError("Actual thermal output recovery lost source material or mutated simulation");}drainedAt=level.getGameTime();return false;
            }
            for(int i=0;i<3;i++){var be=oven(level,i);if(be.getProgress()!=0||!be.getInventory().getStackInSlot(0).isEmpty()||!be.getInventory().getStackInSlot(1).isEmpty()||!be.getTank().isEmpty()||paid[i]!=(long)count(i)*20000)throw new AssertionError("Completed thermal restart invoice replayed profile="+i);}if(level.getGameTime()-drainedAt<10)return false;
            verified=true;MainRegistry.LOGGER.info("HBM_COMBINATION_RESTART_PASS twoJvms=true actualExchangerHotCoolant=true exactPartialPaidHeat=true savedProcessEpoch=true retainedBackpressureAndLimestone=true finite300kTUWithExplicitDecay=true exact20kWork=true exactOneCalciumAnd50CO2=true realGasRecovery=true noReplay=true");MainRegistry.LOGGER.info("HBM_COKE_RESTART_PASS twoJvms=true naturallyPaidPartialWork=true savedProcessEpoch=true finite600kTUWithExplicitDecay=true coal2Coke2Creosote200=true lignite2Coke2Creosote100=true actualItemAndFluidRecovery=true exact80kProcessWork=true noReplayTenEpochs=true qaOwnedTicketsReleased=true");MainRegistry.LOGGER.info("HBM_COMBINATION_FACILITY_RESTART_PASS twoJvms=true threeEighteenCellFacilities=true seventeenOwnedProxiesEach=true thirtyThreeSourceFacesEach=true fourInventorySlots=true noFE=true explicitNonEarnedContainerBaselines=true baselinesPreservedAcrossDiskAndRecovery=true originalThreeInvoicesUnchanged=true noReplayTenFreshEpochs=true");release(level);return true;
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    static boolean isVerified(){return verified;}
}
