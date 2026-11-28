package com.hbm_m.handler;

import com.hbm_m.armormod.item.WeatherCharmItem.Mode;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/** Index of occupied, loaded charm pedestals. Only the server thread accesses it. */
public final class WeatherPedestals {
    public static final int COVERAGE = 100;
    private static final Map<ServerLevel, Map<Long, Map<BlockPos, Mode>>> LEVELS = new WeakHashMap<>();

    private WeatherPedestals() {}

    public static void update(ServerLevel level, BlockPos pos, Mode mode) {
        if (mode == Mode.NONE) {
            var chunks = LEVELS.get(level);
            if (chunks == null) return;
            long key = ChunkPos.asLong(pos);
            var bucket = chunks.get(key);
            if (bucket != null) {
                bucket.remove(pos);
                if (bucket.isEmpty()) chunks.remove(key);
            }
            if (chunks.isEmpty()) LEVELS.remove(level);
        } else {
            LEVELS.computeIfAbsent(level, ignored -> new HashMap<>())
                    .computeIfAbsent(ChunkPos.asLong(pos), ignored -> new HashMap<>())
                    .put(pos.immutable(), mode);
        }
    }

    public static Mode modeAt(ServerLevel level, BlockPos target) {
        var chunks = LEVELS.get(level);
        if (chunks == null) return Mode.NONE;
        Mode best = Mode.NONE;
        // The original checks distance per horizontal axis, not a circular radius or height.
        for (int x = (target.getX() - COVERAGE) >> 4; x <= (target.getX() + COVERAGE) >> 4; x++) {
            for (int z = (target.getZ() - COVERAGE) >> 4; z <= (target.getZ() + COVERAGE) >> 4; z++) {
                var bucket = chunks.get(ChunkPos.asLong(x, z));
                if (bucket == null || level.getChunkSource().getChunkNow(x, z) == null) continue;
                for (var entry : bucket.entrySet()) {
                    var pos = entry.getKey();
                    if (Math.abs(target.getX() - pos.getX()) > COVERAGE
                            || Math.abs(target.getZ() - pos.getZ()) > COVERAGE) continue;
                    if (entry.getValue() == Mode.PREVENT) return Mode.PREVENT;
                    best = Mode.DEFLECT;
                }
            }
        }
        return best;
    }
}
