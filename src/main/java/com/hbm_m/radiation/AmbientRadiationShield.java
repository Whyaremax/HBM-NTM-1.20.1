package com.hbm_m.radiation;

import com.hbm_m.block.DefenseMaterial;
import com.hbm_m.block.generic.CoriumBlock;
import com.hbm_m.block.generic.WatzMudBlock;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Local shelter over the coarse chunk/biome ambient field; it never edits stored radiation. */
public final class AmbientRadiationShield {
    private static final int RADIUS = 8;
    private static final int MAX_INTERIOR = 512;
    private static final int MAX_CACHED_POSITIONS = 4_096;
    private static final Direction[] SIDES = Direction.values();
    private static final Map<ServerLevel, Cache> CACHES = new WeakHashMap<>();

    private AmbientRadiationShield() {}

    private static final class Cache {
        long epoch = Long.MIN_VALUE;
        final Long2FloatOpenHashMap results = new Long2FloatOpenHashMap();
    }

    public static float apply(Level level, BlockPos pos, float ambient) {
        if (ambient <= 0F || !(level instanceof ServerLevel server)) return ambient;
        var cache = CACHES.computeIfAbsent(server, ignored -> new Cache());
        long epoch = server.getGameTime() / 5L;
        if (cache.epoch != epoch) {
            cache.epoch = epoch;
            cache.results.clear();
        }
        long key = pos.asLong();
        float transmission = cache.results.getOrDefault(key, -1F);
        if (transmission < 0F) {
            transmission = transmission(server, pos);
            if (cache.results.size() < MAX_CACHED_POSITIONS) cache.results.put(key, transmission);
        }
        return ambient * transmission;
    }

    private static float transmission(ServerLevel level, BlockPos center) {
        var cursor = new BlockPos.MutableBlockPos();
        // Open terrain almost always fails on the first axis. Only a candidate
        // enclosed room pays for the bounded search around corners and holes.
        for (Direction side : SIDES) {
            cursor.set(center);
            boolean hit = false;
            for (int distance = 0; distance <= RADIUS; distance++) {
                BlockState state = loadedState(level, cursor);
                if (state == null) return 1F;
                if (shielding(level, cursor, state) > 0F) {
                    hit = true;
                    break;
                }
                cursor.move(side);
            }
            if (!hit) return 1F;
        }

        // Any six-connected leak invalidates the shelter. The weakest full
        // shielding block on the enclosure determines the gameplay attenuation.
        long[] open = new long[MAX_INTERIOR];
        LongOpenHashSet seen = new LongOpenHashSet();
        open[0] = center.asLong();
        seen.add(open[0]);
        int size = 1;
        float weakest = 1F;
        for (int i = 0; i < size; i++) {
            long current = open[i];
            int x = BlockPos.getX(current);
            int y = BlockPos.getY(current);
            int z = BlockPos.getZ(current);
            cursor.set(x, y, z);
            BlockState contents = loadedState(level, cursor);
            if (contents == null || hasContaminatedMaterial(contents)) return 1F;
            for (Direction side : SIDES) {
                cursor.set(x + side.getStepX(), y + side.getStepY(), z + side.getStepZ());
                if (!seen.add(cursor.asLong())) continue;
                BlockState state = loadedState(level, cursor);
                if (state == null) return 1F;
                float strength = shielding(level, cursor, state);
                if (strength > 0F) {
                    weakest = Math.min(weakest, strength);
                    continue;
                }
                if (size == MAX_INTERIOR || Math.abs(cursor.getX() - center.getX()) > RADIUS
                        || Math.abs(cursor.getY() - center.getY()) > RADIUS
                        || Math.abs(cursor.getZ() - center.getZ()) > RADIUS) return 1F;
                open[size++] = cursor.asLong();
            }
        }
        return 1F - weakest;
    }

    private static boolean hasContaminatedMaterial(BlockState state) {
        return state.getBlock() instanceof CoriumBlock || state.getBlock() instanceof WatzMudBlock;
    }

    private static float shielding(ServerLevel level, BlockPos pos, BlockState state) {
        DefenseMaterial material = DefenseMaterial.of(state);
        return material != null && material.shielding() > 0F
                && (material == DefenseMaterial.BUNKER_DOOR ? DefenseMaterial.closedBunkerDoor(level, pos, state)
                : state.isCollisionShapeFullBlock(level, pos))
                ? material.shielding() : 0F;
    }

    private static BlockState loadedState(ServerLevel level, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos)) return null;
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk == null ? null : chunk.getBlockState(pos);
    }
}
