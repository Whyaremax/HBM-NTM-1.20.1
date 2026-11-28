package com.hbm_m.satellite;

import com.hbm_m.bomb.BombEffectProfile;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Persistent, server-authoritative orbital weapon state machine.
 *
 * <p>A strike spends a configurable number of ticks drawing its visible beam,
 * then submits one deterministic UUID to the shared resumable explosion
 * service. No client packet is allowed to detonate terrain directly.</p>
 */
public final class OrbitalStrikeService extends SavedData {
    public static final int DATA_VERSION = 2;
    private static final String DATA_NAME = "hbm_modernized_orbital_strikes";
    private static final int MAX_ACTIVE_STRIKES = 128;
    private static final int TICKET_RADIUS = 2;
    private static final TicketType<UUID> STRIKE_TICKET = TicketType.create(
            "hbm_m_orbital_strike", Comparator.comparing(UUID::toString));

    public enum Kind {
        DEATH_RAY,
        PRECISION_LASER
    }

    public record Strike(UUID id, Kind kind, ResourceLocation dimensionId,
                         BlockPos target, int radius, int remainingTicks) {
        private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("id", id);
            tag.putString("kind", kind.name());
            tag.putString("dimension", dimensionId.toString());
            tag.putLong("target", target.asLong());
            tag.putInt("radius", radius);
            tag.putInt("remainingTicks", remainingTicks);
            return tag;
        }

        private static Strike load(CompoundTag tag) {
            ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("dimension"));
            if (dimension == null) throw new IllegalArgumentException("Invalid orbital strike dimension");
            Kind kind;
            try {
                kind = Kind.valueOf(tag.getString("kind"));
            } catch (IllegalArgumentException error) {
                throw new IllegalArgumentException("Invalid orbital strike kind", error);
            }
            ModClothConfig config = ModClothConfig.get();
            int configuredRadius = kind == Kind.DEATH_RAY
                    ? config.orbitalDeathRayRadius : config.orbitalPrecisionLaserRadius;
            int radius = tag.contains("radius") ? tag.getInt("radius") : configuredRadius;
            radius = Math.max(1, Math.min(radius, config.maxWeaponRadius));
            return new Strike(tag.getUUID("id"), kind, dimension,
                    BlockPos.of(tag.getLong("target")), radius,
                    Math.max(0, tag.getInt("remainingTicks")));
        }
    }

    private final Map<UUID, Strike> active = new LinkedHashMap<>();

    public static OrbitalStrikeService get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                OrbitalStrikeService::load, OrbitalStrikeService::new, DATA_NAME);
    }

    public static OrbitalStrikeService load(CompoundTag tag) {
        int version = tag.getInt("dataVersion");
        if (version < 1 || version > DATA_VERSION) {
            throw new IllegalArgumentException("Unsupported orbital strike data version " + version);
        }
        OrbitalStrikeService service = new OrbitalStrikeService();
        ListTag list = tag.getList("strikes", CompoundTag.TAG_COMPOUND);
        for (int index = 0; index < list.size(); index++) {
            try {
                Strike strike = Strike.load(list.getCompound(index));
                service.active.putIfAbsent(strike.id(), strike);
            } catch (IllegalArgumentException error) {
                MainRegistry.LOGGER.warn("Skipping malformed orbital strike record {}", index, error);
            }
        }
        return service;
    }

    public UUID queue(ServerLevel level, Kind kind, BlockPos target) {
        if (!ModClothConfig.get().enableOrbitalWeapons || active.size() >= MAX_ACTIVE_STRIKES) return null;
        UUID id = UUID.randomUUID();
        int chargeTicks = Math.max(1, ModClothConfig.get().orbitalStrikeChargeTicks);
        ModClothConfig config = ModClothConfig.get();
        int configuredRadius = kind == Kind.DEATH_RAY
                ? config.orbitalDeathRayRadius : config.orbitalPrecisionLaserRadius;
        int radius = Math.max(1, Math.min(configuredRadius, config.maxWeaponRadius));
        active.put(id, new Strike(id, kind, level.dimension().location(),
                target.immutable(), radius, chargeTicks));
        setDirty();
        MainRegistry.LOGGER.info(
                "Queued orbital strike {} kind={} dimension={} target={} radius={} chargeTicks={}",
                id, kind, level.dimension().location(), target, radius, chargeTicks);
        return id;
    }

    public void tick(MinecraftServer server) {
        if (active.isEmpty()) return;
        boolean changed = false;
        for (Strike strike : List.copyOf(active.values())) {
            ServerLevel level = level(server, strike.dimensionId());
            if (level == null) continue;
            ChunkPos chunk = new ChunkPos(strike.target());
            level.getChunkSource().addRegionTicket(STRIKE_TICKET, chunk, TICKET_RADIUS, strike.id());
            renderBeam(level, strike);

            int remaining = strike.remainingTicks() - 1;
            if (remaining > 0) {
                active.put(strike.id(), new Strike(strike.id(), strike.kind(), strike.dimensionId(),
                        strike.target(), strike.radius(), remaining));
            } else {
                submit(level, strike);
                active.remove(strike.id());
                level.getChunkSource().removeRegionTicket(STRIKE_TICKET, chunk, TICKET_RADIUS, strike.id());
            }
            changed = true;
        }
        if (changed) setDirty();
    }

    private static void renderBeam(ServerLevel level, Strike strike) {
        int elapsed = Math.max(0, ModClothConfig.get().orbitalStrikeChargeTicks - strike.remainingTicks());
        if ((elapsed & 1) != 0) return;
        double x = strike.target().getX() + 0.5D;
        double z = strike.target().getZ() + 0.5D;
        int bottom = strike.target().getY();
        int top = Math.min(level.getMaxBuildHeight() - 1, bottom + 192);
        int step = strike.kind() == Kind.DEATH_RAY ? 4 : 8;
        for (int y = bottom; y <= top; y += step) {
            level.sendParticles(strike.kind() == Kind.DEATH_RAY
                            ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK,
                    x, y + 0.5D, z, 1, 0.04D, step * 0.25D, 0.04D, 0.0D);
        }
        level.sendParticles(ParticleTypes.FLASH, x, bottom + 0.5D, z,
                1, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    private static void submit(ServerLevel level, Strike strike) {
        ModClothConfig config = ModClothConfig.get();
        int radius = Math.max(1, Math.min(strike.radius(), config.maxWeaponRadius));
        ResourceLocation payload = ResourceLocation.fromNamespaceAndPath(RefStrings.MODID,
                strike.kind() == Kind.DEATH_RAY ? "orbital_death_ray" : "orbital_precision_laser");

        if (strike.kind() == Kind.PRECISION_LASER) {
            AABB damageArea = new AABB(strike.target()).inflate(Math.max(3, radius));
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, damageArea)) {
                entity.hurt(level.damageSources().magic(), 1_000.0F);
            }
        }

        level.playSound(null, strike.target(), ModSounds.MUKE_EXPLOSION.get(),
                SoundSource.HOSTILE, strike.kind() == Kind.DEATH_RAY ? 25.0F : 8.0F,
                strike.kind() == Kind.DEATH_RAY ? 0.9F : 1.35F);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                strike.target().getX() + 0.5D, strike.target().getY() + 0.5D,
                strike.target().getZ() + 0.5D,
                strike.kind() == Kind.DEATH_RAY ? 8 : 2, radius * 0.15D, 1.0D,
                radius * 0.15D, 0.0D);

        ExplosionService.get(level.getServer()).enqueueScenarioWithId(
                strike.id(), level, payload, strike.target(), radius,
                true, false, false, false, -1,
                false, false, strike.kind() == Kind.DEATH_RAY,
                BombEffectProfile.STANDARD);
        MainRegistry.LOGGER.info("Orbital strike {} submitted shared explosion job radius={}", strike.id(), radius);
    }

    public boolean cancel(MinecraftServer server, UUID id) {
        Strike strike = active.remove(id);
        if (strike == null) return false;
        ServerLevel level = level(server, strike.dimensionId());
        if (level != null) {
            level.getChunkSource().removeRegionTicket(STRIKE_TICKET,
                    new ChunkPos(strike.target()), TICKET_RADIUS, strike.id());
        }
        setDirty();
        return true;
    }

    public Collection<Strike> strikes() {
        return List.copyOf(active.values());
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("dataVersion", DATA_VERSION);
        ListTag list = new ListTag();
        active.values().forEach(strike -> list.add(strike.save()));
        tag.put("strikes", list);
        return tag;
    }

    private static ServerLevel level(MinecraftServer server, ResourceLocation dimensionId) {
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, dimensionId));
    }
}
