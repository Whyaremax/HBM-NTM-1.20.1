package com.hbm_m.handler;

import com.hbm_m.armormod.item.WeatherCharmItem;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.projectile.NaturalMeteorEntity;
import com.hbm_m.lib.RefStrings;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RefStrings.MODID)
public final class NaturalMeteorEvents {
    private static final String STATE_ID = "hbm_natural_meteors";
    private NaturalMeteorEvents() {}

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)
                || level.dimension() != Level.OVERWORLD || level.getGameTime() % 20 != 0) return;
        var config = ModClothConfig.get();
        if (!config.enableNaturalMeteors || level.players().isEmpty()) return;
        var state = level.getDataStorage().computeIfAbsent(MeteorState::load, MeteorState::new, STATE_ID);
        long now = level.getGameTime();
        boolean shower = config.enableNaturalMeteorShowers && now < state.showerUntil;
        int average = shower ? Math.min(900, config.naturalMeteorAverageSeconds) : config.naturalMeteorAverageSeconds;
        if (level.getRandom().nextInt(Math.max(30, average)) != 0 || now - state.lastAttempt < 20L * 15) return;
        state.lastAttempt = now;
        if (config.enableNaturalMeteorShowers && !shower && level.getRandom().nextInt(100) == 0)
            state.showerUntil = now + (long) (27_000 + level.getRandom().nextInt(9_001));
        state.setDirty();
        var player = level.players().get(level.getRandom().nextInt(level.players().size()));
        trySpawn(level, player);
    }

    /** A failed roll for this player is never reassigned to a neighbor. No new chunks are loaded. */
    public static NaturalMeteorEntity trySpawn(ServerLevel level, ServerPlayer player) {
        if (!ModClothConfig.get().enableNaturalMeteors || level.dimension() != Level.OVERWORLD || player.level() != level
                || !player.isAlive() || player.isSpectator() || player.isCreative()) return null;
        var worn = WeatherCharmItem.wornMode(player);
        if (worn == WeatherCharmItem.Mode.PREVENT) return null;
        var area = WeatherPedestals.modeAt(level, player.blockPosition());
        if (area == WeatherCharmItem.Mode.PREVENT) return null;
        boolean safe = worn == WeatherCharmItem.Mode.DEFLECT || area == WeatherCharmItem.Mode.DEFLECT;
        var rng = player.getRandom();
        for (int i = 0; i < 8; i++) {
            double angle = rng.nextDouble() * Math.PI * 2;
            double dx = Math.cos(angle), dz = Math.sin(angle);
            double distance = safe ? 56 + rng.nextDouble() * 24 : 12 + rng.nextDouble() * 80;
            double x = player.getX() + dx * distance, z = player.getZ() + dz * distance;
            var pos = BlockPos.containing(x, level.getMaxBuildHeight() + 24, z);
            if (!level.getWorldBorder().isWithinBounds(pos) || !NaturalMeteorEntity.loaded(level, pos)) continue;
            var meteor = ModEntities.NATURAL_METEOR.get().create(level);
            if (meteor == null) return null;
            meteor.setPos(x, pos.getY(), z);
            meteor.setDeltaMovement(new Vec3(safe ? dx * .16 : (rng.nextDouble() - .5) * .24, -2.5,
                    safe ? dz * .16 : (rng.nextDouble() - .5) * .24));
            meteor.setSafeImpact(safe);
            return level.addFreshEntity(meteor) ? meteor : null;
        }
        return null;
    }

    private static final class MeteorState extends SavedData {
        long showerUntil, lastAttempt = -300;
        static MeteorState load(CompoundTag tag) {
            var data = new MeteorState();
            if (tag.getInt("Version") == 1) {
                data.lastAttempt = tag.getLong("LastAttempt");
                data.showerUntil = tag.getLong("ShowerUntil");
            }
            return data;
        }
        @Override public CompoundTag save(CompoundTag tag) {
            tag.putInt("Version", 1);
            tag.putLong("LastAttempt", lastAttempt);
            tag.putLong("ShowerUntil", showerUntil);
            return tag;
        }
    }
}
