package com.hbm_m.entity.missile;

import com.hbm_m.entity.ModEntities;
import com.hbm_m.bomb.BombEffectProfile;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.lib.RefStrings;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Прототип баллистической ракеты (Tier 0, missile_test).
 *
 * При столкновении с поверхностью вызывает тот же ядерный взрыв,
 * что и авиационная бомба AirNukeBombProjectileEntity.
 */
public class MissileTestEntity extends MissileBaseEntity {

    public MissileTestEntity(EntityType<? extends MissileTestEntity> type, Level level) {
        super(type, level);
    }

    public MissileTestEntity(Level level) {
        this(ModEntities.MISSILE_TEST.get(), level);
    }

    @Override
    protected void onMissileImpact(BlockPos pos) {
        if (this.level().isClientSide) {
            return;
        }
        if (this.level() instanceof ServerLevel server) {
            ExplosionService.get(server.getServer()).enqueueScenario(
                    server,
                    ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "missile/test"),
                    pos, 25, true,
                    false, false, false, 0,
                    true, true, true, BombEffectProfile.STANDARD);
        }
    }
}
