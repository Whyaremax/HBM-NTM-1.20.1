package com.hbm_m.satellite;

import com.hbm_m.main.MainRegistry;
import com.hbm_m.item.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Dimension-independent frequency-to-satellite orbital state. */
public final class SatelliteManager extends SavedData {

    public static final int DATA_VERSION = 2;
    public static final int MIN_FREQUENCY = 0;
    public static final int MAX_FREQUENCY = 99_999;
    private static final String DATA_NAME = "hbm_modernized_satellites";

    public enum OrbitResult {
        SUCCESS,
        INVALID_FREQUENCY,
        INVALID_PAYLOAD,
        FREQUENCY_OCCUPIED,
        ALREADY_ORBITED
    }

    private final Map<Integer, Satellite> byFrequency = new LinkedHashMap<>();
    private final Map<Integer, UUID> deploymentIds = new LinkedHashMap<>();

    public static SatelliteManager get(ServerLevel level) {
        return get(level.getServer());
    }

    public static SatelliteManager get(MinecraftServer server) {
        // One orbital map for the whole logical server. A satellite launched in
        // another dimension remains addressable after the player changes worlds.
        return server.overworld().getDataStorage().computeIfAbsent(
                SatelliteManager::load, SatelliteManager::new, DATA_NAME);
    }

    public static SatelliteManager load(CompoundTag nbt) {
        SatelliteManager manager = new SatelliteManager();
        if (!nbt.contains("dataVersion")) {
            manager.loadPreVersionedModern(nbt);
            return manager;
        }

        int version = nbt.getInt("dataVersion");
        if (version < 1 || version > DATA_VERSION) {
            throw new IllegalArgumentException("Unsupported satellite data version " + version);
        }

        ListTag entries = nbt.getList("satellites", Tag.TAG_COMPOUND);
        for (int index = 0; index < entries.size(); index++) {
            CompoundTag entry = entries.getCompound(index);
            ResourceLocation typeId = ResourceLocation.tryParse(entry.getString("type"));
            int frequency = entry.getInt("frequency");
            if (typeId == null || !validFrequency(frequency) || manager.byFrequency.containsKey(frequency)) {
                MainRegistry.LOGGER.warn("Skipping malformed satellite save entry {}", index);
                continue;
            }
            Satellite satellite = Satellite.create(typeId);
            if (satellite == null) {
                MainRegistry.LOGGER.warn("Skipping unavailable satellite type {} at frequency {}", typeId, frequency);
                continue;
            }
            satellite.readFromNBT(entry.getCompound("data"));
            manager.byFrequency.put(frequency, satellite);
            if (entry.hasUUID("deploymentId")) {
                manager.deploymentIds.put(frequency, entry.getUUID("deploymentId"));
            }
        }
        return manager;
    }

    private void loadPreVersionedModern(CompoundTag nbt) {
        int count = nbt.getInt("satCount");
        for (int index = 0; index < count; index++) {
            int frequency = nbt.getInt("sat_freq_" + index);
            Satellite satellite = Satellite.createPreVersionedModern(nbt.getInt("sat_id_" + index));
            if (satellite == null || !validFrequency(frequency) || byFrequency.containsKey(frequency)) continue;
            satellite.readFromNBT(nbt.getCompound("sat_data_" + index));
            byFrequency.put(frequency, satellite);
        }
        if (!byFrequency.isEmpty()) {
            MainRegistry.LOGGER.info("Migrated {} pre-versioned orbital satellite record(s)", byFrequency.size());
            setDirty();
        }
    }

    public boolean isFreqTaken(int frequency) {
        return byFrequency.containsKey(frequency);
    }

    public Satellite getSatFromFreq(int frequency) {
        return byFrequency.get(frequency);
    }

    public Map<Integer, Satellite> satellites() {
        return Map.copyOf(byFrequency);
    }

    private static boolean isSciencePayload(Item item) {
        return item == ModItems.SAT_SCIENCE_ASSEMBLER.get()
                || item == ModItems.ORBITAL_ASSEMBLY_CRYSTAL_CIRCUIT.get()
                || item == ModItems.SAT_SCIENCE_SENSOR.get();
    }

    public static boolean isLaunchPayload(Item item) {
        return Satellite.isPayload(item) || isSciencePayload(item);
    }

    public boolean canOrbit(int frequency, Item payload) {
        if (!validFrequency(frequency)) return false;
        Satellite existing = byFrequency.get(frequency);
        return isSciencePayload(payload) ? existing instanceof SatelliteScience
                : existing == null && Satellite.isPayload(payload);
    }

    public OrbitResult orbit(ServerLevel level, int frequency, Item payload,
                             double x, double y, double z) {
        return orbit(level, frequency, payload, UUID.randomUUID(), x, y, z);
    }

    public OrbitResult orbit(ServerLevel level, int frequency, Item payload, UUID deploymentId,
                             double x, double y, double z) {
        if (!validFrequency(frequency)) return OrbitResult.INVALID_FREQUENCY;
        if (isSciencePayload(payload)) {
            Satellite existing = byFrequency.get(frequency);
            if (existing instanceof SatelliteScience science) {
                return science.deliverPart(level, payload, deploymentId);
            }
            return existing == null ? OrbitResult.INVALID_PAYLOAD : OrbitResult.FREQUENCY_OCCUPIED;
        }
        Satellite.Type type = Satellite.type(payload).orElse(null);
        if (type == null) return OrbitResult.INVALID_PAYLOAD;
        if (byFrequency.containsKey(frequency)) {
            return deploymentId.equals(deploymentIds.get(frequency))
                    ? OrbitResult.ALREADY_ORBITED : OrbitResult.FREQUENCY_OCCUPIED;
        }

        Satellite satellite = Satellite.create(type.id());
        if (satellite == null) return OrbitResult.INVALID_PAYLOAD;
        byFrequency.put(frequency, satellite);
        deploymentIds.put(frequency, deploymentId);
        setDirty();
        satellite.onOrbit(level, x, y, z);
        MainRegistry.LOGGER.info("Orbited satellite type={} frequency={} from dimension={} at [{}, {}, {}]",
                type.id(), frequency, level.dimension().location(), x, y, z);
        return OrbitResult.SUCCESS;
    }

    public boolean remove(int frequency) {
        if (byFrequency.remove(frequency) == null) return false;
        deploymentIds.remove(frequency);
        setDirty();
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag nbt) {
        nbt.putInt("dataVersion", DATA_VERSION);
        ListTag entries = new ListTag();
        byFrequency.forEach((frequency, satellite) -> {
            CompoundTag entry = new CompoundTag();
            entry.putInt("frequency", frequency);
            entry.putString("type", satellite.getRegistryId().toString());
            UUID deploymentId = deploymentIds.get(frequency);
            if (deploymentId != null) entry.putUUID("deploymentId", deploymentId);
            CompoundTag data = new CompoundTag();
            satellite.writeToNBT(data);
            entry.put("data", data);
            entries.add(entry);
        });
        nbt.put("satellites", entries);
        return nbt;
    }

    private static boolean validFrequency(int frequency) {
        return frequency >= MIN_FREQUENCY && frequency <= MAX_FREQUENCY;
    }
}
