package com.hbm_m.gametest;

import com.hbm_m.armormod.item.NeutrinoLensItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineSatLinkerBlockEntity;
import com.hbm_m.item.ISatChip;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.network.NeutrinoMarkersPacket;
import com.hbm_m.satellite.NeutrinoLensScanner;
import com.hbm_m.satellite.NeutrinoTarget;
import com.hbm_m.satellite.Satellite;
import com.hbm_m.satellite.SatelliteManager;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class NeutrinoLensGameTests {
    @GameTest(template = "empty", batch = "ppe_neutrino_lens")
    public static void originalLensRecipeTunesInRealSatelliteLinker(GameTestHelper h) {
        var p = new ItemStack(ModItems.getIngot(ModIngots.POLYMER).get());
        var s = new ItemStack(ModItems.getIngot(ModIngots.STARMETAL).get());
        var c = new ItemStack(ModItems.BISMOID_CIRCUIT.get());
        var lens = WatzProgressionGameTests.craft(h, "armor/neutrino_lens", List.of(p,s,p,s,c,s,p,s,p));
        h.assertTrue(lens.is(ModItems.NEUTRINO_LENS.get()), "Original plastic/Starmetal/circuit recipe did not craft");

        var at = new BlockPos(0, 1, 0);
        h.setBlock(at, ModBlocks.MACHINE_SATLINKER.get());
        var linker = (MachineSatLinkerBlockEntity) h.getBlockEntity(at);
        var scanner = new ItemStack(ModItems.SAT_DEPTH_SCANNER.get());
        ISatChip.setFreqS(scanner, 71_021);
        h.assertTrue(linker.getInventory().insertItem(MachineSatLinkerBlockEntity.SLOT_COPY_SOURCE, scanner, false).isEmpty()
                && linker.getInventory().insertItem(MachineSatLinkerBlockEntity.SLOT_COPY_TARGET, lens, false).isEmpty(),
                "The actual Satellite ID Manager rejected one of its two input items");
        MachineSatLinkerBlockEntity.serverTick(h.getLevel(), linker.getBlockPos(), linker.getBlockState(), linker);
        var tuned = linker.getInventory().extractItem(MachineSatLinkerBlockEntity.SLOT_COPY_TARGET, 1, false);
        h.assertTrue(ISatChip.getFreqS(tuned) == 71_021 && !Satellite.isPayload(tuned.getItem()),
                "Lens lost its assigned frequency or was incorrectly marked as Soyuz cargo");
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 1, 1)));
        try {
            player.setGameMode(GameType.SURVIVAL);
            var table = new ArmorTableMenu(3, player.getInventory(), player.blockPosition());
            var armor = table.getSlot(ArmorTableMenu.SLOT_ARMOR_IN);
            var special = table.getSlot(ArmorModificationHelper.extra);
            armor.set(new ItemStack(Items.IRON_CHESTPLATE));
            h.assertFalse(special.mayPlace(tuned), "Chestplate accepted a helmet-only lens");
            armor.set(new ItemStack(Items.IRON_HELMET));
            h.assertTrue(special.mayPlace(tuned), "Helmet refused the Special-slot lens");
            special.set(tuned);
            ItemStack savedHelmet = ItemStack.of(armor.remove(1).save(new CompoundTag()));
            player.setItemSlot(EquipmentSlot.HEAD, savedHelmet);
            h.assertTrue(NeutrinoLensItem.fittedFrequency(player) == 71_021, "Frequency was lost when installing or reloading the helmet");
        } finally { player.discard(); }
        MainRegistry.LOGGER.info("HBM_NEUTRINO_RECIPE_PASS originalBill=true realLinker=true helmetOnly=true frequencySaved=true noLaunchSlot=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ppe_neutrino_scan")
    public static void depthScannerRevealsOnlySupportedBlocksToItsWearer(GameTestHelper h) {
        var level = h.getLevel();
        var manager = SatelliteManager.get(level);
        int freq = free(manager);
        int other = free(manager, freq);
        var spot = h.absolutePos(new BlockPos(2, 1, 2));
        var owner = CompatibilityGameTests.makeHeadlessPlayer(h, spot);
        var viewer = CompatibilityGameTests.makeHeadlessPlayer(h, spot);
        var scheduler = new NeutrinoLensScanner.Scheduler();
        var sent = new ArrayList<NeutrinoMarkersPacket>();
        var origin = new ChunkPos(spot);
        var ore = new BlockPos(origin.getMinBlockX() + 2, level.getMinBuildHeight() + 3, origin.getMinBlockZ() + 2);
        var portal = ore.east();
        var diamond = ore.south();
        var oldOre = level.getBlockState(ore);
        var oldPortal = level.getBlockState(portal);
        var oldDiamond = level.getBlockState(diamond);
        try {
            owner.setGameMode(GameType.SURVIVAL);
            viewer.setGameMode(GameType.SURVIVAL);
            level.setBlockAndUpdate(ore, ModBlocks.ORE_ALEXANDRITE.get().defaultBlockState());
            level.setBlockAndUpdate(portal, Blocks.END_PORTAL_FRAME.defaultBlockState());
            level.setBlockAndUpdate(diamond, Blocks.DIAMOND_ORE.defaultBlockState());
            var lens = new ItemStack(ModItems.NEUTRINO_LENS.get());
            ISatChip.setFreqS(lens, freq);
            h.assertTrue(manager.orbit(level, freq, ModItems.SAT_DEPTH_SCANNER.get(), 0, 0, 0) == SatelliteManager.OrbitResult.SUCCESS,
                    "Depth scanner cannot enter orbit");
            h.assertTrue(manager.orbit(level, other, ModItems.SAT_MAPPER.get(), 0, 0, 0) == SatelliteManager.OrbitResult.SUCCESS,
                    "Wrong-type satellite fixture could not enter orbit");
            h.assertTrue(Satellite.SCANNER.equals(SatelliteManager.load(manager.save(new CompoundTag())).getSatFromFreq(freq).getRegistryId()),
                    "Orbital scanner frequency/type did not survive serialization");
            owner.getInventory().setItem(0, lens);
            var players = List.of(viewer, owner);
            var sink = (java.util.function.BiConsumer<net.minecraft.server.level.ServerPlayer, NeutrinoMarkersPacket>) (p, b) -> {
                h.assertTrue(p == owner, "A private ore marker was broadcast to someone without a lens");
                sent.add(b);
            };
            h.assertTrue(scheduler.tick(players, sink).probes() == 0, "A carried lens ran the survey");
            equip(owner, other);
            h.assertTrue(scheduler.tick(players, sink).probes() == 0, "A non-scanner satellite initialized a survey");
            equip(owner, freq);
            var work = scheduler.tick(players, sink);
            var markers = sent.stream().flatMap(batch -> batch.markers().stream()).toList();
            h.assertTrue(markers.contains(new NeutrinoMarkersPacket.Marker(ore, NeutrinoTarget.ALEXANDRITE))
                    && markers.contains(new NeutrinoMarkersPacket.Marker(portal, NeutrinoTarget.END_PORTAL))
                    && markers.stream().noneMatch(m -> m.pos().equals(diamond)),
                    "Survey lost a colored legacy target or leaked ordinary diamond ore");
            h.assertTrue(work.probes() <= NeutrinoLensScanner.MAX_PROBES_PER_TICK && work.blocks() <= NeutrinoLensScanner.MAX_BLOCKS_PER_TICK,
                    "Survey exceeded permanent server budgets");
            var buf = new FriendlyByteBuf(Unpooled.buffer());
            try {
                sent.get(0).write(buf);
                h.assertTrue(NeutrinoMarkersPacket.decode(buf).equals(sent.get(0)) && !buf.isReadable(), "Marker batch was not serialized exactly");
            } finally { buf.release(); }
            manager.remove(freq);
            sent.clear();
            h.assertTrue(scheduler.tick(players, sink).probes() == 0 && sent.size() == 1 && sent.get(0).markers().isEmpty(),
                    "Losing the orbiting scanner did not clear live markers");
        } finally {
            owner.discard(); viewer.discard();
            manager.remove(freq); manager.remove(other);
            level.setBlockAndUpdate(ore, oldOre);
            level.setBlockAndUpdate(portal, oldPortal);
            level.setBlockAndUpdate(diamond, oldDiamond);
        }
        MainRegistry.LOGGER.info("HBM_NEUTRINO_SCAN_PASS scannerOnly=true globalSave=true carriedInert=true private=true targetColors=true belowZero=true codec=true removedClears=true");
        h.succeed();
    }

    static void equip(net.minecraft.server.level.ServerPlayer player, int freq) {
        var helmet = new ItemStack(Items.IRON_HELMET);
        var lens = new ItemStack(ModItems.NEUTRINO_LENS.get());
        ISatChip.setFreqS(lens, freq);
        ArmorModificationHelper.applyMod(helmet, lens);
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
    }

    @GameTest(template = "empty", batch = "ppe_neutrino_budget")
    public static void denseSurveySharesBudgetAndDoesNotLoadChunks(GameTestHelper h) {
        var level = h.getLevel();
        var manager = SatelliteManager.get(level);
        int freq = free(manager);
        var center = h.absolutePos(new BlockPos(2, 1, 2));
        var chunk = new ChunkPos(center);
        var dense = new BlockPos(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ());
        var input = new ArrayList<net.minecraft.server.level.ServerPlayer>();
        var old = new java.util.LinkedHashMap<BlockPos, net.minecraft.world.level.block.state.BlockState>();
        try {
            h.assertTrue(manager.orbit(level, freq, ModItems.SAT_DEPTH_SCANNER.get(), 0, 0, 0) == SatelliteManager.OrbitResult.SUCCESS,
                    "Could not orbit the stress test's scanner");
            for (int i = 0; i < 3; i++) {
                var player = CompatibilityGameTests.makeHeadlessPlayer(h, center);
                input.add(player);
                player.setGameMode(GameType.SURVIVAL);
                equip(player, freq);
            }
            for (int i = 0; i < 256; i++) {
                var pos = dense.offset(i / 16, 0, i % 16);
                old.put(pos, level.getBlockState(pos));
                level.setBlock(pos, ModBlocks.ORE_ALEXANDRITE.get().defaultBlockState(), 2);
            }
            var scheduler = new NeutrinoLensScanner.Scheduler();
            var first = new java.util.HashMap<java.util.UUID, List<NeutrinoMarkersPacket.Marker>>();
            var a = scheduler.tick(input, (p, packet) -> first.put(p.getUUID(), packet.markers()));
            h.assertTrue(a.markers() == NeutrinoLensScanner.MAX_MARKERS_PER_TICK
                    && a.probes() <= NeutrinoLensScanner.MAX_PROBES_PER_TICK && a.blocks() <= NeutrinoLensScanner.MAX_BLOCKS_PER_TICK,
                    "Dense surveys overran the shared marker or scan budget");
            var next = new java.util.HashMap<java.util.UUID, List<NeutrinoMarkersPacket.Marker>>();
            scheduler.tick(input, (p, packet) -> next.put(p.getUUID(), packet.markers()));
            h.assertTrue(first.size() == 2 && next.size() == 2 && first.keySet().stream().anyMatch(id -> !next.containsKey(id))
                    && next.entrySet().stream().noneMatch(e -> e.getValue().stream().anyMatch(first.getOrDefault(e.getKey(), List.of())::contains)),
                    "A dense row did not resume in place or monopolized all ticks for the same players");

            // A real tracked player adds its own view-distance tickets on movement.
            // Use an untracked player so only the survey could load these chunks.
            var remote = new net.minecraftforge.common.util.FakePlayer(level,
                    new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "hbm-survey"));
            equip(remote, freq);
            remote.setPos(400_000.5, 70, 400_000.5);
            var here = new ChunkPos(remote.blockPosition());
            var store = level.getChunkSource();
            h.assertTrue(store.getChunkNow(here.x, here.z) == null, "Far-world chunk was already loaded before the scan");
            var unloaded = new NeutrinoLensScanner.Scheduler().tick(List.of(remote), (p, packet) -> {
                throw new AssertionError("Unloaded area sent markers");
            });
            h.assertTrue(unloaded.probes() == 49 && unloaded.blocks() == 0 && store.getChunkNow(here.x, here.z) == null,
                    "Survey started or loaded any of the 49 unavailable chunks");
        } finally {
            input.forEach(net.minecraft.server.level.ServerPlayer::discard);
            manager.remove(freq);
            old.forEach((pos, block) -> level.setBlock(pos, block, 2));
        }
        MainRegistry.LOGGER.info("HBM_NEUTRINO_BUDGET_PASS recipients=3 shared=true resumesInSlice=true unloaded49=true");
        h.succeed();
    }

    static int free(SatelliteManager manager, int... excluded) {
        int f = 71_000;
        while (manager.isFreqTaken(f) || (excluded.length > 0 && f == excluded[0])) f++;
        return f;
    }
}
