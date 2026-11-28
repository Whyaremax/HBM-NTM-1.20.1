package com.hbm_m.block.generic;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.damagesource.ModDamageSources;
import com.hbm_m.sound.ModSounds;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A loaded, visibly active, short-range HBM hazard. An ordinary radio is not a hazard. */
public final class CorruptedBroadcasterBlock extends Block {
    public CorruptedBroadcasterBlock(Properties properties) { super(properties); }

    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide && !old.is(this)) level.scheduleTick(pos, this, 10);
    }

    @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rng) {
        // Older worlds can already contain the previously inert block.
        if (!level.getBlockTicks().hasScheduledTick(pos, this)) level.scheduleTick(pos, this, 10);
    }

    @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rng) {
        level.scheduleTick(pos, this, 10);
        if (!ModClothConfig.get().enableCorruptedBroadcaster) return;
        var center = Vec3.atCenterOf(pos);
        var targets = new ArrayList<LivingEntity>();
        level.getEntities(EntityTypeTest.forClass(LivingEntity.class), new AABB(center, center).inflate(25),
                mob -> mob.isAlive() && !mob.isSpectator() && mob.distanceToSqr(center) <= 625, targets, 128);
        if (targets.isEmpty()) return;
        level.sendParticles(ParticleTypes.ENTITY_EFFECT, center.x, center.y + .75, center.z, 4, .35, .24, .35, 0);
        if ((level.getGameTime() / 10 + pos.hashCode()) % 8 == 0)
            level.playSound(null, pos, ModSounds.CORRUPTED_BROADCAST.get(), SoundSource.BLOCKS, 1.5F, 1F);
        for (var target : targets) {
            var confusion = target.getEffect(MobEffects.CONFUSION);
            if (confusion == null || confusion.getDuration() < 100) target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 300));
            double distance = Math.sqrt(target.distanceToSqr(center));
            if (distance < 15) target.hurt(ModDamageSources.broadcast(level), (float) ((15 - distance) / 15 * 10));
        }
    }
}
