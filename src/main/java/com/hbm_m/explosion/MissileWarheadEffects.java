package com.hbm_m.explosion;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.bomb.BombEffectProfile;
import com.hbm_m.block.bomb.BlockTaint;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.effect.BlackHoleEntity;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.particle.ModExplosionParticles;
import com.hbm_m.particle.ModParticleTypes;
import com.hbm_m.particle.explosions.ServerExplosionParticles;
import com.hbm_m.particle.explosions.basic.ExplosionParticleUtils;
import com.hbm_m.particle.helper.ExplosionEffectDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.TickTask;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Общие эффекты боеголовок баллистических ракет. Визуалы отправляются клиентам
 * отдельными пакетами, а разрушение выполняет единая ограниченная по времени и
 * сохраняемая очередь {@link ExplosionService}.
 * Контрейл на Fabric: {@code ClientSetup.registerParticlesCommon()} (iteration 6).
 */
public final class MissileWarheadEffects {

    private MissileWarheadEffects() {
    }

    public static void empPulse(Level level, double x, double y, double z) {
        empPulse(level, x, y, z, 100);
    }

    public static void empPulse(Level level, double x, double y, double z, int radius) {
        if (!(level instanceof ServerLevel server)) return;
        ExplosionService.get(server.getServer()).enqueueScenario(
                server, payload("emp"), BlockPos.containing(x, y, z), radius,
                false, false, false, true, -1,
                false, false, false, BombEffectProfile.CONVENTIONAL);
    }

    /** 1.7.10 {@code EntityMissileBHole#onMissileImpact}: взрыв 1.5 + чёрная дыра 1.5. */
    public static void blackHole(Level level, double x, double y, double z) {
        if (!(level instanceof ServerLevel server)) return;
        queueConventional(server, BlockPos.containing(x, y, z), 2,
                "black_hole_opening", true);
        BlackHoleEntity hole = new BlackHoleEntity(ModEntities.BLACK_HOLE.get(), level);
        hole.setPos(x, y, z);
        hole.setSize(1.5F);
        level.addFreshEntity(hole);
    }

    public static void scatterTaint(Level level, BlockPos center) {
        if (!(level instanceof ServerLevel server)) return;
        queueConventional(server, center, 5, "taint_opening", true);
        ExplosionService.get(server.getServer()).enqueueScenario(
                server, payload("taint_spread"), center, 5,
                true, false, false, false, -1,
                false, false, false, BombEffectProfile.TAINT);
    }

    /**
     * Тихое разрушение блоков — порт {@code EntityMissileBaseNT.explodeStandard} (1.7.10):
     * ExplosionVNT БЕЗ {@code setSFX}, поэтому НЕ воспроизводится ванильный звук
     * {@code GENERIC_EXPLODE} и частицы {@code EXPLOSION_EMITTER}. Единственный звук
     * баллистической боеголовки при попадании — отложенный explosionLarge (near/far) из
     * {@link ExplosionEffectDispatcher} с реалистичной задержкой {@code dist/8.575} тиков (скорость
     * звука) в пределах soundRange (150/200/350). Устраняет «двойной бум» (немедленный
     * ванильный + отложенный explosionLarge), возникавший из-за прежнего {@code level.explode}.
     *
     * @param resolution разрешение рейкаста разрушения (1.7.10: tier1=24, tier2=32,
     *                   tier3=48, stealth=24, shuttle=64)
     */
    public static void standardExplode(Entity source, Level level, BlockPos pos, float power, boolean causesFire, int resolution) {
        if (!(level instanceof ServerLevel server)) return;
        int radius = Math.max(1, Math.round(power));
        queueConventional(server, pos, radius, "legacy_standard", true);
        if (causesFire) queueIncendiary(server, pos, radius, "legacy_standard_fire");
    }

    public static void warheadTier1(Entity source, ServerLevel level, BlockPos pos, boolean fire) {
        composeEffectSmall(level, pos);
        // 1.7.10 EntityMissileTier1: explodeStandard(15F, 24, fire)
        queueConventional(level, pos, 15, fire ? "tier1_incendiary" : "tier1", true);
        if (fire) queueIncendiary(level, pos, 24, "tier1_fire");
    }

    public static void warheadTier2(Entity source, ServerLevel level, BlockPos pos, boolean fire) {
        composeEffectStandard(level, pos);
        // 1.7.10 EntityMissileTier2: explodeStandard(30F, 32, fire)
        queueConventional(level, pos, 30, fire ? "tier2_incendiary" : "tier2", true);
        if (fire) queueIncendiary(level, pos, 25, "tier2_fire");
    }

    public static void warheadTier3Large(Entity source, ServerLevel level, BlockPos pos, boolean fire) {
        composeEffectLarge(level, pos);
        // 1.7.10 EntityMissileTier3: explodeStandard(50F, 48, fire)
        queueConventional(level, pos, 50, fire ? "tier3_inferno" : "tier3", true);
        if (fire) queueIncendiary(level, pos, 25, "tier3_fire");
    }

    public static void warheadStealth(Entity source, ServerLevel level, BlockPos pos) {
        composeEffectStandard(level, pos);
        // 1.7.10 EntityMissileStealth: explodeStandard(20F, 24, false)
        queueConventional(level, pos, 20, "stealth", true);
    }

    public static void warheadShuttle(Entity source, ServerLevel level, BlockPos pos) {
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 1.0D;
        double z = pos.getZ() + 0.5D;
        composeEffectLarge(level, pos);
        // 1.7.10 EntityMissileShuttle: ExplosionNT(...20F).overrideResolution(64), NOSOUND+NOPARTICLE
        queueConventional(level, pos, 20, "shuttle", true);
        ExplosionParticleUtils.spawnAirBombMushroomCloud(level, x, y, z);
        SimpleParticleType smoke = (SimpleParticleType) ModExplosionParticles.LARGE_DARK_SMOKE.get();
        for (int i = 0; i < 80; i++) {
            double vx = (level.random.nextDouble() - 0.5) * 0.4;
            double vy = 0.2 + level.random.nextDouble() * 0.5;
            double vz = (level.random.nextDouble() - 0.5) * 0.4;
            ServerExplosionParticles.sendAlwaysVisible(level, smoke, x, y, z, vx, vy, vz);
        }
    }

    public static void warheadBusterTier1(Entity source, ServerLevel level, BlockPos pos) {
        double x = pos.getX() + 0.5D;
        double z = pos.getZ() + 0.5D;
        for (int i = 0; i < 15; i++) {
            queueConventional(level, pos.below(i), 5, "buster_tier1/" + i, i == 0);
        }
        composeEffectSmall(level, pos);
        spawnShrapnelBurst(level, x, pos.getY(), z, 10);
        spawnLightRubble(level, x, pos.getY(), z, 5);
    }

    public static void warheadBusterTier2(Entity source, ServerLevel level, BlockPos pos) {
        double x = pos.getX() + 0.5D;
        double z = pos.getZ() + 0.5D;
        for (int i = 0; i < 20; i++) {
            queueConventional(level, pos.below(i), 8, "buster_tier2/" + i, i == 0);
        }
        composeEffectStandard(level, pos);
        spawnShrapnelBurst(level, x, pos.getY(), z, 15);
        spawnLightRubble(level, x, pos.getY(), z, 8);
    }

    public static void warheadDrill(Entity source, ServerLevel level, BlockPos pos) {
        double x = pos.getX() + 0.5D;
        double z = pos.getZ() + 0.5D;
        for (int i = 0; i < 30; i++) {
            queueConventional(level, pos.below(i), 10, "drill/" + i, i == 0);
        }
        composeEffectLarge(level, pos);
        ExplosionParticleUtils.spawnLargeDarkSmokes(level, x, pos.getY(), z, 40);
        spawnShrapnelBurst(level, x, pos.getY(), z, 5);
        spawnShrapnelBurst(level, x, pos.getY(), z, 20);
        ExplosionParticleUtils.spawnImpactJoltShockwave(level, x, pos.getY(), z);
    }

    /**
     * Small compose (tier 1 generic / incendiary).
     * 1.7.10-паритет: звук near/far с задержкой по расстоянию (скорость звука 8.575 б/тик,
     * soundRange=150) + волна/столб дыма/обломки — см. {@link ExplosionEffectDispatcher#composeEffectSmall}.
     */
    public static void composeEffectSmall(ServerLevel level, BlockPos pos) {
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        // 1.7.10 ExplosionCreator.composeEffectSmall: delayed-звук + партиклы
        ExplosionEffectDispatcher.composeEffectSmall(level, x, y, z);
        SimpleParticleType flash = (SimpleParticleType) ModExplosionParticles.EXPLOSION_FLASH.get();
        level.sendParticles(flash, x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        ExplosionParticleUtils.spawnCustomExplosion(level, x, y, z, 0.5F,
                (SimpleParticleType) ModExplosionParticles.EXPLOSION_SPARK.get());
    }

    /**
     * Standard compose (tier 2, stealth).
     * 1.7.10-паритет: soundRange=200, см. {@link ExplosionEffectDispatcher#composeEffectStandard}.
     */
    public static void composeEffectStandard(ServerLevel level, BlockPos pos) {
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        // 1.7.10 ExplosionCreator.composeEffectStandard: delayed-звук + партиклы
        ExplosionEffectDispatcher.composeEffectStandard(level, x, y, z);
        SimpleParticleType flash = (SimpleParticleType) ModExplosionParticles.EXPLOSION_FLASH.get();
        level.sendParticles(flash, x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        ExplosionParticleUtils.spawnCustomExplosion(level, x, y, z, 0.5F,
                (SimpleParticleType) ModExplosionParticles.EXPLOSION_SPARK.get());
        level.getServer().tell(new TickTask(2, () ->
                ExplosionParticleUtils.spawnCustomExplosion(level, x, y, z, 1.0F,
                        (SimpleParticleType) ModExplosionParticles.EXPLOSION_SPARK.get())));
    }

    /**
     * Large compose (tier 3 burst, shuttle aux).
     * 1.7.10-паритет: soundRange=350, см. {@link ExplosionEffectDispatcher#composeEffectLarge}.
     */
    public static void composeEffectLarge(ServerLevel level, BlockPos pos) {
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        // 1.7.10 ExplosionCreator.composeEffectLarge: delayed-звук + партиклы
        ExplosionEffectDispatcher.composeEffectLarge(level, x, y, z);
        SimpleParticleType flash = (SimpleParticleType) ModExplosionParticles.EXPLOSION_FLASH.get();
        level.sendParticles(flash, x, y, z, 2, 0.1D, 0.1D, 0.1D, 0.0D);
        ExplosionParticleUtils.spawnAirBombSparks(level, x, y, z);
        level.getServer().tell(new TickTask(3, () ->
                ExplosionParticleUtils.spawnAirBombShockwave(level, x, y, z)));
    }

    public static void missileDestroyed(ServerLevel level, Entity source, double x, double y, double z,
                                      Vec3 motion, @Nullable List<ItemStack> debris, @Nullable ItemStack rareDrop) {
        BlockPos center = BlockPos.containing(x, y, z);
        composeEffectSmall(level, center);
        queueConventional(level, center, 5, "destroyed", true);
        spawnShrapnelShower(level, x, y, z, motion.x, motion.y, motion.z, 15, 0.075D);
        spawnMissileDebris(level, x, y, z, motion.x, motion.y, motion.z, 0.25D, debris, rareDrop);
    }

    /** Initial burst plus legacy submunition fan, with all terrain work in the shared queue. */
    public static void clusterBurst(Entity source, ServerLevel level, BlockPos pos, int openingRadius,
                                    int count, float yaw, float pitch,
                                    float yawRand, float pitchRand, float speed) {
        if (openingRadius <= 5) composeEffectSmall(level, pos);
        else if (openingRadius <= 15) composeEffectStandard(level, pos);
        else composeEffectLarge(level, pos);
        queueConventional(level, pos, openingRadius, "cluster_opening_" + count, true);
        ExplosionChaos.cluster(level, source.getX(), source.getY(), source.getZ(), count,
                yaw, pitch, yawRand, pitchRand, speed);
    }

    /** Public boundary for ABM, submunitions, and custom secondary payloads. */
    public static void queueConventional(ServerLevel level, BlockPos pos, int radius,
                                         String variant, boolean damage) {
        ExplosionService.get(level.getServer()).enqueueScenario(
                level, payload(variant), pos, radius,
                true, false, false, false, -1,
                false, false, damage, BombEffectProfile.CONVENTIONAL);
    }

    private static void queueIncendiary(ServerLevel level, BlockPos pos, int radius, String variant) {
        ExplosionService.get(level.getServer()).enqueueScenario(
                level, payload(variant), pos, radius,
                true, false, false, false, -1,
                false, false, false, BombEffectProfile.INCENDIARY);
    }

    private static ResourceLocation payload(String variant) {
        return ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "missile/" + variant);
    }

    private static void spawnLightRubble(ServerLevel level, double x, double y, double z, int count) {
        BlockPos ground = BlockPos.containing(x, y - 0.5D, z);
        BlockState state = level.getBlockState(ground);
        if (state.isAir()) {
            state = Blocks.STONE.defaultBlockState();
        }
        BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, state);
        for (int i = 0; i < count; i++) {
            double vx = level.random.nextGaussian() * 0.75D;
            double vy = 0.5D + level.random.nextDouble() * 0.5D;
            double vz = level.random.nextGaussian() * 0.75D;
            level.sendParticles(particle, x, y, z, 1, vx, vy, vz, 0.15D);
        }
    }

    public static void spawnShrapnelBurst(ServerLevel level, double x, double y, double z, int count) {
        SimpleParticleType spark = (SimpleParticleType) ModExplosionParticles.EXPLOSION_SPARK.get();
        for (int i = 0; i < count; i++) {
            double vx = level.random.nextGaussian() * 0.8;
            double vy = 0.3 + level.random.nextDouble() * 0.6;
            double vz = level.random.nextGaussian() * 0.8;
            ServerExplosionParticles.sendAlwaysVisible(level, spark, x, y, z, vx, vy, vz);
        }
    }

    public static void spawnShrapnelShower(ServerLevel level, double x, double y, double z,
                                           double motionX, double motionY, double motionZ,
                                           int count, double deviation) {
        SimpleParticleType spark = (SimpleParticleType) ModExplosionParticles.EXPLOSION_SPARK.get();
        for (int i = 0; i < count; i++) {
            double vx = motionX + level.random.nextGaussian() * deviation;
            double vy = motionY + level.random.nextGaussian() * deviation;
            double vz = motionZ + level.random.nextGaussian() * deviation;
            ServerExplosionParticles.sendAlwaysVisible(level, spark, x, y, z, vx, vy, vz);
        }
    }

    public static void spawnMissileDebris(ServerLevel level, double x, double y, double z,
                                          double motionX, double motionY, double motionZ, double deviation,
                                          @Nullable List<ItemStack> debris, @Nullable ItemStack rareDrop) {
        if (debris != null) {
            for (ItemStack stack : debris) {
                if (stack.isEmpty()) {
                    continue;
                }
                int drops = level.random.nextInt(stack.getCount() + 1);
                for (int j = 0; j < drops; j++) {
                    ItemEntity item = new ItemEntity(level, x, y, z, stack.copyWithCount(1));
                    item.setDeltaMovement(
                            (motionX + level.random.nextGaussian() * deviation) * 0.85D,
                            (motionY + level.random.nextGaussian() * deviation) * 0.85D,
                            (motionZ + level.random.nextGaussian() * deviation) * 0.85D);
                    level.addFreshEntity(item);
                }
            }
        }
        if (rareDrop != null && !rareDrop.isEmpty() && level.random.nextInt(10) == 0) {
            ItemEntity item = new ItemEntity(level, x, y, z, rareDrop.copy());
            item.setDeltaMovement(
                    (motionX + level.random.nextGaussian() * deviation) * 0.85D,
                    (motionY + level.random.nextGaussian() * deviation) * 0.85D,
                    (motionZ + level.random.nextGaussian() * deviation) * 0.85D);
            level.addFreshEntity(item);
        }
    }

    /** Дым при пуске с площадки (клиент видит через sendParticles). */
    public static void spawnLaunchSmoke(ServerLevel level, double x, double y, double z) {
        SimpleParticleType smoke = (SimpleParticleType) ModParticleTypes.SMOKE_COLUMN.get();
        for (int i = 0; i < 40; i++) {
            double ox = (level.random.nextDouble() - 0.5D) * 1.5D;
            double oz = (level.random.nextDouble() - 0.5D) * 1.5D;
            double vy = 0.15D + level.random.nextDouble() * 0.25D;
            level.sendParticles(smoke, x + ox, y, z + oz, 1, 0.0D, vy, 0.0D, 0.02D);
        }
        SimpleParticleType dark = (SimpleParticleType) ModExplosionParticles.DARK_SMOKE.get();
        for (int i = 0; i < 25; i++) {
            double vx = (level.random.nextDouble() - 0.5D) * 0.15D;
            double vy = 0.4D + level.random.nextDouble() * 0.3D;
            double vz = (level.random.nextDouble() - 0.5D) * 0.15D;
            ServerExplosionParticles.sendAlwaysVisible(level, dark, x, y, z, vx, vy, vz);
        }
    }

    public static List<ItemStack> defaultDebrisForTier(int tier) {
        ItemStack scrap = new ItemStack(ModItems.SCRAP.get());
        return switch (tier) {
            case 0 -> List.of(
                    scrap.copyWithCount(2),
                    scrap.copyWithCount(1));
            case 1 -> List.of(
                    scrap.copyWithCount(4),
                    scrap.copyWithCount(1));
            case 2 -> List.of(
                    scrap.copyWithCount(10),
                    scrap.copyWithCount(6),
                    scrap.copyWithCount(1));
            case 3 -> List.of(
                    scrap.copyWithCount(16),
                    scrap.copyWithCount(10),
                    scrap.copyWithCount(1));
            case 4 -> List.of(
                    scrap.copyWithCount(16),
                    scrap.copyWithCount(20),
                    scrap.copyWithCount(12),
                    scrap.copyWithCount(1));
            default -> List.of(scrap.copyWithCount(2));
        };
    }
}
