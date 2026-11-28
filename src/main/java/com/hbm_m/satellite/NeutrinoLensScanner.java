package com.hbm_m.satellite;

import com.hbm_m.armormod.item.NeutrinoLensItem;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.network.ModPacketHandler;
import com.hbm_m.network.NeutrinoMarkersPacket;
import com.hbm_m.network.NeutrinoMarkersPacket.Marker;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** One shared, round-robin scan budget across all players and dimensions. */
@Mod.EventBusSubscriber(modid = RefStrings.MODID)
public final class NeutrinoLensScanner {
    public static final int CHUNK_RADIUS = 3;
    public static final int MAX_PROBES_PER_TICK = 64;
    public static final int MAX_BLOCKS_PER_TICK = 4096;
    public static final int MAX_MARKERS_PER_TICK = 64;
    private static final List<ChunkPos> OFFSETS = offsets();
    private static final Map<MinecraftServer, Scheduler> BY_SERVER = new WeakHashMap<>();

    private NeutrinoLensScanner() {}

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var server = event.getServer();
        var scheduler = BY_SERVER.computeIfAbsent(server, ignored -> new Scheduler());
        scheduler.tick(server.getPlayerList().getPlayers(), (player, packet) ->
                ModPacketHandler.sendToPlayer(player, NeutrinoMarkersPacket.ID, packet));
    }

    private static List<ChunkPos> offsets() {
        var positions = new ArrayList<ChunkPos>();
        for (int ring = 0; ring <= CHUNK_RADIUS; ring++)
            for (int x = -ring; x <= ring; x++) for (int z = -ring; z <= ring; z++)
                if (Math.max(Math.abs(x), Math.abs(z)) == ring) positions.add(new ChunkPos(x, z));
        return List.copyOf(positions);
    }

    /** Counts real chunk probes and individual block reads, not just ticks of activity. */
    public record Work(int probes, int blocks, int markers) {}
    private record Survey(ResourceKey<Level> dimension, ChunkPos center, int minY, int maxY, int frequency) {}
    private static final class Cursor {
        final Survey survey;
        int offset, y, cell;
        long resumeAt;

        Cursor(Survey survey) { this.survey = survey; this.y = survey.minY; }

        void advance(int nextY, long time) {
            y = nextY;
            cell = 0;
            if (y <= survey.maxY) return;
            y = survey.minY;
            if (++offset == OFFSETS.size()) {
                offset = 0;
                resumeAt = time + 20;
            }
        }
    }

    private record Viewer(ServerPlayer player, Cursor cursor, List<Marker> markers) {}

    public static final class Scheduler {
        private final Map<UUID, Cursor> cursors = new HashMap<>();
        private int nextPlayer;

        public Work tick(List<ServerPlayer> online, BiConsumer<ServerPlayer, NeutrinoMarkersPacket> send) {
            var viewers = new ArrayList<Viewer>();
            var active = new java.util.HashSet<UUID>();
            for (var player : online) {
                int freq = NeutrinoLensItem.fittedFrequency(player);
                if (freq < 0) continue;
                var level = player.serverLevel();
                var sat = SatelliteManager.get(level).getSatFromFreq(freq);
                if (sat == null || !Satellite.SCANNER.equals(sat.getRegistryId())) {
                    if (cursors.remove(player.getUUID()) != null) send.accept(player,
                            new NeutrinoMarkersPacket(level.dimension().location(), freq, List.of()));
                    continue;
                }
                int top = Math.min(level.getMaxBuildHeight() - 1, Math.max(63, player.getBlockY() + 9));
                // Quantize the scan ceiling to a section so walking up a stair does not restart the cursor.
                top = Math.min(level.getMaxBuildHeight() - 1, top | 15);
                var survey = new Survey(level.dimension(), new ChunkPos(player.blockPosition()), level.getMinBuildHeight(), top, freq);
                var uuid = player.getUUID();
                active.add(uuid);
                var cursor = cursors.compute(uuid, (key, old) -> old != null && old.survey.equals(survey) ? old : new Cursor(survey));
                if (cursor.resumeAt <= level.getGameTime()) viewers.add(new Viewer(player, cursor, new ArrayList<>()));
            }
            cursors.keySet().retainAll(active);
            if (viewers.isEmpty()) return new Work(0, 0, 0);

            int probes = 0, blocks = 0, markers = 0, idle = 0;
            int index = nextPlayer % viewers.size();
            while (probes < MAX_PROBES_PER_TICK && blocks + 256 <= MAX_BLOCKS_PER_TICK && markers < MAX_MARKERS_PER_TICK) {
                var viewer = viewers.get(index);
                index = (index + 1) % viewers.size();
                if (viewer.cursor.resumeAt > viewer.player.level().getGameTime()
                        || viewer.markers.size() == NeutrinoMarkersPacket.BATCH_LIMIT) {
                    if (++idle == viewers.size()) break;
                    continue;
                }
                idle = 0;
                int before = viewer.markers.size();
                blocks += probe(viewer, Math.min(NeutrinoMarkersPacket.BATCH_LIMIT - before, MAX_MARKERS_PER_TICK - markers));
                markers += viewer.markers.size() - before;
                probes++;
            }
            nextPlayer = index;
            for (var viewer : viewers) if (!viewer.markers.isEmpty()) send.accept(viewer.player,
                    new NeutrinoMarkersPacket(viewer.cursor.survey.dimension.location(), viewer.cursor.survey.frequency, viewer.markers));
            return new Work(probes, blocks, markers);
        }
    }

    private static int probe(Viewer viewer, int quota) {
        var cursor = viewer.cursor;
        ServerLevel level = viewer.player.serverLevel();
        long time = level.getGameTime();
        int y = cursor.y;
        var offset = OFFSETS.get(cursor.offset);
        int cx = cursor.survey.center.x + offset.x;
        int cz = cursor.survey.center.z + offset.z;
        var chunk = level.getChunkSource().getChunkNow(cx, cz);
        if (chunk == null) {
            cursor.advance(cursor.survey.maxY + 1, time);
            return 0;
        }
        var section = chunk.getSection(chunk.getSectionIndex(y));
        if (section.hasOnlyAir() || !section.maybeHas(state -> NeutrinoTarget.of(state) != null)) {
            cursor.advance((y | 15) + 1, time);
            return 0;
        }

        int reads = 0;
        int found = 0;
        while (cursor.cell < 256 && found < quota) {
            int i = cursor.cell++;
            int x = i >> 4;
            int z = i & 15;
            var type = NeutrinoTarget.of(section.getBlockState(x, y & 15, z));
            reads++;
            if (type == null || viewer.player.getRandom().nextInt(type.rarity()) != 0) continue;
            viewer.markers.add(new Marker(new BlockPos(cx * 16 + x, y, cz * 16 + z), type));
            found++;
        }
        if (cursor.cell == 256) cursor.advance(y + 1, time);
        return reads;
    }
}
