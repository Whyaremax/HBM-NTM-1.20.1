package com.hbm_m.explosion.service;

import com.hbm_m.bomb.BombEffectProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/** Serializable cursor for one dimension-independent explosion job. */
public final class ExplosionJob {
    public static final int DATA_VERSION = 7;

    private final UUID id;
    private final ResourceLocation payloadId;
    private final ResourceLocation dimensionId;
    private final BlockPos center;
    private final int radius;
    private final boolean fallout;
    private final boolean radiation;
    private final boolean emp;
    private final int mushroomType;
    private final boolean destroyTerrain;
    private final boolean entityDamage;
    private final BombEffectProfile effectProfile;
    private final boolean nuclearAtmosphere;
    private final int bedrockRadius;
    private long cursor;
    private long affectedBlocks;
    private long affectedEmpDevices;
    private long lastEntityDamageSweepCursor;
    private final Map<UUID, Float> deliveredEntityDamage = new HashMap<>();
    private BlastLayers layers;
    private @Nullable UUID operator;

    public ExplosionJob(UUID id,
                        ResourceLocation payloadId,
                        ResourceLocation dimensionId,
                        BlockPos center,
                        int radius,
                        boolean fallout,
                        boolean radiation,
                        boolean emp,
                        int mushroomType,
                        boolean destroyTerrain,
                        boolean entityDamage,
                        BombEffectProfile effectProfile,
                        boolean nuclearAtmosphere,
                        int bedrockRadius) {
        this.id = id;
        this.payloadId = payloadId;
        this.dimensionId = dimensionId;
        this.center = center.immutable();
        this.radius = radius;
        this.fallout = fallout;
        this.radiation = radiation;
        this.emp = emp;
        this.mushroomType = mushroomType;
        this.destroyTerrain = destroyTerrain;
        this.entityDamage = entityDamage;
        this.effectProfile = effectProfile;
        this.nuclearAtmosphere = nuclearAtmosphere;
        this.bedrockRadius = Math.max(0, Math.min(radius, bedrockRadius));
    }

    public static ExplosionJob load(CompoundTag tag) {
        int version = tag.getInt("version");
        if (version < 1 || version > DATA_VERSION) {
            throw new IllegalArgumentException("Unsupported explosion job version " + version);
        }
        ResourceLocation payloadId = ResourceLocation.tryParse(tag.getString("payload"));
        ResourceLocation dimensionId = ResourceLocation.tryParse(tag.getString("dimension"));
        if (payloadId == null || dimensionId == null) {
            throw new IllegalArgumentException("Explosion job has invalid resource identifiers");
        }
        BombEffectProfile profile = version >= 3
                ? BombEffectProfile.parse(tag.getString("effectProfile"))
                : inferLegacyProfile(payloadId);
        int bedrockRadius = version >= 4 ? tag.getInt("bedrockRadius") : 0;
        boolean nuclearAtmosphere = version >= 5
                ? tag.getBoolean("nuclearAtmosphere")
                : inferLegacyNuclearAtmosphere(payloadId, tag.getBoolean("fallout"),
                        tag.getBoolean("radiation"), profile, bedrockRadius);
        // Version 5 jobs did not distinguish jobs whose caller deliberately
        // disabled entity damage. Do not invent a delayed lethal sweep while
        // upgrading an already-running world.
        boolean entityDamage = version >= 6 && tag.getBoolean("entityDamage");
        ExplosionJob job = new ExplosionJob(
                tag.getUUID("id"), payloadId, dimensionId,
                BlockPos.of(tag.getLong("center")), tag.getInt("radius"),
                tag.getBoolean("fallout"), tag.getBoolean("radiation"), tag.getBoolean("emp"),
                tag.getInt("mushroomType"), version < 2 || tag.getBoolean("destroyTerrain"),
                entityDamage, profile,
                nuclearAtmosphere, bedrockRadius);
        job.cursor = Math.max(0L, tag.getLong("cursor"));
        if (tag.hasUUID("operator")) job.operator = tag.getUUID("operator");
        job.affectedBlocks = Math.max(0L, tag.getLong("affectedBlocks"));
        job.affectedEmpDevices = Math.max(0L, tag.getLong("affectedEmpDevices"));
        if (version >= 7 && tag.contains("blastLayers", CompoundTag.TAG_COMPOUND)) {
            job.layers = BlastLayers.load(tag.getCompound("blastLayers"), job.radius);
        }
        if (version >= 6) {
            job.lastEntityDamageSweepCursor = Math.max(0L,
                    Math.min(job.cursor, tag.getLong("lastEntityDamageSweepCursor")));
            ListTag ledger = tag.getList("entityDamageLedger", CompoundTag.TAG_COMPOUND);
            for (int index = 0; index < ledger.size(); index++) {
                CompoundTag entry = ledger.getCompound(index);
                if (!entry.hasUUID("entity")) continue;
                float delivered = entry.getFloat("damage");
                if (Float.isFinite(delivered) && delivered > 0F) {
                    job.deliveredEntityDamage.put(entry.getUUID("entity"), delivered);
                }
            }
        }
        return job;
    }

    private static BombEffectProfile inferLegacyProfile(ResourceLocation payloadId) {
        return switch (payloadId.getPath()) {
            case "fleija", "prototype" -> BombEffectProfile.FLEIJA;
            case "solinium" -> BombEffectProfile.SOLINIUM;
            case "balefire_bomb" -> BombEffectProfile.BALEFIRE;
            default -> BombEffectProfile.STANDARD;
        };
    }

    private static boolean inferLegacyNuclearAtmosphere(ResourceLocation payloadId,
                                                        boolean fallout,
                                                        boolean radiation,
                                                        BombEffectProfile profile,
                                                        int bedrockRadius) {
        if (fallout || radiation || bedrockRadius > 0
                || profile == BombEffectProfile.FLEIJA
                || profile == BombEffectProfile.SOLINIUM
                || profile == BombEffectProfile.BALEFIRE) return true;
        String path = payloadId.getPath().toLowerCase(java.util.Locale.ROOT);
        return path.contains("nuclear") || path.contains("nuke") || path.contains("n2")
                || path.contains("gadget") || path.contains("little_boy") || path.contains("fat_man")
                || path.contains("ivy_mike") || path.contains("tsar") || path.contains("prototype")
                || path.contains("fleija") || path.contains("solinium") || path.contains("balefire")
                || path.contains("schrab");
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("version", DATA_VERSION);
        tag.putUUID("id", id);
        if (operator != null) tag.putUUID("operator", operator);
        tag.putString("payload", payloadId.toString());
        tag.putString("dimension", dimensionId.toString());
        tag.putLong("center", center.asLong());
        tag.putInt("radius", radius);
        tag.putBoolean("fallout", fallout);
        tag.putBoolean("radiation", radiation);
        tag.putBoolean("emp", emp);
        tag.putInt("mushroomType", mushroomType);
        tag.putBoolean("destroyTerrain", destroyTerrain);
        tag.putBoolean("entityDamage", entityDamage);
        tag.putString("effectProfile", effectProfile.serializedName());
        tag.putBoolean("nuclearAtmosphere", nuclearAtmosphere);
        tag.putInt("bedrockRadius", bedrockRadius);
        tag.putLong("cursor", cursor);
        tag.putLong("affectedBlocks", affectedBlocks);
        tag.putLong("affectedEmpDevices", affectedEmpDevices);
        tag.putLong("lastEntityDamageSweepCursor", lastEntityDamageSweepCursor);
        ListTag ledger = new ListTag();
        for (Map.Entry<UUID, Float> delivered : deliveredEntityDamage.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("entity", delivered.getKey());
            entry.putFloat("damage", delivered.getValue());
            ledger.add(entry);
        }
        tag.put("entityDamageLedger", ledger);
        if (layers != null) tag.put("blastLayers", layers.save());
        return tag;
    }

    public long totalCandidates() {
        long side = (long) radius * 2L + 1L;
        if (effectProfile == BombEffectProfile.HORIZONS) return side * side;
        return side * side * side;
    }

    /** Advances one cube cursor position and returns its sphere-relative offset. */
    public BlockPos nextOffset() {
        if (isComplete()) return null;
        return layers != null && destroyTerrain ? layers.offset(cursor++) : offsetAt(cursor++);
    }

    void enableLayers() {
        layers = switch (effectProfile) {
            case STANDARD, FLEIJA, SOLINIUM, BALEFIRE -> new BlastLayers();
            default -> null;
        };
    }

    BlastLayers layers() { return layers; }

    /** Pure cursor decoding used by both synchronous and background planners. */
    BlockPos offsetAt(long cursorValue) {
        if (cursorValue < 0L || cursorValue >= totalCandidates()) return null;
        long side = (long) radius * 2L + 1L;
        long value = cursorValue;
        int dx = (int) (value % side) - radius;
        value /= side;
        if (effectProfile == BombEffectProfile.HORIZONS) {
            int dz = (int) value - radius;
            return new BlockPos(dx, 0, dz);
        }
        int dy = (int) (value % side) - radius;
        int dz = (int) (value / side) - radius;
        return new BlockPos(dx, dy, dz);
    }

    /** Monotonic persisted progress update after a planned candidate is claimed. */
    void advanceCursor(long target) {
        cursor = Math.max(cursor, Math.min(totalCandidates(), target));
    }

    public boolean contains(BlockPos offset) {
        long dx = offset.getX();
        long dy = offset.getY();
        long dz = offset.getZ();
        if (effectProfile == BombEffectProfile.HORIZONS) {
            return dx * dx + dz * dz <= (long) radius * radius;
        }
        return dx * dx + dy * dy + dz * dz <= (long) radius * radius;
    }

    public void recordAffectedBlock() { affectedBlocks++; }
    public void recordAffectedBlocks(long count) { affectedBlocks += Math.max(0L, count); }
    public void recordAffectedEmpDevice() { affectedEmpDevices++; }
    public float deliveredEntityDamage(UUID entityId) {
        return deliveredEntityDamage.getOrDefault(entityId, 0F);
    }
    public void recordDeliveredEntityDamage(UUID entityId, float totalDamage) {
        if (Float.isFinite(totalDamage) && totalDamage > 0F) {
            deliveredEntityDamage.merge(entityId, totalDamage, Math::max);
        }
    }
    public boolean entityDamageSweepDue() {
        // One persisted catch-up pass handles newly loaded, spawned or moved
        // entities. Blown-out armor still counts against this same blast.
        return entityDamage && isComplete() && cursor > lastEntityDamageSweepCursor;
    }
    public void recordEntityDamageSweep() {
        lastEntityDamageSweepCursor = Math.max(lastEntityDamageSweepCursor, cursor);
    }
    public boolean isComplete() { return cursor >= totalCandidates(); }
    public UUID id() { return id; }
    @Nullable UUID operator() { return operator; }
    void setOperator(@Nullable UUID operator) { this.operator = operator; }
    public ResourceLocation payloadId() { return payloadId; }
    public ResourceLocation dimensionId() { return dimensionId; }
    public BlockPos center() { return center; }
    public int radius() { return radius; }
    public boolean fallout() { return fallout; }
    public boolean radiation() { return radiation; }
    public boolean emp() { return emp; }
    public int mushroomType() { return mushroomType; }
    public boolean destroyTerrain() { return destroyTerrain; }
    public boolean entityDamage() { return entityDamage; }
    public BombEffectProfile effectProfile() { return effectProfile; }
    public boolean nuclearAtmosphere() { return nuclearAtmosphere; }
    public int bedrockRadius() { return bedrockRadius; }
    public long cursor() { return cursor; }
    public long affectedBlocks() { return affectedBlocks; }
    public long affectedEmpDevices() { return affectedEmpDevices; }
    public long lastEntityDamageSweepCursor() { return lastEntityDamageSweepCursor; }
}
