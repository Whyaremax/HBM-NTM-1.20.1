package com.hbm_m.particle.helper;

import com.hbm_m.particle.nt.NukeExplosionRings;
import com.hbm_m.particle.nt.NukeTorex;
import com.hbm_m.particle.nt.ParticleEngineNT;
import com.hbm_m.util.BobMathUtil;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class NukeTorexCreator implements IParticleCreator {

    public static final int NUCLEAR_FLASH_RANGE = 1_000;
    public static final int NUCLEAR_FLASH_BLINDNESS_TICKS = 5 * 20;

    public static void statFacStandard(Level level, double x, double y, double z, float scale) {
        statFac(level, x, y, z, scale, 0);
    }

    public static void statFacBale(Level level, double x, double y, double z, float scale) {
        statFac(level, x, y, z, scale, 1);
    }

    private static void statFac(Level level, double x, double y, double z, float scale, int type) {
        CompoundTag tag = new CompoundTag();
        tag.putString("type", "nuke");
        tag.putFloat("scale", scale);
        if (type == 0 || type == 1) tag.putInt("cType", type);
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            applyFlashBlindness(serverLevel, x, y, z, NUCLEAR_FLASH_RANGE);
            IParticleCreator.sendPacket(serverLevel, x, y, z, NUCLEAR_FLASH_RANGE, tag);
        }
    }

    /**
     * Applies the gameplay after-image to exactly the same spherical exposure
     * area used by the mushroom-cloud/flash packet. Keeping this on the server
     * makes the five-second duration authoritative in multiplayer.
     */
    public static void applyFlashBlindness(net.minecraft.server.level.ServerLevel level,
                                           double x, double y, double z, double range) {
        Vec3 center = new Vec3(x, y, z);
        double rangeSq = range * range;
        for (net.minecraft.server.level.ServerPlayer player : level.players()) {
            if (player.position().distanceToSqr(center) > rangeSq) continue;
            player.addEffect(new MobEffectInstance(
                    MobEffects.BLINDNESS,
                    NUCLEAR_FLASH_BLINDNESS_TICKS,
                    0,
                    false,
                    false,
                    true));
        }
    }

    @Override
    public void makeParticle(ClientLevel level, Player player, RandomSource rand, double x, double y, double z, CompoundTag tag) {
        int type = tag.contains("cType") ? tag.getInt("cType") : 0;
        float scale = tag.getFloat("scale");
        float clampedScale = Mth.clamp((float) BobMathUtil.squirt(scale * 0.01) * 1.5F, 0.5F, 5F);
        NukeTorex torex = new NukeTorex(level, x, y, z).setScale(clampedScale, true);
        torex.setType(type);
        ParticleEngineNT.INSTANCE.add(torex);

        NukeExplosionRings rings = new NukeExplosionRings(level, x, y, z).setScale(clampedScale);
        ParticleEngineNT.INSTANCE.add(rings);
    }
}
