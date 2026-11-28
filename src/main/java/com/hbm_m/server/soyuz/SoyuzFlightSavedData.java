package com.hbm_m.server.soyuz;

import com.hbm_m.entity.missile.SoyuzCapsuleEntity;
import com.hbm_m.entity.missile.SoyuzEntity;
import com.hbm_m.main.MainRegistry;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Dimension-independent Soyuz ascent/capsule persistence and exactly-once
 * deployment ledger. Entity NBT owns motion; this data owns the durable flight
 * identity and reconstructs an active stage after restart.
 */
public final class SoyuzFlightSavedData extends SavedData {
    public static final int DATA_VERSION = 1;
    private static final String DATA_NAME = "hbm_modernized_soyuz_flights";
    private static final int RECOVERY_DELAY = 40;
    private static final int RECOVERY_SETTLE = 5;
    private static final int MAX_TERMINAL_RECORDS = 2_048;
    private static final Map<MinecraftServer, RecoveryState> RECOVERY = new IdentityHashMap<>();
    private static boolean recoveryRegistered;

    public enum Phase {
        ASCENT,
        CAPSULE_DESCENT,
        DEPLOYMENT_CLAIMED,
        COMPLETE,
        ABORTED;

        public boolean active() {
            return this == ASCENT || this == CAPSULE_DESCENT;
        }
    }

    public record FlightRecord(UUID flightId, UUID entityId, ResourceLocation dimensionId,
                               ResourceLocation entityTypeId, Phase phase,
                               long updatedGameTime, CompoundTag entityData) {
        private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("flightId", flightId);
            tag.putUUID("entityId", entityId);
            tag.putString("dimension", dimensionId.toString());
            tag.putString("entityType", entityTypeId.toString());
            tag.putString("phase", phase.name());
            tag.putLong("updatedGameTime", updatedGameTime);
            tag.put("entityData", entityData.copy());
            return tag;
        }

        private static FlightRecord load(CompoundTag tag) {
            ResourceLocation dimension = requireId(tag, "dimension");
            ResourceLocation type = requireId(tag, "entityType");
            Phase phase;
            try {
                phase = Phase.valueOf(tag.getString("phase"));
            } catch (IllegalArgumentException error) {
                throw new IllegalArgumentException("Invalid Soyuz flight phase", error);
            }
            return new FlightRecord(tag.getUUID("flightId"), tag.getUUID("entityId"),
                    dimension, type, phase, tag.getLong("updatedGameTime"),
                    tag.getCompound("entityData").copy());
        }

        private static ResourceLocation requireId(CompoundTag tag, String key) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString(key));
            if (id == null) throw new IllegalArgumentException("Invalid Soyuz flight " + key);
            return id;
        }
    }

    private final Map<UUID, FlightRecord> records = new LinkedHashMap<>();

    public static void registerRecovery() {
        if (recoveryRegistered) return;
        recoveryRegistered = true;
        LifecycleEvent.SERVER_STARTED.register(server ->
                RECOVERY.put(server, new RecoveryState(RECOVERY_DELAY)));
        TickEvent.SERVER_POST.register(SoyuzFlightSavedData::tickRecovery);
        LifecycleEvent.SERVER_STOPPED.register(RECOVERY::remove);
    }

    public static SoyuzFlightSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                SoyuzFlightSavedData::load, SoyuzFlightSavedData::new, DATA_NAME);
    }

    public static SoyuzFlightSavedData load(CompoundTag tag) {
        int version = tag.getInt("dataVersion");
        if (version < 1 || version > DATA_VERSION) {
            throw new IllegalArgumentException("Unsupported Soyuz flight data version " + version);
        }
        SoyuzFlightSavedData data = new SoyuzFlightSavedData();
        ListTag list = tag.getList("records", Tag.TAG_COMPOUND);
        for (int index = 0; index < list.size(); index++) {
            try {
                FlightRecord record = FlightRecord.load(list.getCompound(index));
                data.records.put(record.flightId(), record);
            } catch (IllegalArgumentException error) {
                MainRegistry.LOGGER.warn("Skipping malformed Soyuz flight record {}", index, error);
            }
        }
        return data;
    }

    public boolean beginAscent(ServerLevel level, SoyuzEntity soyuz) {
        UUID flightId = soyuz.getUUID();
        FlightRecord existing = records.get(flightId);
        if (existing != null && !existing.phase().active()) return false;
        records.put(flightId, record(level, flightId, soyuz, Phase.ASCENT));
        setDirty();
        return true;
    }

    public void ensureAscent(ServerLevel level, SoyuzEntity soyuz) {
        records.computeIfAbsent(soyuz.getUUID(), ignored -> {
            setDirty();
            return record(level, soyuz.getUUID(), soyuz, Phase.ASCENT);
        });
    }

    public void transitionToCapsule(ServerLevel level, UUID flightId, SoyuzCapsuleEntity capsule) {
        FlightRecord existing = records.get(flightId);
        if (existing == null || existing.phase() != Phase.ASCENT) return;
        records.put(flightId, record(level, flightId, capsule, Phase.CAPSULE_DESCENT));
        setDirty();
    }

    public void ensureCapsule(ServerLevel level, UUID flightId, SoyuzCapsuleEntity capsule) {
        records.computeIfAbsent(flightId, ignored -> {
            setDirty();
            return record(level, flightId, capsule, Phase.CAPSULE_DESCENT);
        });
    }

    /** Claims satellite deployment or cargo release; false suppresses a duplicate entity. */
    public boolean claimDeployment(ServerLevel level, UUID flightId, UUID entityId) {
        FlightRecord record = records.get(flightId);
        if (record == null || !record.phase().active() || !record.entityId().equals(entityId)) return false;
        records.put(flightId, new FlightRecord(flightId, entityId, record.dimensionId(),
                record.entityTypeId(), Phase.DEPLOYMENT_CLAIMED, level.getGameTime(), record.entityData()));
        setDirty();
        return true;
    }

    public void complete(ServerLevel level, UUID flightId) {
        FlightRecord record = records.get(flightId);
        if (record == null || record.phase() == Phase.COMPLETE || record.phase() == Phase.ABORTED) return;
        records.put(flightId, new FlightRecord(flightId, record.entityId(), record.dimensionId(),
                record.entityTypeId(), Phase.COMPLETE, level.getGameTime(), record.entityData()));
        setDirty();
        prune();
    }

    public void abort(ServerLevel level, UUID flightId) {
        FlightRecord record = records.get(flightId);
        if (record == null) return;
        records.put(flightId, new FlightRecord(flightId, record.entityId(), record.dimensionId(),
                record.entityTypeId(), Phase.ABORTED, level.getGameTime(), record.entityData()));
        setDirty();
        prune();
    }

    public boolean permits(UUID flightId, UUID entityId, Phase expected) {
        FlightRecord record = records.get(flightId);
        return record == null || (record.phase() == expected && record.entityId().equals(entityId));
    }

    public void snapshot(ServerLevel level, UUID flightId, Entity entity) {
        FlightRecord record = records.get(flightId);
        if (record == null || !record.phase().active() || !record.entityId().equals(entity.getUUID())) return;
        CompoundTag snapshot = saveEntity(entity);
        if (snapshot.isEmpty()) return;
        records.put(flightId, new FlightRecord(flightId, entity.getUUID(),
                level.dimension().location(), BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()),
                record.phase(), level.getGameTime(), snapshot));
        setDirty();
    }

    public Optional<FlightRecord> find(UUID flightId) {
        return Optional.ofNullable(records.get(flightId));
    }

    public Map<UUID, FlightRecord> records() {
        return Map.copyOf(records);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("dataVersion", DATA_VERSION);
        ListTag list = new ListTag();
        records.values().forEach(record -> list.add(record.save()));
        tag.put("records", list);
        return tag;
    }

    private static FlightRecord record(ServerLevel level, UUID flightId, Entity entity, Phase phase) {
        return new FlightRecord(flightId, entity.getUUID(), level.dimension().location(),
                BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()), phase,
                level.getGameTime(), saveEntity(entity));
    }

    private static CompoundTag saveEntity(Entity entity) {
        CompoundTag tag = new CompoundTag();
        return entity.save(tag) ? tag : new CompoundTag();
    }

    private static void tickRecovery(MinecraftServer server) {
        RecoveryState state = RECOVERY.get(server);
        if (state == null || --state.delay > 0) return;
        if (!state.requested) {
            SoyuzFlightSavedData data = get(server);
            for (FlightRecord record : data.records.values()) {
                if (!record.phase().active()) continue;
                ServerLevel level = level(server, record.dimensionId());
                BlockPos pos = entityPosition(record.entityData()).orElse(null);
                if (level != null && pos != null && level.getEntity(record.entityId()) == null) {
                    level.getChunkAt(pos);
                }
            }
            state.requested = true;
            state.delay = RECOVERY_SETTLE;
            return;
        }
        recover(server);
        RECOVERY.remove(server);
    }

    private static void recover(MinecraftServer server) {
        SoyuzFlightSavedData data = get(server);
        int present = 0;
        int recovered = 0;
        int unavailable = 0;
        for (FlightRecord record : List.copyOf(data.records.values())) {
            if (!record.phase().active()) continue;
            ServerLevel level = level(server, record.dimensionId());
            if (level == null || record.entityData().isEmpty()) {
                unavailable++;
                continue;
            }
            if (level.getEntity(record.entityId()) != null) {
                present++;
                continue;
            }
            CompoundTag snapshot = record.entityData().copy();
            snapshot.putUUID("UUID", record.entityId());
            snapshot.putString("id", record.entityTypeId().toString());
            Entity loaded = EntityType.loadEntityRecursive(snapshot, level, entity -> entity);
            boolean valid = record.phase() == Phase.ASCENT
                    ? loaded instanceof SoyuzEntity : loaded instanceof SoyuzCapsuleEntity;
            if (!valid || loaded == null || !loaded.getUUID().equals(record.entityId())) {
                unavailable++;
                continue;
            }
            level.getChunkAt(loaded.blockPosition());
            if (level.addWithUUID(loaded)) recovered++;
            else if (level.getEntity(record.entityId()) != null) present++;
            else unavailable++;
        }
        if (present + recovered + unavailable > 0) {
            MainRegistry.LOGGER.info("Soyuz restart recovery finished: present={}, recovered={}, unavailable={}",
                    present, recovered, unavailable);
        }
    }

    private static Optional<BlockPos> entityPosition(CompoundTag entityTag) {
        ListTag pos = entityTag.getList("Pos", Tag.TAG_DOUBLE);
        if (pos.size() < 3) return Optional.empty();
        double x = pos.getDouble(0);
        double y = pos.getDouble(1);
        double z = pos.getDouble(2);
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) return Optional.empty();
        return Optional.of(BlockPos.containing(x, y, z));
    }

    private static ServerLevel level(MinecraftServer server, ResourceLocation id) {
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    private void prune() {
        long terminal = records.values().stream().filter(record -> !record.phase().active()).count();
        if (terminal <= MAX_TERMINAL_RECORDS) return;
        records.values().stream().filter(record -> !record.phase().active())
                .sorted(Comparator.comparingLong(FlightRecord::updatedGameTime))
                .limit(terminal - MAX_TERMINAL_RECORDS)
                .map(FlightRecord::flightId).toList().forEach(records::remove);
        setDirty();
    }

    private static final class RecoveryState {
        private int delay;
        private boolean requested;

        private RecoveryState(int delay) {
            this.delay = delay;
        }
    }
}
