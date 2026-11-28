package com.hbm_m.worldgen;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.lib.RefStrings;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.Optional;

/** The legacy polished-meteor safe room, with its own entrance until the full jigsaw dungeon is ported. */
public final class MeteorVaultStructure extends Structure {
    public static final Codec<MeteorVaultStructure> CODEC = simpleCodec(MeteorVaultStructure::new);
    public static final ResourceKey<Structure> KEY = ResourceKey.create(Registries.STRUCTURE, RefStrings.resourceLocation("meteor_vault"));
    public static final ResourceLocation LOOT = RefStrings.resourceLocation("chests/meteor_vault");
    public static final int VAULT_FLOOR = 32;
    private static final int MAX_SHAFT_DEPTH = 112;

    public MeteorVaultStructure(StructureSettings settings) { super(settings); }

    @Override public StructureType<?> type() { return ModWorldGen.METEOR_VAULT.get(); }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        if (!ModClothConfig.get().enableMeteorVaults) return Optional.empty();
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        var generator = ctx.chunkGenerator();
        int surface = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        int ground = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
        int floor = Math.max(VAULT_FLOOR, surface - MAX_SHAFT_DEPTH);
        if (surface != ground || surface < generator.getSeaLevel() || surface - floor < 12
                || floor < ctx.heightAccessor().getMinBuildHeight() || surface + 3 >= ctx.heightAccessor().getMaxBuildHeight()) {
            return Optional.empty();
        }
        BlockPos anchor = new BlockPos(x, surface, z);
        long seed = ctx.random().nextLong();
        return Optional.of(new GenerationStub(anchor, builder -> builder.addPiece(new VaultPiece(anchor, floor, seed))));
    }

    public static final class VaultPiece extends StructurePiece {
        private final BlockPos anchor;
        private final int floor;
        private final long lootSeed;

        public VaultPiece(BlockPos anchor, int floor, long lootSeed) {
            super(ModWorldGen.METEOR_VAULT_PIECE.get(), 0, new BoundingBox(anchor.getX() - 2, floor, anchor.getZ() - 4,
                    anchor.getX() + 6, anchor.getY() + 3, anchor.getZ() + 2));
            this.anchor = anchor.immutable();
            this.floor = floor;
            this.lootSeed = lootSeed == 0 ? 1 : lootSeed;
        }

        VaultPiece(CompoundTag tag) {
            super(ModWorldGen.METEOR_VAULT_PIECE.get(), tag);
            anchor = BlockPos.of(tag.getLong("Anchor"));
            floor = tag.getInt("Floor");
            lootSeed = tag.getLong("LootSeed");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putLong("Anchor", anchor.asLong());
            tag.putInt("Floor", floor);
            tag.putLong("LootSeed", lootSeed);
        }

        public BlockPos lootPos() { return new BlockPos(anchor.getX(), floor + 1, anchor.getZ() - 2); }

        public BlockPos crabAssemblerPos() { return at(4, floor, -2); }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                                RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
            BlockState polished = ModBlocks.METEOR_POLISHED.get().defaultBlockState();
            BlockState brick = ModBlocks.METEOR_BRICK.get().defaultBlockState();
            BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST);
            BlockState air = Blocks.AIR.defaultBlockState();
            BlockPos chest = lootPos();
            for (int x = -2; x <= 2; x++) for (int z = -4; z <= 0; z++) {
                for (int y = floor; y <= floor + 4; y++) {
                    BlockPos pos = at(x, y, z);
                    if (pos.equals(chest)) continue;
                    boolean door = x == 0 && z == 0 && y > floor && y < floor + 3;
                    boolean wall = Math.abs(x) == 2 || z == -4 || z == 0;
                    put(level, clip, pos, door ? air : wall || y == floor || y == floor + 4 ? polished : air);
                }
            }
            put(level, clip, at(-1, floor + 4, -2), Blocks.GLOWSTONE.defaultBlockState());
            // Wrap the shaft even when it crosses caves; its bottom landing opens into the vault.
            for (int y = floor; y <= anchor.getY() + 1; y++) {
                for (int x = -1; x <= 1; x++) for (int z = 0; z <= 2; z++) {
                    boolean opening = x == 0 && z == 0 && (y == floor + 1 || y == floor + 2);
                    BlockState block = opening ? air : y > floor && x == 0 && z == 1 ? ladder : brick;
                    put(level, clip, at(x, y, z), block);
                }
            }
            // Give the player a side footway to the ladder from the surface.
            put(level, clip, at(0, anchor.getY(), 2), air);
            put(level, clip, at(0, anchor.getY() + 1, 2), air);
            put(level, clip, at(0, anchor.getY() + 2, 0), ModBlocks.METEOR.get().defaultBlockState());
            put(level, clip, at(0, anchor.getY() + 3, 0), ModBlocks.METEOR.get().defaultBlockState());
            if (clip.isInside(chest) && !level.getBlockState(chest).is(Blocks.CHEST)) {
                level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), 2);
                if (level.getBlockEntity(chest) instanceof ChestBlockEntity inventory) inventory.setLootTable(LOOT, lootSeed);
            }
            // Old saved pieces have their original, smaller bounds. Keep those rooms unchanged.
            if (getBoundingBox().maxX() >= anchor.getX() + 6) {
                BlockPos assembler = crabAssemblerPos();
                for (int x = 3; x <= 6; x++) for (int z = -4; z <= 0; z++) for (int y = floor; y <= floor + 4; y++) {
                    BlockPos pos = at(x, y, z);
                    if (pos.equals(assembler)) continue;
                    boolean edge = x == 6 || z == -4 || z == 0 || y == floor || y == floor + 4;
                    put(level, clip, pos, edge ? brick : air);
                }
                // A breakable barrier keeps the original loot room safe; the side bay is optional.
                put(level, clip, at(2, floor + 1, -2), ModBlocks.METEOR_BRICK_CHISELED.get().defaultBlockState());
                put(level, clip, at(2, floor + 2, -2), ModBlocks.METEOR_BRICK_CHISELED.get().defaultBlockState());
                put(level, clip, at(4, floor + 4, -2), Blocks.GLOWSTONE.defaultBlockState());
                if (clip.isInside(assembler)) {
                    var block = ModBlocks.METEOR_SPAWNER.get();
                    put(level, clip, assembler, block.defaultBlockState());
                    level.scheduleTick(assembler, block, com.hbm_m.block.generic.CyberCrabAssemblerBlock.INTERVAL);
                }
            }
        }

        private BlockPos at(int x, int y, int z) { return new BlockPos(anchor.getX() + x, y, anchor.getZ() + z); }
        private static void put(WorldGenLevel level, BoundingBox clip, BlockPos pos, BlockState state) {
            if (clip.isInside(pos)) level.setBlock(pos, state, 2);
        }
    }
}
