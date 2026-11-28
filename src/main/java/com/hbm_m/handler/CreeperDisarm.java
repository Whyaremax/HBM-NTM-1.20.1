package com.hbm_m.handler;

import com.hbm_m.item.ModItems;
import com.hbm_m.sound.ModSounds;
import java.util.ArrayList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** The same one-time server operation for armor, a pedestal, and the handheld Defuser. */
public final class CreeperDisarm {
    private static final String SAVED = "hbm_m:creeper_defused";
    private static final int PULSE_LIMIT = 128;

    private CreeperDisarm() {}

    public interface FuseAccess {
        void hbm_m$resetFuse();
        void hbm_m$removeSwellGoal();
    }

    public static boolean isDefused(Creeper creeper) { return creeper.getPersistentData().getBoolean(SAVED); }

    public static boolean defuse(Creeper creeper, @Nullable LivingEntity wearer) {
        if (!(creeper.level() instanceof ServerLevel level) || !creeper.isAlive() || isDefused(creeper)) return false;
        seal(creeper);
        if (wearer != null) {
            // Set the marker first so repeated or re-entrant hits cannot mint more fuses.
            creeper.spawnAtLocation(ModItems.SAFETY_FUSE.get());
            level.playSound(null, creeper.getX(), creeper.getY(), creeper.getZ(), ModSounds.CREEPER_PIN_PULL.get(),
                    SoundSource.NEUTRAL, 1f, 1f);
            creeper.hurt(level.damageSources().mobAttack(wearer), 1f);
        }
        return true;
    }

    private static void seal(Creeper creeper) {
        creeper.getPersistentData().putBoolean(SAVED, true);
        var access = (FuseAccess) creeper;
        access.hbm_m$removeSwellGoal();
        access.hbm_m$resetFuse();
    }

    public static void transfer(Creeper original, Creeper converted) {
        if (isDefused(original)) seal(converted);
    }

    public static void pulse(ServerLevel level, AABB range, @Nullable LivingEntity wearer) {
        var found = new ArrayList<Creeper>();
        level.getEntities(EntityTypeTest.forClass(Creeper.class), range,
                mob -> mob.isAlive() && !isDefused(mob), found, PULSE_LIMIT);
        found.forEach(creeper -> defuse(creeper, wearer));
    }
}
