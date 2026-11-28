package com.hbm_m.particle.helper;

import com.hbm_m.network.AuxParticlePacket;
import com.hbm_m.network.ModPacketHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

/**
 * Dedicated-server-safe sender for the legacy ballistic-missile explosion
 * effect. Client classes deliberately live in {@link ExplosionCreator}; a
 * server impact must never load Minecraft's client sound implementation.
 */
public final class ExplosionEffectDispatcher {

    private ExplosionEffectDispatcher() {
    }

    public static void composeEffect(ServerLevel level, double x, double y, double z,
                                     int cloudCount, float cloudScale, float cloudSpeedMult,
                                     float waveScale, int debrisCount, int debrisSize,
                                     int debrisRetry, float debrisVelocity,
                                     float debrisHorizontalDeviation, float debrisVerticalOffset,
                                     float soundRange) {
        CompoundTag data = new CompoundTag();
        data.putString("type", "explosionLarge");
        data.putInt("cloudCount", cloudCount);
        data.putFloat("cloudScale", cloudScale);
        data.putFloat("cloudSpeedMult", cloudSpeedMult);
        data.putFloat("waveScale", waveScale);
        data.putInt("debrisCount", debrisCount);
        data.putInt("debrisSize", debrisSize);
        data.putInt("debrisRetry", debrisRetry);
        data.putFloat("debrisVelocity", debrisVelocity);
        data.putFloat("debrisHorizontalDeviation", debrisHorizontalDeviation);
        data.putFloat("debrisVerticalOffset", debrisVerticalOffset);
        data.putFloat("soundRange", soundRange);

        ModPacketHandler.sendToPlayersNear(level, x, y, z,
                Math.max(300, (int) soundRange), ModPacketHandler.AUX_PARTICLE,
                new AuxParticlePacket(data, x, y, z));
    }

    /** Tier 1 generic/incendiary missile. */
    public static void composeEffectSmall(ServerLevel level, double x, double y, double z) {
        composeEffect(level, x, y, z, 10, 2F, 0.5F, 25F,
                5, 8, 20, 0.75F, 1F, -2F, 150);
    }

    /** Tier 2 strong/stealth missile. */
    public static void composeEffectStandard(ServerLevel level, double x, double y, double z) {
        composeEffect(level, x, y, z, 15, 5F, 1F, 45F,
                10, 16, 50, 1F, 3F, -2F, 200);
    }

    /** Tier 3 burst/inferno missile. */
    public static void composeEffectLarge(ServerLevel level, double x, double y, double z) {
        composeEffect(level, x, y, z, 30, 6.5F, 2F, 65F,
                25, 16, 50, 1.25F, 3F, -2F, 350);
    }
}
