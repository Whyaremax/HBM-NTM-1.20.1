package com.hbm_m.server.missile;

import com.hbm_m.blockentity.machines.LaunchPadBaseBlockEntity;
import com.hbm_m.entity.missile.MissileBaseEntity;
import com.hbm_m.main.MainRegistry;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Versioned flight/impact ledger for ballistic missiles.
 *
 * <p>Entity NBT remains the authoritative pose/ballistics save. This dimension-independent
 * ledger provides a durable launch identity and an at-most-once impact claim, preventing an
 * entity duplicate or restart recovery race from delivering the same payload twice.</p>
 */
public final class MissileFlightSavedData extends SavedData {
    public static final int DATA_VERSION = 2;
    private static final String DATA_NAME = "hbm_modernized_missile_flights";
    private static final int MAX_TERMINAL_RECORDS = 8_192;
    private static final int RECOVERY_START_DELAY_TICKS = 40;
    private static final int RECOVERY_CHUNK_SETTLE_TICKS = 5;
    private static final Map<MinecraftServer, RecoveryState> RECOVERY = new IdentityHashMap<>();
    private static boolean recoveryRegistered;

    public enum Phase {
        PENDING,
        ACTIVE,
        IMPACT_CLAIMED,
        COMPLETE,
        DESTROYED,
        ABORTED;

        public boolean terminal() {
            return this == IMPACT_CLAIMED || this == COMPLETE || this == DESTROYED || this == ABORTED;
        }
    }

    public record FlightRecord(
            UUID missileId,
            ResourceLocation dimensionId,
            ResourceLocation entityTypeId,
            ResourceLocation launchItemId,
            int targetX,
            int targetZ,
            Phase phase,
            @org.jetbrains.annotations.Nullable BlockPos impactPos,
            long updatedGameTime,
            CompoundTag launchStack,
            CompoundTag entityData
    ) {
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("missileId", missileId);
            tag.putString("dimension", dimensionId.toString());
            tag.putString("entityType", entityTypeId.toString());
            tag.putString("launchItem", launchItemId.toString());
            tag.putInt("targetX", targetX);
            tag.putInt("targetZ", targetZ);
            tag.putString("phase", phase.name());
            if (impactPos != null) tag.putLong("impactPos", impactPos.asLong());
            tag.putLong("updatedGameTime", updatedGameTime);
            tag.put("launchStack", launchStack.copy());
            if (!entityData.isEmpty()) tag.put("entityData", entityData.copy());
            return tag;
        }

        static FlightRecord load(CompoundTag tag) {
            ResourceLocation dimension = requireId(tag, "dimension");
            ResourceLocation entityType = requireId(tag, "entityType");
            ResourceLocation launchItem = requireId(tag, "launchItem");
            Phase phase;
            try {
                phase = Phase.valueOf(tag.getString("phase"));
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("Unknown missile flight phase " + tag.getString("phase"), exception);
            }
            return new FlightRecord(
                    tag.getUUID("missileId"), dimension, entityType, launchItem,
                    tag.getInt("targetX"), tag.getInt("targetZ"), phase,
                    tag.contains("impactPos") ? BlockPos.of(tag.getLong("impactPos")) : null,
                    tag.getLong("updatedGameTime"), tag.getCompound("launchStack").copy(),
                    tag.contains("entityData", Tag.TAG_COMPOUND)
                            ? tag.getCompound("entityData").copy()
                            : new CompoundTag());
        }

        private static ResourceLocation requireId(CompoundTag tag, String key) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString(key));
            if (id == null) throw new IllegalArgumentException("Invalid missile flight " + key);
            return id;
        }
    }

    private final Map<UUID, FlightRecord> records = new LinkedHashMap<>();

    /**
     * Registers the restart recovery loop once per game process. A small delay lets normal
     * entity-chunk loading win first; only flights still absent after that are reconstructed
     * from the ledger snapshot.
     */
    public static void registerRecovery() {
        if (recoveryRegistered) return;
        recoveryRegistered = true;
        LifecycleEvent.SERVER_STARTED.register(server ->
                RECOVERY.put(server, new RecoveryState(RECOVERY_START_DELAY_TICKS)));
        TickEvent.SERVER_POST.register(MissileFlightSavedData::tickRecovery);
        LifecycleEvent.SERVER_STOPPED.register(RECOVERY::remove);
    }

    public static MissileFlightSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                MissileFlightSavedData::load, MissileFlightSavedData::new, DATA_NAME);
    }

    public static MissileFlightSavedData load(CompoundTag tag) {
        int version = tag.getInt("dataVersion");
        if (version < 1 || version > DATA_VERSION) {
            throw new IllegalArgumentException("Unsupported missile flight data version " + version);
        }
        MissileFlightSavedData data = new MissileFlightSavedData();
        ListTag list = tag.getList("records", CompoundTag.TAG_COMPOUND);
        for (int index = 0; index < list.size(); index++) {
            FlightRecord record = FlightRecord.load(list.getCompound(index));
            data.records.put(record.missileId(), record);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("dataVersion", DATA_VERSION);
        ListTag list = new ListTag();
        records.values().forEach(record -> list.add(record.save()));
        tag.put("records", list);
        return tag;
    }

    public boolean beginLaunch(ServerLevel level, MissileBaseEntity missile, ItemStack launchStack) {
        UUID id = missile.getUUID();
        FlightRecord existing = records.get(id);
        if (existing != null && existing.phase().terminal()) return false;
        ResourceLocation entityType = BuiltInRegistries.ENTITY_TYPE.getKey(missile.getType());
        ResourceLocation launchItem = BuiltInRegistries.ITEM.getKey(launchStack.getItem());
        CompoundTag stackTag = new CompoundTag();
        launchStack.copyWithCount(1).save(stackTag);
        CompoundTag entityTag = saveEntity(missile);
        records.put(id, new FlightRecord(
                id, level.dimension().location(), entityType, launchItem,
                missile.getTargetX(), missile.getTargetZ(), Phase.PENDING, null,
                level.getGameTime(), stackTag, entityTag));
        setDirty();
        return true;
    }

    public void activate(ServerLevel level, MissileBaseEntity missile) {
        FlightRecord record = records.get(missile.getUUID());
        if (record == null) {
            Item launchItem = LaunchPadBaseBlockEntity.getLaunchItemFor(missile.getType());
            ItemStack stack = launchItem == null ? ItemStack.EMPTY : new ItemStack(launchItem);
            beginLaunch(level, missile, stack);
            record = records.get(missile.getUUID());
        }
        if (record != null && !record.phase().terminal()) {
            replace(record, Phase.ACTIVE, null, level.getGameTime());
            snapshot(level, missile);
        }
    }

    /** Persists a resumable pose/ballistics snapshot without dirtying SavedData every tick. */
    public void snapshot(ServerLevel level, MissileBaseEntity missile) {
        FlightRecord record = records.get(missile.getUUID());
        if (record == null || record.phase().terminal()
                || !record.dimensionId().equals(level.dimension().location())) {
            return;
        }
        CompoundTag entityTag = saveEntity(missile);
        if (entityTag.isEmpty()) return;
        records.put(record.missileId(), new FlightRecord(
                record.missileId(), record.dimensionId(), record.entityTypeId(), record.launchItemId(),
                record.targetX(), record.targetZ(), record.phase(), record.impactPos(),
                level.getGameTime(), record.launchStack(), entityTag));
        setDirty();
    }

    /** False means the UUID already delivered or was explicitly terminated. */
    public boolean claimImpact(ServerLevel level, MissileBaseEntity missile, BlockPos impactPos) {
        FlightRecord record = records.get(missile.getUUID());
        if (record == null) {
            activate(level, missile);
            record = records.get(missile.getUUID());
        }
        if (record == null || record.phase().terminal()) return false;
        replace(record, Phase.IMPACT_CLAIMED, impactPos.immutable(), level.getGameTime());
        return true;
    }

    public void complete(ServerLevel level, UUID id) {
        transitionTerminal(level, id, Phase.COMPLETE);
    }

    public void destroyed(ServerLevel level, UUID id) {
        transitionTerminal(level, id, Phase.DESTROYED);
    }

    public void abort(ServerLevel level, UUID id) {
        transitionTerminal(level, id, Phase.ABORTED);
    }

    private void transitionTerminal(ServerLevel level, UUID id, Phase phase) {
        FlightRecord record = records.get(id);
        if (record == null) return;
        // IMPACT_CLAIMED is already terminal for duplicate suppression but may advance to COMPLETE.
        if (record.phase() == Phase.COMPLETE || record.phase() == Phase.DESTROYED || record.phase() == Phase.ABORTED) return;
        replace(record, phase, record.impactPos(), level.getGameTime());
        pruneTerminalRecords();
    }

    public boolean permitsEntity(ServerLevel level, MissileBaseEntity missile) {
        FlightRecord record = records.get(missile.getUUID());
        if (record == null) return true;
        if (!record.dimensionId().equals(level.dimension().location())) return false;
        return !record.phase().terminal();
    }

    public Optional<FlightRecord> find(UUID id) {
        return Optional.ofNullable(records.get(id));
    }

    public Map<UUID, FlightRecord> records() {
        return Map.copyOf(records);
    }

    private void replace(FlightRecord record, Phase phase, @org.jetbrains.annotations.Nullable BlockPos impact,
                         long gameTime) {
        records.put(record.missileId(), new FlightRecord(
                record.missileId(), record.dimensionId(), record.entityTypeId(), record.launchItemId(),
                record.targetX(), record.targetZ(), phase, impact, gameTime,
                record.launchStack(), record.entityData()));
        setDirty();
    }

    private static CompoundTag saveEntity(MissileBaseEntity missile) {
        CompoundTag entityTag = new CompoundTag();
        if (!missile.save(entityTag)) return new CompoundTag();
        return entityTag;
    }

    private static void tickRecovery(MinecraftServer server) {
        RecoveryState state = RECOVERY.get(server);
        if (state == null || --state.delayTicks > 0) return;

        if (!state.chunksRequested) {
            requestRecoveryChunks(server);
            state.chunksRequested = true;
            state.delayTicks = RECOVERY_CHUNK_SETTLE_TICKS;
            return;
        }

        recoverMissingEntities(server);
        RECOVERY.remove(server);
    }

    private static void requestRecoveryChunks(MinecraftServer server) {
        MissileFlightSavedData data = get(server);
        int requested = 0;
        for (FlightRecord record : data.records.values()) {
            if (record.phase().terminal()) continue;
            ServerLevel level = level(server, record.dimensionId());
            BlockPos position = entityPosition(record.entityData()).orElse(null);
            if (level == null || position == null || level.getEntity(record.missileId()) != null) continue;
            level.getChunkAt(position);
            requested++;
        }
        if (requested > 0) {
            MainRegistry.LOGGER.info("Requested {} missile recovery chunks", requested);
        }
    }

    private static void recoverMissingEntities(MinecraftServer server) {
        MissileFlightSavedData data = get(server);
        int present = 0;
        int recovered = 0;
        int unavailable = 0;
        for (FlightRecord record : data.records.values().stream().toList()) {
            if (record.phase().terminal()) continue;
            ServerLevel level = level(server, record.dimensionId());
            if (level == null || record.entityData().isEmpty()) {
                unavailable++;
                MainRegistry.LOGGER.error(
                        "Cannot recover active missile {}: dimension or versioned entity snapshot is unavailable",
                        record.missileId());
                continue;
            }
            Entity existing = level.getEntity(record.missileId());
            if (existing != null) {
                present++;
                continue;
            }

            CompoundTag snapshot = record.entityData().copy();
            // The ledger identity is authoritative even if a datapack or a manually edited save
            // changed the duplicated values inside the entity snapshot.
            snapshot.putUUID("UUID", record.missileId());
            snapshot.putString("id", record.entityTypeId().toString());
            Entity loaded = EntityType.loadEntityRecursive(snapshot, level, entity -> entity);
            if (!(loaded instanceof MissileBaseEntity missile)
                    || !missile.getUUID().equals(record.missileId())
                    || missile.getType() != BuiltInRegistries.ENTITY_TYPE.get(record.entityTypeId())) {
                unavailable++;
                MainRegistry.LOGGER.error("Rejected invalid recovery snapshot for missile {}", record.missileId());
                continue;
            }

            BlockPos position = missile.blockPosition();
            level.getChunkAt(position);
            if (level.addWithUUID(missile)) {
                recovered++;
                data.snapshot(level, missile);
            } else if (level.getEntity(record.missileId()) != null) {
                // Normal entity loading won the race after our first check.
                present++;
            } else {
                unavailable++;
                MainRegistry.LOGGER.error("Failed to re-add active missile {} from recovery snapshot",
                        record.missileId());
            }
        }
        if (present + recovered + unavailable > 0) {
            MainRegistry.LOGGER.info(
                    "Missile restart recovery finished: present={}, recovered={}, unavailable={}",
                    present, recovered, unavailable);
        }
    }

    private static Optional<BlockPos> entityPosition(CompoundTag entityTag) {
        ListTag position = entityTag.getList("Pos", Tag.TAG_DOUBLE);
        if (position.size() < 3) return Optional.empty();
        double x = position.getDouble(0);
        double y = position.getDouble(1);
        double z = position.getDouble(2);
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) return Optional.empty();
        return Optional.of(BlockPos.containing(x, y, z));
    }

    private static ServerLevel level(MinecraftServer server, ResourceLocation dimensionId) {
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, dimensionId);
        return server.getLevel(key);
    }

    private static final class RecoveryState {
        private int delayTicks;
        private boolean chunksRequested;

        private RecoveryState(int delayTicks) {
            this.delayTicks = delayTicks;
        }
    }

    private void pruneTerminalRecords() {
        long terminal = records.values().stream().filter(record -> record.phase().terminal()).count();
        if (terminal <= MAX_TERMINAL_RECORDS) return;
        records.values().stream()
                .filter(record -> record.phase().terminal())
                .sorted(Comparator.comparingLong(FlightRecord::updatedGameTime))
                .limit(terminal - MAX_TERMINAL_RECORDS)
                .map(FlightRecord::missileId)
                .toList()
                .forEach(records::remove);
        setDirty();
        MainRegistry.LOGGER.info("Pruned completed missile-flight records to {}", MAX_TERMINAL_RECORDS);
    }
}
