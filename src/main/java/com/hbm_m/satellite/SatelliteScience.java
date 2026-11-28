package com.hbm_m.satellite;

import com.hbm_m.item.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Science probe with orbital research and a queue of one-circuit assembly kits. */
public final class SatelliteScience extends SatelliteUtility {
    public static final int WORK_PER_CIRCUIT = 3 * 60 * 20;
    public static final int SENSOR_WORK_PER_DISK = 100 * 60 * 60 * 20;
    private static final int FLIGHT_DATA_COOLDOWN = 15 * 60 * 20;

    // Persist flight receipts with the orbital work so a replayed Soyuz ascent cannot add it twice.
    private final Set<UUID> deliveries = new HashSet<>();
    private int assemblers;
    private int queuedKits;
    private int remainingWork = WORK_PER_CIRCUIT;
    private long lastProgressAt;
    private int sensors;
    private int sensorProgress;
    private long researchUpdatedAt;
    private long nextFlightDataAt;
    private boolean orbitDataReady;

    public SatelliteScience() {
        super(Mode.SCIENCE);
    }

    @Override
    public void onOrbit(ServerLevel level, double x, double y, double z) {
        nextFlightDataAt = orbitalTime(level) + FLIGHT_DATA_COOLDOWN;
    }

    SatelliteManager.OrbitResult deliverPart(ServerLevel level, Item payload, UUID deliveryId) {
        if (!deliveries.add(deliveryId)) return SatelliteManager.OrbitResult.ALREADY_ORBITED;

        long now = orbitalTime(level);
        if (payload == ModItems.SAT_SCIENCE_SENSOR.get()) {
            updateResearch(now);
            sensors++;
        } else {
            remainingWork = remainingWorkAt(now);
            lastProgressAt = now;
            if (payload == ModItems.SAT_SCIENCE_ASSEMBLER.get()) assemblers++;
            else queuedKits++;
        }
        markDirty(level);
        return SatelliteManager.OrbitResult.SUCCESS;
    }

    private int remainingWorkAt(long now) {
        if (queuedKits == 0 || assemblers == 0) return remainingWork;
        long elapsed = Math.max(0L, Math.min(WORK_PER_CIRCUIT, now - lastProgressAt));
        return (int) Math.max(0L, remainingWork - elapsed * assemblers);
    }

    public boolean hasCircuitReady(ServerLevel level) {
        return queuedKits > 0 && assemblers > 0 && remainingWorkAt(orbitalTime(level)) == 0;
    }

    public boolean claimCircuit(ServerLevel level) {
        if (!hasCircuitReady(level)) return false;

        // The next kit waits until the finished circuit has been collected.
        queuedKits--;
        remainingWork = WORK_PER_CIRCUIT;
        lastProgressAt = orbitalTime(level);
        markDirty(level);
        return true;
    }

    @Override
    public Component status(ServerLevel level) {
        long now = orbitalTime(level);
        long research = sensorWorkAt(now);
        return assemblyStatus(level).copy().append("\n").append(super.status(level)).append("\n")
                .append(Component.translatable("message.hbm_m.satellite.sensor_status", sensors,
                        (research % SENSOR_WORK_PER_DISK) * 100 / SENSOR_WORK_PER_DISK))
                .append(orbitDataReady || research >= SENSOR_WORK_PER_DISK
                        ? Component.translatable("message.hbm_m.satellite.orbit_data_ready")
                        : Component.empty());
    }

    private Component assemblyStatus(ServerLevel level) {
        if (assemblers == 0) {
            return Component.translatable("message.hbm_m.satellite.assembly_no_module", queuedKits);
        }
        if (queuedKits == 0) {
            return Component.translatable("message.hbm_m.satellite.assembly_idle", assemblers);
        }
        int work = remainingWorkAt(orbitalTime(level));
        if (work == 0) {
            return Component.translatable("message.hbm_m.satellite.assembly_ready", assemblers, queuedKits - 1);
        }
        long workPerSecond = 20L * assemblers;
        long seconds = (work + workPerSecond - 1) / workPerSecond;
        return Component.translatable("message.hbm_m.satellite.assembly_working", assemblers, queuedKits, seconds);
    }

    private long sensorWorkAt(long now) {
        long elapsed = Math.max(0L, now - researchUpdatedAt);
        // Keep the remainder even if the probe has been unobserved for several cycles.
        long ticksInCycle = elapsed % SENSOR_WORK_PER_DISK;
        long work = sensorProgress + ticksInCycle * sensors;
        if (sensors > 0 && elapsed >= SENSOR_WORK_PER_DISK) work += SENSOR_WORK_PER_DISK;
        return work;
    }

    private void updateResearch(long now) {
        long work = sensorWorkAt(now);
        if (work >= SENSOR_WORK_PER_DISK) orbitDataReady = true;
        sensorProgress = (int) (work % SENSOR_WORK_PER_DISK);
        researchUpdatedAt = now;
    }

    /** Returns the replacement for one blank disk, or an empty stack if no transfer occurred. */
    public ItemStack recordData(ServerLevel level, ItemStack blankDisk) {
        if (!blankDisk.is(ModItems.DISK_EMPTY.get()) || blankDisk.getCount() != 1) return ItemStack.EMPTY;
        long now = orbitalTime(level);
        boolean hasOrbitData = orbitDataReady || sensorWorkAt(now) >= SENSOR_WORK_PER_DISK;
        if (!hasOrbitData && now < nextFlightDataAt) return ItemStack.EMPTY;

        updateResearch(now);
        Item output;
        if (hasOrbitData) {
            orbitDataReady = false;
            output = ModItems.DISK_ORBIT_DATA.get();
        } else {
            nextFlightDataAt = now + FLIGHT_DATA_COOLDOWN;
            output = ModItems.DISK_FLIGHT_DATA.get();
        }
        markDirty(level);
        return new ItemStack(output);
    }

    @Override
    public void writeToNBT(CompoundTag tag) {
        super.writeToNBT(tag);
        tag.putInt("assemblers", assemblers);
        tag.putInt("queuedKits", queuedKits);
        tag.putInt("remainingWork", remainingWork);
        tag.putLong("lastProgressAt", lastProgressAt);
        tag.putInt("sensors", sensors);
        tag.putInt("sensorProgress", sensorProgress);
        tag.putLong("researchUpdatedAt", researchUpdatedAt);
        tag.putLong("nextFlightDataAt", nextFlightDataAt);
        tag.putBoolean("orbitDataReady", orbitDataReady);
        ListTag receipts = new ListTag();
        for (UUID delivery : deliveries) {
            CompoundTag receipt = new CompoundTag();
            receipt.putUUID("flightId", delivery);
            receipts.add(receipt);
        }
        tag.put("assemblyDeliveries", receipts);
    }

    @Override
    public void readFromNBT(CompoundTag tag) {
        super.readFromNBT(tag);
        assemblers = Math.max(0, tag.getInt("assemblers"));
        queuedKits = Math.max(0, tag.getInt("queuedKits"));
        remainingWork = tag.contains("remainingWork", Tag.TAG_INT)
                ? Math.max(0, Math.min(WORK_PER_CIRCUIT, tag.getInt("remainingWork")))
                : WORK_PER_CIRCUIT;
        lastProgressAt = tag.getLong("lastProgressAt");
        sensors = Math.max(0, tag.getInt("sensors"));
        sensorProgress = Math.max(0, Math.min(SENSOR_WORK_PER_DISK - 1, tag.getInt("sensorProgress")));
        researchUpdatedAt = tag.getLong("researchUpdatedAt");
        nextFlightDataAt = tag.getLong("nextFlightDataAt");
        orbitDataReady = tag.getBoolean("orbitDataReady");
        deliveries.clear();
        ListTag receipts = tag.getList("assemblyDeliveries", Tag.TAG_COMPOUND);
        for (int i = 0; i < receipts.size(); i++) {
            CompoundTag receipt = receipts.getCompound(i);
            if (receipt.hasUUID("flightId")) deliveries.add(receipt.getUUID("flightId"));
        }
    }

    private static long orbitalTime(ServerLevel level) {
        return level.getServer().overworld().getGameTime();
    }
}
