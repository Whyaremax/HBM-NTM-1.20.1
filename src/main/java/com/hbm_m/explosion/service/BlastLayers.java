package com.hbm_m.explosion.service;

import com.hbm_m.block.DefenseMaterial;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Center-out cube shells, clipped to the blast sphere. Each voxel inherits the
 * resistance paid at one inward neighbor and adds its own cover. No terrain rays
 * or world reads on worker threads. Only two shells plus broken armor survive a step.
 */
public final class BlastLayers {
    private static final int STOP = 65535;
    private int shell = -1;
    private short[] prior, current, spare;
    private final Long2IntOpenHashMap broken = new Long2IntOpenHashMap();

    static long cube(int side) { return (long) side * side * side; }
    static long start(int radius) { return radius == 0 ? 0 : cube(2 * radius - 1); }
    static int size(int radius) { return (int) (cube(2 * radius + 1) - start(radius)); }
    static int radius(BlockPos pos) { return Math.max(Math.abs(pos.getX()), Math.max(Math.abs(pos.getY()), Math.abs(pos.getZ()))); }

    BlockPos offset(long cursor) {
        int r = Math.max(0, shell);
        // Normal processing advances at most one shell; cursor lookup after an
        // explicit advance or on an old checkpoint can jump more than one.
        if (cursor < start(r) || cursor >= start(r + 1)) {
            r = ((int) Math.cbrt(cursor) + 1) / 2;
            while (cursor >= start(r + 1)) r++;
            while (cursor < start(r)) r--;
        }
        if (r == 0) return BlockPos.ZERO;
        int i = (int) (cursor - start(r)), side = 2 * r + 1, inner = side - 2;
        int face = side * side;
        if (i < 2 * face) return new BlockPos(i < face ? -r : r, (i % face) / side - r, i % side - r);
        i -= 2 * face;
        face = inner * side;
        if (i < 2 * face) return new BlockPos((i % face) / side - r + 1, i < face ? -r : r, i % side - r);
        i -= 2 * face;
        face = inner * inner;
        return new BlockPos((i % face) / inner - r + 1, i % inner - r + 1, i < face ? -r : r);
    }

    private static int index(int x, int y, int z, int r) {
        if (r == 0) return 0;
        int side = 2 * r + 1, inner = side - 2;
        if (Math.abs(x) == r) return (x > 0 ? side * side : 0) + (y + r) * side + z + r;
        int base = 2 * side * side;
        if (Math.abs(y) == r) return base + (y > 0 ? inner * side : 0) + (x + r - 1) * side + z + r;
        return base + 2 * inner * side + (z > 0 ? inner * inner : 0) + (x + r - 1) * inner + y + r - 1;
    }

    private static int inward(int coordinate, int r) {
        // Nearest voxel towards the origin; ties mirror across each axis.
        return Integer.signum(coordinate) * ((Math.abs(coordinate) * (r - 1) + r / 2) / r);
    }

    int incoming(BlockPos offset) {
        int r = radius(offset);
        if (r != shell) {
            if (prior != null) spare = prior;
            prior = r == shell + 1 ? current : null;
            current = null;
            shell = r;
        }
        if (prior == null || r == 0) return 0;
        return Short.toUnsignedInt(prior[index(inward(offset.getX(), r), inward(offset.getY(), r),
                inward(offset.getZ(), r), r - 1)]);
    }

    void record(BlockPos offset, int incoming, int resistance, boolean brokenHere) {
        if (incoming != 0 || resistance != 0) {
            if (current == null) {
                int needed = size(shell);
                if (spare != null && spare.length >= needed) {
                    current = spare;
                    java.util.Arrays.fill(current, 0, needed, (short) 0);
                } else current = new short[needed + needed / 8];
                spare = null;
            }
            current[index(offset.getX(), offset.getY(), offset.getZ(), shell)] = (short) Math.min(STOP, incoming + resistance);
        }
        if (brokenHere && resistance > 0) broken.put(offset.asLong(), resistance);
    }

    static float ratedResistance(BlockState state) {
        DefenseMaterial material = DefenseMaterial.of(state);
        if (material != null) return material.resistance();
        return state.is(Blocks.OBSIDIAN) || state.is(Blocks.CRYING_OBSIDIAN) ? state.getBlock().getExplosionResistance() : 0F;
    }

    static int cover(ServerLevel level, BlockPos pos, BlockState state, boolean breaksBedrock) {
        if (state.isAir() || (breaksBedrock && state.is(Blocks.BEDROCK))) return 0;
        float rating = ratedResistance(state);
        if (rating <= 0F && !state.is(BlockTags.FEATURES_CANNOT_REPLACE) && state.getDestroySpeed(level, pos) >= 0F) return 0;
        if (DefenseMaterial.of(state) == DefenseMaterial.BUNKER_DOOR) {
            if (!DefenseMaterial.closedBunkerDoor(level, pos, state)) return 0;
        } else if (!state.isCollisionShapeFullBlock(level, pos)) return 0;
        return rating <= 0F ? STOP : Math.min(STOP, (int) Math.ceil(rating));
    }

    static double pressure(int radius, double distance) {
        double edge = Math.max(0D, 1D - distance / radius);
        return Math.max(1D, 6D * radius * edge * edge);
    }

    /** A small number of entity samples, not one ray per terrain voxel. */
    public static double transmission(ServerLevel level, BlockPos center, Vec3 sample, int radius,
                                      int bedrockRadius, BlastLayers layers) {
        BlockPos end = BlockPos.containing(sample);
        int x = end.getX() - center.getX(), y = end.getY() - center.getY(), z = end.getZ() - center.getZ();
        double available = pressure(radius, Math.sqrt((double) x * x + (double) y * y + (double) z * z));
        double remaining = available;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int r = Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z)));
        int chunkX = Integer.MIN_VALUE, chunkZ = Integer.MIN_VALUE;
        net.minecraft.world.level.chunk.LevelChunk chunk = null;
        while (r > 0) {
            x = inward(x, r); y = inward(y, r); z = inward(z, r); r--;
            pos.set(center.getX() + x, center.getY() + y, center.getZ() + z);
            int cx = pos.getX() >> 4, cz = pos.getZ() >> 4;
            if (cx != chunkX || cz != chunkZ) {
                chunk = level.getChunkSource().getChunkNow(cx, cz);
                chunkX = cx; chunkZ = cz;
            }
            if (chunk == null) return 0D;
            int paid = layers == null || layers.broken.isEmpty() ? 0 : layers.broken.get(BlockPos.asLong(x, y, z));
            boolean cutsBedrock = bedrockRadius > 0 && (long) x * x + (long) y * y + (long) z * z <= (long) bedrockRadius * bedrockRadius;
            remaining -= Math.max(paid, cover(level, pos, chunk.getBlockState(pos), cutsBedrock));
            if (remaining <= 0D) return 0D;
        }
        return remaining / available;
    }

    CompoundTag save() {
        var tag = new CompoundTag();
        tag.putInt("shell", shell);
        tag.putIntArray("prior", encode(prior, shell > 0 ? size(shell - 1) : 0));
        tag.putIntArray("current", encode(current, shell >= 0 ? size(shell) : 0));
        long[] positions = new long[broken.size()];
        int[] resistance = new int[positions.length];
        int i = 0;
        for (var entry : broken.long2IntEntrySet()) {
            positions[i] = entry.getLongKey(); resistance[i++] = entry.getIntValue();
        }
        tag.putLongArray("broken", positions);
        tag.putIntArray("resistance", resistance);
        return tag;
    }

    static BlastLayers load(CompoundTag tag, int radius) {
        var result = new BlastLayers();
        result.shell = tag.getInt("shell");
        if (result.shell < -1 || result.shell > radius) throw new IllegalArgumentException("Invalid blast shell");
        result.prior = decode(tag.getIntArray("prior"), result.shell > 0 ? size(result.shell - 1) : 0);
        result.current = decode(tag.getIntArray("current"), result.shell >= 0 ? size(result.shell) : 0);
        long[] positions = tag.getLongArray("broken");
        int[] resistance = tag.getIntArray("resistance");
        for (int i = 0; i < Math.min(positions.length, resistance.length); i++) {
            if (resistance[i] > 0 && resistance[i] <= STOP) result.broken.put(positions[i], resistance[i]);
        }
        return result;
    }

    private static int[] encode(short[] values, int size) {
        if (values == null) return new int[0];
        IntArrayList runs = new IntArrayList();
        for (int i = 0; i < size;) {
            int start = i++;
            short value = values[start];
            if (value == 0) continue;
            while (i < size && values[i] == value) i++;
            runs.add(start); runs.add(i); runs.add(Short.toUnsignedInt(value));
            // In a highly fragmented shell raw values are smaller than run triples.
            if (runs.size() >= size) {
                int[] raw = new int[size + 1];
                raw[0] = -1;
                for (int j = 0; j < size; j++) raw[j + 1] = Short.toUnsignedInt(values[j]);
                return raw;
            }
        }
        return runs.toIntArray();
    }

    private static short[] decode(int[] encoded, int size) {
        if (encoded.length == 0 || size == 0) return null;
        short[] result = new short[size];
        if (encoded[0] == -1 && encoded.length == size + 1) {
            for (int i = 0; i < size; i++) result[i] = (short) encoded[i + 1];
        } else for (int i = 0; i + 2 < encoded.length; i += 3) {
            int start = encoded[i], end = encoded[i + 1];
            if (0 <= start && start < end && end <= size)
                java.util.Arrays.fill(result, start, end, (short) encoded[i + 2]);
        }
        return result;
    }
}
