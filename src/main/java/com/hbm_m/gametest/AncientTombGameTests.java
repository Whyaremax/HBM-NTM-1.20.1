package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.util.ContaminationUtil;
import com.hbm_m.worldgen.AncientTombStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class AncientTombGameTests {
    private AncientTombGameTests() {}

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "tomb_gas_live")
    public static void naturalGasChecksMovingPlayersWithoutManualCollisionCall(GameTestHelper h) {
        var exposedAt = new BlockPos(1, 2, 1);
        var shieldedAt = new BlockPos(4, 2, 1);
        for (var pos : List.of(exposedAt, shieldedAt)) {
            h.setBlock(pos.below(), Blocks.STONE);
            h.setBlock(pos, ModBlocks.GAS_RADON_TOMB.get());
            h.setBlock(pos.above(), ModBlocks.GAS_RADON_TOMB.get());
        }
        var exposed = CompatibilityGameTests.makeTickedHeadlessPlayer(h, h.absolutePos(exposedAt));
        var shielded = CompatibilityGameTests.makeTickedHeadlessPlayer(h, h.absolutePos(shieldedAt));
        for (var player : List.of(exposed, shielded)) {
            player.setGameMode(GameType.SURVIVAL);
            player.tickCount = 240;
        }
        shielded.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.PAA_CHESTPLATE.get()));
        h.runAtTickTime(50, () -> {
            try {
                float raw = ContaminationUtil.getRads(exposed), protectedDose = ContaminationUtil.getRads(shielded);
                h.assertTrue(raw > 0F && protectedDose > 0F && protectedDose < raw,
                        "Natural server ticks did not apply reduced exposure inside visible gas: raw=" + raw + ", shielded=" + protectedDose);
                h.assertTrue(HbmLivingProps.getAsbestos(exposed) == 0, "Tomb gas applies hidden asbestos");
                MainRegistry.LOGGER.info("HBM_TOMB_GAS_LIVE_PASS movingPlayers=true noManualExposure=true protectionReducesDose=true");
                h.succeed();
            } finally {
                exposed.discard();
                shielded.discard();
            }
        });
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "ancient_tomb", timeoutTicks = 300)
    public static void ancientTombGeneratesReloadsAndYieldsAncientScrap(GameTestHelper h) {
        var level = h.getLevel();
        var access = level.registryAccess();
        var set = access.registryOrThrow(Registries.STRUCTURE_SET).getHolderOrThrow(
                ResourceKey.create(Registries.STRUCTURE_SET, AncientTombStructure.KEY.location()));
        var tomb = access.registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(AncientTombStructure.KEY);
        h.assertTrue(set.value().structures().size() == 1 && set.value().structures().get(0).structure().is(AncientTombStructure.KEY),
                "Ancient Tomb is absent from its naturally generated structure set");
        var desert = access.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.DESERT);
        var plains = access.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS);
        var flat = new FlatLevelGeneratorSettings(Optional.of(HolderSet.direct(set)), desert, List.of());
        flat.getLayersInfo().add(new FlatLayerInfo(127, Blocks.STONE));
        flat.getLayersInfo().add(new FlatLayerInfo(3, Blocks.SANDSTONE));
        flat.updateLayers();
        var generator = new FlatLevelSource(flat);
        long seed = level.getSeed();
        var placement = (RandomSpreadStructurePlacement) set.value().placement();
        var chunk = placement.getPotentialStructureChunk(seed, 64, 64);
        var state = level.getChunkSource().randomState();
        var templates = level.getStructureManager();
        var structure = tomb.value();
        var conf = ModClothConfig.get();
        boolean oldEnable = conf.enableAncientTombs, oldRadiation = conf.enableRadiation;
        try {
            conf.enableAncientTombs = false;
            h.assertFalse(structure.generate(access, generator, generator.getBiomeSource(), state, templates, seed, chunk, 0,
                    level, structure.biomes()::contains).isValid(), "A disabled tomb started generating");
            conf.enableAncientTombs = true;
            conf.enableRadiation = true;
            var plainGenerator = new FlatLevelSource(flat.withBiomeAndLayers(flat.getLayersInfo(), Optional.empty(), plains));
            h.assertFalse(structure.generate(access, plainGenerator, plainGenerator.getBiomeSource(), state, templates, seed, chunk, 0,
                    level, structure.biomes()::contains).isValid(), "A tomb generated in the wrong biome");
            var start = structure.generate(access, generator, generator.getBiomeSource(), state, templates, seed, chunk, 0,
                    level, structure.biomes()::contains);
            h.assertTrue(start.isValid(), "The actual biome tag and structure codec could not start a desert tomb");

            var serialization = StructurePieceSerializationContext.fromLevel(level);
            var reloaded = StructureStart.loadStaticStart(serialization, start.createTag(serialization, chunk), seed);
            h.assertTrue(reloaded != null && reloaded.isValid() && reloaded.getPieces().size() == 1, "Tomb structure piece did not deserialize");
            var bounds = reloaded.getBoundingBox();
            int ox = chunk.getMiddleBlockX(), oz = chunk.getMiddleBlockZ();
            int cy = AncientTombStructure.VAULT_Y, surface = bounds.maxY() - 14;
            var westBorder = new BlockPos(chunk.getMinBlockX() - 1, cy, oz);
            level.getChunk(westBorder);
            level.setBlock(westBorder, Blocks.EMERALD_BLOCK.defaultBlockState(), 2);
            place(h, generator, reloaded, chunk);
            h.assertTrue(level.getBlockState(westBorder).is(Blocks.EMERALD_BLOCK), "Tomb wrote beyond the requested chunk");
            for (int x = bounds.minX() >> 4; x <= bounds.maxX() >> 4; x++) {
                for (int z = bounds.minZ() >> 4; z <= bounds.maxZ() >> 4; z++) {
                    var neighbor = new ChunkPos(x, z);
                    if (!neighbor.equals(chunk)) place(h, generator, reloaded, neighbor);
                }
            }

            var center = new BlockPos(ox, cy, oz);
            var doorway = center.east(13).atY(surface + 1);
            var vaultEntry = center.east(4);
            var scrap = ModBlocks.ANCIENT_SCRAP.get();
            h.assertTrue(level.getBlockState(center).is(scrap) && level.getBlockState(center.west(4)).is(ModBlocks.BRICK_OBSIDIAN.get())
                    && level.getBlockState(center.atY(surface + 14)).is(ModBlocks.REINFORCED_STONE.get()), "Wrong pyramid or sealed vault palette");
            h.assertTrue(canWalk(h, doorway, vaultEntry, bounds), "No continuous player-size path from door to vault");
            h.assertTrue(canWalk(h, vaultEntry, doorway, bounds), "Player can descend but cannot walk back out of the tomb");
            h.assertTrue(level.getBlockState(vaultEntry.above()).is(ModBlocks.GAS_RADON_TOMB.get()), "Lower entrance is missing the visible tomb gas");

            var player = CompatibilityGameTests.makeHeadlessPlayer(h, vaultEntry);
            try {
                player.setGameMode(GameType.SURVIVAL);
                player.tickCount = 220;
                var cloud = BlockPos.containing(player.getEyePosition());
                var gas = level.getBlockState(cloud);
                h.assertTrue(gas.is(ModBlocks.GAS_RADON_TOMB.get()), "Hazard fixture not immersed");
                gas.entityInside(level, cloud, player);
                float raw = ContaminationUtil.getRads(player);
                h.assertTrue(raw > 0F, "Active tomb gas did not expose unprotected player");
                HbmLivingProps.setRadiation(player, 0F);
                player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.PAA_CHESTPLATE.get()));
                gas.entityInside(level, cloud, player);
                float shielded = ContaminationUtil.getRads(player);
                h.assertTrue(shielded < raw, "Tomb gas bypassed the player's owned radiation PPE");
                conf.enableRadiation = false;
                gas.entityInside(level, cloud, player);
                conf.enableRadiation = true;
                // Disabling radiation hides the stored dose from the accessor. Restore the setting before comparing it.
                h.assertTrue(ContaminationUtil.getRads(player) == shielded, "Tomb gas ignored the radiation server toggle");

                var target = vaultEntry.west();
                var diamond = new ItemStack(Items.DIAMOND_PICKAXE);
                h.assertTrue(diamond.isCorrectToolForDrops(level.getBlockState(target))
                        && !new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(level.getBlockState(target)),
                        "Ancient Scrap lost its tool requirement");
                player.setItemSlot(EquipmentSlot.MAINHAND, diamond);
                h.assertTrue(player.gameMode.destroyBlock(target), "Survival pickaxe failed to mine actual generated Ancient Scrap");
                var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(target).inflate(.5));
                h.assertTrue(level.getBlockState(target).is(ModBlocks.GAS_RADON_TOMB.get())
                        && drops.stream().filter(e -> e.getItem().is(scrap.asItem())).mapToInt(e -> e.getItem().getCount()).sum() == 1,
                        "Survival mine did not return one scrap and bounded outgas");
                var mined = drops.stream().map(ItemEntity::getItem).filter(s -> s.is(scrap.asItem())).findFirst().orElseThrow();
                var plating = new ItemStack(ModItems.PLATE_ARMOR_FAU.get());
                var motor = new ItemStack(ModItems.MOTOR_DESH.get());
                var chest = WatzProgressionGameTests.craft(h, "armor/fau_plate", List.of(
                        motor, new ItemStack(ModItems.DEMON_CORE_CLOSED.get()), motor,
                        plating, new ItemStack(ModItems.STARMETAL_CHESTPLATE.get()), plating,
                        plating, mined.copy(), plating));
                h.assertTrue(chest.is(FauGameTests.pieces().get(1)), "Mined scrap did not match the actual FAU chestplate recipe");
            } finally {
                player.discard();
            }
        } finally {
            conf.enableAncientTombs = oldEnable;
            conf.enableRadiation = oldRadiation;
        }
        MainRegistry.LOGGER.info("HBM_ANCIENT_TOMB_PASS placementSet=true desertOnly=true saveReload=true clipSafe=true accessible=true diamondLoot=true ppe=true minedScrapChest=true");
        h.succeed();
    }

    private static void place(GameTestHelper h, FlatLevelSource generator, StructureStart start, ChunkPos chunk) {
        var level = h.getLevel();
        level.getChunk(chunk.x, chunk.z);
        var clip = new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(),
                chunk.getMaxBlockX(), level.getMaxBuildHeight() - 1, chunk.getMaxBlockZ());
        start.placeInChunk(level, level.structureManager(), generator, RandomSource.create(0), clip, chunk);
    }

    private static boolean canWalk(GameTestHelper h, BlockPos from, BlockPos to, BoundingBox bounds) {
        var todo = new ArrayDeque<BlockPos>();
        var seen = new HashSet<BlockPos>();
        todo.add(from);
        seen.add(from);
        while (!todo.isEmpty()) {
            var pos = todo.removeFirst();
            if (pos.equals(to)) return true;
            for (var direction : Direction.Plane.HORIZONTAL) {
                for (int dy = -1; dy <= 1; dy++) {
                    var next = pos.relative(direction).offset(0, dy, 0);
                    if (bounds.isInside(next) && !seen.contains(next) && open(h, next) && open(h, next.above())
                            && !open(h, next.below()) && (dy != 1 || open(h, pos.above(2)))) {
                        seen.add(next);
                        todo.addLast(next);
                    }
                }
            }
        }
        return false;
    }

    private static boolean open(GameTestHelper h, BlockPos pos) {
        var level = h.getLevel();
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }
}
