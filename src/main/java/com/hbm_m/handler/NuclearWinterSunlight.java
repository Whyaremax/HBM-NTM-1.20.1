package com.hbm_m.handler;

import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.radiation.ChunkRadiationManager;
import com.hbm_m.world.biome.ModBiomes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;

/** Prevents vanilla sunlight ignition specifically inside HBM nuclear zones. */
public final class NuclearWinterSunlight {
    private NuclearWinterSunlight() {}

    public static boolean suppressesSunBurn(Mob mob) {
        if (!(mob.level() instanceof ServerLevel level)) return false;
        var biomeKey = level.getBiome(mob.blockPosition()).unwrapKey().orElse(null);
        if (ModBiomes.INNER_CRATER_KEY.equals(biomeKey)
                || ModBiomes.CRATER_KEY.equals(biomeKey)
                || ModBiomes.OUTER_CRATER_KEY.equals(biomeKey)) return true;

        if (ChunkRadiationManager.getRadiation(level, mob.getBlockX(), mob.getBlockY(), mob.getBlockZ()) > 0F) {
            return true;
        }
        return ExplosionService.get(level.getServer()).hasActiveNuclearAtmosphere(level, mob.blockPosition());
    }
}
