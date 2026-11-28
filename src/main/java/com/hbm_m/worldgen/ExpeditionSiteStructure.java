package com.hbm_m.worldgen;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.generic.RedRoomLockBlock;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.lib.RefStrings;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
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

/** Two loot-only survival routes: a military gear cache and a locked underground Red Room. */
public final class ExpeditionSiteStructure extends Structure {
    public static final ResourceLocation GEAR_LOOT = RefStrings.resourceLocation("chests/expedition_gear");
    public static final Codec<ExpeditionSiteStructure> CODEC = RecordCodecBuilder.create(i -> i.group(
            settingsCodec(i), Codec.BOOL.fieldOf("red_room").forGetter(s -> s.redRoom)).apply(i, ExpeditionSiteStructure::new));
    private final boolean redRoom;

    public ExpeditionSiteStructure(StructureSettings settings, boolean redRoom) {
        super(settings);
        this.redRoom = redRoom;
    }
    @Override public StructureType<?> type() { return ModWorldGen.EXPEDITION_SITE.get(); }

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        if (!ModClothConfig.get().enableExpeditionSites) return Optional.empty();
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        var generator = ctx.chunkGenerator();
        int surface = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        int ground = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
        if (surface != ground || surface < generator.getSeaLevel() || surface - 10 < ctx.heightAccessor().getMinBuildHeight()
                || surface + 5 >= ctx.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        var anchor = new BlockPos(x, surface, z);
        long seed = ctx.random().nextLong();
        return Optional.of(new GenerationStub(anchor, b -> b.addPiece(new SitePiece(anchor, redRoom, seed))));
    }

    public static final class SitePiece extends StructurePiece {
        private final BlockPos anchor;
        private final boolean redRoom;
        private final long lootSeed;

        public SitePiece(BlockPos anchor, boolean redRoom, long lootSeed) {
            super(ModWorldGen.EXPEDITION_SITE_PIECE.get(), 0, new BoundingBox(anchor.getX() - 4,
                    anchor.getY() - (redRoom ? 10 : 1), anchor.getZ() - 4, anchor.getX() + 4, anchor.getY() + 4, anchor.getZ() + 4));
            this.anchor = anchor.immutable();
            this.redRoom = redRoom;
            this.lootSeed = lootSeed == 0 ? 1 : lootSeed;
        }

        SitePiece(CompoundTag tag) {
            super(ModWorldGen.EXPEDITION_SITE_PIECE.get(), tag);
            anchor = BlockPos.of(tag.getLong("Anchor"));
            redRoom = tag.getBoolean("RedRoom");
            lootSeed = tag.getLong("LootSeed");
        }

        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
            tag.putLong("Anchor", anchor.asLong());
            tag.putBoolean("RedRoom", redRoom);
            tag.putLong("LootSeed", lootSeed);
        }

        public BlockPos lockOrGear() { return redRoom ? at(0, -8, -4) : at(0, 0, -2); }

        @Override public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
            placeSite(level, clip);
        }

        public void placeSite(WorldGenLevel level, BoundingBox clip) {
            var brick = redRoom ? ModBlocks.BRICK_RED.get().defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
            var air = Blocks.AIR.defaultBlockState();
            int floor = redRoom ? -10 : -1;
            var target = lockOrGear();
            boolean wasPlaced = clip.isInside(target) && (redRoom ? level.getBlockState(target).is(ModBlocks.STONE_KEYHOLE.get())
                    : level.getBlockState(target).is(Blocks.CHEST));
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = floor; y <= floor + 4; y++) {
                BlockPos pos = at(x, y, z);
                boolean passage = !redRoom && x == 0 && z == 4 && (y == 0 || y == 1);
                boolean wall = Math.abs(x) == 4 || Math.abs(z) == 4 || y == floor || y == floor + 4;
                if (pos.equals(target) || redRoom && wasPlaced && pos.equals(RedRoomLockBlock.rewardPosition(target))) continue;
                put(level, clip, pos, wall && !passage ? brick : air);
            }
            put(level, clip, at(2, floor + 4, -1), Blocks.GLOWSTONE.defaultBlockState());
            if (redRoom) {
                var ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH);
                for (int y = floor + 1; y <= 1; y++) {
                    put(level, clip, at(0, y, 4), brick);
                    put(level, clip, at(0, y, 3), ladder);
                }
                put(level, clip, at(0, 0, 2), air);
                put(level, clip, at(0, 1, 2), air);
                put(level, clip, at(0, 2, 4), Blocks.RED_TERRACOTTA.defaultBlockState());
                if (!wasPlaced) put(level, clip, target, ModBlocks.STONE_KEYHOLE.get().defaultBlockState().setValue(RedRoomLockBlock.SITE, true));
            } else if (clip.isInside(target) && !wasPlaced) {
                level.setBlock(target, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), 2);
                if (level.getBlockEntity(target) instanceof ChestBlockEntity chest) chest.setLootTable(GEAR_LOOT, lootSeed);
            }
        }

        private BlockPos at(int x, int y, int z) { return anchor.offset(x, y, z); }
        private static void put(WorldGenLevel level, BoundingBox clip, BlockPos pos, BlockState state) {
            if (clip.isInside(pos)) level.setBlock(pos, state, 2);
        }
    }
}
