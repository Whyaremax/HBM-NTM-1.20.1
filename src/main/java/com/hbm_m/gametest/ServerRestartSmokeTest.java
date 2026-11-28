package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.bomb.DataDrivenBombBlockEntity;
import com.hbm_m.api.fluids.FluidNetProvider;
import com.hbm_m.bomb.BombDefinition;
import com.hbm_m.bomb.BombDefinitionManager;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.missile.MissileBaseEntity;
import com.hbm_m.entity.missile.SoyuzEntity;
import com.hbm_m.explosion.service.ExplosionJob;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.handler.NuclearWinterSunlight;
import com.hbm_m.item.ISatChip;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.satellite.OrbitalStrikeService;
import com.hbm_m.satellite.Satellite;
import com.hbm_m.satellite.SatelliteManager;
import com.hbm_m.server.missile.MissileFlightSavedData;
import com.hbm_m.server.soyuz.SoyuzFlightSavedData;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.world.ForgeChunkManager;

/**
 * Opt-in, two-process dedicated-server restart probe.
 *
 * <p>Phase one persists an armed real bomb block entity, unfinished explosion
 * and orbital-strike cursors, an orbited Death Ray, and snapshot-only missile
 * and Soyuz flights, then requests a normal server shutdown. Phase two loads
 * the same world, verifies every object from disk, observes both recovery
 * services advance without duplication, and shuts down normally again.</p>
 */
public final class ServerRestartSmokeTest {
    private static final String PHASE_PROPERTY = "hbm_m.restartSmokePhase";
    private static final String PREPARE = "prepare";
    private static final String VERIFY = "verify";
    // Keep the independently persisted armed bomb outside the unfinished
    // crater fixture. Higher explosion budgets must not make this smoke test
    // destroy the very chunk-ticket subject it is waiting to observe.
    private static final BlockPos BOMB_POSITION = new BlockPos(-64, 120, 0);
    private static final BlockPos JOB_CENTER = new BlockPos(64, 120, 0);
    private static final BlockPos ORBITAL_TARGET = new BlockPos(128, 120, 0);
    private static final BlockPos SOYUZ_POSITION = new BlockPos(320, 160, 0);
    // Keep the snapshot well above even extreme terrain. A recovery fixture at
    // y=160 can deserialize inside a mountain, immediately impact, and vanish
    // before the harness gets a chance to observe the recovered entity.
    private static final BlockPos MISSILE_POSITION = new BlockPos(640, 250, 0);
    private static final int RESTART_JOB_RADIUS = 96;
    private static final int SATELLITE_FREQUENCY = 93_000;
    private static final int SOYUZ_FREQUENCY = 93_001;
    private static final ResourceLocation GADGET_ID =
            ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "gadget");
    private static final ResourceLocation JOB_PAYLOAD =
            ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "restart_smoke_pending");
    private static final AtomicBoolean PHASE_ACTION_COMPLETE = new AtomicBoolean();

    private static String phase;
    private static UUID recoveredJobId;
    private static UUID recoveredMissileId;
    private static UUID recoveredSoyuzId;
    private static UUID recoveredStrikeId;
    private static long recoveredCursor;
    private static int recoveredStrikeTicks;
    private static int verifyTicks;
    private static boolean transportVerified;
    private static long verifiedJobCursor;

    private ServerRestartSmokeTest() {}

    public static void init() {
        phase = System.getProperty(PHASE_PROPERTY, "").trim();
        if (phase.isEmpty()) return;
        if (!PREPARE.equals(phase) && !VERIFY.equals(phase)) {
            throw new IllegalArgumentException("Unknown HBM restart smoke phase: " + phase);
        }
        if (Boolean.getBoolean("hbm_m.dfcRestartOnly")) {
            DarkFusionRestartFixture.init(PREPARE.equals(phase));
            return;
        }
        MainRegistry.LOGGER.info("HBM dedicated restart smoke harness armed for phase={}", phase);
        if (VERIFY.equals(phase)) LifecycleEvent.SERVER_STARTED.register(ServerRestartSmokeTest::recover);
        TickEvent.SERVER_POST.register(ServerRestartSmokeTest::tick);
    }

    private static void tick(MinecraftServer server) {
        if (PHASE_ACTION_COMPLETE.get()) return;
        if (PREPARE.equals(phase)) {
            boolean fusionReady=FusionRestartFixture.prepareUntilReady(server.overworld());
            boolean mhdtReady=MhdtRestartFixture.prepareUntilReady(server.overworld());
            boolean breedingReady=FusionBreederRestartFixture.prepareUntilReady(server.overworld());
            boolean forgeReady=PlasmaForgeRestartFixture.prepareUntilReady(server.overworld());
            boolean icfReady=IcfRestartFixture.prepareUntilReady(server.overworld());
            boolean ashReady=ChimneyAshpitRestartFixture.prepareUntilReady(server.overworld());
            boolean crackerReady=CrackerRestartFixture.prepareUntilReady(server.overworld());
            boolean reformerReady=ReformerRestartFixture.prepareUntilReady(server.overworld());
            boolean cokerReady=CokerRestartFixture.prepareUntilReady(server.overworld());
            boolean pressureOilReady=PressureOilRestartFixture.prepareUntilReady(server.overworld());
            boolean combinationReady=CombinationRestartFixture.prepareUntilReady(server.overworld());
            boolean electricHeaterReady=ElectricHeaterRestartFixture.prepareUntilReady(server.overworld());
            boolean solidHeaterReady=SolidFuelHeaterRestartFixture.prepareUntilReady(server.overworld());
            boolean solidHeaterProfilesReady=SolidFuelHeaterProfileRestartFixture.prepareUntilReady(server.overworld());
            boolean rbmkCoolerReady=RBMKCoolerRestartFixture.prepareUntilReady(server.overworld());
            boolean rbmkHeaterReady=RBMKHeaterRestartFixture.prepareUntilReady(server.overworld());
            boolean zirnoxReady=ZirnoxRestartFixture.prepareUntilReady(server.overworld());
            if (!fusionReady || !mhdtReady || !breedingReady || !forgeReady || !icfReady || !ashReady || !crackerReady || !reformerReady || !cokerReady || !pressureOilReady || !combinationReady || !electricHeaterReady || !solidHeaterReady || !solidHeaterProfilesReady || !rbmkCoolerReady || !rbmkHeaterReady || !zirnoxReady) return;
            prepareAndStop(server);
        } else if (VERIFY.equals(phase)) {
            verifyProgressAndStop(server);
        }
    }

    private static void prepareAndStop(MinecraftServer server) {
        ServerLevel level = server.overworld();
        CrackerRestartFixture.freezeCheckpoint(level);
        ReformerRestartFixture.freezeCheckpoint(level);
        CokerRestartFixture.freezeCheckpoint(level);
        PressureOilRestartFixture.freezeCheckpoint(level);
        CombinationRestartFixture.freezeCheckpoint(level);
        ElectricHeaterRestartFixture.freezeCheckpoint(level);
        SolidFuelHeaterRestartFixture.freezeCheckpoint(level);
        SolidFuelHeaterProfileRestartFixture.freezeCheckpoint(level);
        RBMKCoolerRestartFixture.freezeCheckpoint(level);
        RBMKHeaterRestartFixture.freezeCheckpoint(level);
        ZirnoxRestartFixture.freezeCheckpoint(level);
        RBMKRestartFixture.prepare(level);
        RBMKAutoRestartFixture.prepare(level);
        ResearchReactorRestartFixture.prepare(level);
        ChemicalFactoryRestartFixture.prepare(level);
        PWRRestartFixture.prepare(level);
        PurexRestartFixture.prepare(level);
        FractionTowerRestartFixture.prepare(level);
        SilexFelRestartFixture.prepare(level);
        StorageDrumRestartFixture.prepare(level);
        SteamFacilityRestartFixture.prepare(level);
        SolarLargeRestartFixture.prepare(level);
        WatzRestartFixture.prepare(level);
        RotaryRestartFixture.prepare(level);
        OreSlopperRestartFixture.prepare(level);
        CompressorRestartFixture.prepare(level);
        SoldererRestartFixture.prepare(level);
        PyroOvenRestartFixture.prepare(level);
        SolidifierRestartFixture.prepare(level);
        verifyLateBoundServerClasses(level);
        level.getChunkAt(BOMB_POSITION);
        level.setBlockAndUpdate(BOMB_POSITION, ModBlocks.NUKE_GADGET.get().defaultBlockState());
        if (!(level.getBlockEntity(BOMB_POSITION) instanceof DataDrivenBombBlockEntity bomb)) {
            throw new AssertionError("Restart smoke Gadget block entity was not created");
        }

        BombDefinition definition = BombDefinitionManager.require(GADGET_ID);
        for (int slot = 0; slot < definition.slotCount(); slot++) {
            bomb.setItem(slot, new ItemStack(BuiltInRegistries.ITEM.get(
                    definition.fixedComponents().get(slot).get(0))));
        }
        if (!bomb.isReady() || !bomb.arm() || !bomb.isArmed() || bomb.fuseRemaining() <= 0) {
            throw new AssertionError("Restart smoke Gadget did not enter a persistent armed state");
        }
        if (!bomb.isChunkTicketHeld()) {
            throw new AssertionError("Restart smoke Gadget did not acquire its ticking chunk ticket");
        }
        // The fixture must outlive intentionally slow cold-start chunk recovery;
        // this changes only the disposable smoke world's NBT, not the Gadget
        // definition or its normal five-second gameplay fuse.
        CompoundTag longFuse = bomb.saveWithoutMetadata();
        longFuse.putInt("FuseRemaining", 12_000);
        bomb.load(longFuse);
        bomb.setChanged();

        ExplosionService service = ExplosionService.get(server);
        UUID jobId = service.enqueueScenario(level, JOB_PAYLOAD, JOB_CENTER, RESTART_JOB_RADIUS,
                true, false, false, false, -1,
                false, false, false);
        ExplosionJob job = service.find(jobId)
                .orElseThrow(() -> new AssertionError("Restart smoke explosion job was not queued"));
        if (job.cursor() != 0L || matchingJobs(service).size() != 1) {
            throw new AssertionError("Restart smoke phase one created an invalid or duplicate job");
        }

        MissileBaseEntity missile = ModEntities.MISSILE_GENERIC.get().create(level);
        if (missile == null) throw new AssertionError("Restart smoke missile entity was not created");
        level.getChunkAt(MISSILE_POSITION);
        for (int dy = -1; dy <= 4; dy++) {
            level.setBlock(MISSILE_POSITION.offset(0, dy, 0),
                    net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        }
        missile.initLaunch(
                MISSILE_POSITION.getX() + 0.5D,
                MISSILE_POSITION.getY() + 0.5D,
                MISSILE_POSITION.getZ() + 0.5D,
                MISSILE_POSITION.getX() + 2_000,
                MISSILE_POSITION.getZ());
        MissileFlightSavedData flights = MissileFlightSavedData.get(server);
        if (!flights.beginLaunch(level, missile, new ItemStack(ModItems.MISSILE_GENERIC.get()))
                || !level.addFreshEntity(missile)) {
            throw new AssertionError("Restart smoke missile could not enter active flight");
        }
        flights.snapshot(level, missile);
        MissileFlightSavedData.FlightRecord flight = flights.find(missile.getUUID())
                .orElseThrow(() -> new AssertionError("Restart smoke missile ledger record is missing"));
        if (flight.phase() != MissileFlightSavedData.Phase.ACTIVE || flight.entityData().isEmpty()) {
            throw new AssertionError("Restart smoke missile did not persist an active entity snapshot");
        }
        UUID missileId = missile.getUUID();
        // Simulate the exact failure mode recovery must handle: no live/chunk-saved entity and
        // no Forge region ticket remain, while the durable ACTIVE ledger snapshot does.
        missile.discard();

        SatelliteManager satellites = SatelliteManager.get(server);
        SatelliteManager.OrbitResult orbitResult = satellites.orbit(level, SATELLITE_FREQUENCY,
                ModItems.SAT_LASER.get(), UUID.randomUUID(),
                ORBITAL_TARGET.getX() + 0.5D, 600.0D, ORBITAL_TARGET.getZ() + 0.5D);
        if (orbitResult != SatelliteManager.OrbitResult.SUCCESS) {
            throw new AssertionError("Restart smoke Death Ray could not enter orbit: " + orbitResult);
        }

        ModClothConfig config = ModClothConfig.get();
        boolean oldOrbitalWeapons = config.enableOrbitalWeapons;
        int oldChargeTicks = config.orbitalStrikeChargeTicks;
        int oldDeathRayRadius = config.orbitalDeathRayRadius;
        UUID strikeId;
        try {
            config.enableOrbitalWeapons = true;
            config.orbitalStrikeChargeTicks = 200;
            config.orbitalDeathRayRadius = 160;
            strikeId = OrbitalStrikeService.get(server).queue(
                    level, OrbitalStrikeService.Kind.DEATH_RAY, ORBITAL_TARGET);
        } finally {
            config.enableOrbitalWeapons = oldOrbitalWeapons;
            config.orbitalStrikeChargeTicks = oldChargeTicks;
            config.orbitalDeathRayRadius = oldDeathRayRadius;
        }
        if (strikeId == null) throw new AssertionError("Restart smoke Death Ray warning was not queued");

        SoyuzEntity soyuz = ModEntities.SOYUZ.get().create(level);
        if (soyuz == null) throw new AssertionError("Restart smoke Soyuz entity was not created");
        soyuz.initLaunch(SOYUZ_POSITION.getX() + 0.5D, SOYUZ_POSITION.getY() + 0.5D,
                SOYUZ_POSITION.getZ() + 0.5D, 0);
        ItemStack soyuzPayload = new ItemStack(ModItems.SAT_MAPPER.get());
        ISatChip.setFreqS(soyuzPayload, SOYUZ_FREQUENCY);
        soyuz.setPayload(List.of(soyuzPayload));
        SoyuzFlightSavedData soyuzFlights = SoyuzFlightSavedData.get(server);
        if (!soyuzFlights.beginAscent(level, soyuz) || !level.addFreshEntity(soyuz)) {
            throw new AssertionError("Restart smoke Soyuz could not enter active ascent");
        }
        soyuzFlights.snapshot(level, soyuz.getUUID(), soyuz);
        SoyuzFlightSavedData.FlightRecord soyuzFlight = soyuzFlights.find(soyuz.getUUID())
                .orElseThrow(() -> new AssertionError("Restart smoke Soyuz ledger record is missing"));
        if (soyuzFlight.phase() != SoyuzFlightSavedData.Phase.ASCENT
                || soyuzFlight.entityData().isEmpty()) {
            throw new AssertionError("Restart smoke Soyuz did not persist an ascent snapshot");
        }
        UUID soyuzId = soyuz.getUUID();
        soyuz.discard();

        PHASE_ACTION_COMPLETE.set(true);
        MainRegistry.LOGGER.info(
                "HBM_RESTART_SMOKE_PHASE1_READY bomb={} fuse={} job={} cursor={} radius={} "
                        + "missile={} activeSnapshot=true satelliteFrequency={} orbitalStrike={} "
                        + "soyuz={} soyuzSnapshot=true matchingJobs=1",
                BOMB_POSITION, bomb.fuseRemaining(), job.id(), job.cursor(), job.radius(), missileId,
                SATELLITE_FREQUENCY, strikeId, soyuzId);
        server.halt(false);
    }

    /**
     * Exercise classes reached only by a mob mixin or shutdown callback. A
     * server that merely reaches "Done" would otherwise leave these links
     * untouched until a skeleton ticks or the process is already stopping.
     */
    private static void verifyLateBoundServerClasses(ServerLevel level) {
        var skeleton = EntityType.SKELETON.create(level);
        if (skeleton == null) {
            throw new AssertionError("Release linkage smoke could not create a skeleton");
        }
        NuclearWinterSunlight.suppressesSunBurn(skeleton);
        if (FluidNetProvider.forFluid(Fluids.WATER) == null) {
            throw new AssertionError("Release linkage smoke could not resolve the fluid network provider");
        }
        MainRegistry.LOGGER.info("HBM_RELEASE_LINKAGE_READY");
    }

    private static void recover(MinecraftServer server) {
        RBMKRestartFixture.recover(server.overworld());
        RBMKAutoRestartFixture.recover(server.overworld());
        RBMKCoolerRestartFixture.recover(server.overworld());
        RBMKHeaterRestartFixture.recover(server.overworld());
        ZirnoxRestartFixture.recover(server.overworld());
        ResearchReactorRestartFixture.recover(server.overworld());
        ChemicalFactoryRestartFixture.recover(server.overworld());
        PWRRestartFixture.recover(server.overworld());
        PurexRestartFixture.recover(server.overworld());
        FractionTowerRestartFixture.recover(server.overworld());
        SilexFelRestartFixture.recover(server.overworld());
        StorageDrumRestartFixture.recover(server.overworld());
        SteamFacilityRestartFixture.recover(server.overworld());
        SolarLargeRestartFixture.recover(server.overworld());
        WatzRestartFixture.recover(server.overworld());
        RotaryRestartFixture.recover(server.overworld());
        OreSlopperRestartFixture.recover(server.overworld());
        CompressorRestartFixture.recover(server.overworld());
        CombinationRestartFixture.recover(server.overworld());
        ElectricHeaterRestartFixture.recover(server.overworld());
        SolidFuelHeaterRestartFixture.recover(server.overworld());
        SolidFuelHeaterProfileRestartFixture.recover(server.overworld());
        FusionRestartFixture.recover(server.overworld());
        MhdtRestartFixture.recover(server.overworld());
        FusionBreederRestartFixture.recover(server.overworld());
        PlasmaForgeRestartFixture.recover(server.overworld());
        SoldererRestartFixture.recover(server.overworld());
        PyroOvenRestartFixture.recover(server.overworld());
        IcfRestartFixture.recover(server.overworld());
        ChimneyAshpitRestartFixture.recover(server.overworld());
        SolidifierRestartFixture.recover(server.overworld());
        CrackerRestartFixture.recover(server.overworld());
        ReformerRestartFixture.recover(server.overworld());
        CokerRestartFixture.recover(server.overworld());
        PressureOilRestartFixture.recover(server.overworld());
        ServerLevel level = server.overworld();
        level.getChunkAt(BOMB_POSITION);
        if (!level.getBlockState(BOMB_POSITION).is(ModBlocks.NUKE_GADGET.get())
                || !(level.getBlockEntity(BOMB_POSITION) instanceof DataDrivenBombBlockEntity bomb)
                || !bomb.isReady() || !bomb.isArmed() || bomb.fuseRemaining() <= 0) {
            throw new AssertionError("Armed Gadget did not survive the dedicated-server restart");
        }
        if (!ForgeChunkManager.hasForcedChunks(level)) {
            throw new AssertionError("Forge did not restore the armed Gadget's persistent chunk ticket");
        }

        ExplosionService service = ExplosionService.get(server);
        List<ExplosionJob> jobs = matchingJobs(service);
        if (jobs.size() != 1) {
            throw new AssertionError("Expected exactly one recovered restart job, found " + jobs.size());
        }
        ExplosionJob job = jobs.get(0);
        if (job.isComplete()) throw new AssertionError("Recovered restart job was already complete");
        recoveredJobId = job.id();
        recoveredCursor = job.cursor();

        List<MissileFlightSavedData.FlightRecord> flights = MissileFlightSavedData.get(server).records()
                .values().stream()
                .filter(record -> !record.phase().terminal())
                .filter(record -> record.launchItemId().equals(
                        BuiltInRegistries.ITEM.getKey(ModItems.MISSILE_GENERIC.get())))
                .toList();
        if (flights.size() != 1 || flights.get(0).entityData().isEmpty()) {
            throw new AssertionError("Expected exactly one resumable missile snapshot, found " + flights.size());
        }
        recoveredMissileId = flights.get(0).missileId();

        Satellite satellite = SatelliteManager.get(server).getSatFromFreq(SATELLITE_FREQUENCY);
        if (satellite == null || !satellite.getRegistryId().equals(Satellite.DEATH_RAY)) {
            throw new AssertionError("Orbited Death Ray did not survive the dedicated-server restart");
        }
        List<OrbitalStrikeService.Strike> strikes = OrbitalStrikeService.get(server).strikes().stream()
                .filter(strike -> strike.kind() == OrbitalStrikeService.Kind.DEATH_RAY)
                .filter(strike -> strike.target().equals(ORBITAL_TARGET))
                .toList();
        if (strikes.size() != 1 || strikes.get(0).remainingTicks() <= 0) {
            throw new AssertionError("Expected one resumable Death Ray warning, found " + strikes.size());
        }
        recoveredStrikeId = strikes.get(0).id();
        recoveredStrikeTicks = strikes.get(0).remainingTicks();

        List<SoyuzFlightSavedData.FlightRecord> soyuzFlights = SoyuzFlightSavedData.get(server).records()
                .values().stream()
                .filter(record -> record.phase().active())
                .filter(record -> record.entityTypeId().equals(
                        BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.SOYUZ.get())))
                .toList();
        if (soyuzFlights.size() != 1 || soyuzFlights.get(0).entityData().isEmpty()) {
            throw new AssertionError("Expected exactly one resumable Soyuz snapshot, found "
                    + soyuzFlights.size());
        }
        recoveredSoyuzId = soyuzFlights.get(0).flightId();
        MainRegistry.LOGGER.info(
                "HBM_RESTART_SMOKE_PHASE2_RECOVERED bomb={} fuse={} job={} cursor={} "
                        + "missileSnapshot={} satelliteFrequency={} orbitalStrike={} strikeTicks={} "
                        + "soyuzSnapshot={} matchingJobs=1",
                BOMB_POSITION, bomb.fuseRemaining(), job.id(), job.cursor(), recoveredMissileId,
                SATELLITE_FREQUENCY, recoveredStrikeId, recoveredStrikeTicks, recoveredSoyuzId);
    }

    private static void verifyProgressAndStop(MinecraftServer server) {
        if (recoveredJobId == null || recoveredMissileId == null
                || recoveredStrikeId == null || recoveredSoyuzId == null) return;
        CrackerRestartFixture.verifyUntilReady(server.overworld());
        ReformerRestartFixture.verifyUntilReady(server.overworld());
        CokerRestartFixture.verifyUntilReady(server.overworld());
        PressureOilRestartFixture.verifyUntilReady(server.overworld());
        CombinationRestartFixture.verifyUntilReady(server.overworld());
        ElectricHeaterRestartFixture.verifyUntilReady(server.overworld());
        SolidFuelHeaterRestartFixture.verifyUntilReady(server.overworld());
        SolidFuelHeaterProfileRestartFixture.verifyUntilReady(server.overworld());
        RBMKCoolerRestartFixture.verifyUntilReady(server.overworld());
        RBMKHeaterRestartFixture.verifyUntilReady(server.overworld());
        ZirnoxRestartFixture.verifyUntilReady(server.overworld());
        if (++verifyTicks > 400) {
            throw new AssertionError("Restart transport and paid machine recovery did not finish within 400 ticks");
        }
        if (transportVerified) { finishAfterFacilities(server); return; }
        ExplosionService service = ExplosionService.get(server);
        ExplosionJob job = service.find(recoveredJobId)
                .orElseThrow(() -> new AssertionError("Recovered restart job disappeared before resuming"));
        if (matchingJobs(service).size() != 1) {
            throw new AssertionError("Restart created a duplicate explosion job");
        }
        // Large blasts intentionally prepare immutable coordinate batches on a
        // low-priority worker. On a cold restart the first server tick may only
        // submit that work, so wait for bounded progress instead of treating
        // the worker scheduling delay as a stalled persisted job.
        if (job.cursor() <= recoveredCursor) return;
        List<OrbitalStrikeService.Strike> strikes = OrbitalStrikeService.get(server).strikes().stream()
                .filter(strike -> strike.id().equals(recoveredStrikeId)).toList();
        ExplosionJob orbitalJob = service.find(recoveredStrikeId).orElse(null);
        int orbitalPhases = strikes.size() + (orbitalJob == null ? 0 : 1);
        if (orbitalPhases != 1) {
            throw new AssertionError("Recovered Death Ray has " + orbitalPhases
                    + " active phases instead of exactly one");
        }
        if (!strikes.isEmpty() && strikes.get(0).remainingTicks() >= recoveredStrikeTicks) {
            throw new AssertionError("Recovered Death Ray warning cursor did not advance");
        }
        if (orbitalJob != null && (!orbitalJob.payloadId().equals(
                ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "orbital_death_ray"))
                || orbitalJob.radius() != 160 || orbitalJob.fallout()
                || orbitalJob.radiation() || orbitalJob.emp())) {
            throw new AssertionError("Recovered Death Ray submitted a changed or hazardous explosion job");
        }
        ServerLevel level = server.overworld();
        if (!(level.getBlockEntity(BOMB_POSITION) instanceof DataDrivenBombBlockEntity bomb)
                || !bomb.isArmed() || bomb.fuseRemaining() <= 0 || !bomb.isChunkTicketHeld()) {
            throw new AssertionError("Recovered Gadget or its ticking chunk ticket stopped during resume verification");
        }

        if (!(level.getEntity(recoveredMissileId) instanceof MissileBaseEntity missile)) {
            // Production recovery waits for normal entity-chunk loading before reconstructing.
            return;
        }
        MissileFlightSavedData flights = MissileFlightSavedData.get(server);
        MissileFlightSavedData.FlightRecord flight = flights.find(recoveredMissileId)
                .orElseThrow(() -> new AssertionError("Recovered missile lost its ledger record"));
        if (flight.phase() != MissileFlightSavedData.Phase.ACTIVE) {
            throw new AssertionError("Recovered missile ledger is not ACTIVE: " + flight.phase());
        }
        long duplicateTracks = com.hbm_m.server.missile.MissileTrackBroadcaster
                .getActiveMissiles(level).stream()
                .filter(candidate -> candidate.getUUID().equals(recoveredMissileId))
                .count();
        if (duplicateTracks != 1L) {
            throw new AssertionError("Recovered missile has " + duplicateTracks + " active tracker entries");
        }

        if (!(level.getEntity(recoveredSoyuzId) instanceof SoyuzEntity soyuz)) {
            // Soyuz recovery intentionally uses the same delayed chunk-safe
            // reconstruction path as production restarts.
            return;
        }
        SoyuzFlightSavedData soyuzFlights = SoyuzFlightSavedData.get(server);
        SoyuzFlightSavedData.FlightRecord soyuzFlight = soyuzFlights.find(recoveredSoyuzId)
                .orElseThrow(() -> new AssertionError("Recovered Soyuz lost its ledger record"));
        if (soyuzFlight.phase() != SoyuzFlightSavedData.Phase.ASCENT) {
            throw new AssertionError("Recovered Soyuz ledger is not ASCENT: " + soyuzFlight.phase());
        }
        long duplicateSoyuz = level.getEntitiesOfClass(SoyuzEntity.class,
                        new net.minecraft.world.phys.AABB(SOYUZ_POSITION).inflate(32.0D)).stream()
                .filter(candidate -> candidate.getUUID().equals(recoveredSoyuzId)).count();
        if (duplicateSoyuz != 1L) {
            throw new AssertionError("Recovered Soyuz has " + duplicateSoyuz + " live entity copies");
        }

        // Observe actual resumed transport once, then clean up its disposable jobs.
        // A longer independent machine test must not require a flying rocket to
        // remain beside its launch position or an orbital warning to stay pending.
        verifiedJobCursor=job.cursor();
        service.cancel(recoveredJobId);
        flights.abort(level, recoveredMissileId);
        missile.discard();
        OrbitalStrikeService.get(server).cancel(server, recoveredStrikeId);
        service.cancel(recoveredStrikeId);
        SatelliteManager.get(server).remove(SATELLITE_FREQUENCY);
        SoyuzFlightSavedData.get(server).abort(level, recoveredSoyuzId);
        soyuz.discard();
        transportVerified=true;
        MainRegistry.LOGGER.info("HBM_RESTART_TRANSPORT_VERIFIED missileRecovered=true soyuzRecovered=true orbitalResumed=true explosionCursorAdvanced=true duplicates=false scopedJobsCleaned=true");
        finishAfterFacilities(server);
    }

    private static void finishAfterFacilities(MinecraftServer server) {
        if (!SolarLargeRestartFixture.isVerified() || !WatzRestartFixture.isVerified() || !FusionRestartFixture.isVerified() || !MhdtRestartFixture.isVerified() || !FusionBreederRestartFixture.isVerified() || !PlasmaForgeRestartFixture.isVerified() || !SoldererRestartFixture.isVerified() || !IcfRestartFixture.isVerified() || !ChimneyAshpitRestartFixture.isVerified() || !CrackerRestartFixture.isVerified() || !ReformerRestartFixture.isVerified() || !CokerRestartFixture.isVerified() || !PressureOilRestartFixture.isVerified() || !CombinationRestartFixture.isVerified() || !ElectricHeaterRestartFixture.isVerified() || !SolidFuelHeaterRestartFixture.isVerified() || !SolidFuelHeaterProfileRestartFixture.isVerified() || !RBMKCoolerRestartFixture.isVerified() || !RBMKHeaterRestartFixture.isVerified() || !ZirnoxRestartFixture.isVerified()) return;
        if (!(server.overworld().getBlockEntity(BOMB_POSITION) instanceof DataDrivenBombBlockEntity bomb)
                || !bomb.isArmed() || bomb.fuseRemaining() <= 0 || !bomb.isChunkTicketHeld())
            throw new AssertionError("Persisted Gadget lost its active fuse or chunk ticket during paid machine verification");
        PHASE_ACTION_COMPLETE.set(true);
        MainRegistry.LOGGER.info(
                "HBM_RESTART_SMOKE_PASS bombArmed=true chunkTicket=true fuse={} job={} cursorBefore={} cursorAfter={} "
                        + "missile={} missileRecovered=true duplicateMissiles=false duplicateJobs=false "
                        + "satelliteRecovered=true orbitalStrikeResumed=true soyuz={} soyuzRecovered=true "
                        + "duplicateSoyuz=false normalShutdown=true",
                bomb.fuseRemaining(), recoveredJobId, recoveredCursor, verifiedJobCursor, recoveredMissileId,
                recoveredSoyuzId);
        server.halt(false);
    }

    private static List<ExplosionJob> matchingJobs(ExplosionService service) {
        return service.jobs().stream().filter(job -> JOB_PAYLOAD.equals(job.payloadId())).toList();
    }
}
