package com.hbm_m.hazard;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.effect.ModEffects;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.util.ArmorUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Only the dust emitted by paid HBM processing cycles is hazardous, never carried items. */
public final class BerylliumDust {
    private static final int DOSES_TO_ONSET = 4;
    private static final int EXPOSURE_WINDOW = 45 * 20;
    private static final int EFFECT_DURATION = 90 * 20;
    private static final String EXPOSURE_KEY = "hbm_m:beryllium_exposure";
    private static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(0.69F, 0.78F, 0.72F), 1.15F);
    private static final double RADIUS = 3;

    private BerylliumDust() {}

    public static boolean isPowder(ItemStack stack) {
        return stack.is(ModItems.getPowder(ModIngots.BERYLLIUM).get());
    }

    public static void emit(Level level, Vec3 vent) {
        if (!(level instanceof ServerLevel server) || !ModClothConfig.get().enableBerylliosis) return;
        server.sendParticles(DUST, vent.x, vent.y, vent.z, 28, 0.65, 0.27, 0.65, 0.01);
        long now = server.getServer().overworld().getGameTime();
        for (var living : server.getEntitiesOfClass(LivingEntity.class, new AABB(vent, vent).inflate(RADIUS))) {
            Vec3 eyes = living.getEyePosition();
            if (!living.isAlive() || eyes.distanceToSqr(vent) > RADIUS * RADIUS
                    || (living instanceof Player player && (player.isCreative() || player.isSpectator()))
                    || ArmorUtil.checkForAsbestos(living)
                    || server.clip(new ClipContext(vent, eyes, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, living))
                            .getType() != HitResult.Type.MISS) continue;
            expose(living, now);
        }
    }

    private static void expose(LivingEntity living, long now) {
        CompoundTag data = living.getPersistentData();
        CompoundTag exposure = data.getCompound(EXPOSURE_KEY);
        long expires = exposure.getLong("expires");
        int previous = now < expires && expires - now <= EXPOSURE_WINDOW ? exposure.getInt("dose") : 0;
        if (previous + 1 >= DOSES_TO_ONSET) {
            living.addEffect(new MobEffectInstance(ModEffects.BERYLLIOSIS.get(), EFFECT_DURATION));
            data.remove(EXPOSURE_KEY);
            return;
        }
        exposure.putInt("dose", previous + 1);
        exposure.putLong("expires", now + EXPOSURE_WINDOW);
        data.put(EXPOSURE_KEY, exposure);
        if (previous == 0 && living instanceof Player player)
            player.displayClientMessage(Component.translatable("message.hbm_m.beryllium_dust"), true);
    }
}
