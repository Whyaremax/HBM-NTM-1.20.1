package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.fusion.MachineFusionKlystronBlock;
import com.hbm_m.block.machines.fusion.MachineFusionMhdtBlock;
import com.hbm_m.blockentity.machines.fusion.*;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Two actual JVMs preserve earned MHD electricity, then accept only freshly paid source plasma. */
final class MhdtRestartFixture {
    private static final long RATED_OUTPUT = 20_000_000_000_000L;
    private static final BlockPos CORE=new BlockPos(-2448,200,8),KLY=CORE.north(12),MHD=CORE.east(14);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE;
    private static boolean initialized,started,ready,verified;
    private static int stage;
    private static long epoch=Long.MIN_VALUE;
    private static void load(ServerLevel level){for(int x=-8;x<=24;x+=8)for(int z=-16;z<=8;z+=8)level.getChunkAt(CORE.offset(x,0,z));}
    private static MachineFusionTorusBlockEntity torus(ServerLevel level){return (MachineFusionTorusBlockEntity)level.getBlockEntity(CORE);}
    private static MachineFusionKlystronBlockEntity kly(ServerLevel level){return (MachineFusionKlystronBlockEntity)level.getBlockEntity(KLY);}
    private static MachineFusionMhdtBlockEntity mhd(ServerLevel level){return (MachineFusionMhdtBlockEntity)level.getBlockEntity(MHD);}
    private static IFluidHandler fluids(MachineFusionMhdtBlockEntity be){return be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);}
    private static void initialize(ServerLevel level){
        load(level);FusionTorusAssembly.mutate(()->{for(var at:new BlockPos[]{CORE,KLY,MHD})level.removeBlock(at,false);for(int x=-8;x<=23;x++)for(int z=-17;z<=8;z++)for(int y=0;y<6;y++)level.setBlock(CORE.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);for(var cell:FusionTorusAssembly.layout())level.setBlock(CORE.offset(cell.offset()),FusionTorusAssembly.component(cell.kind()).defaultBlockState(),3);});
        if(!FusionTorusAssembly.assemble(level,CORE))throw new AssertionError("MHD restart genuine925cell source did not form");
        level.setBlock(KLY,ModBlocks.KLYSTRON.get().defaultBlockState().setValue(MachineFusionKlystronBlock.FACING,Direction.NORTH),3);level.setBlock(MHD,ModBlocks.MHDT.get().defaultBlockState().setValue(MachineFusionMhdtBlock.FACING,Direction.EAST),3);
        if(!kly(level).isFacilityReady()||!mhd(level).isFacilityReady()||torus(level).getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),4000),EXECUTE)!=4000||fluids(mhd(level)).fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),50),EXECUTE)!=50)throw new AssertionError("MHD restart physical ports/coldstart rejected finite material");initialized=true;
    }
    static boolean prepareUntilReady(ServerLevel level){
        if(ready)return true;if(!initialized){initialize(level);return false;}var torus=torus(level);var kly=kly(level);var mhd=mhd(level);
        if(!started){if(torus.getTemperature()>123)return false;if(!torus.setSelectedRecipeId(FusionFacilityGameTests.phase("do")))throw new AssertionError("Actual source DO phase absent");var fuel=torus.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);for(var input:torus.getCurrentRecipe().inputs())if(fuel.fill(new FluidStack(input.fluid(),4000),EXECUTE)!=4000)throw new AssertionError("MHD restart source rejected real fuel");if(torus.getCapability(ForgeCapabilities.ENERGY,Direction.DOWN).orElseThrow(AssertionError::new).receiveEnergy(10000000,false)!=10000000||!kly.setOutputTarget(250000)||FusionFacilityGameTests.klyPower(kly).receiveEnergy(13000000,false)!=13000000||FusionFacilityGameTests.klyAir(kly).fill(new FluidStack(ModFluids.AIR.getSource(),80000),EXECUTE)!=80000)throw new AssertionError("MHD restart finite ignition payment rejected");started=true;return false;}
        if(!mhd.isActive())return false;
        if(mhd.getEnergyStored()!=RATED_OUTPUT||mhd.getLastGeneratedPower()!=RATED_OUTPUT||mhd.getTanks()[0].getFill()!=0||mhd.getTanks()[1].getFill()!=50||Math.abs(torus.getProgress()-.01)>1e-9||torus.getEnergyStored()!=8_000_000||kly.getEnergyStored()!=12750000||kly.getAirTank().getFill()!=77500)throw new AssertionError("MHD preparation failed actual firstpulse source/cooling accounting");
        torus.setRecoveryPaused(true);kly.setRecoveryPaused(true);mhd.setRecoveryPaused(true);ready=true;return true;
    }
    static void recover(ServerLevel level){
        load(level);var torus=torus(level);var kly=kly(level);var mhd=mhd(level);
        if(torus==null||kly==null||mhd==null||!torus.isFacilityReady()||!kly.isFacilityReady()||!mhd.isFacilityReady()||!mhd.isRecoveryPaused()||mhd.getEnergyStored()!=RATED_OUTPUT||mhd.getTanks()[0].getFill()!=0||mhd.getTanks()[1].getFill()!=50||mhd.getPlasmaEnergySync()!=0||mhd.getLastGeneratedPower()!=0||Math.abs(torus.getProgress()-.01)>1e-9||kly.getEnergyStored()!=12750000||kly.getAirTank().getFill()!=77500)throw new AssertionError("MHD two-JVM paidenergy/fluid/source snapshot mismatch");
        var fe=mhd.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);int exported=0;while(exported<300000){int n=fe.extractEnergy(300000-exported,false);if(n<=0)throw new AssertionError("MHD retained output cannot export through FE");exported+=n;}
        var nativePower=mhd.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).orElseThrow(AssertionError::new);if(nativePower.extractEnergy(RATED_OUTPUT - exported,false)!=RATED_OUTPUT - exported||mhd.getEnergyStored()!=0||fluids(mhd).drain(new FluidStack(ModFluids.PERFLUOROMETHYL.getSource(),50),EXECUTE).getAmount()!=50)throw new AssertionError("MHD restart native+FE output duplicated/lost paid energy or warmPFC");
        epoch=mhd.getLastFusionTick();TickEvent.SERVER_POST.register(server->{if(!verified&&server.overworld()==level)verifyTick(level);});
    }
    private static void verifyTick(ServerLevel level){
        var torus=torus(level);var kly=kly(level);var mhd=mhd(level);if(mhd.getLastFusionTick()==epoch)return;epoch=mhd.getLastFusionTick();
        if(stage==0){if(mhd.getEnergyStored()!=0||mhd.isActive()||mhd.getPlasmaEnergySync()!=0||Math.abs(torus.getProgress()-.01)>1e-9)throw new AssertionError("MHD banked usable serialized plasma across restart");if(!mhd.setRecoveryPaused(false)||fluids(mhd).fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),50),EXECUTE)!=50||!torus.setRecoveryPaused(false)||!kly.setRecoveryPaused(false))throw new AssertionError("MHD restart cannot resume with real coldPFC");stage=1;return;}
        if(!mhd.isActive()||mhd.getEnergyStored()!=RATED_OUTPUT||mhd.getLastGeneratedPower()!=RATED_OUTPUT||mhd.getTanks()[0].getFill()!=0||mhd.getTanks()[1].getFill()!=50||Math.abs(torus.getProgress()-.02)>1e-9||torus.getEnergyStored()!=6_000_000||kly.getEnergyStored()!=12500000||kly.getAirTank().getFill()!=75000)throw new AssertionError("Restart second MHD pulse did not consume fresh ignition/coldPFC exactly once");
        torus.setRecoveryPaused(true);kly.setRecoveryPaused(true);mhd.setRecoveryPaused(true);verified=true;MainRegistry.LOGGER.info("HBM_MHDT_RESTART_PASS actual275Cells=true realColdSourceIgnition=true paid20TFePersisted=true exact50ColdToWarm=true FE300000PlusNativeRemainder=true serializedPlasmaNotReusable=true freshSecondPulsePaid=true twoJvms=true noReplay=true");
    }
    static boolean isVerified(){return verified;}
}
