package com.hbm_m.explosion;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.entity.logic.EntityNukeExplosionMK5;
import com.hbm_m.explosion.command.ExplosionCommandOptions;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.lib.RefStrings;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Модульный API для запуска ядерного взрыва MK5 из любой бомбы/блока/ракеты.
 */
public final class NuclearExplosionAPI {

    private NuclearExplosionAPI() {}

    /** Радиус по умолчанию для Fat Man, если в конфиге не задан. */
    private static final int DEFAULT_FAT_MAN_RADIUS = 35;

    /**
     * Запускает ядерный взрыв по конфигу. Вызывать на сервере; визуал гриба на клиенте - отдельно через NukeTorexCreator.
     */
    public static EntityNukeExplosionMK5 start(Level level, Vec3 pos, NuclearExplosionConfig cfg) {
        return start(level, pos.x, pos.y, pos.z, cfg, ExplosionCommandOptions.DEFAULT);
    }

    /**
     * Запускает ядерный взрыв по конфигу (координаты).
     */
    public static EntityNukeExplosionMK5 start(Level level, BlockPos pos, NuclearExplosionConfig cfg) {
        return start(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, cfg, ExplosionCommandOptions.DEFAULT);
    }

    /**
     * Запускает ядерный взрыв по конфигу. Только серверная логика; клиентский гриб - через пакет/NukeTorexCreator.
     */
    public static EntityNukeExplosionMK5 start(Level level, double x, double y, double z, NuclearExplosionConfig cfg) {
        return start(level, x, y, z, cfg, ExplosionCommandOptions.DEFAULT);
    }

    /**
     * Запуск MK5 с переключателями команды / параметрами сценария.
     */
    public static EntityNukeExplosionMK5 start(Level level, double x, double y, double z,
                                               NuclearExplosionConfig cfg, ExplosionCommandOptions cmd) {
        if (level.isClientSide) {
            return null;
        }

        int scaled = Math.round(cfg.baseStrength * cmd.amplifier());
        if (scaled <= 0) {
            scaled = 25;
        } else {
            scaled = Math.max(1, scaled);
        }
        // Keep the legacy return type for binary/source compatibility, but the
        // authoritative work now lives in persistent SavedData rather than a
        // fragile entity. Existing callers ignore the returned entity.
        ServerLevel serverLevel = (ServerLevel) level;
        ExplosionService.get(serverLevel.getServer()).enqueueScenario(
                serverLevel,
                ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "legacy_mk5"),
                BlockPos.containing(x, y, z),
                scaled,
                cmd.crater(),
                cfg.falloutEnabled && cmd.fallout(),
                cfg.radiationEnabled && cmd.damage(),
                false,
                cfg.mushroomType,
                cmd.sound(),
                cmd.particles(),
                cmd.damage());
        return null;
    }

    /**
     * Удобный запуск взрыва в стиле Fat Man: радиус из конфига мода.
     */
    public static EntityNukeExplosionMK5 startFatMan(Level level, BlockPos pos) {
        return startFatMan(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, ExplosionCommandOptions.DEFAULT);
    }

    /**
     * То же по координатам (для блоков, вызывающих explode(level, x, y, z)).
     */
    public static EntityNukeExplosionMK5 startFatMan(Level level, double x, double y, double z) {
        return startFatMan(level, x, y, z, ExplosionCommandOptions.DEFAULT);
    }

    public static EntityNukeExplosionMK5 startFatMan(Level level, double x, double y, double z, ExplosionCommandOptions cmd) {
        int radius = Math.max(1, Math.round(getFatManRadius() * cmd.amplifier()));
        NuclearExplosionConfig cfg = NuclearExplosionConfig.builder(radius)
                .fallout(cmd.fallout())
                .radiation(true)
                .mushroomType(0)
                .build();
        return start(level, x, y, z, cfg, cmd);
    }

    private static int getFatManRadius() {
        try {
            return ModClothConfig.get().manRadius;
        } catch (Exception e) {
            return DEFAULT_FAT_MAN_RADIUS;
        }
    }

}
