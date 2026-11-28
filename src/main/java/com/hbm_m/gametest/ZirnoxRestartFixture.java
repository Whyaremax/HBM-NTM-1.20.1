package com.hbm_m.gametest;

import com.hbm_m.api.fluids.FluidNetProvider;
import com.hbm_m.api.network.UniNodespace;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.FluidDuctBlock;
import com.hbm_m.blockentity.machines.BarrelSteelBlockEntity;
import com.hbm_m.blockentity.machines.FluidDuctBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachineZirnoxBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import dev.architectury.event.events.common.LifecycleEvent;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;

/** Natural earned steam/FE and finite paid rods across two JVMs, never injected process heat. */
final class ZirnoxRestartFixture {
    private static final BlockPos CORE = new BlockPos(-6736, 200, 8), TURBINE = CORE.offset(5,1,0),
            BARREL = CORE.offset(8,1,0), MARKER = CORE.north(4);
    private static final Set<Long> ownedTickets = new HashSet<>();
    private static boolean initialized, isolated, prepared, recovered, verified, stopHook, nativeProviderSeen;
    private static int prepareCalls, resumedEpochs;
    private static long startedAt, seenEpoch = Long.MIN_VALUE, frozenFuel, frozenEnergy, frozenWater;

    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
    private static MachineZirnoxBlockEntity reactor(ServerLevel level) {
        require(level.getBlockEntity(CORE) instanceof MachineZirnoxBlockEntity, "Disk ZIRNOX controller missing");
        var be = (MachineZirnoxBlockEntity) level.getBlockEntity(CORE);
        require(be.isFacilityReady() && be.isProcessingStateValid(), "Disk ZIRNOX lost its actual 83-cell vessel or valid fluids");
        return be;
    }
    private static MachineSteamTurbineBlockEntity turbine(ServerLevel level) {
        require(level.getBlockEntity(TURBINE) instanceof MachineSteamTurbineBlockEntity, "Disk ZIRNOX turbine missing");
        return (MachineSteamTurbineBlockEntity) level.getBlockEntity(TURBINE);
    }
    private static BarrelSteelBlockEntity barrel(ServerLevel level) {
        require(level.getBlockEntity(BARREL) instanceof BarrelSteelBlockEntity, "Disk ZIRNOX output barrel missing");
        return (BarrelSteelBlockEntity) level.getBlockEntity(BARREL);
    }
    private static CompoundTag marker(ServerLevel level) {
        var be = level.getBlockEntity(MARKER); require(be != null, "ZIRNOX disk checkpoint marker missing"); return be.getPersistentData();
    }
    private static void hold(ServerLevel level) {
        // The exact83-cell body and short output route span only these two chunks.
        for (int x : new int[]{CORE.getX()-2, CORE.getX()+8}) {
            var chunk = new ChunkPos(new BlockPos(x, CORE.getY(), CORE.getZ())); long id = chunk.toLong();
            if (!level.getForcedChunks().contains(id)) { level.setChunkForced(chunk.x, chunk.z, true); ownedTickets.add(id); }
            level.getChunkAt(new BlockPos(chunk.x << 4, CORE.getY(), chunk.z << 4));
        }
        require(ownedTickets.size() <= 2, "ZIRNOX QA exceeded two exact footprint chunks");
        if (!stopHook) { stopHook = true; LifecycleEvent.SERVER_STOPPING.register(server -> { if (server == level.getServer()) release(level); }); }
    }
    private static void release(ServerLevel level) {
        for (long id : ownedTickets) { var chunk = new ChunkPos(id); level.setChunkForced(chunk.x,chunk.z,false); }
        if (!ownedTickets.isEmpty()) MainRegistry.LOGGER.info("HBM_ZIRNOX_QA_TICKETS_RELEASED owned={} priorForcedStatePreserved=true", ownedTickets.size());
        ownedTickets.clear();
    }
    private static void duct(ServerLevel level, BlockPos at, Fluid fluid) {
        level.setBlockAndUpdate(at, ModBlocks.FLUID_DUCT.get().defaultBlockState());
        ((FluidDuctBlockEntity) level.getBlockEntity(at)).setFluidType(fluid);
        level.setBlockAndUpdate(at, ((FluidDuctBlock) ModBlocks.FLUID_DUCT.get()).getConnectionState(level,at));
    }
    private static void steamDucts(ServerLevel level) {
        duct(level, CORE.offset(3,1,0), ModFluids.SUPERHOTSTEAM.getSource());
        duct(level, CORE.offset(4,1,0), ModFluids.SUPERHOTSTEAM.getSource());
    }
    private static void ledger(ServerLevel level) {
        var r = reactor(level); var t = turbine(level); var b = barrel(level);
        long hot = (long) t.getTanks()[1].getFill() + b.getFluidTank().getFill();
        long mass = 10L*(r.waterTank.getFill()+r.steamTank.getFill()+t.getTanks()[0].getFill()) + hot;
        require(mass == 640_000 && hot%10 == 0 && r.co2Tank.getFill() == 15_000,
                "Two-JVM ZIRNOX exact finite water/steam/CO2 invoice changed: mass="+mass);
        require(t.getEnergyStored() == hot/10*18, "Two-JVM ZIRNOX turbine FE differs from actual paid first cooling stage");
        require(ZirnoxPowerGameTests.fuelLife(r)%92 == 0, "Two-JVM ZIRNOX whole fuel pulse invoice changed");
    }
    static boolean prepareUntilReady(ServerLevel level) {
        if (prepared) return true;
        try {
            if (!initialized) {
                initialized = true; hold(level);
                var be = ZirnoxPowerGameTests.place(level,CORE);
                level.setBlockAndUpdate(MARKER,Blocks.BARREL.defaultBlockState());
                level.setBlockAndUpdate(TURBINE,Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(TURBINE,ModBlocks.STEAM_TURBINE.get().defaultBlockState());
                require(turbine(level).configureInput(ModFluids.SUPERHOTSTEAM.getSource()), "Restart turbine rejected actual ZIRNOX stage");
                level.setBlockAndUpdate(BARREL,Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(BARREL,ModBlocks.BARREL_STEEL.get().defaultBlockState());
                barrel(level).getFluidTank().setTankType(ModFluids.HOTSTEAM.getSource());
                while (barrel(level).getMode()!=2) barrel(level).handleModeButton();
                steamDucts(level);
                duct(level,CORE.offset(6,1,0),ModFluids.HOTSTEAM.getSource());
                duct(level,CORE.offset(7,1,0),ModFluids.HOTSTEAM.getSource());
                ZirnoxPowerGameTests.fuel(be); startedAt = level.getGameTime(); return false;
            }
            require(++prepareCalls < 1200, "Natural ZIRNOX cold start/isolation did not settle for a bounded disk checkpoint");
            ledger(level); var r = reactor(level);
            var node = UniNodespace.getNode(level,CORE.offset(3,1,0),FluidNetProvider.forFluid(ModFluids.SUPERHOTSTEAM.getSource()));
            nativeProviderSeen |= node!=null && node.net!=null && node.net.isProvider(r);
            if (!isolated && level.getGameTime()-startedAt>=65) {
                require(nativeProviderSeen && turbine(level).getEnergyStored()>0 && barrel(level).getFluidTank().getFill()>0
                        && ZirnoxPowerGameTests.fuelLife(r)>=30L*92 && r.heat>10_256,
                        "Natural restart source failed to earn actual steam and FE through its real remote F port");
                r.handleButtonPress(0); frozenFuel = ZirnoxPowerGameTests.fuelLife(r);
                // Physically isolate the pipe, retaining only naturally earned
                // residual steam for the second JVM; never inject a blocker fluid.
                level.setBlockAndUpdate(CORE.offset(3,1,0),Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(CORE.offset(4,1,0),Blocks.AIR.defaultBlockState());
                isolated = true;
            }
            if (!isolated) return false;
            require(!r.isOn && ZirnoxPowerGameTests.fuelLife(r)==frozenFuel, "Off ZIRNOX consumed queued finite fuel before checkpoint");
            if (r.heat!=0 || !turbine(level).getTanks()[0].isEmpty()) return false;
            require(r.steamTank.getFill()>0 && turbine(level).getEnergyStored()>0, "Cold-isolated checkpoint lost its actually earned steam/power");
            prepared = true; return true;
        } catch (RuntimeException | Error failure) { release(level); throw failure; }
    }
    static void freezeCheckpoint(ServerLevel level) {
        try {
            ledger(level); var r = reactor(level);
            require(prepared && r.heat==0 && !r.isOn && r.steamTank.getFill()>0 && ZirnoxPowerGameTests.fuelLife(r)==frozenFuel,
                    "Naturally earned isolated ZIRNOX checkpoint changed before freeze");
            var tag = marker(level); tag.putInt("zirnoxVersion",1);
            tag.put("zirnox",r.saveWithoutMetadata()); tag.put("turbine",turbine(level).saveWithoutMetadata());
            tag.put("barrel",barrel(level).saveWithoutMetadata()); tag.putLong("fuelLife",frozenFuel);
            tag.putLong("energy",turbine(level).getEnergyStored()); tag.putInt("water",r.waterTank.getFill());
            tag.putInt("earnedSteamHeld",r.steamTank.getFill()); tag.putBoolean("nativePhysicalPortSeen",nativeProviderSeen);
            r.setChanged(); turbine(level).setChanged(); barrel(level).setChanged(); level.getBlockEntity(MARKER).setChanged();
            release(level);
        } catch (RuntimeException | Error failure) { release(level); throw failure; }
    }
    static void recover(ServerLevel level) {
        try {
            hold(level); var tag = marker(level); var r = reactor(level);
            require(tag.getInt("zirnoxVersion")==1 && tag.getBoolean("nativePhysicalPortSeen")
                    && tag.getCompound("zirnox").equals(r.saveWithoutMetadata())
                    && tag.getCompound("turbine").equals(turbine(level).saveWithoutMetadata())
                    && tag.getCompound("barrel").equals(barrel(level).saveWithoutMetadata()),
                    "Two-JVM reload changed exact paid ZIRNOX rods/water/CO2/steam/heat/epoch/turbine/barrel snapshot");
            ledger(level); frozenFuel=tag.getLong("fuelLife"); frozenEnergy=tag.getLong("energy"); frozenWater=tag.getInt("water");
            require(r.heat==0 && !r.isOn && r.steamTank.getFill()==tag.getInt("earnedSteamHeld") && r.steamTank.getFill()>0,
                    "Isolated disk restart lost earned retained steam or resumed fission before authorization");
            steamDucts(level); r.handleButtonPress(0); seenEpoch=r.getLastProcessEpoch(); recovered=true;
        } catch (RuntimeException | Error failure) { release(level); throw failure; }
    }
    static boolean verifyUntilReady(ServerLevel level) {
        if (verified) return true;
        if (!recovered) return false;
        try {
            ledger(level); var r=reactor(level);
            long epoch=r.getLastProcessEpoch(); if (epoch==seenEpoch) return false; seenEpoch=epoch; resumedEpochs++;
            var before=r.saveWithoutMetadata(); MachineZirnoxBlockEntity.tick(level,CORE,r.getBlockState(),r);
            require(before.equals(r.saveWithoutMetadata()), "Recovered same-epoch invocation repeated paid fuel/steam work");
            if (resumedEpochs<25) return false;
            require(r.heat>10_256 && r.waterTank.getFill()<frozenWater && ZirnoxPowerGameTests.fuelLife(r)==frozenFuel+92L*resumedEpochs
                    && turbine(level).getEnergyStored()>frozenEnergy,
                    "Recovered real source did not cold-start again and resume exactly25 paid natural fuel/steam/FE epochs");
            r.handleButtonPress(0); verified=true; release(level);
            MainRegistry.LOGGER.info("HBM_ZIRNOX_RESTART_PASS twoJvms=true actual83OwnedCells=true finite24NaturalRods=true naturalColdStartNoInjectedHeatSteamFE=true exactSerializedPaidStockAndEpoch=true retainedEarnedSteam=true physicalPipeReconnect=true actual25FreshWorldEpochs=true exact92FuelPulsesPerEpoch=true exact64000Water15000Co2=true turbine18HEPerConvertedMb=true ownedQaTicketsReleased=true");
            return true;
        } catch (RuntimeException | Error failure) { release(level); throw failure; }
    }
    static boolean isVerified() { return verified; }
}
