package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.fusion.MachineFusionKlystronBlock;
import com.hbm_m.block.machines.fusion.MachineFusionPlasmaForgeBlock;
import com.hbm_m.blockentity.machines.fusion.*;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Real24 paid boosted source epochs retain96/100 work; only a fresh25th epoch may commit after a second JVM. */
final class PlasmaForgeRestartFixture {
    private static final BlockPos CORE=new BlockPos(-2944,200,8),KLY=CORE.north(12),FORGE=CORE.east(13);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE;
    private static boolean initialized,started,ready,verified;
    private static boolean stopCleanupRegistered;
    private static final Set<Long> ownedChunkTickets=new HashSet<>();
    private static int stage,waitingEpochs,preparationEpochs;
    private static long epoch=Long.MIN_VALUE;
    private static void load(ServerLevel level){for(int x=-8;x<=24;x+=8)for(int z=-16;z<=8;z+=8)level.getChunkAt(CORE.offset(x,0,z));}
    private static MachineFusionTorusBlockEntity torus(ServerLevel level){return (MachineFusionTorusBlockEntity)level.getBlockEntity(CORE);}
    private static MachineFusionKlystronBlockEntity kly(ServerLevel level){return (MachineFusionKlystronBlockEntity)level.getBlockEntity(KLY);}
    private static MachineFusionPlasmaForgeBlockEntity forge(ServerLevel level){return (MachineFusionPlasmaForgeBlockEntity)level.getBlockEntity(FORGE);}
    private static void holdActualFixtureChunks(ServerLevel level){
        // Test driver only: initial getChunkAt's transient ticket expired at
        // world tick2, correctly pausing the forge's74 cells in chunk(-183,0).
        // Hold exactly the real source/Klystron/forge member chunks, never a
        // production reactor ticket or a broad region, and preserve prior state.
        var needed=new HashSet<Long>();
        for(var cell:FusionTorusAssembly.layout())needed.add(new ChunkPos(CORE.offset(cell.offset())).toLong());
        addPhysicalChunks(needed,(MachineFusionKlystronBlock)ModBlocks.KLYSTRON.get(),KLY,Direction.NORTH);
        addPhysicalChunks(needed,(MachineFusionPlasmaForgeBlock)ModBlocks.PLASMA_FORGE.get(),FORGE,Direction.SOUTH);
        if(needed.size()!=5)throw new AssertionError("QA fixture's actual5-chunk footprint changed: "+needed);
        if(!stopCleanupRegistered){stopCleanupRegistered=true;LifecycleEvent.SERVER_STOPPING.register(server->{if(server==level.getServer())releaseFixtureChunks(level);});}
        for(long id:needed)if(!level.getForcedChunks().contains(id)){var chunk=new ChunkPos(id);level.setChunkForced(chunk.x,chunk.z,true);ownedChunkTickets.add(id);}
    }
    private static void addPhysicalChunks(Set<Long> chunks,com.hbm_m.interfaces.IMultiblockController block,BlockPos core,Direction facing){chunks.add(new ChunkPos(core).toLong());var helper=block.getStructureHelper();for(var local:helper.getStructureMap().keySet())chunks.add(new ChunkPos(helper.getRotatedPos(core,local,facing)).toLong());}
    private static void releaseFixtureChunks(ServerLevel level){int count=ownedChunkTickets.size();for(long id:ownedChunkTickets){var chunk=new ChunkPos(id);level.setChunkForced(chunk.x,chunk.z,false);}ownedChunkTickets.clear();if(count>0)MainRegistry.LOGGER.info("HBM_PLASMA_FORGE_QA_TICKETS_RELEASED owned={} priorForcedStatePreserved=true",count);}
    private static void initialize(ServerLevel level){
        holdActualFixtureChunks(level);load(level);FusionTorusAssembly.mutate(()->{for(var pos:new BlockPos[]{CORE,KLY,FORGE})level.removeBlock(pos,false);for(int x=-8;x<=19;x++)for(int z=-17;z<=8;z++)for(int y=0;y<6;y++)level.setBlock(CORE.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);for(var cell:FusionTorusAssembly.layout())level.setBlock(CORE.offset(cell.offset()),FusionTorusAssembly.component(cell.kind()).defaultBlockState(),3);});
        if(!FusionTorusAssembly.assemble(level,CORE))throw new AssertionError("Forge restart925-cell source failed real assembly");
        level.setBlock(KLY,ModBlocks.KLYSTRON.get().defaultBlockState().setValue(MachineFusionKlystronBlock.FACING,Direction.NORTH),3);level.setBlock(FORGE,ModBlocks.PLASMA_FORGE.get().defaultBlockState().setValue(MachineFusionPlasmaForgeBlock.FACING,Direction.SOUTH),3);
        if(!forge(level).isFacilityReady()||!kly(level).isFacilityReady()||!forge(level).setSelectedRecipeId(PlasmaForgeGameTests.recipe("weldiron")))throw new AssertionError("Forge restart genuine333-cell/recipe facility unavailable");
        forge(level).getInventory().setStackInSlot(3,new ItemStack(ModItems.PLATE_CAST_IRON.get(),6));forge(level).getInventory().setStackInSlot(2,new ItemStack(ModItems.NUGGET_AU198.get()));
        if(forge(level).getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(2500,false)!=2500||torus(level).getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),4000),EXECUTE)!=4000)throw new AssertionError("Forge restart finite2500HE/4000coldPFC setup rejected");initialized=true;
    }
    static boolean prepareUntilReady(ServerLevel level){
        try{if(!ready&&++preparationEpochs>400)throw new AssertionError("Bounded QA forge preparation exceeded400 epochs: "+(initialized?structureDiagnostic(level,forge(level)):"not initialized"));return prepareStep(level);}catch(RuntimeException|Error failure){releaseFixtureChunks(level);throw failure;}
    }
    private static boolean prepareStep(ServerLevel level){
        if(ready)return true;if(!initialized){initialize(level);return false;}var torus=torus(level);var kly=kly(level);var forge=forge(level);
        if(!started){if(torus.getTemperature()>123)return false;if(!torus.setSelectedRecipeId(FusionFacilityGameTests.phase("do")))throw new AssertionError("Forge restart sourceDO phase unavailable");var fuel=torus.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);for(var input:torus.getCurrentRecipe().inputs())if(fuel.fill(new FluidStack(input.fluid(),4000),EXECUTE)!=4000)throw new AssertionError("Forge restart source fuel port rejected real material");if(torus.getCapability(ForgeCapabilities.ENERGY,Direction.DOWN).orElseThrow(AssertionError::new).receiveEnergy(10000000,false)!=10000000||!kly.setOutputTarget(250000)||FusionFacilityGameTests.klyPower(kly).receiveEnergy(25000000,false)!=25000000||FusionFacilityGameTests.klyAir(kly).fill(new FluidStack(ModFluids.AIR.getSource(),150000),EXECUTE)!=150000)throw new AssertionError("Forge restart finite real ignition payment rejected");started=true;return false;}
        if(forge.getWorkUnits()<96){
            if(++waitingEpochs%20==0&&waitingEpochs<=100)MainRegistry.LOGGER.info("HBM_PLASMA_FORGE_RESTART_WAIT epoch={} world={} sourceEpoch={} forgeEpoch={} loaded={} ready={} removed={} caps={} diagnostic={} sourceActive={} sourceTU={} temp={} work={} booster={} energy={}",waitingEpochs,level.getGameTime(),torus.getLastFusionTick(),forge.getLastFusionTick(),forge.isLoaded(),forge.isFacilityReady(),forge.isRemoved(),capsDiagnostic(forge),structureDiagnostic(level,forge),torus.isActive(),torus.getPlasmaEnergy(),torus.getTemperature(),forge.getWorkUnits(),forge.getBooster(),forge.getEnergyStored());
            return false;
        }assertPending(torus,kly,forge);torus.setRecoveryPaused(true);kly.setRecoveryPaused(true);forge.setRecoveryPaused(true);ready=true;return true;
    }
    /** Read-only diagnostics for this disposable fixture, never a facility-readiness bypass. */
    private static String capsDiagnostic(MachineFusionPlasmaForgeBlockEntity forge){try{var field=FusionMachineBlockEntity.class.getDeclaredField("capsLive");field.setAccessible(true);return Boolean.toString(field.getBoolean(forge));}catch(ReflectiveOperationException error){return error.getClass().getSimpleName();}}
    private static String structureDiagnostic(ServerLevel level,MachineFusionPlasmaForgeBlockEntity forge){
        var block=(MachineFusionPlasmaForgeBlock)forge.getBlockState().getBlock();var helper=block.getStructureHelper();var facing=forge.getBlockState().getValue(MachineFusionPlasmaForgeBlock.FACING);int unloaded=0,wrong=0;String first="none";
        for(var local:helper.getStructureMap().keySet()){var pos=helper.getRotatedPos(FORGE,local,facing);if(!level.hasChunkAt(pos)){unloaded++;if(first.equals("none"))first="unloaded@"+pos;continue;}var be=level.getBlockEntity(pos);if(!(be instanceof com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity part)||!FORGE.equals(part.getControllerPos())||part.getPartRole()!=helper.resolvePartRole(local,block)){wrong++;if(first.equals("none"))first="wrong@"+pos+":"+level.getBlockState(pos)+":"+(be==null?"null":be.getClass().getSimpleName());}}
        return "unloaded="+unloaded+",wrong="+wrong+",first="+first+",identity="+(level.getBlockEntity(FORGE)==forge);
    }
    private static void assertPending(MachineFusionTorusBlockEntity torus,MachineFusionKlystronBlockEntity kly,MachineFusionPlasmaForgeBlockEntity forge){
        if(forge.getWorkUnits()!=96||forge.getEnergyStored()!=100||forge.getBooster()!=36||forge.getMaxBooster()!=60||forge.getInventory().getStackInSlot(3).getCount()!=6||!forge.getInventory().getStackInSlot(3).is(ModItems.PLATE_CAST_IRON.get())||!forge.getInventory().getStackInSlot(2).isEmpty()||!forge.getInventory().getStackInSlot(15).isEmpty()||!PlasmaForgeGameTests.recipe("weldiron").equals(forge.getSelectedRecipeId())||Math.abs(torus.getProgress()-.24)>1e-9||torus.getEnergyStored()!=7_425_000||torus.getProcessTanks()[0].getFill()!=3760||torus.getProcessTanks()[1].getFill()!=3760||kly.getEnergyStored()!=19000000||kly.getAirTank().getFill()!=90000)throw new AssertionError("Forge actual24-epoch paid work/source/isotope snapshot changed: units="+forge.getWorkUnits()+",HE="+forge.getEnergyStored()+",boost="+forge.getBooster());
    }
    static void recover(ServerLevel level){
        try{holdActualFixtureChunks(level);recoverHeld(level);}catch(RuntimeException|Error failure){releaseFixtureChunks(level);throw failure;}
    }
    private static void recoverHeld(ServerLevel level){
        load(level);var torus=torus(level);var kly=kly(level);var forge=forge(level);if(torus==null||kly==null||forge==null||!torus.isFacilityReady()||!kly.isFacilityReady()||!forge.isFacilityReady())throw new AssertionError("Persisted physical forge/source bodies absent");assertPending(torus,kly,forge);
        if(!torus.isRecoveryPaused()||!kly.isRecoveryPaused()||!forge.isRecoveryPaused()||forge.isActive()||forge.getPlasmaEnergySync()!=0||forge.drainPlasmaOutput()!=null||forge.claimFusionTick(forge.getLastFusionTick()))throw new AssertionError("Forge restored usable plasma or permitted replay of saved epoch");epoch=forge.getLastFusionTick();TickEvent.SERVER_POST.register(server->{if(!verified&&server.overworld()==level){try{verifyTick(level);}catch(RuntimeException|Error failure){releaseFixtureChunks(level);throw failure;}}});
    }
    private static void verifyTick(ServerLevel level){
        var torus=torus(level);var kly=kly(level);var forge=forge(level);if(forge.getLastFusionTick()==epoch)return;epoch=forge.getLastFusionTick();
        if(stage==0){assertPending(torus,kly,forge);if(forge.isActive()||forge.getPlasmaEnergySync()!=0||forge.drainPlasmaOutput()!=null)throw new AssertionError("Quiescent restart banked usable forging plasma");forge.setRecoveryPaused(false);torus.setRecoveryPaused(false);kly.setRecoveryPaused(false);stage=1;return;}
        if(!forge.isActive()||forge.getWorkUnits()!=0||forge.getEnergyStored()!=0||forge.getBooster()!=35||!forge.getInventory().getStackInSlot(3).isEmpty()||!forge.getInventory().getStackInSlot(15).is(ModItems.PLATE_WELDED_IRON.get())||forge.getInventory().getStackInSlot(15).getCount()!=3||torus.getEnergyStored()!=5_425_000||torus.getProcessTanks()[0].getFill()!=3750||torus.getProcessTanks()[1].getFill()!=3750||kly.getEnergyStored()!=18750000||kly.getAirTank().getFill()!=87500)throw new AssertionError("Actual fresh25th source epoch failed atomic6cast→3weld/2500HE/25isotopecharges restart bill");
        torus.setRecoveryPaused(true);kly.setRecoveryPaused(true);forge.setRecoveryPaused(true);verified=true;releaseFixtureChunks(level);MainRegistry.LOGGER.info("HBM_PLASMA_FORGE_RESTART_PASS twoJvms=true original333Cells=true realColdSource=true actual24PaidBoostedEpochs=true diskWork96Of100=true retainedSixInputsAnd36Charges=true noSerializedPulse=true fresh25thEpochPaid=true exact2500HEAnd25Charges=true sixCastToThreeWeld=true noReplay=true qaOnlyFiveChunkTicketsReleased=true");
    }
    static boolean isVerified(){return verified;}
}
