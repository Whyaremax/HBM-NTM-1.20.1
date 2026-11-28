package com.hbm_m.explosion.service;

import com.hbm_m.bomb.BombEffectProfile;
import net.minecraft.core.BlockPos;

import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Plans immutable in-sphere offsets away from the server thread. It never
 * receives a Level, chunk, block state, entity, registry, or block entity;
 * every world read and mutation remains in {@link ExplosionService}.
 */
final class ExplosionPositionPlanner {
    static final int RAW_CANDIDATES_PER_BATCH = 65_536;

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "HBM-Explosion-Planner");
        thread.setDaemon(true);
        thread.setPriority(Thread.NORM_PRIORITY - 1);
        return thread;
    });

    private ExplosionPositionPlanner() {}

    static CompletableFuture<Batch> submit(int radius, BombEffectProfile profile, long startCursor) {
        return CompletableFuture.supplyAsync(
                () -> plan(radius, profile, startCursor, RAW_CANDIDATES_PER_BATCH), EXECUTOR);
    }

    static Batch plan(int radius, BombEffectProfile profile, long startCursor, int rawLimit) {
        long side = (long) radius * 2L + 1L;
        long total = profile == BombEffectProfile.HORIZONS ? side * side : side * side * side;
        long start = Math.max(0L, Math.min(total, startCursor));
        long end = Math.min(total, start + Math.max(1, rawLimit));
        int capacity = (int) Math.min(Integer.MAX_VALUE, end - start);
        long[] cursorAfter = new long[capacity];
        long[] offsets = new long[capacity];
        int count = 0;
        long radiusSquared = (long) radius * radius;

        for (long cursor = start; cursor < end; cursor++) {
            long value = cursor;
            int dx = (int) (value % side) - radius;
            value /= side;
            int dy;
            int dz;
            long distanceSquared;
            if (profile == BombEffectProfile.HORIZONS) {
                dy = 0;
                dz = (int) value - radius;
                distanceSquared = (long) dx * dx + (long) dz * dz;
            } else {
                dy = (int) (value % side) - radius;
                dz = (int) (value / side) - radius;
                distanceSquared = (long) dx * dx + (long) dy * dy + (long) dz * dz;
            }
            if (distanceSquared > radiusSquared) continue;
            cursorAfter[count] = cursor + 1L;
            offsets[count] = new BlockPos(dx, dy, dz).asLong();
            count++;
        }
        return new Batch(start, end, Arrays.copyOf(cursorAfter, count), Arrays.copyOf(offsets, count));
    }

    record Batch(long startCursor, long endCursor, long[] cursorAfter, long[] packedOffsets) {
        Batch {
            if (cursorAfter.length != packedOffsets.length) {
                throw new IllegalArgumentException("Planner arrays must have equal length");
            }
        }

        int size() {
            return cursorAfter.length;
        }

        BlockPos offset(int index) {
            return BlockPos.of(packedOffsets[index]);
        }
    }
}
