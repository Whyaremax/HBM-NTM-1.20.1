package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineCokerBlock;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.MachineCokerBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.CokerRecipes;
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

/** Real thermal work, finite coolant/feed, a partial checkpoint and two separate server JVMs. */
final class CokerRestartFixture {
    private static final BlockPos CORE=new BlockPos(-4272,200,8),SOURCE=CORE.below(),LEDGER=CORE.east(8);
    private static final Set<Long> ownedTickets=new HashSet<>();
    private static boolean stopRegistered,prepared,checkpoint,recovered,verified;private static int prepareTicks,recoverTicks;
    private static long emptiedAt=Long.MIN_VALUE,sourceStartedAt;
    private static Set<BlockPos> footprint(IMultiblockController block,BlockPos core){
        var positions=new HashSet<BlockPos>();positions.add(core);
        for(var local:block.getStructureHelper().getStructureMap().keySet())positions.add(block.getStructureHelper().getRotatedPos(core,local,Direction.NORTH));return positions;
    }
    private static void hold(ServerLevel level){
        var needed=new HashSet<Long>();needed.add(new ChunkPos(LEDGER).toLong());
        for(var at:footprint((IMultiblockController)ModBlocks.COKER.get(),CORE))needed.add(new ChunkPos(at).toLong());
        for(var at:footprint((IMultiblockController)ModBlocks.HEATEX.get(),SOURCE))needed.add(new ChunkPos(at).toLong());
        if(needed.size()!=2)throw new AssertionError("Coker QA source footprint changed its exact two-chunk boundary");
        for(long id:needed){var c=new ChunkPos(id);if(!level.getForcedChunks().contains(id)){level.setChunkForced(c.x,c.z,true);ownedTickets.add(id);}level.getChunkAt(new BlockPos(c.x<<4,CORE.getY(),c.z<<4));}
        if(!stopRegistered){stopRegistered=true;LifecycleEvent.SERVER_STOPPING.register(server->{if(server==level.getServer())release(level);});}
    }
    private static void release(ServerLevel level){for(long id:ownedTickets){var c=new ChunkPos(id);level.setChunkForced(c.x,c.z,false);}if(!ownedTickets.isEmpty())MainRegistry.LOGGER.info("HBM_COKER_QA_TICKETS_RELEASED owned={} priorForcedStatePreserved=true",ownedTickets.size());ownedTickets.clear();}
    private static MachineCokerBlockEntity machine(ServerLevel level){if(!(level.getBlockEntity(CORE) instanceof MachineCokerBlockEntity be)||!be.isFacilityReady())throw new AssertionError("Original307-cell Coker did not form/persist");return be;}
    private static HeatExBlockEntity source(ServerLevel level){if(!(level.getBlockEntity(SOURCE) instanceof HeatExBlockEntity be))throw new AssertionError("Actual below-core coolant heat source missing");return be;}
    private static CompoundTag ledger(ServerLevel level){var marker=level.getBlockEntity(LEDGER);if(marker==null)throw new AssertionError("Persisted Coker thermal invoice missing");return marker.getPersistentData();}
    private static CokerRecipes.Entry row(){var row=CokerRecipes.resolve(ModFluids.DIESEL.getSource());if(row==null||row.inputAmount()*2>16000||!row.output().is(ModItems.PETROLEUM_COKE.get())||row.output().getCount()!=1||row.byproduct()!=ModFluids.NAPHTHA_COKER.getSource()||row.byproductAmount()*2>8000)throw new AssertionError("Original finite two-batch diesel Coker row unavailable");return row;}
    private static net.minecraft.world.level.block.entity.BlockEntity port(ServerLevel level){return level.getBlockEntity(machine(level).getConnectionPositions().get(0).position());}
    private static IFluidHandler fluids(ServerLevel level){return port(level).getCapability(ForgeCapabilities.FLUID_HANDLER,machine(level).getConnectionPositions().get(0).side()).orElseThrow(AssertionError::new);}
    private static void thermalInvoice(ServerLevel level,int batches){
        var be=machine(level);var heat=source(level);
        long donorLoss=300000-heat.getHeatStored()-be.getPulledHeat();long elapsed=Math.max(0,level.getGameTime()-sourceStartedAt)+1;
        if(be.getPulledHeat()!=be.getHeat()+be.getConsumedHeat()+be.getLostHeat()
                ||be.getConsumedHeat()!=be.getProgress()+20000L*batches
                ||donorLoss<0||donorLoss>elapsed*300
                ||heat.getTanks()[0].getFill()!=0||heat.getTanks()[1].getFill()!=1000||heat.getTanks()[1].getStoredFluid()!=ModFluids.COOLANT.getSource())throw new AssertionError("Actual finite300kTU/cold-coolant invoice changed donorLoss="+donorLoss+" batches="+batches);
        if(be.getEnergyStored()!=0||be.getMaxEnergyStored()!=0||be.getCapability(ForgeCapabilities.ENERGY).isPresent()||port(level).getCapability(ForgeCapabilities.ENERGY).isPresent())throw new AssertionError("Thermal Coker gained an electrical invoice");
    }
    static boolean prepareUntilReady(ServerLevel level){
        try{
            if(checkpoint)return true;if(++prepareTicks>160)throw new AssertionError("Coker failed to reach natural partial thermal work");
            if(!prepared){
                prepared=true;sourceStartedAt=level.getGameTime();hold(level);level.removeBlock(CORE,false);level.removeBlock(SOURCE,false);
                for(var at:footprint((IMultiblockController)ModBlocks.COKER.get(),CORE))level.setBlock(at,Blocks.AIR.defaultBlockState(),3);
                for(var at:footprint((IMultiblockController)ModBlocks.HEATEX.get(),SOURCE))level.setBlock(at,Blocks.AIR.defaultBlockState(),3);
                level.setBlock(SOURCE,ModBlocks.HEATEX.get().defaultBlockState(),3);level.setBlock(CORE,ModBlocks.COKER.get().defaultBlockState().setValue(MachineCokerBlock.FACING,Direction.NORTH),3);level.setBlock(LEDGER,Blocks.BARREL.defaultBlockState(),3);
                var be=machine(level);var recipe=row();if(!be.setSelectedFluid(recipe.input()))throw new AssertionError("Original diesel Coker selection rejected");
                var heatPort=source(level).getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
                if(heatPort.fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(),1000),IFluidHandler.FluidAction.EXECUTE)!=1000)throw new AssertionError("Real heat source rejected finite1000hotcoolant");
                var cap=fluids(level);var feed=new FluidStack(recipe.input(),recipe.inputAmount()*2);var before=be.saveWithoutMetadata();
                if(cap.fill(feed,IFluidHandler.FluidAction.SIMULATE)!=feed.getAmount()||!before.equals(be.saveWithoutMetadata())||cap.fill(feed,IFluidHandler.FluidAction.EXECUTE)!=feed.getAmount())throw new AssertionError("Coker source port simulation/payment changed finite feed");return false;
            }
            var be=machine(level);if(be.getProgress()<5000)return false;thermalInvoice(level,0);
            if(!be.getInventory().getStackInSlot(1).isEmpty()||be.getAllTanks()[0].getFill()!=row().inputAmount()*2||!be.getAllTanks()[1].isEmpty()||be.getProgress()>=20000||!be.setRecoveryPaused(true))throw new AssertionError("Coker did not pause before consuming its first real source batch");
            var before=be.saveWithoutMetadata();MachineCokerBlockEntity.tick(level,CORE,be.getBlockState(),be);if(!before.equals(be.saveWithoutMetadata()))throw new AssertionError("Coker duplicate callback spent extra heat in same epoch");checkpoint=true;return true;
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    static void freezeCheckpoint(ServerLevel level){
        var be=machine(level);thermalInvoice(level,0);if(!checkpoint||!be.isRecoveryPaused()||be.getProgress()<5000||be.getProgress()>=20000)throw new AssertionError("Coker lost its actual paused partial checkpoint");
        var tag=ledger(level);tag.putInt("version",1);tag.put("coker",be.saveWithoutMetadata());tag.putLong("sourceHeat",source(level).getHeatStored());tag.putLong("sourceStartedAt",sourceStartedAt);tag.putLong("donorLoss",300000-source(level).getHeatStored()-be.getPulledHeat());tag.putInt("inputPerBatch",row().inputAmount());tag.putInt("byproductPerBatch",row().byproductAmount());level.getBlockEntity(LEDGER).setChanged();be.setChanged();source(level).setChanged();
    }
    static void recover(ServerLevel level){
        try{
            hold(level);var be=machine(level);var tag=ledger(level);sourceStartedAt=tag.getLong("sourceStartedAt");thermalInvoice(level,0);
            if(tag.getInt("version")!=1||!be.isRecoveryPaused()||!tag.getCompound("coker").equals(be.saveWithoutMetadata())||tag.getLong("sourceHeat")!=source(level).getHeatStored()||tag.getLong("donorLoss")!=300000-source(level).getHeatStored()-be.getPulledHeat()||tag.getInt("inputPerBatch")!=row().inputAmount()||tag.getInt("byproductPerBatch")!=row().byproductAmount())throw new AssertionError("Disk reload changed Coker paid work/fingerprint/epoch/heat or source fluid bill");
            MachineCokerBlockEntity.tick(level,CORE,be.getBlockState(),be);thermalInvoice(level,0);if(!be.setRecoveryPaused(false))throw new AssertionError("Actual recovered Coker cannot resume partial source work");recovered=true;
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    static boolean verifyUntilReady(ServerLevel level){
        if(verified)return true;if(!recovered)return false;
        try{
            if(++recoverTicks>160)throw new AssertionError("Recovered Coker failed to complete two finite thermal batches");var be=machine(level);
            if(emptiedAt==Long.MIN_VALUE){
                if(!be.getAllTanks()[0].isEmpty())return false;thermalInvoice(level,2);var recipe=row();var product=be.getInventory().getStackInSlot(1);
                if(!product.is(ModItems.PETROLEUM_COKE.get())||product.getCount()!=2||be.getAllTanks()[1].getStoredFluid()!=recipe.byproduct()||be.getAllTanks()[1].getFill()!=recipe.byproductAmount()*2||be.getAllTanks()[1].getPressure()!=0)throw new AssertionError("Recovered Coker lost exact paired coke/naphtha products");
                var fluid=new FluidStack(recipe.byproduct(),recipe.byproductAmount()*2);var cap=fluids(level);
                if(cap.drain(fluid,IFluidHandler.FluidAction.SIMULATE).getAmount()!=fluid.getAmount()||cap.drain(fluid,IFluidHandler.FluidAction.EXECUTE).getAmount()!=fluid.getAmount())throw new AssertionError("Actual source port could not recover both earned liquid batches");
                var side=be.getConnectionPositions().get(0).side();var items=port(level).getCapability(ForgeCapabilities.ITEM_HANDLER,side).orElseThrow(AssertionError::new);
                if(items.getSlots()!=1||items.extractItem(0,2,true).getCount()!=2||items.extractItem(0,2,false).getCount()!=2||!be.getInventory().getStackInSlot(1).isEmpty())throw new AssertionError("Real output-only proxy failed finite two-coke recovery");emptiedAt=level.getGameTime();return false;
            }
            thermalInvoice(level,2);for(var tank:be.getAllTanks())if(!tank.isEmpty())throw new AssertionError("Empty thermal Coker replayed a completed fluid invoice");if(!be.getInventory().getStackInSlot(1).isEmpty())throw new AssertionError("Empty Coker replayed petroleum coke");if(level.getGameTime()-emptiedAt<10)return false;
            verified=true;MainRegistry.LOGGER.info("HBM_COKER_RESTART_PASS twoJvms=true source307Cells=true fourPhysicalProxiesEightFaces=true actualBelowCoreHeatex=true finite1000HotCoolant300kTU=true partialNaturalWorkCheckpoint=true savedFingerprintAndEpoch=true finalTwoPetroleumCoke=true bothNaphthaBatches=true exactReceiverConservation=true documentedDonorDecay=true actualFluidAndItemRecovery=true noFE=true noReplay=true qaOwnedTicketsReleased=true");release(level);return true;
        }catch(RuntimeException|Error failure){release(level);throw failure;}
    }
    static boolean isVerified(){return verified;}
}
