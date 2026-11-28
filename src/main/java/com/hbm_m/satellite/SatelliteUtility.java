package com.hbm_m.satellite;

import api.hbm_m.entity.IRadarDetectable;
import com.hbm_m.radiation.ChunkRadiationManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/** Useful coordinate actions for the non-weapon legacy satellite payloads. */
public class SatelliteUtility extends Satellite {
    private static final TagKey<Block> FORGE_ORES = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("forge", "ores"));

    public enum Mode {
        MAPPER,
        SCANNER,
        RADAR,
        RESONATOR,
        RELAY,
        DETECTOR,
        RAY_SCAN,
        SCIENCE
    }

    private final Mode mode;
    private int targetX;
    private int targetZ;

    public SatelliteUtility(Mode mode) {
        this.mode = mode;
    }

    @Override
    public void writeToNBT(CompoundTag nbt) {
        nbt.putInt("targetX", targetX);
        nbt.putInt("targetZ", targetZ);
    }

    @Override
    public void readFromNBT(CompoundTag nbt) {
        targetX = nbt.getInt("targetX");
        targetZ = nbt.getInt("targetZ");
    }

    @Override
    public void onCoordAction(ServerLevel level, Player player, int x, int y, int z) {
        targetX = x;
        targetZ = z;
        markDirty(level);
        switch (mode) {
            case MAPPER -> map(level, player, x, z);
            case SCANNER -> scan(level, player, x, z);
            case RADAR -> radar(level, player, x, z);
            case RESONATOR -> teleport(level, player, x, y, z);
            case RELAY -> relay(level, player, x, y, z);
            case DETECTOR -> detector(level, player, x, y, z);
            case RAY_SCAN -> rayScan(level, player, x, y, z);
            case SCIENCE -> science(level, player, x, z);
        }
    }

    @Override
    public Component status(ServerLevel level) {
        return Component.translatable("message.hbm_m.satellite.utility_status",
                mode.name(), targetX, targetZ);
    }

    private static void map(ServerLevel level, Player player, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos pos = new BlockPos(x, surface, z);
        ResourceLocation biome = level.registryAccess().registryOrThrow(Registries.BIOME)
                .getKey(level.getBiome(pos).value());
        List<String> visible = new ArrayList<>();
        for (ServerPlayer candidate : level.players()) {
            double dx = candidate.getX() - x;
            double dz = candidate.getZ() - z;
            if (dx * dx + dz * dz <= 250D * 250D && level.canSeeSky(candidate.blockPosition())) {
                visible.add(candidate.getGameProfile().getName());
            }
        }
        player.sendSystemMessage(Component.translatable("message.hbm_m.satellite.mapper_result",
                x, z, surface, biome == null ? "unknown" : biome.toString(),
                visible.isEmpty() ? "none" : String.join(", ", visible)));
    }

    private static void scan(ServerLevel level, Player player, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        int ores = 0;
        String deepest = "none";
        int deepestY = level.getMaxBuildHeight();
        // Nine columns are deterministic and bounded (~3,500 reads in the
        // overworld), unlike scanning an entire chunk synchronously.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
                    BlockState state = level.getBlockState(new BlockPos(x + dx, y, z + dz));
                    if (state.is(FORGE_ORES)) {
                        ores++;
                        if (y < deepestY) {
                            deepestY = y;
                            deepest = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
                        }
                    }
                }
            }
        }
        player.sendSystemMessage(Component.translatable("message.hbm_m.satellite.scanner_result",
                x, z, ores, deepest, deepestY == level.getMaxBuildHeight() ? "n/a" : deepestY));
    }

    private static void radar(ServerLevel level, Player player, int x, int z) {
        AABB bounds = new AABB(x - 1_000, level.getMinBuildHeight(), z - 1_000,
                x + 1_001, level.getMaxBuildHeight(), z + 1_001);
        int count = 0;
        Entity nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (Entity entity : level.getEntities(player, bounds, entity -> entity instanceof IRadarDetectable)) {
            count++;
            double dx = entity.getX() - x;
            double dz = entity.getZ() - z;
            double distance = dx * dx + dz * dz;
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = entity;
            }
            if (count >= 256) break;
        }
        String nearestText = nearest == null ? "none"
                : ((IRadarDetectable) nearest).getTargetType().name + " @ "
                        + nearest.blockPosition().toShortString();
        player.sendSystemMessage(Component.translatable("message.hbm_m.satellite.radar_result",
                count, nearestText));
    }

    private static void teleport(ServerLevel level, Player player, int x, int y, int z) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        BlockPos requested = new BlockPos(x, y, z);
        if (!level.getWorldBorder().isWithinBounds(requested)) {
            player.sendSystemMessage(Component.translatable("message.hbm_m.satellite.outside_world_border")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        level.getChunk(x >> 4, z >> 4);
        int safeY = y;
        if (safeY < level.getMinBuildHeight() || safeY >= level.getMaxBuildHeight() - 1
                || !level.getBlockState(requested).isAir()
                || !level.getBlockState(requested.above()).isAir()) {
            safeY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        }
        serverPlayer.stopRiding();
        serverPlayer.teleportTo(level, x + 0.5D, safeY, z + 0.5D,
                player.getYRot(), player.getXRot());
        player.sendSystemMessage(Component.translatable("message.hbm_m.satellite.resonator_arrival",
                x, safeY, z));
    }

    private static void relay(ServerLevel level, Player sender, int x, int y, int z) {
        Component message = Component.translatable("message.hbm_m.satellite.relay_message",
                sender.getName(), level.dimension().location().toString(), x, y, z)
                .withStyle(ChatFormatting.AQUA);
        level.getServer().getPlayerList().broadcastSystemMessage(message, false);
    }

    private static void detector(ServerLevel level, Player player, int x, int y, int z) {
        float radiation = ChunkRadiationManager.getRadiation(level, x, y, z);
        player.sendSystemMessage(Component.translatable("message.hbm_m.satellite.detector_result",
                x, z, String.format(java.util.Locale.ROOT, "%.3f", radiation)));
    }

    private static void rayScan(ServerLevel level, Player player, int x, int y, int z) {
        BlockState state = level.getBlockState(new BlockPos(x, y, z));
        player.sendSystemMessage(Component.translatable("message.hbm_m.satellite.ray_scan_result",
                BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(), x, y, z,
                state.getLightEmission()));
    }

    private static void science(ServerLevel level, Player player, int x, int z) {
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        BlockPos pos = new BlockPos(x, surface, z);
        ResourceLocation biome = level.registryAccess().registryOrThrow(Registries.BIOME)
                .getKey(level.getBiome(pos).value());
        player.sendSystemMessage(Component.translatable("message.hbm_m.satellite.science_result",
                biome == null ? "unknown" : biome.toString(), surface,
                level.getSeaLevel(), level.dimension().location().toString()));
    }
}
