package com.hbm_m.blockentity.machines.pwr;

import com.hbm_m.advancement.Milestones;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.bomb.BombEffectProfile;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.radiation.ChunkRadiationManager;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

/** Irreversible, bounded reaction-product commits, independent of a surviving control panel. */
@Mod.EventBusSubscriber(modid = RefStrings.MODID)
public final class PWRMeltdownSavedData extends SavedData {
    public static final int VERSION = 1, MAX_POSITIONS = PWRControllerBlockEntity.MAX_PARTS;
    public static final int CHECK_BUDGET = 64, WRITE_BUDGET = 64, ENTRY_BUDGET = 64;
    private static final int MAX_SERIALIZED_ENTRIES = 65_536, MAX_SERIALIZED_TERMINALS = 1_048_576;
    private static final int MAX_SERIALIZED_POSITIONS = 1_048_576;
    private static final String NAME = "hbm_pwr_meltdowns";
    private static final ResourceLocation PAYLOAD = ResourceLocation.fromNamespaceAndPath("hbm_m", "reactor/pwr_meltdown");

    public record Pending(UUID id, BlockPos center, BlockPos controller, List<BlockPos> rods, List<BlockPos> requiredChunks,
                          @Nullable UUID milestoneOperator) {
        public Pending(UUID id, BlockPos center, BlockPos controller, List<BlockPos> rods, List<BlockPos> requiredChunks) {
            this(id, center, controller, rods, requiredChunks, null);
        }

        public Pending {
            if (id == null || center == null || controller == null || rods == null || requiredChunks == null)
                throw new IllegalArgumentException("Incomplete pending PWR meltdown");
            if (rods.size() > MAX_POSITIONS || requiredChunks.size() > MAX_POSITIONS)
                throw new IllegalArgumentException("Pending PWR meltdown exceeds vessel position limit");
            center = center.immutable(); controller = controller.immutable();
            var immutableRods = new ArrayList<BlockPos>(rods.size());
            Set<BlockPos> seen = new HashSet<>();
            for (BlockPos rod : rods) {
                if (rod == null || !seen.add(rod)) throw new IllegalArgumentException("Duplicate or null PWR meltdown rod");
                immutableRods.add(rod.immutable());
            }
            rods = List.copyOf(immutableRods);
            var chunks = new LinkedHashSet<BlockPos>();
            chunks.add(chunkPosition(controller));
            for (BlockPos pos : requiredChunks) {
                if (pos == null) throw new IllegalArgumentException("Null PWR meltdown chunk");
                chunks.add(chunkPosition(pos));
            }
            // Required chunks always include every product cell, even if a
            // caller supplied an incomplete cache snapshot.
            for (BlockPos rod : rods) chunks.add(chunkPosition(rod));
            if (chunks.size() > MAX_POSITIONS) throw new IllegalArgumentException("Too many pending PWR component chunks");
            requiredChunks = List.copyOf(chunks);
        }
    }
    private static final class Entry {
        final Pending pending;
        int checkCursor, materialCursor;
        boolean blastSubmitted, radiationApplied;
        Entry(Pending pending) { this.pending = pending; }
    }
    private final Map<UUID, Entry> pending = new LinkedHashMap<>();
    private final Set<UUID> finished = new LinkedHashSet<>();
    private final Set<UUID> cancelled = new HashSet<>();
    private final Map<Long, Set<UUID>> chunkOwners = new LinkedHashMap<>();
    private final Map<BlockPos, Set<UUID>> controllerOwners = new LinkedHashMap<>();
    private final ArrayDeque<UUID> schedule = new ArrayDeque<>();
    private long budgetTick = Long.MIN_VALUE;
    private int checksLeft, writesLeft, entriesLeft;

    public static PWRMeltdownSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(PWRMeltdownSavedData::load, PWRMeltdownSavedData::new, NAME);
    }
    public static PWRMeltdownSavedData getIfPresent(ServerLevel level) { return level.getDataStorage().get(PWRMeltdownSavedData::load, NAME); }
    public boolean isPending(UUID id) { return pending.containsKey(id); }
    public boolean isFinished(UUID id) { return finished.contains(id); }
    public boolean isCancelled(UUID id) { return cancelled.contains(id); }
    public boolean hasPendingController(BlockPos pos) { return controllerOwners.containsKey(pos); }
    public int pendingCount() { return pending.size(); }
    public record PendingView(UUID id, BlockPos center, BlockPos controller, int requiredChunkCount, int processedPositions, int totalPositions, boolean blastSubmitted) { }
    public List<PendingView> pendingViews() {
        return pending.values().stream().map(entry -> new PendingView(entry.pending.id(), entry.pending.center(), entry.pending.controller(),
                entry.pending.requiredChunks().size(), entry.materialCursor, entry.pending.rods().size() + 1, entry.blastSubmitted)).toList();
    }
    public Optional<Pending> getPending(UUID id) { var entry = pending.get(id); return entry == null ? Optional.empty() : Optional.of(entry.pending); }
    public boolean register(Pending reaction) {
        if (finished.contains(reaction.id()) || pending.containsKey(reaction.id())) return false;
        pending.put(reaction.id(), new Entry(reaction)); schedule.addLast(reaction.id()); addIndexes(reaction); setDirty(); return true;
    }
    /** Permission checks belong to the caller (the level-2 recovery command). */
    public boolean cancel(UUID id) {
        var removed = pending.remove(id);
        if (removed == null) return false;
        removeIndexes(removed.pending); finished.add(id); cancelled.add(id);
        if (pending.isEmpty()) schedule.clear(); setDirty(); return true;
    }
    private void resetBudget(ServerLevel level) {
        if (budgetTick == level.getGameTime()) return;
        budgetTick = level.getGameTime(); checksLeft = CHECK_BUDGET; writesLeft = WRITE_BUDGET; entriesLeft = ENTRY_BUDGET;
    }
    /** Normal small vessels commit immediately, but share the same per-level tick budget. */
    public void tryFinishNow(ServerLevel level, UUID id) {
        resetBudget(level);
        var entry = pending.get(id);
        if (entry != null && entriesLeft > 0) { entriesLeft--; processEntry(level, entry); }
    }
    /** Bounded round-robin: an unloaded vessel cannot starve later independent reactors. */
    public void process(ServerLevel level) {
        resetBudget(level);
        int available = Math.min(entriesLeft, schedule.size());
        for (int i = 0; i < available && entriesLeft > 0; i++) {
            UUID id = schedule.removeFirst(); entriesLeft--;
            var entry = pending.get(id);
            if (entry == null) continue;
            processEntry(level, entry);
            if (pending.containsKey(id)) schedule.addLast(id);
        }
    }
    private void processEntry(ServerLevel level, Entry entry) {
        var reaction = entry.pending;
        while (entry.checkCursor < reaction.requiredChunks().size()) {
            if (checksLeft <= 0) return;
            checksLeft--;
            if (!level.hasChunkAt(reaction.requiredChunks().get(entry.checkCursor))) { entry.checkCursor = 0; return; }
            entry.checkCursor++;
        }
        if (!entry.blastSubmitted) {
            // The saved queue owns the commitment before announcement can
            // invoke any entity/mod callbacks that remove the original panel.
            entry.blastSubmitted = true; setDirty();
            ExplosionService.get(level.getServer()).enqueueScenarioWithId(reaction.id(), level, PAYLOAD,
                    reaction.center(), 15, true, true, true, false, 0,
                    true, true, true, BombEffectProfile.STANDARD);
            Milestones.award(level, reaction.milestoneOperator(), "osha_disapproved");
        }
        int cells = reaction.rods().size() + 1;
        while (entry.materialCursor < cells) {
            if (writesLeft <= 0) return;
            boolean controller = entry.materialCursor == reaction.rods().size();
            BlockPos pos = controller ? reaction.controller() : reaction.rods().get(entry.materialCursor);
            if (!level.hasChunkAt(pos)) { entry.checkCursor = 0; return; }
            writesLeft--;
            var state = level.getBlockState(pos);
            if (controller && level.getBlockEntity(pos) instanceof PWRControllerBlockEntity reactor)
                reactor.completeMeltdownFromQueue(reaction.id());
            // A later unrelated solid construction is not silently overwritten.
            // Air left by a removed panel/column still receives the captured
            // reaction product, so destroying the BE cannot cancel the failure.
            if (state.isAir() || state.is(controller ? ModBlocks.PWR_CONTROLLER.get() : ModBlocks.PWR_FUEL.get()))
                level.setBlock(pos, ModBlocks.CORIUM_BLOCK.get().defaultBlockState(), 3);
            entry.materialCursor++; setDirty();
        }
        if (!entry.radiationApplied) {
            entry.radiationApplied = true; setDirty();
            if (ModClothConfig.get().enableRadiation && ModClothConfig.get().enableNuclearRadiation)
                ChunkRadiationManager.incrementRad(level, reaction.center().getX(), reaction.center().getY(), reaction.center().getZ(), 100);
        }
        // Tombstones outlive the explosion job and reject stale controller NBT
        // after the blast queue has already removed its completed job.
        finished.add(reaction.id()); pending.remove(reaction.id()); removeIndexes(reaction); setDirty();
    }
    private static BlockPos chunkPosition(BlockPos pos) { return new BlockPos((pos.getX() >> 4) << 4, 0, (pos.getZ() >> 4) << 4); }
    private static long chunkKey(BlockPos pos) { return net.minecraft.world.level.ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4); }
    private void addIndexes(Pending reaction) {
        controllerOwners.computeIfAbsent(reaction.controller(), ignored -> new HashSet<>()).add(reaction.id());
        for (BlockPos pos : reaction.requiredChunks()) chunkOwners.computeIfAbsent(chunkKey(pos), ignored -> new HashSet<>()).add(reaction.id());
    }
    private void removeIndexes(Pending reaction) {
        var controllers = controllerOwners.get(reaction.controller());
        if (controllers != null) { controllers.remove(reaction.id()); if (controllers.isEmpty()) controllerOwners.remove(reaction.controller()); }
        for (BlockPos pos : reaction.requiredChunks()) {
            long key = chunkKey(pos); var owners = chunkOwners.get(key);
            if (owners != null) { owners.remove(reaction.id()); if (owners.isEmpty()) chunkOwners.remove(key); }
        }
    }
    @SubscribeEvent public static void chunkUnloaded(ChunkEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var data = getIfPresent(level);
        if (data == null) return;
        var owners = data.chunkOwners.get(event.getChunk().getPos().toLong());
        if (owners == null) return;
        for (UUID id : owners) { var entry = data.pending.get(id); if (entry != null) entry.checkCursor = 0; }
    }

    @SubscribeEvent public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        for (ServerLevel level : server.getAllLevels()) {
            // get(), unlike computeIfAbsent(), does not create an empty saved
            // data file for dimensions which never had a PWR incident.
            var data = getIfPresent(level);
            if (data != null && !data.pending.isEmpty()) data.process(level);
        }
    }
    @Override public CompoundTag save(CompoundTag tag) {
        tag.putInt("version", VERSION); ListTag entries = new ListTag();
        for (Entry entry : pending.values()) {
            var reaction = entry.pending; CompoundTag saved = new CompoundTag();
            saved.putUUID("id", reaction.id()); saved.putLong("center", reaction.center().asLong()); saved.putLong("controller", reaction.controller().asLong());
            saved.putLongArray("rods", positions(reaction.rods())); saved.putLongArray("chunks", positions(reaction.requiredChunks()));
            if (reaction.milestoneOperator() != null) saved.putUUID("milestone_operator", reaction.milestoneOperator());
            saved.putInt("material_cursor", entry.materialCursor); saved.putBoolean("blast_submitted", entry.blastSubmitted);
            saved.putBoolean("radiation_applied", entry.radiationApplied); entries.add(saved);
        }
        tag.put("pending", entries); ListTag terminals = new ListTag();
        for (UUID id : finished) { CompoundTag terminal = new CompoundTag(); terminal.putUUID("id", id); terminal.putBoolean("cancelled", cancelled.contains(id)); terminals.add(terminal); }
        tag.put("finished", terminals); return tag;
    }
    public static PWRMeltdownSavedData load(CompoundTag tag) {
        if (tag.getInt("version") != VERSION) throw new IllegalArgumentException("Unsupported PWR meltdown queue version " + tag.getInt("version"));
        var result = new PWRMeltdownSavedData();
        var entries = tag.getList("pending", Tag.TAG_COMPOUND);
        var terminals = tag.getList("finished", Tag.TAG_COMPOUND);
        if (entries.size() > MAX_SERIALIZED_ENTRIES || terminals.size() > MAX_SERIALIZED_TERMINALS)
            throw new IllegalArgumentException("Oversized PWR meltdown queue");
        for (int i = 0; i < terminals.size(); i++) {
            if (!terminals.getCompound(i).hasUUID("id")) throw new IllegalArgumentException("Invalid terminal PWR meltdown UUID");
            if (!result.finished.add(terminals.getCompound(i).getUUID("id"))) throw new IllegalArgumentException("Duplicate terminal PWR meltdown UUID");
            if (terminals.getCompound(i).getBoolean("cancelled")) result.cancelled.add(terminals.getCompound(i).getUUID("id"));
        }
        long totalPositions = 0;
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag saved = entries.getCompound(i);
            if (!saved.hasUUID("id") || !saved.contains("center", Tag.TAG_LONG) || !saved.contains("controller", Tag.TAG_LONG)
                    || !saved.contains("rods", Tag.TAG_LONG_ARRAY) || !saved.contains("chunks", Tag.TAG_LONG_ARRAY))
                throw new IllegalArgumentException("Incomplete saved PWR meltdown");
            var rods = saved.getLongArray("rods");
            var chunks = saved.getLongArray("chunks");
            totalPositions += (long) rods.length + chunks.length;
            if (rods.length > MAX_POSITIONS || chunks.length > MAX_POSITIONS || totalPositions > MAX_SERIALIZED_POSITIONS)
                throw new IllegalArgumentException("Oversized saved PWR meltdown positions");
            var reaction = new Pending(saved.getUUID("id"), BlockPos.of(saved.getLong("center")), BlockPos.of(saved.getLong("controller")),
                    decodePositions(rods), decodePositions(chunks),
                    saved.hasUUID("milestone_operator") ? saved.getUUID("milestone_operator") : null);
            if (result.finished.contains(reaction.id()) || result.pending.containsKey(reaction.id()))
                throw new IllegalArgumentException("Duplicate/conflicting pending PWR meltdown UUID");
            var entry = new Entry(reaction);
            entry.materialCursor = saved.getInt("material_cursor"); entry.blastSubmitted = saved.getBoolean("blast_submitted"); entry.radiationApplied = saved.getBoolean("radiation_applied");
            if (entry.materialCursor < 0 || entry.materialCursor > reaction.rods().size() + 1
                    || entry.materialCursor > 0 && !entry.blastSubmitted || entry.radiationApplied && entry.materialCursor <= reaction.rods().size())
                throw new IllegalArgumentException("Invalid PWR meltdown commit cursor");
            result.pending.put(reaction.id(), entry); result.schedule.addLast(reaction.id()); result.addIndexes(reaction);
        }
        return result;
    }
    private static long[] positions(List<BlockPos> positions) { return positions.stream().mapToLong(BlockPos::asLong).toArray(); }
    private static List<BlockPos> decodePositions(long[] positions) {
        var decoded = new ArrayList<BlockPos>(positions.length); for (long pos : positions) decoded.add(BlockPos.of(pos)); return decoded;
    }
}
