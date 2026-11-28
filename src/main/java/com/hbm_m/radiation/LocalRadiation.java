package com.hbm_m.radiation;

import com.hbm_m.block.DefenseMaterial;
import com.hbm_m.config.ModClothConfig;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/** Short-range radiation from actual emitters, distinct from persistent fallout. Server thread only. */
public final class LocalRadiation {
    private static final int RANGE = 12;
    private static final int MAX_RAYS = 64;
    private static final float MAX_RATE = 2500F;
    private static final Map<ServerLevel, Sources> LEVELS = new WeakHashMap<>();

    private record Source(BlockPos pos, Block block, float rate, long expires) {}

    private static final class Sources {
        final Long2ObjectOpenHashMap<Long2ObjectOpenHashMap<Source>> sections = new Long2ObjectOpenHashMap<>();
        final Long2FloatOpenHashMap samples = new Long2FloatOpenHashMap();
        long sampleEpoch = Long.MIN_VALUE;
    }

    private LocalRadiation() {}

    public static void emit(Level world, BlockPos pos, float rate, int ttl) {
        if (!(world instanceof ServerLevel level) || !ModClothConfig.get().enableRadiation
                || !Float.isFinite(rate) || rate <= 0F) return;
        Sources sources = LEVELS.computeIfAbsent(level, ignored -> new Sources());
        Block block = level.getBlockState(pos).getBlock();
        sources.sections.computeIfAbsent(SectionPos.asLong(pos), ignored -> new Long2ObjectOpenHashMap<>())
                .put(pos.asLong(), new Source(pos.immutable(), block, Math.min(rate, MAX_RATE), level.getGameTime() + ttl));
    }

    static void prune(ServerLevel level) {
        Sources sources = LEVELS.get(level);
        if (sources == null) return;
        long now = level.getGameTime();
        sources.sections.values().removeIf(section -> {
            section.values().removeIf(source -> source.expires() <= now);
            return section.isEmpty();
        });
    }

    static void clear(ServerLevel level) {
        LEVELS.remove(level);
    }

    public static float doseRate(ServerLevel level, BlockPos receptor) {
        if (!ModClothConfig.get().enableRadiation) return 0F;
        Sources sources = LEVELS.get(level);
        if (sources == null || sources.sections.isEmpty()) return 0F;
        long epoch = level.getGameTime() / 5L;
        if (sources.sampleEpoch != epoch) {
            sources.sampleEpoch = epoch;
            sources.samples.clear();
        }
        long key = receptor.asLong();
        float sample = sources.samples.getOrDefault(key, -1F);
        if (sample < 0F) {
            sample = sample(level, receptor, sources);
            if (sources.samples.size() < 4096) sources.samples.put(key, sample);
        }
        return sample;
    }

    private static float sample(ServerLevel level, BlockPos receptor, Sources sources) {
        Vec3 end = Vec3.atCenterOf(receptor);
        long now = level.getGameTime();
        float total = 0F;
        int rays = 0;
        for (int sx = (receptor.getX() - RANGE) >> 4; sx <= (receptor.getX() + RANGE) >> 4; sx++) {
            for (int sz = (receptor.getZ() - RANGE) >> 4; sz <= (receptor.getZ() + RANGE) >> 4; sz++) {
                LevelChunk chunk = null;
                for (int sy = (receptor.getY() - RANGE) >> 4; sy <= (receptor.getY() + RANGE) >> 4; sy++) {
                    var section = sources.sections.get(SectionPos.asLong(sx, sy, sz));
                    if (section == null) continue;
                    if (chunk == null) {
                        chunk = level.getChunkSource().getChunkNow(sx, sz);
                        if (chunk == null) break;
                    }
                    for (Source source : section.values()) {
                        double distanceSqr = source.pos().distSqr(receptor);
                        if (distanceSqr >= RANGE * RANGE || source.expires() <= now
                                || !chunk.getBlockState(source.pos()).is(source.block())) continue;
                        float distance = (float) Math.sqrt(distanceSqr);
                        float rate = source.rate() * (1F - distance / RANGE) / (1F + (float) distanceSqr / 4F);
                        // Dense piles cannot make exposure checking unbounded. Overflow
                        // does not get free shielding when the ray budget is exhausted.
                        if (rays++ < MAX_RAYS) rate *= transmission(level, source.pos(), receptor, end);
                        total += rate;
                        if (total >= MAX_RATE) return MAX_RATE;
                    }
                }
            }
        }
        return total;
    }

    private static float transmission(ServerLevel level, BlockPos source, BlockPos receptor, Vec3 end) {
        if (source.equals(receptor)) return 1F;
        Vec3 start = Vec3.atCenterOf(source);
        float[] remaining = {1F};
        return BlockGetter.traverseBlocks(start, end, remaining, (dose, pos) -> {
            if (pos.equals(source) || pos.equals(receptor)) return null;
            var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null) return dose[0]; // Never load terrain for a radiation sample.
            var state = chunk.getBlockState(pos);
            var material = DefenseMaterial.of(state);
            boolean door = material == DefenseMaterial.BUNKER_DOOR;
            if (material != null && material.shielding() > 0F && (!door || DefenseMaterial.closedBunkerDoor(level, pos, state))
                    && state.getCollisionShape(level, pos).clip(start, end, pos) != null) {
                float thickness = door || state.isCollisionShapeFullBlock(level, pos) ? 1F : 0.5F;
                dose[0] *= 1F - material.shielding() * thickness;
                if (dose[0] < 0.0001F) return 0F;
            }
            return null;
        }, dose -> Mth.clamp(dose[0], 0F, 1F));
    }
}
