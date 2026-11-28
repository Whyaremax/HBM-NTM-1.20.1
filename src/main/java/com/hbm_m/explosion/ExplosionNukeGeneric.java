package com.hbm_m.explosion;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.damagesource.ModDamageSources;
import com.hbm_m.entity.effect.EntityCloudFleija;
import com.hbm_m.explosion.service.BlastLayers;
import com.hbm_m.util.confetti.ConfettiUtil;
import com.hbm_m.entity.logic.EntityExplosionChunkloading;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.radiation.ChunkRadiationManager;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Общая логика урона/огня/трансформации мира для мощных ядерных взрывов.
 * Порт оригинального ExplosionNukeGeneric на Forge 1.20.1 (HBM Modernized).
 */
public class ExplosionNukeGeneric {

    private static final double THERMAL_IGNITION_DOSE = 6D;
    private static final double THERMAL_VAPORIZATION_DOSE = 80D;
    private static final int MIN_THERMAL_FIRE_SECONDS = 4;
    private static final int MAX_THERMAL_FIRE_SECONDS = 20;

    /**
     * Per-explosion accounting used by the resumable explosion service. The
     * final catch-up sweep only applies newly available damage (for example to
     * an entity that loaded late or moved closer) instead of dealing the full
     * blast damage twice.
     */
    public interface DamageLedger {
        float deliveredDamage(UUID entityId);
        void recordDeliveredDamage(UUID entityId, float totalDamage);
    }

    /**
     * Одноразовый EMP-взрыв в сфере (порт {@code ExplosionNukeGeneric.empBlast}).
     * Используется микро-ракетой EMP и гранатами; не создаёт долгоживущую сущность.
     */
    public static void empBlast(Level level, int x, int y, int z, int bombStartStrength) {
        if (level.isClientSide) {
            return;
        }
        int r = bombStartStrength;
        int r2 = r * r;
        int r22 = r2 / 2;
        for (int xx = -r; xx < r; xx++) {
            int blockX = xx + x;
            int xx2 = xx * xx;
            for (int yy = -r; yy < r; yy++) {
                int blockY = yy + y;
                int xy2 = xx2 + yy * yy;
                for (int zz = -r; zz < r; zz++) {
                    if (xy2 + zz * zz < r22) {
                        emp(level, blockX, blockY, zz + z);
                    }
                }
            }
        }
    }

    private static void emp(Level level, int x, int y, int z) {
        BlockEntity be = level.getBlockEntity(new BlockPos(x, y, z));
        if (be instanceof IEnergyReceiver receiver) {
            receiver.setEnergyStored(0);
        }
    }

    public static void incrementRad(Level level, double posX, double posY, double posZ, float mult) {
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                if (Math.abs(i) + Math.abs(j) < 4) {
                    int cx = (int) Math.floor(posX + i * 16);
                    int cy = (int) Math.floor(posY);
                    int cz = (int) Math.floor(posZ + j * 16);
                    float amount = 50F / (Math.abs(i) + Math.abs(j) + 1) * mult;
                    ChunkRadiationManager.incrementRad(level, cx, cy, cz, amount);
                }
            }
        }
    }

    public static void dealDamage(Level level, double x, double y, double z, double radius) {
        dealDamage(level, x, y, z, radius, 250F);
    }

    /**
     * @param maxDamage максимальный урон в эпицентре (масштабируется по расстоянию)
     */
    public static void dealDamage(Level level, double x, double y, double z, double radius, float maxDamage) {
        dealDamageInternal(level, x, y, z, radius, maxDamage, Math.max(1, (int) Math.ceil(radius / 2)), 0, null, null);
    }

    /**
     * Applies one snapshot of a queued blast. A null cover frontier keeps
     * already-queued pre-layer jobs (and non-crater profiles) compatible.
     */
    public static void dealDamage(Level level,
                                  double x,
                                  double y,
                                  double z,
                                  double radius,
                                  float maxDamage,
                                  int destructiveRadius,
                                  int bedrockRadius,
                                  BlastLayers layers,
                                  DamageLedger ledger) {
        dealDamageInternal(level, x, y, z, radius, maxDamage, layers == null ? 0 : destructiveRadius,
                bedrockRadius, layers, ledger);
    }

    private static void dealDamageInternal(Level level,
                                           double x,
                                           double y,
                                           double z,
                                           double radius,
                                           float maxDamage,
                                           int destructiveRadius,
                                           int bedrockRadius,
                                           BlastLayers layers,
                                           DamageLedger ledger) {
        if (level.isClientSide || radius <= 0D || maxDamage <= 0F) return;
        if (!(level instanceof ServerLevel serverLevel)) return;

        // ServerLevel#getEntities(AABB) walks every entity-section column in
        // the requested box. That becomes expensive for nuclear-scale radii
        // even when almost every section is empty. A loaded-entity snapshot is
        // O(loaded entities), needs no chunk loads, and remains safe while a
        // near-field mob is discarded by vaporization below.
        double radiusSquared = radius * radius;
        List<Entity> entities = new ArrayList<>();
        for (Entity entity : serverLevel.getAllEntities()) {
            if (entity.distanceToSqr(x, y, z) <= radiusSquared) {
                entities.add(entity);
            }
        }
        Vec3 origin = new Vec3(x, y, z);
        BlockPos center = BlockPos.containing(origin);

        for (Entity entity : entities) {
            double distSq = entity.distanceToSqr(x, y, z);
            // Защита от дублей скелетов/пепла ("дорожки" от эпицентра):
            // - Не бьём уже мёртвых (hurt по трупу проходит и повторно триггерит decideConfetti
            //   при следующих импульсах dealDamage от той же детонации).
            // - Не бьём сущности, помеченные к удалению.
            if ((entity instanceof LivingEntity living && !living.isAlive()) || entity.isRemoved()) {
                continue;
            }

            if (isExplosionExempt(entity)) continue;

            double distanceDamage = maxDamage * (radius - Math.sqrt(distSq)) / radius;
            if (destructiveRadius > 0) {
                // The most exposed body sample wins: a low obstacle or
                // opening must not seal the whole entity. At most three
                // discrete paths over loaded chunks; none for terrain voxels.
                var box = entity.getBoundingBox();
                Vec3 middle = box.getCenter();
                double exposure = 0D;
                int lastY = Integer.MIN_VALUE;
                for (int sample = 0; sample < 3 && exposure < 1D; sample++) {
                    double sampleY = box.minY + (box.maxY - box.minY) * (0.15D + 0.35D * sample);
                    int blockY = net.minecraft.util.Mth.floor(sampleY);
                    if (blockY == lastY) continue;
                    lastY = blockY;
                    exposure = Math.max(exposure, BlastLayers.transmission(serverLevel, center,
                            new Vec3(middle.x, sampleY, middle.z), destructiveRadius, bedrockRadius, layers));
                }
                distanceDamage *= exposure;
            }
            float intendedDamage = (float) Math.max(0D, distanceDamage);
            double thermalDose = Math.max(0D, distanceDamage);
            float delivered = ledger == null ? 0F : ledger.deliveredDamage(entity.getUUID());
            float incrementalDamage = Math.max(0F, intendedDamage - delivered);
            if (incrementalDamage <= 0.01F) continue;

            var damageSource = ModDamageSources.nuclearBlast(level);
            boolean hurt = entity.hurt(damageSource, incrementalDamage);
            if (!hurt) continue;
            if (ledger != null) {
                ledger.recordDeliveredDamage(entity.getUUID(), intendedDamage);
            }
            if (entity instanceof LivingEntity living) {
                // Near-field heat is part of the same spherical blast. Players
                // still travel through vanilla hurt/death/totem handling and
                // are never discarded directly.
                if (living instanceof Mob && thermalDose >= THERMAL_VAPORIZATION_DOSE) {
                    ConfettiUtil.vaporize(living);
                    living.discard();
                } else if (!living.isAlive()) {
                    ConfettiUtil.decideConfetti(living, damageSource);
                } else if (thermalDose >= THERMAL_IGNITION_DOSE) {
                    int fireSeconds = (int) Math.ceil(thermalDose / 8D);
                    living.setSecondsOnFire(Math.max(MIN_THERMAL_FIRE_SECONDS,
                            Math.min(MAX_THERMAL_FIRE_SECONDS, fireSeconds)));
                }
            }
            if (entity.isRemoved()) continue;
            Vec3 knockDirection = entity.getBoundingBox().getCenter().subtract(origin);
            if (knockDirection.lengthSqr() > 1.0E-6D) {
                double impulse = Math.min(2.5D,
                        0.2D + incrementalDamage / Math.max(1F, maxDamage) * 2.3D);
                entity.setDeltaMovement(entity.getDeltaMovement().add(
                        knockDirection.normalize().scale(impulse)));
            }
        }
    }

    private static boolean isExplosionExempt(Entity entity) {
        if (entity instanceof Ocelot) return true;
        if (entity instanceof EntityCloudFleija) return true;
        if (entity instanceof EntityExplosionChunkloading) return true;

        if (entity instanceof Player player && player.isCreative()) {
            return true;
        }

        return false;
    }

    /**
     * Преобразование растительности и слабых блоков вокруг эпицентра взрыва.
     */
    public static void solinium(Level level, BlockPos pos) {
        if (!level.isClientSide) {
            BlockState state = level.getBlockState(pos);
            Block b = state.getBlock();

            if (b == Blocks.GRASS_BLOCK
                    || b == Blocks.MYCELIUM
                    || b == ModBlocks.WASTE_GRASS.get()) {
                level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 3);
                return;
            }

            // Удаляем листву/брёвна/доски и другие легко выгорающие блоки
            if (state.is(BlockTags.LEAVES)
                    || state.is(BlockTags.PLANKS)
                    || state.is(BlockTags.LOGS)) {
                level.removeBlock(pos, false);
            }
        }
    }

}
