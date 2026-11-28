package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.fusion.FusionAttachmentBlock;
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

/** Actual world epochs cool/burn99ticks, then a second JVM finishes one paid tick without pulse replay. */
final class FusionRestartFixture {
    private static final BlockPos CORE=new BlockPos(-2176,200,8),KLY=CORE.north(12),MARKER=CORE.south(15);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE;
    private static boolean prepared,started,ready,verified;
    private static int paidTicks,recoverStage;
    private static long seenEpoch=Long.MIN_VALUE,chargedEnergy,chargedAir;
    private static CompoundTag recoveredLedger;
    private static void load(ServerLevel level,BlockPos at){for(int x:new int[]{-8,0,8})for(int z:new int[]{-8,0,8})level.getChunkAt(at.offset(x,0,z));}
    private static MachineFusionTorusBlockEntity reactor(ServerLevel level){if(!(level.getBlockEntity(CORE) instanceof MachineFusionTorusBlockEntity be)||!be.isFacilityReady())throw new AssertionError("Restart original925-cell torus is absent");return be;}
    private static MachineFusionKlystronBlockEntity kly(ServerLevel level){if(!(level.getBlockEntity(KLY) instanceof MachineFusionKlystronBlockEntity be)||!be.isFacilityReady())throw new AssertionError("Restart original184-cell ignition source is absent");return be;}
    private static void clear(ServerLevel level){
        for(var at:new BlockPos[]{CORE,KLY,CORE.west(10),CORE.south(10),MARKER})load(level,at);
        FusionTorusAssembly.mutate(()->{level.removeBlock(CORE,false);level.removeBlock(KLY,false);level.removeBlock(CORE.west(10),false);level.removeBlock(CORE.south(10),false);for(int x=-14;x<=8;x++)for(int z=-17;z<=13;z++)for(int y=0;y<6;y++)level.setBlock(CORE.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);});
    }
    private static void initialise(ServerLevel level){
        clear(level);FusionTorusAssembly.mutate(()->{for(var cell:FusionTorusAssembly.layout())level.setBlock(CORE.offset(cell.offset()),FusionTorusAssembly.component(cell.kind()).defaultBlockState(),3);});
        if(!FusionTorusAssembly.assemble(level,CORE))throw new AssertionError("Actual source925components did not form restart torus");
        level.setBlock(KLY,ModBlocks.KLYSTRON.get().defaultBlockState().setValue(MachineFusionKlystronBlock.FACING,Direction.NORTH),3);
        level.setBlock(CORE.west(10),ModBlocks.COLLECTOR.get().defaultBlockState().setValue(FusionAttachmentBlock.FACING,Direction.WEST),3);level.setBlock(CORE.south(10),ModBlocks.COLLECTOR.get().defaultBlockState().setValue(FusionAttachmentBlock.FACING,Direction.SOUTH),3);
        var reactor=reactor(level);if(reactor.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),4000),EXECUTE)!=4000)throw new AssertionError("Actual restart cryogen port rejected4000coldPFC");
        level.setBlock(MARKER,Blocks.BARREL.defaultBlockState(),3);kly(level);prepared=true;
    }
    /** Called before the legacy prepare-and-stop action; never advances global time artificially. */
    static boolean prepareUntilReady(ServerLevel level){
        if(ready){checkpoint(level);return true;}if(!prepared){initialise(level);return false;}var reactor=reactor(level);var kly=kly(level);
        if(!started){if(reactor.getTemperature()>123)return false;
            if(!reactor.setSelectedRecipeId(FusionFacilityGameTests.phase("do")))throw new AssertionError("Actual sourceDO phase unavailable");var fluid=reactor.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);for(var input:reactor.getCurrentRecipe().inputs())if(fluid.fill(new FluidStack(input.fluid(),4000),EXECUTE)!=4000)throw new AssertionError("Restart source fuel port rejected full batch");
            if(reactor.getCapability(ForgeCapabilities.ENERGY,Direction.DOWN).orElseThrow(AssertionError::new).receiveEnergy(10000000,false)!=10000000||!kly.setOutputTarget(250000)||FusionFacilityGameTests.klyPower(kly).receiveEnergy(13000000,false)!=13000000||FusionFacilityGameTests.klyAir(kly).fill(new FluidStack(ModFluids.AIR.getSource(),80000),EXECUTE)!=80000)throw new AssertionError("Actual source ignition/solenoid setup rejected finite paid input");
            chargedEnergy=13000000;chargedAir=80000;seenEpoch=reactor.getLastFusionTick();started=true;return false;
        }
        if(reactor.getLastFusionTick()==seenEpoch)return false;seenEpoch=reactor.getLastFusionTick();if(!reactor.isActive())throw new AssertionError("Finite source ignition unexpectedly failed during restart preparation: temperature="+reactor.getTemperature()+", ignition="+reactor.getKlystronEnergy()+", kly="+kly.getOutput()+", air="+kly.getAirTank().getFill());paidTicks++;
        if(paidTicks==99){
            reactor.setRecoveryPaused(true);kly.setRecoveryPaused(true);checkpoint(level);ready=true;return true;
        }
        topUp(kly);return false;
    }
    /** Other asynchronous fixtures can still be preparing. Paused fusion fuel
     * work stays fixed, but its real cryogenic loop and epoch keep advancing. */
    private static void checkpoint(ServerLevel level){
        var reactor=reactor(level);var kly=kly(level);assertPending(reactor,kly);
        var ledger=new CompoundTag();ledger.putLong("chargedEnergy",chargedEnergy);ledger.putLong("chargedAir",chargedAir);ledger.putInt("cold",reactor.getCoolantTanks()[0].getFill());ledger.putInt("warm",reactor.getCoolantTanks()[1].getFill());ledger.putLong("checkpointEpoch",reactor.getLastFusionTick());
        var paper=new ItemStack(Items.PAPER);paper.setTag(ledger);if(!(level.getBlockEntity(MARKER) instanceof BarrelBlockEntity barrel))throw new AssertionError("Restart fusion ledger barrel absent");barrel.setItem(0,paper);barrel.setChanged();reactor.setChanged();kly.setChanged();
    }
    private static void topUp(MachineFusionKlystronBlockEntity kly){int energy=FusionFacilityGameTests.klyPower(kly).receiveEnergy(250000,false);int air=FusionFacilityGameTests.klyAir(kly).fill(new FluidStack(ModFluids.AIR.getSource(),2500),EXECUTE);if(energy!=250000||air!=2500)throw new AssertionError("Finite source ignition buffer rejected exactly one replacement paid pulse");chargedEnergy+=energy;chargedAir+=air;}
    private static void assertPending(MachineFusionTorusBlockEntity reactor,MachineFusionKlystronBlockEntity kly){
        if(Math.abs(reactor.getProgress()-.99)>1e-9||Math.abs(reactor.getBonus()-.99)>1e-9||reactor.getEnergyStored()!=5_550_000||reactor.getProcessTanks()[0].getFill()!=3010||reactor.getProcessTanks()[1].getFill()!=3010||!reactor.getInventory().getStackInSlot(2).isEmpty()||reactor.getTemperature()>123||!reactor.isRecoveryPaused()||!kly.isRecoveryPaused())throw new AssertionError("Paid99/100 continuous source fusion snapshot changed: progress="+reactor.getProgress()+", bonus="+reactor.getBonus()+", HE="+reactor.getEnergyStored());
        if(chargedEnergy-kly.getEnergyStored()!=24750000||chargedAir-kly.getAirTank().getFill()!=247500||reactor.getCoolantTanks()[0].getFill()+reactor.getCoolantTanks()[1].getFill()!=4000)throw new AssertionError("99 actual ignition/cooling epochs lost paidHE/AIR/PFC conservation");
    }
    static void recover(ServerLevel level){
        for(var at:new BlockPos[]{CORE,KLY,CORE.west(10),CORE.south(10),MARKER})load(level,at);var reactor=reactor(level);var kly=kly(level);
        if(!(level.getBlockEntity(MARKER) instanceof BarrelBlockEntity barrel)||!barrel.getItem(0).is(Items.PAPER)||!barrel.getItem(0).hasTag())throw new AssertionError("Real fusion restart disk ledger missing");recoveredLedger=barrel.getItem(0).getTag().copy();chargedEnergy=recoveredLedger.getLong("chargedEnergy");chargedAir=recoveredLedger.getLong("chargedAir");assertPending(reactor,kly);
        if(reactor.getCoolantTanks()[0].getFill()!=recoveredLedger.getInt("cold")||reactor.getCoolantTanks()[1].getFill()!=recoveredLedger.getInt("warm")||reactor.getLastFusionTick()!=recoveredLedger.getLong("checkpointEpoch"))throw new AssertionError("Actual cold/warm/epoch disk state changed before restart verification");
        var before=reactor.saveWithoutMetadata();FusionNetworkCoordinator.tick(level);if(!before.equals(reactor.saveWithoutMetadata()))throw new AssertionError("The saved epoch was processed again or saved Ky/plasma became usable output");
        seenEpoch=reactor.getLastFusionTick();TickEvent.SERVER_POST.register(server->{if(!verified&&server.overworld()==level)verifyTick(level);});
    }
    private static void verifyTick(ServerLevel level){
        var reactor=reactor(level);var kly=kly(level);if(reactor.getLastFusionTick()==seenEpoch)return;seenEpoch=reactor.getLastFusionTick();
        if(recoverStage==0){if(reactor.isActive()||reactor.getKlystronEnergy()!=0||reactor.getPlasmaEnergy()!=0||kly.getOutput()!=0||Math.abs(reactor.getProgress()-.99)>1e-9||reactor.getProcessTanks()[0].getFill()!=3010)throw new AssertionError("Paused restart reused serialized transient fusion/ignition output or lost paid work");if(!reactor.setRecoveryPaused(false)||!kly.setRecoveryPaused(false))throw new AssertionError("Valid source restart cannot resume");topUp(kly);recoverStage=1;return;}
        if(!reactor.isActive()||reactor.getEnergyStored()!=3_550_000||reactor.getProcessTanks()[0].getFill()!=3000||reactor.getProcessTanks()[1].getFill()!=3000||reactor.getInventory().getStackInSlot(2).getCount()!=2||!reactor.getInventory().getStackInSlot(2).is(ModItems.PELLET_CHARGED.get())||Math.abs(reactor.getProgress())>1e-9||Math.abs(reactor.getBonus())>1e-9||chargedEnergy-kly.getEnergyStored()!=25000000||chargedAir-kly.getAirTank().getFill()!=250000)throw new AssertionError("Final actually-paid fusion tick failed exact100tick coproduct+collector/25MHE/250kAIR bill");
        reactor.setRecoveryPaused(true);kly.setRecoveryPaused(true);verified=true;MainRegistry.LOGGER.info("HBM_FUSION_RESTART_PASS source925Cells=true source184CellKly=true actualColdStartup=true actual99WorldEpochs=true paidProgressAndBonus=true twoJvms=true serializedPulsesNotReusable=true lastTickPaid250kKyAnd2MStartupFE=true exactTwoChargedPellets=true finite25MHEAnd250kAirConsumed=true exactColdWarmMass=true noReplay=true");
    }
    static boolean isVerified(){return verified;}
}
