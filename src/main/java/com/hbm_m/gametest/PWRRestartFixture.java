package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.MachineIndustrialBoilerBlockEntity;
import com.hbm_m.blockentity.machines.pwr.PWRControllerBlockEntity;
import com.hbm_m.blockentity.machines.pwr.PWRPartBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.industrial.PWRFuelDefinition;
import com.hbm_m.item.industrial.PWRFuelItem;
import com.hbm_m.item.industrial.PWRFuels;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluids;

/** Actual vessel, owned ports and primary/secondary thermal state across two JVMs. */
final class PWRRestartFixture {
    private static final BlockPos CORE = new BlockPos(-504, 200, 8), HEATER = CORE.offset(6, -2, 2);
    private static final BlockPos PENDING_CORE = new BlockPos(-552, 200, 8), ABSENT_CHUNK = new BlockPos(24_000_000, 0, -24_000_000);
    private static final String PENDING_ID = "hbm_m:restart_pending_pwr";
    static void prepare(ServerLevel level) {
        level.getChunkAt(CORE);
        PWRGameTests.resetFixturePending(level, CORE);
        var be = PWRGameTests.buildVessel(level, CORE, Direction.NORTH);
        if (!be.assemble()) throw new AssertionError("PWR restart fixture failed assembly: " + be.getAssemblyError());
        be.inventory.setItem(0, PWRFuels.stack(PWRFuelDefinition.HEU235, PWRFuelItem.State.FRESH, 2));
        be.setRodTarget(37);
        for (int tick = 0; tick < 3; tick++) PWRControllerBlockEntity.tick(level, CORE, be.getBlockState(), be);
        if (be.amountLoaded != 2 || be.getLoadedFuel() != PWRFuelDefinition.HEU235) throw new AssertionError("PWR restart fixture did not install real fuel");
        be.rodLevel = 42; be.coreHeat = 456_789; be.hullHeat = 123_456; be.flux = 987.25; be.progress = 12345.25;
        be.getTanks()[0].fillMb(ModFluids.COOLANT.getSource(), 64_000);
        be.getTanks()[1].fillMb(ModFluids.COOLANT_HOT.getSource(), 1234); be.setChanged();
        level.setBlockAndUpdate(HEATER, ModBlocks.HEATEX.get().defaultBlockState());
        var heater = (HeatExBlockEntity) level.getBlockEntity(HEATER);
        heater.getTanks()[0].fillMb(ModFluids.COOLANT_HOT.getSource(), 1000);
        HeatExBlockEntity.tick(level, HEATER, heater.getBlockState(), heater);
        if (heater.extractHeat(12_345, false) != 12_345 || !heater.configure(23_456, 7)) throw new AssertionError("PWR thermal fixture failed setup");
        heater.setChanged();
        level.setBlockAndUpdate(HEATER.above(), ModBlocks.INDUSTRIAL_BOILER.get().defaultBlockState());
        var boiler = (MachineIndustrialBoilerBlockEntity) level.getBlockEntity(HEATER.above());
        boiler.getWaterTank().fillMb(Fluids.WATER, 5000); boiler.setEnergyStored(123_456); boiler.setChanged();
        preparePending(level, be);
    }
    static void recover(ServerLevel level) {
        level.getChunkAt(CORE);
        if (!(level.getBlockEntity(CORE) instanceof PWRControllerBlockEntity be)
                || !be.assembled || be.amountLoaded != 2 || be.getLoadedFuel() != PWRFuelDefinition.HEU235
                || be.rodLevel != 42 || be.rodTarget != 37 || be.coreHeat != 456_789 || be.hullHeat != 123_456
                || be.flux != 987.25 || be.progress != 12345.25 || be.getTanks()[0].getFill() != 64_000 || be.getTanks()[1].getFill() != 1234)
            throw new AssertionError("PWR operating state did not survive actual disk restart");
        BlockPos portPos = PWRGameTests.offset(CORE, Direction.NORTH, 0, 0, 4);
        if (!(level.getBlockEntity(portPos) instanceof PWRPartBlockEntity port) || !CORE.equals(port.getControllerPos()))
            throw new AssertionError("PWR port ownership was lost across restart");
        for (int tick = 0; tick < 4; tick++) PWRControllerBlockEntity.tick(level, CORE, be.getBlockState(), be);
        if (!be.isOperational() || port.getController() != be || be.progress <= 12345.25 || be.rodLevel >= 42
                || be.getTanks()[0].getFill() >= 64_000 || be.getTanks()[1].getFill() <= 1234)
            throw new AssertionError("PWR failed topology validation or did not resume control, fission and coolant heating");
        if (!(level.getBlockEntity(HEATER) instanceof HeatExBlockEntity heater)
                || heater.getHeatStored() != 287_655 || heater.getTanks()[1].getFill() != 1000
                || heater.getAmountToCool() != 23_456 || heater.getTickDelay() != 7)
            throw new AssertionError("Heat exchanger lost thermal/fluid/configuration state across restart");
        if (!(level.getBlockEntity(HEATER.above()) instanceof MachineIndustrialBoilerBlockEntity boiler)
                || boiler.getEnergyStored() != 123_456 || boiler.getWaterAmount() != 5000)
            throw new AssertionError("Secondary boiler lost its real inventory state across restart");
        long before = heater.getHeatStored();
        MachineIndustrialBoilerBlockEntity.tick(level, boiler.getBlockPos(), boiler.getBlockState(), boiler);
        if (boiler.getSteamAmount() <= 0 || heater.getHeatStored() >= before || boiler.getEnergyStored() != 123_456)
            throw new AssertionError("Restarted secondary loop did not consume actual exchanger heat before fallback FE");
        recoverPending(level, be);
        be.scram();
        MainRegistry.LOGGER.info("HBM_PWR_RESTART_PASS vessel=true fuel=true burnup=true heat=true coolant=true ownership=true controls=true exchanger=true boiler=true pendingDisk=true removedPanel=true resumed=true");
    }
    private static void preparePending(ServerLevel level, PWRControllerBlockEntity marker) {
        level.getChunkAt(PENDING_CORE);
        PWRGameTests.resetFixturePending(level, PENDING_CORE);
        var reactor = PWRGameTests.buildVessel(level, PENDING_CORE, Direction.NORTH);
        if (!reactor.assemble()) throw new AssertionError("Pending PWR disk fixture cannot assemble");
        reactor.inventory.setItem(0, PWRFuels.stack(PWRFuelDefinition.HEU235, PWRFuelItem.State.FRESH, 2));
        for (int tick = 0; tick < 2; tick++) PWRControllerBlockEntity.tick(level, PENDING_CORE, reactor.getBlockState(), reactor);
        // Controlled cache-boundary fixture: the mod must not load this missing
        // chunk. The second JVM's test harness explicitly loads it later.
        if (level.hasChunkAt(ABSENT_CHUNK)) throw new AssertionError("Pending fixture's far chunk is unexpectedly loaded");
        try {
            var chunks = PWRControllerBlockEntity.class.getDeclaredField("chunkChecks"); chunks.setAccessible(true);
            chunks.set(reactor, java.util.List.of(PENDING_CORE, ABSENT_CHUNK));
        } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
        reactor.coreHeat = reactor.coreHeatCapacity + 1;
        PWRControllerBlockEntity.tick(level, PENDING_CORE, reactor.getBlockState(), reactor);
        var id = reactor.getMeltdownJob();
        var data = com.hbm_m.blockentity.machines.pwr.PWRMeltdownSavedData.get(level);
        if (id == null || !data.isPending(id) || level.hasChunkAt(ABSENT_CHUNK)) throw new AssertionError("Pending reaction was lost or forced its chunk");
        marker.getPersistentData().putUUID(PENDING_ID, id); marker.setChanged();
        level.setBlockAndUpdate(PENDING_CORE, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        if (!data.isPending(id)) throw new AssertionError("Removing a PWR panel erased the irreversible reaction");
    }
    private static void recoverPending(ServerLevel level, PWRControllerBlockEntity marker) {
        if (!marker.getPersistentData().hasUUID(PENDING_ID)) throw new AssertionError("Pending reaction restart marker missing");
        var id = marker.getPersistentData().getUUID(PENDING_ID);
        var data = com.hbm_m.blockentity.machines.pwr.PWRMeltdownSavedData.getIfPresent(level);
        if (data == null || !data.isPending(id) || data.getPending(id).orElseThrow().rods().size() != 2 || level.hasChunkAt(ABSENT_CHUNK))
            throw new AssertionError("Independent pending PWR SavedData did not survive disk restart without loading its missing chunk");
        var reaction = data.getPending(id).orElseThrow();
        var expectedRods = java.util.Set.of(PWRGameTests.offset(PENDING_CORE, Direction.NORTH, -1, 0, 2),
                PWRGameTests.offset(PENDING_CORE, Direction.NORTH, 1, 0, 2));
        var missingChunkOrigin = new BlockPos((ABSENT_CHUNK.getX() >> 4) << 4, 0, (ABSENT_CHUNK.getZ() >> 4) << 4);
        if (!reaction.controller().equals(PENDING_CORE) || !java.util.Set.copyOf(reaction.rods()).equals(expectedRods)
                || !reaction.requiredChunks().contains(missingChunkOrigin))
            throw new AssertionError("Pending PWR disk state lost exact product geometry or its absent-chunk dependency");
        // Load only the known vessel chunk first. Confirm the removed panel is
        // absent on disk and the restored queue STILL refuses to run while its
        // separately persisted missing-chunk dependency is unavailable.
        level.getChunkAt(PENDING_CORE);
        if (!level.getBlockState(PENDING_CORE).isAir() || level.getBlockEntity(PENDING_CORE) != null)
            throw new AssertionError("Removed pending PWR control panel reappeared after disk restart");
        var explosions = com.hbm_m.explosion.service.ExplosionService.get(level.getServer());
        data.tryFinishNow(level, id);
        if (!data.isPending(id) || data.isFinished(id) || explosions.find(id).isPresent() || level.hasChunkAt(ABSENT_CHUNK)
                || reaction.rods().stream().anyMatch(pos -> !level.getBlockState(pos).is(ModBlocks.PWR_FUEL.get())))
            throw new AssertionError("Restored pending PWR ignored or force-loaded its persisted absent-chunk dependency");
        // This explicit fixture-induced load represents a player returning;
        // neither the controller nor the pending service is allowed to do it.
        level.getChunkAt(ABSENT_CHUNK);
        data.tryFinishNow(level, id);
        if (!data.isFinished(id) || data.isCancelled(id) || data.isPending(id) || !level.getBlockState(PENDING_CORE).is(ModBlocks.CORIUM_BLOCK.get())
                || reaction.rods().stream().anyMatch(pos -> !level.getBlockState(pos).is(ModBlocks.CORIUM_BLOCK.get()))
                || explosions.jobs().stream().filter(job -> job.id().equals(id)).count() != 1)
            throw new AssertionError("Restarted panel-independent PWR reaction did not commit exactly once");
        explosions.cancel(id);
        data.tryFinishNow(level, id);
        if (explosions.jobs().stream().anyMatch(job -> job.id().equals(id)))
            throw new AssertionError("Completed pending PWR reaction replayed after its job was removed");
    }
}
