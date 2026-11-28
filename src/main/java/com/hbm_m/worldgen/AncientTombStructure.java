package com.hbm_m.worldgen;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.lib.RefStrings;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

/** A desert monument, winding access stair and sealed scrap vault based on the original Ancient Tomb. */
public final class AncientTombStructure extends Structure {
    public static final Codec<AncientTombStructure> CODEC = simpleCodec(AncientTombStructure::new);
    public static final ResourceKey<Structure> KEY = ResourceKey.create(Registries.STRUCTURE, RefStrings.resourceLocation("ancient_tomb"));
    public static final int VAULT_Y = 20;
    private static final int MAX_TUNNEL = 120;

    public AncientTombStructure(StructureSettings settings) { super(settings); }

    @Override public StructureType<?> type() { return ModWorldGen.ANCIENT_TOMB.get(); }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        if (!ModClothConfig.get().enableAncientTombs) return Optional.empty();
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        // WORLD_SURFACE alone also accepts an ocean surface and can flood the entrance.
        int surface = ctx.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        int ground = ctx.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
        int core = Math.max(VAULT_Y, surface - MAX_TUNNEL);
        if (surface != ground || surface < ctx.chunkGenerator().getSeaLevel() || surface - core < 32
                || core - 5 < ctx.heightAccessor().getMinBuildHeight() || surface + 14 >= ctx.heightAccessor().getMaxBuildHeight()) {
            return Optional.empty();
        }
        BlockPos anchor = new BlockPos(x, surface, z);
        return Optional.of(new GenerationStub(anchor, builder -> builder.addPiece(new TombPiece(anchor, core, ctx.random().nextLong()))));
    }

    /** Piece inputs are persisted; material selection does not depend on chunk generation order. */
    public static final class TombPiece extends StructurePiece {
        private static final int MAX_OFFSET = 25;
        private static final List<BlockPos> RING = makeRing();
        private final BlockPos anchor;
        private final int core;
        private final long palette;

        public TombPiece(BlockPos anchor, int core, long palette) {
            super(ModWorldGen.ANCIENT_TOMB_PIECE.get(), 0, new BoundingBox(anchor.getX() - MAX_OFFSET, core - 5,
                    anchor.getZ() - MAX_OFFSET, anchor.getX() + MAX_OFFSET, anchor.getY() + 14, anchor.getZ() + MAX_OFFSET));
            this.anchor = anchor.immutable();
            this.core = core;
            this.palette = palette;
        }

        TombPiece(CompoundTag tag) {
            super(ModWorldGen.ANCIENT_TOMB_PIECE.get(), tag);
            anchor = BlockPos.of(tag.getLong("Anchor"));
            core = tag.getInt("CoreY");
            palette = tag.getLong("Palette");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
            tag.putLong("Anchor", anchor.asLong());
            tag.putInt("CoreY", core);
            tag.putLong("Palette", palette);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator, RandomSource random,
                                BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
            int y = anchor.getY();
            var air = Blocks.AIR.defaultBlockState();
            var smooth = ModBlocks.CONCRETE_WHITE.get().defaultBlockState();
            var reinforced = ModBlocks.REINFORCED_STONE.get().defaultBlockState();
            var marked = ModBlocks.BRICK_CONCRETE_MARKED.get().defaultBlockState();
            var pillar = ModBlocks.CONCRETE_PILLAR.get().defaultBlockState();
            var steel = ModBlocks.DECO_STEEL.get().defaultBlockState();
            var obsidian = ModBlocks.BRICK_OBSIDIAN.get().defaultBlockState();
            var scrap = ModBlocks.ANCIENT_SCRAP.get().defaultBlockState();
            var gas = ModBlocks.GAS_RADON_TOMB.get().defaultBlockState();

            fill(level, clip, -14, y - 1, -14, 14, y, 14, smooth);
            for (int dy = 1; dy <= 14; dy++) {
                int r = 14 - dy;
                for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                    boolean xWall = Math.abs(x) >= r - 1, zWall = Math.abs(z) >= r - 1;
                    put(level, clip, x, y + dy, z, xWall && zWall ? reinforced : xWall || zWall ? smooth : air);
                }
            }
            for (int x : new int[] {-5, 5}) for (int z : new int[] {-5, 5}) {
                fill(level, clip, x, y + 1, z, x, y + 7, z, pillar);
            }
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int h = y + 1; h <= y + 4; h++) {
                put(level, clip, x, h, z, (h == y + 2 && Math.abs(x) + Math.abs(z) == 2 && x * z == 0)
                        ? marked : weathered(x, h, z));
            }
            int spikes = 36 + Math.floorMod(palette, 15);
            for (int i = 0; i < spikes; i++) {
                double angle = i * (2 * Math.PI / spikes);
                int radius = 20 + variation(i, y, 0, 5);
                int x = (int) Math.round(Math.cos(angle) * radius), z = (int) Math.round(Math.sin(angle) * radius);
                BlockPos column = anchor.offset(x, 0, z);
                if (clip.isInside(column)) {
                    int ground = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, column.getX(), column.getZ());
                    fill(level, clip, x, Math.max(core - 5, ground - 3), z, x, Math.min(y + 14, ground + 3), z, steel);
                }
            }

            var spiral = new ArrayList<BlockPos>();
            var headroom = new HashSet<BlockPos>();
            int rise = y - core + 1;
            int turns = Math.max(1, (rise + 39) / 40), length = turns * RING.size();
            for (int i = 0; i <= length; i++) {
                var horizontal = RING.get(i % RING.size());
                var step = horizontal.atY(y + 1 - i * rise / length);
                spiral.add(step);
                for (int h = 0; h <= 2; h++) headroom.add(step.above(h));
            }
            for (var p : spiral) {
                for (int x = p.getX() - 2; x <= p.getX() + 2; x++) for (int z = p.getZ() - 2; z <= p.getZ() + 2; z++) {
                    if (!inColumn(clip, x, z)) continue;
                    for (int h = p.getY() - 1; h <= p.getY() + 4; h++) put(level, clip, x, h, z, weathered(x, h, z));
                }
            }
            for (var p : spiral) {
                fill(level, clip, p.getX() - 1, p.getY(), p.getZ() - 1, p.getX() + 1, p.getY() + 3, p.getZ() + 1,
                        p.getY() <= core + 10 ? gas : air);
            }
            // Place a walking surface after carving intersecting stair cells. A
            // higher neighbor's side tread must never occupy a lower centerline.
            for (var p : spiral) {
                int floor = p.getY() - 1;
                for (int x = p.getX() - 1; x <= p.getX() + 1; x++) for (int z = p.getZ() - 1; z <= p.getZ() + 1; z++) {
                    if (inColumn(clip, x, z) && !headroom.contains(new BlockPos(x, floor, z))) {
                        put(level, clip, x, floor, z, weathered(x, floor, z));
                    }
                }
            }
            fill(level, clip, 10, y + 1, -1, 14, y + 3, 1, air);

            for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) for (int h = -5; h <= 5; h++) {
                int depth = Math.max(Math.abs(h), Math.max(Math.abs(x), Math.abs(z)));
                put(level, clip, x, core + h, z, depth == 5 ? weathered(x, core + h, z) : depth == 4 ? obsidian : scrap);
            }
            // Bridge possible caves between the stair and the vault instead of
            // assuming there is already a floor under the horizontal passage.
            for (int x = 6; x <= 9; x++) for (int z = -2; z <= 2; z++) for (int h = core - 1; h <= core + 3; h++) {
                put(level, clip, x, h, z, weathered(x, h, z));
            }
            fill(level, clip, 4, core, -1, 10, core + 2, 1, gas);
        }

        private int variation(int x, int y, int z, int range) {
            return (int) Math.floorMod(Mth.getSeed(x, y, z) ^ palette, (long) range);
        }

        private BlockState weathered(int x, int y, int z) {
            return switch (variation(x, y, z, 8)) {
                case 0, 1 -> ModBlocks.BRICK_CONCRETE_BROKEN.get().defaultBlockState();
                case 2, 3 -> ModBlocks.BRICK_CONCRETE_CRACKED.get().defaultBlockState();
                default -> ModBlocks.BRICK_CONCRETE.get().defaultBlockState();
            };
        }

        private void fill(WorldGenLevel level, BoundingBox clip, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
            for (int x = Math.max(x0, clip.minX() - anchor.getX()); x <= Math.min(x1, clip.maxX() - anchor.getX()); x++) {
                for (int z = Math.max(z0, clip.minZ() - anchor.getZ()); z <= Math.min(z1, clip.maxZ() - anchor.getZ()); z++) {
                    for (int y = Math.max(y0, clip.minY()); y <= Math.min(y1, clip.maxY()); y++) put(level, clip, x, y, z, state);
                }
            }
        }

        private boolean inColumn(BoundingBox clip, int x, int z) {
            int ax = anchor.getX() + x, az = anchor.getZ() + z;
            return ax >= clip.minX() && ax <= clip.maxX() && az >= clip.minZ() && az <= clip.maxZ();
        }

        private void put(WorldGenLevel level, BoundingBox clip, int x, int y, int z, BlockState state) {
            if (inColumn(clip, x, z) && y >= clip.minY() && y <= clip.maxY()) {
                level.setBlock(new BlockPos(anchor.getX() + x, y, anchor.getZ() + z), state, 2);
            }
        }

        private static List<BlockPos> makeRing() {
            var points = new ArrayList<BlockPos>();
            int x = 10, z = 0;
            // Rasterize a round stair plan into cardinal, player-walkable steps.
            for (int i = 1; i <= 64; i++) {
                double angle = 2 * Math.PI * i / 64;
                int tx = (int) Math.round(10 * Math.cos(angle)), tz = (int) Math.round(10 * Math.sin(angle));
                while (x != tx || z != tz) {
                    points.add(new BlockPos(x, 0, z));
                    if (x != tx) x += Integer.signum(tx - x);
                    else z += Integer.signum(tz - z);
                }
            }
            return List.copyOf(points);
        }
    }
}
