package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.fusion.MachineFusionBreederBlock;
import com.hbm_m.block.machines.fusion.MachineFusionKlystronBlock;
import com.hbm_m.blockentity.machines.fusion.*;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Real200×50-neutron source epochs stop at the strict threshold; a second JVM pays the final epoch. */
final class FusionBreederRestartFixture {
    private static final BlockPos CORE=new BlockPos(-2688,200,8),KLY=CORE.north(12),BREEDER=CORE.west(10),MARKER=CORE.south(12);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE;
    private static boolean prepared,started,ready,verified;
    private static int paidEpochs,recoverStage;
    private static long seen=Long.MIN_VALUE,chargedEnergy,chargedAir;
    private static void load(ServerLevel level,BlockPos at){for(int x:new int[]{-8,0,8})for(int z:new int[]{-8,0,8})level.getChunkAt(at.offset(x,0,z));}
    private static MachineFusionTorusBlockEntity torus(ServerLevel level){if(!(level.getBlockEntity(CORE) instanceof MachineFusionTorusBlockEntity be)||!be.isFacilityReady())throw new AssertionError("Restart breeder's real source torus is missing");return be;}
    private static MachineFusionKlystronBlockEntity kly(ServerLevel level){if(!(level.getBlockEntity(KLY) instanceof MachineFusionKlystronBlockEntity be)||!be.isFacilityReady())throw new AssertionError("Restart breeder's real ignition source is missing");return be;}
    private static MachineFusionBreederBlockEntity breeder(ServerLevel level){if(!(level.getBlockEntity(BREEDER) instanceof MachineFusionBreederBlockEntity be)||!be.isFacilityReady())throw new AssertionError("Restart breeder's real60-cell body is missing");return be;}
    private static void initialise(ServerLevel level){
        for(var at:new BlockPos[]{CORE,KLY,BREEDER,MARKER})load(level,at);
        FusionTorusAssembly.mutate(()->{level.removeBlock(CORE,false);level.removeBlock(KLY,false);level.removeBlock(BREEDER,false);for(int x=-14;x<=8;x++)for(int z=-17;z<=9;z++)for(int y=0;y<6;y++)level.setBlock(CORE.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
            for(var cell:FusionTorusAssembly.layout())level.setBlock(CORE.offset(cell.offset()),FusionTorusAssembly.component(cell.kind()).defaultBlockState(),3);});
        if(!FusionTorusAssembly.assemble(level,CORE))throw new AssertionError("Actual source925components did not form breeder restart torus");
        level.setBlock(KLY,ModBlocks.KLYSTRON.get().defaultBlockState().setValue(MachineFusionKlystronBlock.FACING,Direction.NORTH),3);
        level.setBlock(BREEDER,ModBlocks.BREEDER_FUSION.get().defaultBlockState().setValue(MachineFusionBreederBlock.FACING,Direction.WEST),3);level.setBlock(MARKER,Blocks.BARREL.defaultBlockState(),3);
        breeder(level).getInventory().setStackInSlot(1,new ItemStack(ModItems.LITHIUM.get()));
        if(torus(level).getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),4000),EXECUTE)!=4000)throw new AssertionError("Real breeder restart cryogen port rejected finite cold coolant");prepared=true;
    }
    static boolean prepareUntilReady(ServerLevel level){
        if(ready)return true;if(!prepared){initialise(level);return false;}var torus=torus(level);var kly=kly(level);var breeder=breeder(level);
        if(!started){if(torus.getTemperature()>123)return false;if(!torus.setSelectedRecipeId(FusionFacilityGameTests.phase("do")))throw new AssertionError("SourceDO phase missing");
            var fluids=torus.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);for(var input:torus.getCurrentRecipe().inputs())if(fluids.fill(new FluidStack(input.fluid(),4000),EXECUTE)!=4000)throw new AssertionError("Real neutron source rejected finite fusion fuel");
            if(torus.getCapability(ForgeCapabilities.ENERGY,Direction.DOWN).orElseThrow(AssertionError::new).receiveEnergy(10000000,false)!=10000000||!kly.setOutputTarget(250000)
                    ||FusionFacilityGameTests.klyPower(kly).receiveEnergy(13000000,false)!=13000000||FusionFacilityGameTests.klyAir(kly).fill(new FluidStack(ModFluids.AIR.getSource(),80000),EXECUTE)!=80000)throw new AssertionError("Real neutron source rejected finite ignition/solenoid/AIR payment");
            chargedEnergy=13000000;chargedAir=80000;seen=torus.getLastFusionTick();started=true;return false;
        }
        if(torus.getLastFusionTick()==seen)return false;seen=torus.getLastFusionTick();if(!torus.isActive()||torus.getNeutronFlux()!=50)throw new AssertionError("Actual paid source stopped before strict neutron threshold");paidEpochs++;
        if (paidEpochs == 100 && torus.getCapability(ForgeCapabilities.ENERGY, Direction.DOWN)
                .orElseThrow(AssertionError::new).receiveEnergy(2_000_000, false) != 2_000_000)
            throw new AssertionError("Torus rejected its running supply");
        if(paidEpochs==200){
            torus.setRecoveryPaused(true);kly.setRecoveryPaused(true);breeder.setRecoveryPaused(true);assertPending(torus,kly,breeder);
            var ledger=new CompoundTag();ledger.putLong("chargedEnergy",chargedEnergy);ledger.putLong("chargedAir",chargedAir);ledger.putInt("cold",torus.getCoolantTanks()[0].getFill());ledger.putInt("warm",torus.getCoolantTanks()[1].getFill());
            var paper=new ItemStack(Items.PAPER);paper.setTag(ledger);var barrel=(BarrelBlockEntity)level.getBlockEntity(MARKER);barrel.setItem(0,paper);barrel.setChanged();torus.setChanged();kly.setChanged();breeder.setChanged();ready=true;return true;
        }topUp(kly);return false;
    }
    private static void topUp(MachineFusionKlystronBlockEntity kly){
        var power=FusionFacilityGameTests.klyPower(kly);var air=FusionFacilityGameTests.klyAir(kly);var batch=new FluidStack(ModFluids.AIR.getSource(),2500);
        int simulatedPower=power.receiveEnergy(250000,true),simulatedAir=air.fill(batch,IFluidHandler.FluidAction.SIMULATE);
        if(simulatedPower!=250000||simulatedAir!=2500)throw new AssertionError("Actual source ignition replenishment rejected one paid epoch: FE="+simulatedPower+", AIR="+simulatedAir+", paused="+kly.isRecoveryPaused());
        if(power.receiveEnergy(250000,false)!=250000||air.fill(batch,EXECUTE)!=2500)throw new AssertionError("Validated source ignition payment changed during the single server transaction");chargedEnergy+=250000;chargedAir+=2500;
    }
    private static void assertPending(MachineFusionTorusBlockEntity torus,MachineFusionKlystronBlockEntity kly,MachineFusionBreederBlockEntity breeder){
        if(breeder.getProgress()!=10000||!breeder.getTanks()[1].isEmpty()||!breeder.getInventory().getStackInSlot(1).is(ModItems.LITHIUM.get())||breeder.getInventory().getStackInSlot(1).getCount()!=1
                ||!breeder.isRecoveryPaused()||!torus.isRecoveryPaused()||!kly.isRecoveryPaused()||torus.getProcessTanks()[0].getFill()!=2000||torus.getProcessTanks()[1].getFill()!=2000||torus.getEnergyStored()!=5_025_000)
            throw new AssertionError("Strict10000neutron threshold consumed input early or lost actual200tick state");
        if(chargedEnergy-kly.getEnergyStored()!=50000000||chargedAir-kly.getAirTank().getFill()!=500000)throw new AssertionError("Actual200source epochs did not consume exactly50MHE+500kAIR");
    }
    static void recover(ServerLevel level){
        for(var at:new BlockPos[]{CORE,KLY,BREEDER,MARKER})load(level,at);var torus=torus(level);var kly=kly(level);var breeder=breeder(level);
        if(!(level.getBlockEntity(MARKER) instanceof BarrelBlockEntity barrel)||!barrel.getItem(0).is(Items.PAPER)||!barrel.getItem(0).hasTag())throw new AssertionError("Actual breeder restart disk ledger missing");var ledger=barrel.getItem(0).getTag();chargedEnergy=ledger.getLong("chargedEnergy");chargedAir=ledger.getLong("chargedAir");assertPending(torus,kly,breeder);
        breeder.receiveFusionPower(0,50,1,.2F,.6F);if(breeder.getProgress()!=10000||!breeder.getTanks()[1].isEmpty()||breeder.getNeutronEnergy()!=0)throw new AssertionError("Restored neutron epoch accepted a replayed serialized pulse");
        seen=torus.getLastFusionTick();TickEvent.SERVER_POST.register(server->{if(!verified&&server.overworld()==level)verifyEpoch(level);});
    }
    private static void verifyEpoch(ServerLevel level){
        var torus=torus(level);var kly=kly(level);var breeder=breeder(level);if(torus.getLastFusionTick()==seen)return;seen=torus.getLastFusionTick();
        if(recoverStage==0){if(torus.isActive()||breeder.getProgress()!=10000||breeder.getNeutronEnergy()!=0||!breeder.getTanks()[1].isEmpty())throw new AssertionError("Paused disk recovery reused transient fusion neutrons");if(!kly.setRecoveryPaused(false))throw new AssertionError("Validated source ignition could not leave recovery before refilling AIR");topUp(kly);torus.setRecoveryPaused(false);breeder.setRecoveryPaused(false);recoverStage=1;return;}
        if(!torus.isActive()||torus.getNeutronFlux()!=50||breeder.getProgress()!=0||!breeder.getInventory().getStackInSlot(1).isEmpty()||breeder.getTanks()[1].getStoredFluid()!=ModFluids.TRITIUM.getSource()||breeder.getTanks()[1].getFill()!=1000
                ||torus.getEnergyStored()!=3_025_000||torus.getProcessTanks()[0].getFill()!=1990||torus.getProcessTanks()[1].getFill()!=1990||chargedEnergy-kly.getEnergyStored()!=50250000||chargedAir-kly.getAirTank().getFill()!=502500)
            throw new AssertionError("Actual201st source epoch failed exact resumed lithium→1000tritium transaction");
        var before=breeder.saveWithoutMetadata();breeder.receiveFusionPower(0,50,1,1,1);if(!before.equals(breeder.saveWithoutMetadata()))throw new AssertionError("Completed breeder repeated the same resumed epoch");
        torus.setRecoveryPaused(true);kly.setRecoveryPaused(true);breeder.setRecoveryPaused(true);verified=true;
        MainRegistry.LOGGER.info("HBM_FUSION_BREEDER_RESTART_PASS twoJvms=true actual925CellSource=true actual200WorldEpochs=true strict10000Threshold=true finite50MHE500kAir=true savedLithiumAndWork=true transientNeutronsNotReused=true real201stEpochPaid=true exact1000Tritium=true noReplay=true");
    }
    static boolean isVerified(){return verified;}
}
