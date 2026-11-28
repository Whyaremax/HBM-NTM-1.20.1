package com.hbm_m.blockentity.machines.dfc;

import com.hbm_m.damagesource.ModDamageSources;
import com.hbm_m.util.ArmorUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class DarkFusionHazards {
    private DarkFusionHazards() {}

    static void pulse(ServerLevel level, BlockPos core, BlockPos emitter, BlockPos receiver) {
        beam(level, emitter, receiver);
        expose(level, core, 3, 10);
    }

    static void expose(ServerLevel level, BlockPos core, int innerRange, int outerRange) {
        AABB inner = new AABB(core).inflate(innerRange);
        Vec3 radiationOrigin = Vec3.atCenterOf(core).add(0, 6, 0);
        for (var entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(core).inflate(outerRange))) {
            if (inner.intersects(entity.getBoundingBox()) && !ArmorUtil.checkForHaz2(entity)) {
                entity.hurt(ModDamageSources.amsCore(level), 10_000);
            } else if (!ArmorUtil.checkForHazmat(entity) && hasLineOfSight(level, entity, radiationOrigin)) {
                entity.hurt(ModDamageSources.ams(level), 1_000);
                entity.setSecondsOnFire(3);
            }
        }
    }

    static void beam(ServerLevel level, BlockPos from, BlockPos to) {
        Vec3 a = Vec3.atCenterOf(from);
        Vec3 b = Vec3.atCenterOf(to);
        AABB area = new AABB(a, b).inflate(0.3);
        for (var entity : level.getEntitiesOfClass(LivingEntity.class, area)) {
            entity.hurt(ModDamageSources.amsCore(level), 50);
            entity.setSecondsOnFire(10);
        }
    }

    private static boolean hasLineOfSight(ServerLevel level, LivingEntity target, Vec3 from) {
        var ray = new ClipContext(from, target.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target);
        return level.clip(ray).getType() == HitResult.Type.MISS;
    }
}
