package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineWatzPowerplantBlockEntity;
import com.hbm_m.blockentity.machines.watz.WatzAssembly;
import com.hbm_m.blockentity.machines.watz.WatzStackSimulation;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.industrial.WatzFuelDefinition;
import com.hbm_m.item.industrial.WatzPelletItem;
import com.hbm_m.item.industrial.WatzPellets;
import com.hbm_m.main.MainRegistry;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

/** Actual two-JVM active stacked WATZ recovery, followed by five real redstone-off cooling ticks. */
final class WatzRestartFixture {
    private static final BlockPos LOWER=new BlockPos(-1376,200,8),UPPER=LOWER.above(3);
    private static boolean verified;
    private static long checkedAt;
    private static int actualTicks,expectedTop,expectedBottom,expectedCold,expectedHot;
    private static ItemStack fresh(WatzFuelDefinition kind,double remaining){var stack=WatzPellets.stack(kind,WatzPelletItem.State.FRESH,1);WatzPelletItem.setYield(stack,remaining);return stack;}
    private static void load(ServerLevel level){for(int x:new int[]{-4,0,4})for(int z:new int[]{-4,0,4})level.getChunkAt(LOWER.offset(x,0,z));}
    static void prepare(ServerLevel level){
        load(level);
        // Only this opt-in disposable fixture footprint is replaced. Suppress
        // gameplay dismantling/refunds if an old smoke world's snapshot exists.
        WatzAssembly.mutate(()->{
            for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)for(int y=0;y<=9;y++)level.setBlock(LOWER.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
        });
        var lower=WatzReactorGameTests.buildVessel(level,LOWER);var upper=WatzReactorGameTests.buildVessel(level,UPPER);
        lower.getInventory().setStackInSlot(0,fresh(WatzFuelDefinition.SCHRABIDIUM,500));upper.getInventory().setStackInSlot(0,fresh(WatzFuelDefinition.SCHRABIDIUM,1000));
        for(var segment:new MachineWatzPowerplantBlockEntity[]{lower,upper}){
            segment.getInventory().setStackInSlot(1,fresh(WatzFuelDefinition.DU,1_000_000));segment.setLocked(true);
        }
        if(upper.transferFluid(ModFluids.COOLANT.getSource(),0,1000)!=0)throw new AssertionError("Restart WATZ top failed actual pooled coolant input");
        level.setBlock(UPPER.above(3),ModBlocks.WATZ_PUMP.get().defaultBlockState(),3);level.setBlock(UPPER.above(5),Blocks.REDSTONE_BLOCK.defaultBlockState(),3);
        tick(level,upper);
        assertState(lower,upper,20_196,10_296,1000,0,999_599,999_599,true,3000,2500);
        lower.setChanged();upper.setChanged();
        WatzIncidentRestartFixture.prepare(level);
    }
    static void recover(ServerLevel level){
        load(level);var lower=require(level,LOWER);var upper=require(level,UPPER);
        assertState(lower,upper,20_196,10_296,1000,0,999_599,999_599,true,3000,2500);
        if(!WatzStackSimulation.pumpOn(level,upper))throw new AssertionError("Real WATZ pump/redstone state did not survive disk restart");
        tick(level,lower);
        assertState(lower,upper,16_233,8436,981,19,999_573,999_498,true,0,0);
        // The stamp must survive arbitrary caller order within this tick, while
        // the real source-derived coolant/absorber work remains completed once.
        tick(level,upper);assertState(lower,upper,16_233,8436,981,19,999_573,999_498,true,0,0);
        level.setBlock(UPPER.above(5),Blocks.AIR.defaultBlockState(),3);
        verified=false;actualTicks=0;checkedAt=level.getGameTime();expectedTop=16_233;expectedBottom=8436;expectedCold=981;expectedHot=19;
        TickEvent.SERVER_POST.register(server->{
            if(verified||server!=level.getServer()||checkedAt==level.getGameTime())return;checkedAt=level.getGameTime();
            if(!level.hasChunkAt(LOWER)||!level.hasChunkAt(UPPER))throw new AssertionError("Loaded WATZ restart fixture disappeared before its real-tick observations");
            var liveLower=require(level,LOWER);var liveUpper=require(level,UPPER);
            // Explicit test-driver ticks exercise naturally loaded, potentially
            // non-entity-ticking chunks without a force ticket or world-clock edit.
            int bottomCycles=Math.min((int)(expectedBottom*.2D/300),expectedCold);expectedCold-=bottomCycles;expectedHot+=bottomCycles;
            int topCycles=Math.min((int)(expectedTop*.2D/300),expectedCold);expectedCold-=topCycles;expectedHot+=topCycles;
            expectedBottom=(int)((expectedBottom-bottomCycles*300)*.99D);expectedTop=(int)((expectedTop-topCycles*300)*.99D);
            tick(level,liveUpper);tick(level,liveLower);
            assertState(liveLower,liveUpper,expectedTop,expectedBottom,expectedCold,expectedHot,999_573,999_498,false,0,0);
            if(++actualTicks>=5){
                verified=true;
                MainRegistry.LOGGER.info("HBM_WATZ_RESTART_PASS twoRealSegments=true pumpRedstone=true lockedKindMasks=true finitePelletYields=true sharedCold981Hot19=true thermalContinuation=true fiveActualOffTicks=true noDirectFE=true noReplay=true");
            }
        });
        WatzIncidentRestartFixture.recover(level);
    }
    private static MachineWatzPowerplantBlockEntity require(ServerLevel level,BlockPos pos){
        if(!(level.getBlockEntity(pos) instanceof MachineWatzPowerplantBlockEntity segment))throw new AssertionError("Real WATZ segment did not deserialize at "+pos);return segment;
    }
    private static void tick(ServerLevel level,MachineWatzPowerplantBlockEntity segment){MachineWatzPowerplantBlockEntity.tick(level,segment.getBlockPos(),segment.getBlockState(),segment);}
    private static void assertState(MachineWatzPowerplantBlockEntity lower,MachineWatzPowerplantBlockEntity upper,int topHeat,int bottomHeat,int cold,int hot,double bottomYield,double topYield,boolean on,double topFlux,double bottomFlux){
        if(!WatzStackSimulation.isFormed(upper)||!WatzStackSimulation.isFormed(lower)||upper.getHeat()!=topHeat||lower.getHeat()!=bottomHeat
                ||upper.getFlux()!=topFlux||lower.getFlux()!=bottomFlux||upper.isOn()!=on||lower.isOn()!=on||!upper.isLocked()||!lower.isLocked()
                ||upper.getFailureId()!=null||lower.getFailureId()!=null||upper.getCapability(ForgeCapabilities.ENERGY).isPresent()||lower.getCapability(ForgeCapabilities.ENERGY).isPresent())
            throw new AssertionError("WATZ disk/thermal state differs: topHeat="+upper.getHeat()+"/"+topHeat+", bottomHeat="+lower.getHeat()+"/"+bottomHeat+", flux="+upper.getFlux()+","+lower.getFlux()+", on="+upper.isOn()+","+lower.isOn());
        if(lower.getTanks()[0].getFill()!=cold||lower.getTanks()[1].getFill()!=hot||lower.getTanks()[2].getFill()!=10
                ||!upper.getTanks()[0].isEmpty()||!upper.getTanks()[1].isEmpty()||!upper.getTanks()[2].isEmpty()
                ||upper.getSharedTanks()[0].getFill()!=cold||upper.getSharedTanks()[1].getFill()!=hot||upper.getSharedTanks()[2].getFill()!=10
                ||upper.getSharedTanks()[0].getCapacityMb()!=128_000)
            throw new AssertionError("WATZ pooled/physical coolant or mud changed during restart/continuation");
        for(var segment:new MachineWatzPowerplantBlockEntity[]{lower,upper}){
            if(segment.getTanks()[0].getCapacityMb()!=64_000||segment.getTanks()[1].getCapacityMb()!=64_000||segment.getTanks()[2].getCapacityMb()!=64_000
                    ||segment.getTanks()[0].getTankType()!=ModFluids.COOLANT.getSource()||segment.getTanks()[1].getTankType()!=ModFluids.COOLANT_HOT.getSource()
                    ||segment.getTanks()[2].getTankType()!=ModFluids.WATZ.getSource())throw new AssertionError("WATZ changed original tank identities/capacities");
            var spent=segment.getInventory().getStackInSlot(0);if(!(spent.getItem() instanceof WatzPelletItem pellet)||pellet.state()!=WatzPelletItem.State.DEPLETED||pellet.definition()!=WatzFuelDefinition.SCHRABIDIUM||spent.getCount()!=1)
                throw new AssertionError("Original depleted pellet identity was not retained on disk");
            var du=segment.getInventory().getStackInSlot(1);double expected=segment==upper?topYield:bottomYield;
            if(!(du.getItem() instanceof WatzPelletItem fresh)||fresh.state()!=WatzPelletItem.State.FRESH||fresh.definition()!=WatzFuelDefinition.DU||du.getCount()!=1||WatzPelletItem.getYield(du)!=expected)
                throw new AssertionError("WATZ absorber fuel was lost, replayed or did not conserve actual remaining yield");
            if(WatzPelletItem.getYield(segment.getLock(0))!=(segment==upper?1000:500)||WatzPelletItem.getYield(segment.getLock(1))!=1_000_000)
                throw new AssertionError("Saved lock masks alias live pellet depletion instead of independent source kinds");
        }
    }
    static boolean isVerified(){return verified&&WatzIncidentRestartFixture.isVerified();}
}
