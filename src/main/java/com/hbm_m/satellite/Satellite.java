package com.hbm_m.satellite;

import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Runtime instance of one satellite in orbit.
 *
 * <p>The 1.7.10 implementation serialized an index into a mutable Java class
 * list.  That made saves depend on registration order.  Modern satellites use
 * stable, versioned resource IDs while keeping the published payload item IDs.
 * The registry is deliberately code-owned: datapacks may tune HBM content, but
 * cannot turn arbitrary third-party items into orbital weapons.</p>
 */
public abstract class Satellite {

    public static final ResourceLocation MAPPER = id("satellite/mapper");
    public static final ResourceLocation SCANNER = id("satellite/scanner");
    public static final ResourceLocation RADAR = id("satellite/radar");
    public static final ResourceLocation DEATH_RAY = id("satellite/death_ray");
    public static final ResourceLocation RESONATOR = id("satellite/resonator");
    public static final ResourceLocation RELAY = id("satellite/relay");
    public static final ResourceLocation ASTEROID_MINER = id("satellite/asteroid_miner");
    public static final ResourceLocation LUNAR_MINER = id("satellite/lunar_miner");
    public static final ResourceLocation HORIZONS = id("satellite/horizons");
    public static final ResourceLocation PRECISION_LASER = id("satellite/precision_laser");
    public static final ResourceLocation DETECTOR = id("satellite/detector");
    public static final ResourceLocation RAY_SCAN = id("satellite/ray_scan");
    public static final ResourceLocation SCIENCE = id("satellite/science");

    public record Type(ResourceLocation id, Item payloadItem,
                       Supplier<? extends Satellite> factory, boolean requiresLander) { }

    private static final Map<ResourceLocation, Type> TYPES = new LinkedHashMap<>();
    private static final Map<Item, Type> ITEM_TYPES = new LinkedHashMap<>();
    private static boolean registered;

    private ResourceLocation registryId;

    public static synchronized void register() {
        if (registered) return;
        registered = true;

        // Keep this order aligned with the original XSatelliteRegistry IDs for
        // documentation and diagnostics. New saves never depend on the order.
        registerType(MAPPER, ModItems.SAT_MAPPER.get(),
                () -> new SatelliteUtility(SatelliteUtility.Mode.MAPPER), false);
        registerType(SCANNER, ModItems.SAT_DEPTH_SCANNER.get(),
                () -> new SatelliteUtility(SatelliteUtility.Mode.SCANNER), false);
        registerType(RADAR, ModItems.SAT_RADAR.get(),
                () -> new SatelliteUtility(SatelliteUtility.Mode.RADAR), false);
        registerType(DEATH_RAY, ModItems.SAT_LASER.get(), SatelliteDeathRay::new, false);
        registerType(RESONATOR, ModItems.SAT_RESONATOR.get(),
                () -> new SatelliteUtility(SatelliteUtility.Mode.RESONATOR), false);
        registerType(RELAY, ModItems.SAT_RELAY.get(),
                () -> new SatelliteUtility(SatelliteUtility.Mode.RELAY), false);
        registerType(ASTEROID_MINER, ModItems.SAT_MINER.get(),
                () -> new SatelliteMiner(false), false);
        registerType(LUNAR_MINER, ModItems.SAT_LUNAR_MINER.get(),
                () -> new SatelliteMiner(true), true);
        registerType(HORIZONS, ModItems.SAT_GERALD.get(), SatelliteHorizons::new, true);
        registerType(PRECISION_LASER, ModItems.SAT_PRECISION_LASER.get(),
                SatellitePrecisionLaser::new, false);
        registerType(DETECTOR, ModItems.SAT_DETECTOR.get(),
                () -> new SatelliteUtility(SatelliteUtility.Mode.DETECTOR), false);
        registerType(RAY_SCAN, ModItems.SAT_RAY_SCAN.get(),
                () -> new SatelliteUtility(SatelliteUtility.Mode.RAY_SCAN), false);
        registerType(SCIENCE, ModItems.SAT_SCIENCE.get(), SatelliteScience::new, false);
    }

    private static void registerType(ResourceLocation id, Item item,
                                     Supplier<? extends Satellite> factory,
                                     boolean requiresLander) {
        Type type = new Type(id, item, factory, requiresLander);
        if (TYPES.putIfAbsent(id, type) != null) {
            throw new IllegalStateException("Duplicate satellite type " + id);
        }
        if (ITEM_TYPES.putIfAbsent(item, type) != null) {
            throw new IllegalStateException("Duplicate satellite payload item " + item);
        }
    }

    public static Optional<Type> type(ResourceLocation id) {
        register();
        return Optional.ofNullable(TYPES.get(id));
    }

    public static Optional<Type> type(Item item) {
        register();
        return Optional.ofNullable(ITEM_TYPES.get(item));
    }

    public static Collection<Type> types() {
        register();
        return java.util.List.copyOf(TYPES.values());
    }

    public static boolean isPayload(Item item) {
        return type(item).isPresent();
    }

    public static boolean requiresLander(Item item) {
        return type(item).map(Type::requiresLander).orElse(false);
    }

    public static Satellite create(ResourceLocation id) {
        Type type = type(id).orElse(null);
        if (type == null) return null;
        try {
            Satellite satellite = type.factory().get();
            satellite.registryId = type.id();
            return satellite;
        } catch (RuntimeException error) {
            MainRegistry.LOGGER.error("Failed to instantiate satellite type {}", id, error);
            return null;
        }
    }

    /** Migration for the only published pre-versioned modern orbital save. */
    static Satellite createPreVersionedModern(int oldId) {
        return oldId == 0 ? create(HORIZONS) : null;
    }

    public final ResourceLocation getRegistryId() {
        if (registryId == null) {
            throw new IllegalStateException("Satellite instance was not created by its registry");
        }
        return registryId;
    }

    public void writeToNBT(CompoundTag nbt) { }

    public void readFromNBT(CompoundTag nbt) { }

    /** Called once after the payload is atomically admitted to the orbital map. */
    public void onOrbit(ServerLevel level, double x, double y, double z) { }

    /** Called by a matching-frequency coordinate designator. */
    public void onCoordAction(ServerLevel level, Player player, int x, int y, int z) {
        player.sendSystemMessage(Component.translatable("message.hbm_m.satellite.no_coordinate_action"));
    }

    /** Human-readable status used by the handheld satellite interface. */
    public Component status(ServerLevel level) {
        return Component.translatable("message.hbm_m.satellite.status_ready", getRegistryId().toString());
    }

    protected final void markDirty(ServerLevel level) {
        SatelliteManager.get(level).setDirty();
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, path);
    }
}
