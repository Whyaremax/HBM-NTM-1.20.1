package com.hbm_m.explosion.service;

import com.hbm_m.advancement.Milestones;
import com.hbm_m.bomb.BombDefinition;
import com.hbm_m.bomb.BombEffectProfile;
import com.hbm_m.block.bomb.BlockTaint;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.effect.EntityCloudFleija;
import com.hbm_m.entity.effect.EntityFalloutRain;
import com.hbm_m.explosion.ExplosionNukeGeneric;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.particle.helper.NukeTorexCreator;
import com.hbm_m.radiation.ChunkRadiationManager;
import com.hbm_m.util.WorldUtil;
import com.hbm_m.util.explosions.nuclear.NuclearExplosionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Single server-authoritative, tick-budgeted explosion queue used by HBM
 * payloads. Cursors live in overworld SavedData and therefore survive a normal
 * dedicated-server stop/start without relying on an entity or loaded client.
 */
public final class ExplosionService extends SavedData {
    public static final int DARK_FUSION_CLOUD = 2;
    public static final int DATA_VERSION = 2;
    private static final String DATA_NAME = "hbm_modernized_explosion_jobs";
    private static final int TIME_CHECK_INTERVAL = 128;
    private static final int ASYNC_PLANNING_MIN_RADIUS = 16;

    private final Map<UUID, ExplosionJob> jobs = new LinkedHashMap<>();
    /** Completed nuclear surface zones retain their nuclear-winter sunlight rule. */
    private final Map<UUID, NuclearAtmosphereZone> nuclearAtmospheres = new LinkedHashMap<>();
    /** Runtime-only immutable planning state; persisted progress remains on each job. */
    private final Map<UUID, PlanningState> planning = new LinkedHashMap<>();
    private final Set<UUID> synchronousFallback = new HashSet<>();
    /** Runtime round-robin start prevents one large crater starving later jobs. */
    private int nextJobStartIndex;

    private static final class PlanningState {
        CompletableFuture<ExplosionPositionPlanner.Batch> future;
        ExplosionPositionPlanner.Batch batch;
        int index;
    }

    private record NuclearAtmosphereZone(UUID sourceJobId,
                                         ResourceLocation dimensionId,
                                         BlockPos center,
                                         int radius) {
        private NuclearAtmosphereZone {
            center = center.immutable();
            radius = Math.max(1, radius);
        }

        static NuclearAtmosphereZone load(CompoundTag tag) {
            ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("dimension"));
            if (dimension == null) {
                throw new IllegalArgumentException("Nuclear atmosphere zone has an invalid dimension");
            }
            return new NuclearAtmosphereZone(tag.getUUID("sourceJob"), dimension,
                    BlockPos.of(tag.getLong("center")), tag.getInt("radius"));
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("sourceJob", sourceJobId);
            tag.putString("dimension", dimensionId.toString());
            tag.putLong("center", center.asLong());
            tag.putInt("radius", radius);
            return tag;
        }

        boolean contains(ResourceLocation dimension, BlockPos pos) {
            if (!dimensionId.equals(dimension)) return false;
            long dx = (long) pos.getX() - center.getX();
            long dz = (long) pos.getZ() - center.getZ();
            return dx * dx + dz * dz <= (long) radius * radius;
        }
    }

    public static ExplosionService get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                ExplosionService::load,
                ExplosionService::new,
                DATA_NAME);
    }

    /** Small attributed bursts use vanilla's Forge-aware impact path, never the large-crater cursor. */
    public static void detonateCompactConventional(ServerLevel level, net.minecraft.world.entity.projectile.Projectile source,
                                                   net.minecraft.world.phys.Vec3 center, float requestedRadius, boolean fire) {
        float radius = Math.min(requestedRadius, Math.min(5, ModClothConfig.get().maxWeaponRadius));
        if (!(radius > 0) || !level.isAreaLoaded(BlockPos.containing(center), (int) Math.ceil(radius * 2) + 1)) return;
        level.explode(source, center.x, center.y, center.z, radius, fire, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
    }

    public static ExplosionService load(CompoundTag tag) {
        ExplosionService service = new ExplosionService();
        int dataVersion = tag.contains("dataVersion") ? tag.getInt("dataVersion") : 1;
        if (dataVersion < 1 || dataVersion > DATA_VERSION) {
            throw new IllegalArgumentException("Unsupported explosion service version " + dataVersion);
        }
        ListTag list = tag.getList("jobs", CompoundTag.TAG_COMPOUND);
        for (int index = 0; index < list.size(); index++) {
            ExplosionJob job = ExplosionJob.load(list.getCompound(index));
            service.jobs.put(job.id(), job);
        }
        if (dataVersion >= 2) {
            ListTag atmospheres = tag.getList("nuclearAtmospheres", CompoundTag.TAG_COMPOUND);
            for (int index = 0; index < atmospheres.size(); index++) {
                NuclearAtmosphereZone zone = NuclearAtmosphereZone.load(atmospheres.getCompound(index));
                service.nuclearAtmospheres.put(zone.sourceJobId(), zone);
            }
        }
        return service;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("dataVersion", DATA_VERSION);
        ListTag list = new ListTag();
        for (ExplosionJob job : jobs.values()) list.add(job.save());
        tag.put("jobs", list);
        ListTag atmospheres = new ListTag();
        for (NuclearAtmosphereZone zone : nuclearAtmospheres.values()) atmospheres.add(zone.save());
        tag.put("nuclearAtmospheres", atmospheres);
        return tag;
    }

    public UUID enqueue(ServerLevel level,
                        ResourceLocation payloadId,
                        BlockPos center,
                        int requestedRadius,
                        boolean fallout,
                        boolean radiation,
                        boolean emp,
                        int mushroomType) {
        return enqueue(level, payloadId, center, requestedRadius, fallout, radiation, emp, mushroomType, true);
    }

    public UUID enqueue(ServerLevel level,
                        ResourceLocation payloadId,
                        BlockPos center,
                        int requestedRadius,
                        boolean fallout,
                        boolean radiation,
                        boolean emp,
                        int mushroomType,
                        boolean announce) {
        ModClothConfig config = ModClothConfig.get();
        int radius = Math.max(1, Math.min(requestedRadius, config.maxWeaponRadius));
        UUID id = UUID.randomUUID();
        ExplosionJob job = new ExplosionJob(id, payloadId, level.dimension().location(), center, radius,
                fallout && config.enableNuclearFallout,
                radiation && config.enableNuclearRadiation,
                emp && config.enableNuclearEmp,
                mushroomType, true, announce, BombEffectProfile.STANDARD,
                inferredNuclearAtmosphere(payloadId, fallout, radiation, BombEffectProfile.STANDARD),
                inferredBedrockRadius(payloadId, radius, BombEffectProfile.STANDARD, radiation, emp));
        job.enableLayers();
        jobs.put(id, job);
        setDirty();
        if (announce) announce(level, job, true, true, true);
        MainRegistry.LOGGER.info("Queued explosion job {} payload={} dimension={} center={} radius={}",
                id, payloadId, job.dimensionId(), center, radius);
        return id;
    }

    public UUID enqueue(ServerLevel level,
                        BombDefinition definition,
                        BlockPos center,
                        BombDefinition.Evaluation evaluation) {
        return enqueue(level, definition, center, evaluation, null);
    }

    public UUID enqueue(ServerLevel level, BombDefinition definition, BlockPos center,
                        BombDefinition.Evaluation evaluation, @org.jetbrains.annotations.Nullable UUID operator) {
        ModClothConfig config = ModClothConfig.get();
        int clamped = Math.max(1, Math.min(evaluation.radius(), config.maxWeaponRadius));
        UUID id = UUID.randomUUID();
        ExplosionJob job = new ExplosionJob(id, definition.id(), level.dimension().location(), center, clamped,
                evaluation.fallout() && config.enableNuclearFallout,
                evaluation.radiation() && config.enableNuclearRadiation,
                evaluation.emp() && config.enableNuclearEmp,
                evaluation.mushroomType(), true, evaluation.entityDamage(), evaluation.profile(),
                definitionNuclearAtmosphere(evaluation),
                definitionBedrockRadius(definition, evaluation, clamped));
        job.setOperator(operator);
        job.enableLayers();
        jobs.put(id, job);
        setDirty();
        announce(level, job, true, true, evaluation.entityDamage());
        MainRegistry.LOGGER.info("Queued explosion job {} payload={} dimension={} center={} radius={}",
                id, definition.id(), job.dimensionId(), center, clamped);
        return id;
    }

    /** Entry point shared by commands, missiles and legacy API shims. */
    public UUID enqueueScenario(ServerLevel level,
                                ResourceLocation payloadId,
                                BlockPos center,
                                int requestedRadius,
                                boolean destroyTerrain,
                                boolean fallout,
                                boolean radiation,
                                boolean emp,
                                int mushroomType,
                                boolean sound,
                                boolean particles,
                                boolean damage) {
        return enqueueScenario(level, payloadId, center, requestedRadius, destroyTerrain,
                fallout, radiation, emp, mushroomType, sound, particles, damage,
                BombEffectProfile.STANDARD);
    }

    /**
     * Profile-aware scenario entry point for missiles, reactor failures and
     * other callers that share a canonical bomb effect without placing a bomb
     * block. Older callers retain the standard profile through the overload
     * above.
     */
    public UUID enqueueScenario(ServerLevel level,
                                ResourceLocation payloadId,
                                BlockPos center,
                                int requestedRadius,
                                boolean destroyTerrain,
                                boolean fallout,
                                boolean radiation,
                                boolean emp,
                                int mushroomType,
                                boolean sound,
                                boolean particles,
                                boolean damage,
                                BombEffectProfile effectProfile) {
        return enqueueScenarioWithId(UUID.randomUUID(), level, payloadId, center, requestedRadius,
                destroyTerrain, fallout, radiation, emp, mushroomType, sound, particles, damage,
                effectProfile);
    }

    /**
     * Idempotent scenario submission for persistent upstream state machines.
     * Replaying the same UUID after a restart returns the existing job instead
     * of producing a second crater.
     */
    public UUID enqueueScenarioWithId(UUID id,
                                      ServerLevel level,
                                      ResourceLocation payloadId,
                                      BlockPos center,
                                      int requestedRadius,
                                      boolean destroyTerrain,
                                      boolean fallout,
                                      boolean radiation,
                                      boolean emp,
                                      int mushroomType,
                                      boolean sound,
                                      boolean particles,
                                      boolean damage,
                                      BombEffectProfile effectProfile) {
        ExplosionJob existing = jobs.get(id);
        if (existing != null) return existing.id();

        ModClothConfig config = ModClothConfig.get();
        int radius = Math.max(1, Math.min(requestedRadius, config.maxWeaponRadius));
        ExplosionJob job = new ExplosionJob(id, payloadId, level.dimension().location(), center, radius,
                fallout && config.enableNuclearFallout,
                radiation && config.enableNuclearRadiation,
                emp && config.enableNuclearEmp,
                mushroomType, destroyTerrain, damage && destroyTerrain,
                effectProfile == null ? BombEffectProfile.STANDARD : effectProfile,
                inferredNuclearAtmosphere(payloadId, fallout, radiation,
                        effectProfile == null ? BombEffectProfile.STANDARD : effectProfile),
                inferredBedrockRadius(payloadId, radius,
                        effectProfile == null ? BombEffectProfile.STANDARD : effectProfile, radiation, emp));
        job.enableLayers();
        announce(level, job, sound, particles, damage);
        // An EMP-only scenario still needs the same bounded, resumable cursor;
        // it must never scan an entire radius synchronously on the server tick.
        if (destroyTerrain || job.emp()) {
            jobs.put(id, job);
            setDirty();
        } else {
            applySecondaryEffects(level, job);
            rememberNuclearAtmosphere(job);
        }
        MainRegistry.LOGGER.info("Queued explosion scenario {} payload={} dimension={} center={} radius={} crater={}",
                id, payloadId, job.dimensionId(), center, radius, destroyTerrain);
        return id;
    }

    private static void announce(ServerLevel level, ExplosionJob job,
                                 boolean sound, boolean particles, boolean damage) {
        double x = job.center().getX() + 0.5D;
        double y = job.center().getY() + 0.5D;
        double z = job.center().getZ() + 0.5D;
        if (sound) NuclearExplosionHelper.playStandardDetonationSound(level, x, y, z);
        if (particles) {
            if (job.effectProfile() == BombEffectProfile.FLEIJA
                    || job.effectProfile() == BombEffectProfile.SOLINIUM || job.mushroomType() == DARK_FUSION_CLOUD) {
                EntityCloudFleija cloud = new EntityCloudFleija(
                        ModEntities.CLOUD_FLEIJA.get(), level, Math.max(1, job.radius()));
                int style = job.mushroomType() == DARK_FUSION_CLOUD ? EntityCloudFleija.RAINBOW
                        : job.effectProfile() == BombEffectProfile.SOLINIUM ? 1 : 0;
                cloud.setStyle(style);
                cloud.setPos(x, y, z);
                WorldUtil.loadAndSpawnEntityInWorld(cloud);
            }
            if (job.mushroomType() == 1) {
                NukeTorexCreator.statFacBale(level, x, y, z, job.radius());
            } else if (job.mushroomType() == 0) {
                NukeTorexCreator.statFacStandard(level, x, y, z, job.radius());
            }
        }
        if (damage) applyEntityBlast(level, job);
    }

    private static void applyEntityBlast(ServerLevel level, ExplosionJob job) {
        double x = job.center().getX() + 0.5D;
        double y = job.center().getY() + 0.5D;
        double z = job.center().getZ() + 0.5D;
        ExplosionNukeGeneric.dealDamage(level, x, y, z, job.radius() * 2D, 250F,
                job.radius(), job.bedrockRadius(), job.layers(), new ExplosionNukeGeneric.DamageLedger() {
                    @Override
                    public float deliveredDamage(UUID entityId) {
                        return job.deliveredEntityDamage(entityId);
                    }

                    @Override
                    public void recordDeliveredDamage(UUID entityId, float totalDamage) {
                        job.recordDeliveredEntityDamage(entityId, totalDamage);
                    }
                });
    }

    public void tick(MinecraftServer server) {
        if (jobs.isEmpty()) return;
        ModClothConfig config = ModClothConfig.get();
        int remaining = Math.max(1, config.explosionWorkBudget);
        long deadline = System.nanoTime() + Math.max(1, config.explosionTickTimeMs) * 1_000_000L;
        boolean changed = false;
        List<ExplosionJob> completed = new ArrayList<>();

        // One pass gives every active job a chance while retaining a single
        // global work/time budget for the server.
        List<ExplosionJob> activeJobs = new ArrayList<>(jobs.values());
        int startIndex = Math.floorMod(nextJobStartIndex, activeJobs.size());
        nextJobStartIndex = (startIndex + 1) % activeJobs.size();
        int activeCount = activeJobs.size();
        for (int index = 0; index < activeJobs.size(); index++) {
            if (remaining <= 0 || System.nanoTime() >= deadline) break;
            ExplosionJob job = activeJobs.get((startIndex + index) % activeJobs.size());
            ServerLevel level = resolveLevel(server, job.dimensionId());
            if (level == null) continue;
            int share = Math.max(1, remaining / Math.max(1, activeCount--));
            int used = process(level, job, share, deadline);
            remaining -= used;
            changed |= used > 0;
            // Initial exposure precedes crater removal. The one catch-up pass
            // also counts cover broken by this job, without intermediate scans.
            if (job.entityDamageSweepDue()) {
                applyEntityBlast(level, job);
                job.recordEntityDamageSweep();
                changed = true;
            }
            if (job.isComplete()) completed.add(job);
        }

        for (ExplosionJob job : completed) {
            ServerLevel level = resolveLevel(server, job.dimensionId());
            if (level != null) applySecondaryEffects(level, job);
            rememberNuclearAtmosphere(job);
            jobs.remove(job.id());
            discardPlan(job.id());
            changed = true;
            MainRegistry.LOGGER.info("Completed explosion job {} payload={} affectedBlocks={}",
                    job.id(), job.payloadId(), job.affectedBlocks());
        }
        if (changed) setDirty();
    }

    private int process(ServerLevel level, ExplosionJob job, int operationBudget, long deadline) {
        if (job.layers() != null && job.destroyTerrain()) return processSynchronously(level, job, operationBudget, deadline);
        if (job.radius() >= ASYNC_PLANNING_MIN_RADIUS && !synchronousFallback.contains(job.id())) {
            return processPlanned(level, job, operationBudget, deadline);
        }
        return processSynchronously(level, job, operationBudget, deadline);
    }

    private int processPlanned(ServerLevel level, ExplosionJob job, int operationBudget, long deadline) {
        int used = 0;
        PlanningState state = planning.computeIfAbsent(job.id(), ignored -> new PlanningState());
        while (used < operationBudget && !job.isComplete() && System.nanoTime() < deadline) {
            if (state.batch == null) {
                if (state.future == null) {
                    state.future = ExplosionPositionPlanner.submit(
                            job.radius(), job.effectProfile(), job.cursor());
                    break;
                }
                if (!state.future.isDone()) break;
                try {
                    state.batch = state.future.join();
                    state.future = null;
                    state.index = 0;
                } catch (CompletionException exception) {
                    MainRegistry.LOGGER.error("Background planning failed for explosion {}; reverting to bounded server-thread planning",
                            job.id(), exception.getCause());
                    discardPlan(job.id());
                    synchronousFallback.add(job.id());
                    return used + processSynchronously(level, job, operationBudget - used, deadline);
                }
                if (state.batch.startCursor() != job.cursor()) {
                    // A test, recovery path, or command moved the persisted
                    // cursor while this immutable batch was being prepared.
                    state.batch = null;
                    continue;
                }
            }

            ExplosionPositionPlanner.Batch batch = state.batch;
            if (batch.size() == 0) {
                job.advanceCursor(batch.endCursor());
                state.batch = null;
                used++; // Persist progress and retain global fairness.
                continue;
            }

            while (state.index < batch.size() && used < operationBudget) {
                int index = state.index++;
                job.advanceCursor(batch.cursorAfter()[index]);
                applyOffset(level, job, batch.offset(index));
                used++;
                if ((used % TIME_CHECK_INTERVAL) == 0 && System.nanoTime() >= deadline) break;
            }
            if (state.index >= batch.size()) {
                job.advanceCursor(batch.endCursor());
                state.batch = null;
                state.index = 0;
            }
        }
        return used;
    }

    private static int processSynchronously(ServerLevel level, ExplosionJob job, int operationBudget, long deadline) {
        int used = 0;
        while (used < operationBudget && !job.isComplete()) {
            BlockPos offset = job.nextOffset();
            used++;
            if (offset != null && job.contains(offset)) applyOffset(level, job, offset);
            // A meteor column may touch several vertical blocks. Check the
            // wall-clock deadline after every column, not every 128 columns.
            if (job.effectProfile() == BombEffectProfile.HORIZONS && System.nanoTime() >= deadline) break;
            if ((used % TIME_CHECK_INTERVAL) == 0 && System.nanoTime() >= deadline) break;
        }
        return used;
    }

    /** All world interaction is confined to this server-thread method. */
    private static void applyOffset(ServerLevel level, ExplosionJob job, BlockPos offset) {
        if (job.effectProfile() == BombEffectProfile.HORIZONS) {
            long affected = applyHorizonsColumn(level, job,
                    job.center().getX() + offset.getX(),
                    job.center().getZ() + offset.getZ());
            if (affected > 0L) job.recordAffectedBlocks(affected);
            return;
        }
        int y = job.center().getY() + offset.getY();
        if (y < level.getMinBuildHeight() || y >= level.getMaxBuildHeight()) return;

        BlockPos target = job.center().offset(offset);
        BlockState state = level.getBlockState(target);
        if (job.emp()) {
            BlockEntity blockEntity = level.getBlockEntity(target);
            // EMP is deliberately confined to HBM's explicit energy contract.
            if (blockEntity instanceof IEnergyReceiver receiver && receiver.getEnergyStored() > 0L) {
                receiver.setEnergyStored(0L);
                blockEntity.setChanged();
                job.recordAffectedEmpDevice();
            }
        }
        if (job.destroyTerrain()) {
            BlastLayers layers = job.layers();
            int incoming = layers == null ? 0 : layers.incoming(offset);
            int cover = layers == null ? 0 : BlastLayers.cover(level, target, state, bedrockCut(job, target));
            boolean changed = applyTerrainEffect(level, job, target, state, incoming);
            if (layers != null) layers.record(offset, incoming, cover, changed);
            if (changed) job.recordAffectedBlock();
        }
    }

    /**
     * Deterministic, restart-safe approximation of the legacy Tom crater. One
     * persisted cursor unit owns one surface column, avoiding the cubic scan a
     * 600-block surface crater would otherwise require. The center is a lava
     * bowl and the raised outer peak ring is tektite.
     */
    private static long applyHorizonsColumn(ServerLevel level, ExplosionJob job, int x, int z) {
        long dx = (long) x - job.center().getX();
        long dz = (long) z - job.center().getZ();
        double distance = Math.sqrt((double) dx * dx + (double) dz * dz);
        double normalized = distance / Math.max(1D, job.radius());
        if (normalized > 1D) return 0L;

        int maxDepth = Math.max(8, Math.min(64, (int) Math.round(job.radius() * 0.16D)));
        int maxRim = Math.max(2, Math.min(24, (int) Math.round(job.radius() * 0.05D)));
        double bowl = maxDepth * Math.pow(1D - normalized, 2D);
        double ringDistance = (normalized - 0.82D) / 0.07D;
        double rim = maxRim * Math.exp(-(ringDistance * ringDistance));
        int targetY = (int) Math.round(job.center().getY() - bowl + rim);
        targetY = Math.max(level.getMinBuildHeight() + 1,
                Math.min(level.getMaxBuildHeight() - 2, targetY));

        int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        surfaceY = Math.max(level.getMinBuildHeight(),
                Math.min(level.getMaxBuildHeight() - 1, surfaceY));
        long changed = 0L;

        if (surfaceY > targetY) {
            for (int y = surfaceY; y > targetY; y--) {
                BlockPos pos = new BlockPos(x, y, z);
                BlockState state = level.getBlockState(pos);
                if (canDestroy(level, job, pos, state)) {
                    replaceBlastBlock(level, job, pos, state, Blocks.AIR.defaultBlockState());
                    changed++;
                }
            }
        } else if (surfaceY < targetY) {
            for (int y = surfaceY + 1; y <= targetY; y++) {
                BlockPos pos = new BlockPos(x, y, z);
                BlockState state = level.getBlockState(pos);
                if (state.canBeReplaced()) {
                    level.setBlock(pos, com.hbm_m.block.ModBlocks.TEKTITE.get().defaultBlockState(), 2);
                    changed++;
                }
            }
        }

        BlockPos floor = new BlockPos(x, targetY, z);
        BlockState present = level.getBlockState(floor);
        BlockState replacement = normalized < 0.36D
                ? Blocks.LAVA.defaultBlockState()
                : com.hbm_m.block.ModBlocks.TEKTITE.get().defaultBlockState();
        if (present != replacement
                && (present.canBeReplaced() || canDestroy(level, job, floor, present))) {
            replaceBlastBlock(level, job, floor, present, replacement);
            changed++;
        }
        return changed;
    }

    private static boolean applyTerrainEffect(ServerLevel level,
                                              ExplosionJob job,
                                              BlockPos target,
                                              BlockState state,
                                              int incoming) {
        if (incoming > 0 && incoming >= BlastLayers.pressure(job.radius(), Math.sqrt(target.distSqr(job.center()))))
            return false;
        if (job.effectProfile() == BombEffectProfile.INCENDIARY) {
            if (!state.isAir()) return false;
            BlockState below = level.getBlockState(target.below());
            int hash = target.getX() * 73428767 ^ target.getY() * 912931 ^ target.getZ() * 438289;
            if ((hash & 3) == 0 && below.isFaceSturdy(level, target.below(), Direction.UP)
                    && Blocks.FIRE.defaultBlockState().canSurvive(level, target)) {
                level.setBlock(target, Blocks.FIRE.defaultBlockState(), 2);
                return true;
            }
            return false;
        }
        if (job.effectProfile() == BombEffectProfile.TAINT) {
            if (BlockTaint.canBeReplacedByTaint(level, target, state)) {
                level.setBlock(target, com.hbm_m.block.ModBlocks.TAINT.get().defaultBlockState(), 2);
                return true;
            }
            return false;
        }
        if (state.isAir()) return false;
        if (job.effectProfile() == BombEffectProfile.SOLINIUM) {
            ExplosionNukeGeneric.solinium(level, target);
            return level.getBlockState(target) != state;
        }
        if (job.effectProfile() == BombEffectProfile.BALEFIRE) {
            return applyBalefireTerrain(level, job, target, state, incoming);
        }
        if (!canDestroy(level, job, target, state, incoming)) return false;
        replaceBlastBlock(level, job, target, state, Blocks.AIR.defaultBlockState());
        return true;
    }

    /**
     * Legacy-inspired shallow surface bowl. This is intentionally calculated
     * from the persisted blast center rather than a changing heightmap, making
     * the result deterministic across tick budgets and server restarts.
     */
    private static boolean applyBalefireTerrain(ServerLevel level,
                                                ExplosionJob job,
                                                BlockPos target,
                                                BlockState state,
                                                int incoming) {
        int dx = target.getX() - job.center().getX();
        int dz = target.getZ() - job.center().getZ();
        double horizontal = Math.sqrt((double) dx * dx + (double) dz * dz);
        if (horizontal >= job.radius()) return false;
        double distanceFromEdge = job.radius() - horizontal;
        int maximumDepth = 10 + (int) (job.radius() * 0.25D);
        int depth = (int) (maximumDepth * distanceFromEdge / job.radius()
                + Math.sin(distanceFromEdge * 0.15D + 2D) * 2D);
        int craterFloor = job.center().getY() - Math.max(1, depth);
        if (target.getY() > craterFloor && target.getY() <= job.center().getY()) {
            if (!canDestroy(level, job, target, state, incoming)) return false;
            replaceBlastBlock(level, job, target, state, Blocks.AIR.defaultBlockState());
            return true;
        }
        if (target.getY() <= craterFloor && target.getY() > craterFloor - 5 && state.is(Blocks.STONE)) {
            level.setBlock(target, com.hbm_m.block.ModBlocks.SELLAFIELD_SLAKED.get().defaultBlockState(), 2);
            return true;
        }
        return false;
    }

    private static void replaceBlastBlock(ServerLevel level, ExplosionJob job, BlockPos target, BlockState state, BlockState replacement) {
        var reactor = Milestones.fusionBlastTarget(level, target, state);
        // Do not leave an orphaned door half if its mate alone crossed the blast threshold.
        // Other crater blocks retain the bounded client-update-only path.
        level.setBlock(target, replacement, state.getBlock() instanceof DoorBlock ? 3 : 2);
        if (reactor != null) Milestones.fusionBlownUp(reactor, job.operator());
    }

    private static boolean canDestroy(ServerLevel level, ExplosionJob job, BlockPos target, BlockState state) {
        return canDestroy(level, job, target, state, 0);
    }

    private static boolean bedrockCut(ExplosionJob job, BlockPos target) {
        return job.bedrockRadius() > 0 && target.distSqr(job.center()) <= (double) job.bedrockRadius() * job.bedrockRadius();
    }

    private static boolean canDestroy(ServerLevel level, ExplosionJob job, BlockPos target, BlockState state, int incoming) {
        // Keep the reactor's own post-failure material, not a globally blast-proof block.
        if (state.is(com.hbm_m.block.ModBlocks.CORIUM_BLOCK.get()) && "hbm_m".equals(job.payloadId().getNamespace())
                && "reactor/pwr_meltdown".equals(job.payloadId().getPath())) return false;
        if (state.is(Blocks.BEDROCK)) {
            return bedrockCut(job, target);
        }
        if (state.isAir() || state.is(BlockTags.FEATURES_CANNOT_REPLACE) || state.getDestroySpeed(level, target) < 0F) return false;
        float resistance = BlastLayers.ratedResistance(state);
        if (resistance == 0F) return true;
        return BlastLayers.pressure(job.radius(), Math.sqrt(target.distSqr(job.center()))) > incoming + resistance;
    }

    private static int definitionBedrockRadius(BombDefinition definition,
                                               BombDefinition.Evaluation evaluation,
                                               int radius) {
        if (!definition.breaksBedrock() || !ModClothConfig.get().nuclearWeaponsBreakBedrock) return 0;
        // A Custom Nuke made only from conventional explosives is not a true
        // nuclear payload even if its high TNT score selects mushroom visuals.
        if (!evaluation.scores().isEmpty()) {
            boolean nuclear = evaluation.scores().getOrDefault("nuke", 0D) > 0D
                    || evaluation.scores().getOrDefault("hydro", 0D) > 0D
                    || evaluation.scores().getOrDefault("amat", 0D) > 0D
                    || evaluation.scores().getOrDefault("schrab", 0D) > 0D
                    || evaluation.scores().getOrDefault("euph", 0D) > 0D;
            if (!nuclear) return 0;
        }
        int requested = (int) Math.floor(radius * definition.bedrockRadiusFactor());
        return Math.max(1, Math.min(requested, ModClothConfig.get().maxNuclearBedrockRadius));
    }

    private static boolean definitionNuclearAtmosphere(BombDefinition.Evaluation evaluation) {
        if (evaluation.scores().isEmpty()) return true;
        return evaluation.scores().getOrDefault("nuke", 0D) > 0D
                || evaluation.scores().getOrDefault("hydro", 0D) > 0D
                || evaluation.scores().getOrDefault("amat", 0D) > 0D
                || evaluation.scores().getOrDefault("schrab", 0D) > 0D
                || evaluation.scores().getOrDefault("euph", 0D) > 0D;
    }

    private static boolean inferredNuclearAtmosphere(ResourceLocation payloadId,
                                                     boolean fallout,
                                                     boolean radiation,
                                                     BombEffectProfile profile) {
        if (fallout || radiation
                || profile == BombEffectProfile.FLEIJA
                || profile == BombEffectProfile.SOLINIUM
                || profile == BombEffectProfile.BALEFIRE) return true;
        String path = payloadId.getPath().toLowerCase(java.util.Locale.ROOT);
        return path.contains("nuclear") || path.contains("nuke") || path.contains("warhead_n2")
                || path.equals("n2_mine") || path.endsWith("/n2") || path.contains("schrab")
                || path.contains("gadget") || path.contains("little_boy") || path.contains("fat_man")
                || path.contains("ivy_mike") || path.contains("tsar") || path.contains("prototype")
                || path.contains("fleija") || path.contains("solinium") || path.contains("balefire");
    }

    private static int inferredBedrockRadius(ResourceLocation payloadId,
                                             int radius,
                                             BombEffectProfile profile,
                                             boolean radiation,
                                             boolean emp) {
        ModClothConfig config = ModClothConfig.get();
        if (!config.nuclearWeaponsBreakBedrock) return 0;
        String path = payloadId.getPath().toLowerCase(java.util.Locale.ROOT);
        boolean nuclear = path.contains("nuclear") || path.contains("nuke") || path.contains("warhead_n2")
                || path.endsWith("/n2") || path.contains("schrab")
                || path.equals("tx") || path.endsWith("/tx") || path.equals("legacy_mk5")
                || profile == BombEffectProfile.FLEIJA
                || profile == BombEffectProfile.SOLINIUM
                || profile == BombEffectProfile.BALEFIRE;
        if (!nuclear) return 0;
        return Math.max(1, Math.min((int) Math.floor(radius * 0.1D), config.maxNuclearBedrockRadius));
    }

    private static void applySecondaryEffects(ServerLevel level, ExplosionJob job) {
        if (job.radiation()) {
            float dose = Math.max(1F, job.radius() * 0.5F);
            ChunkRadiationManager.incrementRad(level, job.center().getX(), job.center().getY(), job.center().getZ(), dose);
        }
        if (job.fallout()) {
            int scale = Math.max(1, job.radius() * ModClothConfig.get().falloutRangePercent / 100);
            EntityFalloutRain fallout = new EntityFalloutRain(ModEntities.NUKE_FALLOUT_RAIN.get(), level);
            fallout.setPos(job.center().getX() + 0.5D, job.center().getY() + 0.5D, job.center().getZ() + 0.5D);
            fallout.setScale(scale);
            WorldUtil.loadAndSpawnEntityInWorld(fallout);
        }
        if (job.emp()) MainRegistry.LOGGER.info(
                "Explosion job {} drained {} HBM energy devices inside radius={}",
                job.id(), job.affectedEmpDevices(), job.radius());
    }

    private static ServerLevel resolveLevel(MinecraftServer server, ResourceLocation dimensionId) {
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, dimensionId));
    }

    /** True inside an active or completed explicitly nuclear surface zone. */
    public boolean hasActiveNuclearAtmosphere(ServerLevel level, BlockPos pos) {
        ResourceLocation dimension = level.dimension().location();
        for (ExplosionJob job : jobs.values()) {
            if (!dimension.equals(job.dimensionId()) || !isNuclearJob(job)) continue;
            long dx = (long) pos.getX() - job.center().getX();
            long dz = (long) pos.getZ() - job.center().getZ();
            if (dx * dx + dz * dz <= (long) job.radius() * job.radius()) return true;
        }
        return nuclearAtmospheres.values().stream().anyMatch(zone -> zone.contains(dimension, pos));
    }

    private void rememberNuclearAtmosphere(ExplosionJob job) {
        if (!isNuclearJob(job)) return;
        nuclearAtmospheres.putIfAbsent(job.id(), new NuclearAtmosphereZone(
                job.id(), job.dimensionId(), job.center(), job.radius()));
        setDirty();
    }

    private static boolean isNuclearJob(ExplosionJob job) {
        return job.nuclearAtmosphere();
    }

    public boolean cancel(UUID id) {
        boolean removed = jobs.remove(id) != null;
        if (removed) {
            discardPlan(id);
            setDirty();
        }
        return removed;
    }

    private void discardPlan(UUID id) {
        PlanningState state = planning.remove(id);
        if (state != null && state.future != null) state.future.cancel(false);
        synchronousFallback.remove(id);
    }

    public Optional<ExplosionJob> find(UUID id) { return Optional.ofNullable(jobs.get(id)); }
    public Collection<ExplosionJob> jobs() { return List.copyOf(jobs.values()); }

    public boolean hasActiveNuclearBlastNear(ServerLevel level, BlockPos position, int distance) {
        var dimension = level.dimension().location();
        double distanceSquared = (double) distance * distance;
        return jobs.values().stream().anyMatch(job -> job.nuclearAtmosphere()
                && job.dimensionId().equals(dimension) && job.center().distSqr(position) < distanceSquared);
    }
}
