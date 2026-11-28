package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.SolidFuelHeaterBlock;
import com.hbm_m.blockentity.machines.MachineAshpitBlockEntity;
import com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity;
import com.hbm_m.blockentity.machines.SolidFuelHeaterBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.config.schema.ConfigSchema;
import com.hbm_m.config.schema.ConfigSide;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SolidFuelHeaterFuel.AshKind;
import com.hbm_m.recipe.SolidFuelHeaterProfiles;
import dev.architectury.event.events.common.LifecycleEvent;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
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

/** Separate two-JVM profile-change witness; never edits configuration before the default witness finishes. */
final class SolidFuelHeaterProfileRestartFixture {
    private static final BlockPos[] CORES = {new BlockPos(-5808,199,8),new BlockPos(-5936,199,8)};
    private static final BlockPos MARKER = CORES[0].east(8);
    private static final Set<Long> tickets = new HashSet<>();
    private static Map<String,String> original;
    private static boolean initialized,ready,recovered,verified,stopRegistered,changed,consumers;
    private static int preparationTicks,verificationTicks;
    private static long changedAt,consumerAt;
    private static final long[] heat = new long[2],spent = new long[2],smoke = new long[2],paid = new long[2],seen = {Long.MIN_VALUE,Long.MIN_VALUE};
    private static final int[] burn = new int[2];
    private static Map<String,String> keys() {
        var selected = new LinkedHashMap<String,String>();
        ConfigSchema.snapshot(ModClothConfig.get(),ConfigSide.SERVER).forEach((key,value)->{if(key.startsWith("firebox.")||key.startsWith("heatingOven."))selected.put(key,value);}); return selected;
    }
    private static void restore() { if(original!=null){ConfigSchema.applyAll(ModClothConfig.get(),ConfigSide.SERVER,original);original=null;} }
    private static SolidFuelHeaterBlockEntity heater(ServerLevel level,int i) {
        if(!(level.getBlockEntity(CORES[i]) instanceof SolidFuelHeaterBlockEntity be)||!be.isFacilityReady())throw new AssertionError("Changed-profile physical nine-cell heater missing");return be;
    }
    private static MachineAshpitBlockEntity ash(ServerLevel level,int i) {
        if(!(level.getBlockEntity(CORES[i].below()) instanceof MachineAshpitBlockEntity be)||!be.isFacilityReady())throw new AssertionError("Changed-profile physical below-heater ashpit missing");return be;
    }
    private static MachineCombinationOvenBlockEntity consumer(ServerLevel level,int i) {
        if(!(level.getBlockEntity(CORES[i].above()) instanceof MachineCombinationOvenBlockEntity be)||!be.isFacilityReady())throw new AssertionError("Changed-profile genuine eighteen-cell consumer missing");return be;
    }
    private static Set<BlockPos> footprint(IMultiblockController block,BlockPos core) {
        var cells=new HashSet<BlockPos>();cells.add(core);for(var local:block.getStructureHelper().getStructureMap().keySet())cells.add(block.getStructureHelper().getRotatedPos(core,local,Direction.NORTH));return cells;
    }
    private static void hold(ServerLevel level) {
        var required=new HashSet<Long>();required.add(new ChunkPos(MARKER).toLong());
        for(int i=0;i<2;i++){
            for(var pos:footprint((IMultiblockController)(i==0?ModBlocks.FIREBOX.get():ModBlocks.HEATING_OVEN.get()),CORES[i]))required.add(new ChunkPos(pos).toLong());
            for(var pos:footprint((IMultiblockController)ModBlocks.ASHPIT.get(),CORES[i].below()))required.add(new ChunkPos(pos).toLong());
            for(var pos:footprint((IMultiblockController)ModBlocks.COMBINATION_OVEN.get(),CORES[i].above()))required.add(new ChunkPos(pos).toLong());
        }
        if(required.size()>6)throw new AssertionError("Changed-profile QA exceeded six exact facility chunks");
        for(long id:required){var pos=new ChunkPos(id);if(!level.getForcedChunks().contains(id)){level.setChunkForced(pos.x,pos.z,true);tickets.add(id);}level.getChunkAt(new BlockPos(pos.x<<4,199,pos.z<<4));}
        if(!stopRegistered){stopRegistered=true;LifecycleEvent.SERVER_STOPPING.register(server->{if(server==level.getServer()){restore();release(level);}});}
    }
    private static void release(ServerLevel level) {
        for(long id:tickets){var pos=new ChunkPos(id);level.setChunkForced(pos.x,pos.z,false);}
        if(!tickets.isEmpty())MainRegistry.LOGGER.info("HBM_SOLID_HEATER_PROFILE_QA_TICKETS_RELEASED owned={} priorForcedStatePreserved=true",tickets.size());tickets.clear();
    }
    private static CompoundTag marker(ServerLevel level) {var be=level.getBlockEntity(MARKER);if(be==null)throw new AssertionError("Changed-profile restart marker missing");return be.getPersistentData();}
    private static void invoice(ServerLevel level,int i) {
        var be=heater(level,i);int rate=i==0?500:2500,maximum=i==0?9600:1200;
        if(!be.isProcessingStateValid()||be.getConsumedFuelItems()!=1||be.getBurnHeat()!=rate||be.getMaxBurnTime()!=maximum||be.getBurnTime()<=0
                ||be.getFuelPotentialTU()!=(maximum+1L)*rate||be.getFuelPotentialTU()!=be.getFuelSpentTU()+(long)be.getBurnTime()*rate
                ||be.getFuelSpentTU()!=be.getGeneratedTU()+be.getWastedTU()||be.getGeneratedTU()!=be.getHeatStored()+be.getLostTU()+be.getExportedTU()
                ||be.getPulledTU()!=0||!be.getInventory().getStackInSlot(0).isEmpty()||!ItemStack.matches(be.getInventory().getStackInSlot(1),new ItemStack(Items.COAL,2))
                ||be.getDeliveredAsh(AshKind.MISC)!=9600||ash(level,i).getFuelAshReceived(AshKind.MISC)!=9600
                ||ash(level,i).getFuelAshItems(AshKind.MISC)!=4||ash(level,i).getFuelAshRemainder(AshKind.MISC)!=1600
                ||be.getGeneratedSmoke()!=be.getSmokeTank().getFill()+be.getExtractedSmoke()+be.getVentedSmoke())throw new AssertionError("Changed profile repriced/duplicated the paid default Rocket/TU/ash/smoke/stock invoice");
    }
    static boolean prepareUntilReady(ServerLevel level) {
        try{
            if(ready)return true;if(++preparationTicks>600)throw new AssertionError("Default profile sources failed natural full-cap checkpoint");
            if(!initialized){
                hold(level);initialized=true;
                for(boolean oven:new boolean[]{false,true})if(!SolidFuelHeaterProfiles.current(oven).equals(SolidFuelHeaterProfiles.defaults(oven)))throw new AssertionError("Profile restart preparation must use unchanged source defaults");
                level.setBlock(MARKER,Blocks.BARREL.defaultBlockState(),3);
                for(int i=0;i<2;i++){
                    var block=(SolidFuelHeaterBlock)(i==0?ModBlocks.FIREBOX.get():ModBlocks.HEATING_OVEN.get());
                    for(var pos:footprint((IMultiblockController)ModBlocks.COMBINATION_OVEN.get(),CORES[i].above()))level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
                    for(var pos:footprint(block,CORES[i]))level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
                    for(var pos:footprint((IMultiblockController)ModBlocks.ASHPIT.get(),CORES[i].below()))level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
                    level.setBlock(CORES[i].below(),ModBlocks.ASHPIT.get().defaultBlockState(),3);level.setBlock(CORES[i],block.defaultBlockState().setValue(SolidFuelHeaterBlock.FACING,Direction.NORTH),3);
                    var items=heater(level,i).getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
                    if(!items.insertItem(0,new ItemStack(ModItems.ROCKET_FUEL.get()),false).isEmpty()||!items.insertItem(1,new ItemStack(Items.COAL,2),false).isEmpty())throw new AssertionError("Actual profile witness ports refused finite fuel");
                }return false;
            }
            for(int i=0;i<2;i++){var be=heater(level,i);if(be.getConsumedFuelItems()==0||be.getHeatStored()!=be.getHeatCap())return false;invoice(level,i);}
            ready=true;return true;
        }catch(RuntimeException|Error failure){restore();release(level);throw failure;}
    }
    static void freezeCheckpoint(ServerLevel level) {
        if(!ready)throw new AssertionError("Profile fixture frozen before genuine paid checkpoint");
        for(int i=0;i<2;i++){invoice(level,i);marker(level).put("heater"+i,heater(level,i).saveWithoutMetadata().copy());marker(level).put("ash"+i,ash(level,i).saveWithoutMetadata().copy());}level.getBlockEntity(MARKER).setChanged();
    }
    static void recover(ServerLevel level) {
        try{
            hold(level);
            for(int i=0;i<2;i++){
                if(!marker(level).getCompound("heater"+i).equals(heater(level,i).saveWithoutMetadata())||!marker(level).getCompound("ash"+i).equals(ash(level,i).saveWithoutMetadata()))throw new AssertionError("Two-JVM profile checkpoint lost exact paid state/epoch");
                invoice(level,i);
            }recovered=true;
        }catch(RuntimeException|Error failure){restore();release(level);throw failure;}
    }
    static boolean verifyUntilReady(ServerLevel level) {
        try{
            if(verified)return true;if(!recovered)throw new AssertionError("Profile verify ran before recovery");if(++verificationTicks>350)throw new AssertionError("Changed-profile restart witness exceeded bounded recovery");
            // Preserve the old default fixture's complete post-product ten-epoch oracle.
            if(!SolidFuelHeaterRestartFixture.isVerified())return false;
            if(!changed){
                original=keys();ConfigSchema.applyAll(ModClothConfig.get(),ConfigSide.SERVER,Map.of("firebox.heatCap","1","heatingOven.heatCap","1","firebox.baseHeat","777","heatingOven.baseHeat","111","firebox.burnTimeMultiplier","0.25","heatingOven.burnTimeMultiplier","2","firebox.timeRocket","3","heatingOven.heatRocket","7"));
                for(int i=0;i<2;i++){var be=heater(level,i);invoice(level,i);heat[i]=be.getHeatStored();spent[i]=be.getFuelSpentTU();smoke[i]=be.getGeneratedSmoke();burn[i]=be.getBurnTime();if(be.getHeatCap()!=1||heat[i]<=1)throw new AssertionError("Restart cap edit did not retain paid excess");}
                changed=true;changedAt=level.getGameTime();return false;
            }
            if(!consumers){
                for(int i=0;i<2;i++){var be=heater(level,i);invoice(level,i);if(be.getHeatStored()!=heat[i]||be.getFuelSpentTU()!=spent[i]||be.getBurnTime()!=burn[i]||be.getGeneratedSmoke()!=smoke[i])throw new AssertionError("Reduced-cap fresh epochs spent/repriced paid Rocket credit");}
                if(level.getGameTime()-changedAt<3)return false;
                for(int i=0;i<2;i++){
                    level.setBlock(CORES[i].above(),ModBlocks.COMBINATION_OVEN.get().defaultBlockState(),3);
                    if(!consumer(level,i).getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).insertItem(0,new ItemStack(ModItems.CRUDE_TAR.get()),false).isEmpty())throw new AssertionError("Actual changed-profile consumer refused finite source feed");
                }consumers=true;consumerAt=level.getGameTime();return false;
            }
            for(int i=0;i<2;i++){
                var be=heater(level,i);invoice(level,i);var consumer=consumer(level,i);
                if(consumer.getLastProcessEpoch()>seen[i]){seen[i]=consumer.getLastProcessEpoch();paid[i]+=consumer.getLastHeatConsumed();}
                if(consumer.getProgress()+(consumer.getInventory().getStackInSlot(1).isEmpty()?0:20000)!=paid[i]||paid[i]>20000)throw new AssertionError("Changed-profile actual consumer replayed or forged paid recipe work");
                if(level.getGameTime()-consumerAt>=12&&(be.getExportedTU()<=0||paid[i]<=0||be.getLastProcessEpoch()<=changedAt))throw new AssertionError("Changed-profile excess was inaccessible to actual consumer work");
            }
            if(level.getGameTime()-consumerAt<12)return false;
            restore();verified=true;
            MainRegistry.LOGGER.info("HBM_SOLID_HEATER_PROFILE_RESTART_PASS twoJvms=true exactDefaultPaidStateAndEpoch=true defaultWitnessCompletedBeforeConfigChanges=true retainedOldRocketQuotes=true lowerCapOneNoConfiscation=true threeNaturalHeldEpochs=true actualEighteenCellConsumersRecoverExcess=true finiteTarPaidWork=true all39SettingsRestored=true noHeatWorkOrEpochInjection=true");release(level);return true;
        }catch(RuntimeException|Error failure){restore();release(level);throw failure;}
    }
    static boolean isVerified(){return verified;}
}
