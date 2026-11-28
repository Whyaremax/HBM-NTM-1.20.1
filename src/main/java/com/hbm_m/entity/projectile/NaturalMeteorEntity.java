package com.hbm_m.entity.projectile;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.damagesource.ModDamageSources;
import com.hbm_m.item.ModItems;
import com.hbm_m.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/** Ordinary environmental meteor. Never uses orbital weapon effects or forced chunk tickets. */
public final class NaturalMeteorEntity extends Entity {
    private static final EntityDataAccessor<Boolean> SAFE = SynchedEntityData.defineId(NaturalMeteorEntity.class, EntityDataSerializers.BOOLEAN);
    private int flightTicks;

    public NaturalMeteorEntity(EntityType<? extends NaturalMeteorEntity> type, Level level) { super(type, level); }

    public boolean safeImpact() { return entityData.get(SAFE); }
    public void setSafeImpact(boolean value) { entityData.set(SAFE, value); }
    public static boolean loaded(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }

    @Override public void tick() {
        if (isRemoved()) return;
        super.tick();
        var next = position().add(getDeltaMovement());
        if (!(level() instanceof ServerLevel level)) {
            setPos(next);
            for (int i = 0; i < 3; i++) level().addParticle(i == 0 ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE,
                    getRandomX(1), getY() + .5 + random.nextDouble(), getRandomZ(1), 0, .07, 0);
            return;
        }
        if (!ModClothConfig.get().enableNaturalMeteors || ++flightTicks > 320 || next.y < level.getMinBuildHeight()
                || !level.getWorldBorder().isWithinBounds(BlockPos.containing(next)) || !loaded(level, BlockPos.containing(next))) {
            discard();
            return;
        }
        var hit = level.clip(new ClipContext(position(), next, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
        if (hit.getType() == HitResult.Type.MISS) {
            setPos(next);
            if (flightTicks % 80 == 1) level.playSound(null, getX(), getY(), getZ(), ModSounds.NATURAL_METEOR_FALL.get(), SoundSource.AMBIENT, 8F, .92F);
            return;
        }
        var p = hit.getLocation().add(0, .15, 0);
        var impact = BlockPos.containing(p);
        for (int x = (impact.getX() - 12) >> 4; x <= (impact.getX() + 12) >> 4; x++) {
            for (int z = (impact.getZ() - 12) >> 4; z <= (impact.getZ() + 12) >> 4; z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null) { discard(); return; }
            }
        }
        boolean terrain = !safeImpact() && ModClothConfig.get().enableNaturalMeteorTerrainDamage;
        level.explode(this, ModDamageSources.meteorite(level), null, p.x, p.y, p.z, 5F, false,
                terrain ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
        setPos(p.add(0, .45, 0));
        spawnAtLocation(new ItemStack(ModItems.FRAGMENT_METEORITE.get(), 1 + random.nextInt(3)));
        level.playSound(null, p.x, p.y, p.z, ModSounds.OLD_EXPLOSION.get(), SoundSource.AMBIENT, 5F, .63F);
        discard();
    }

    @Override protected void defineSynchedData() { entityData.define(SAFE, false); }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { setSafeImpact(tag.getBoolean("SafeImpact")); flightTicks = tag.getInt("FlightTicks"); }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { tag.putBoolean("SafeImpact", safeImpact()); tag.putInt("FlightTicks", flightTicks); }
    @Override public boolean fireImmune() { return true; }
    @Override public boolean hurt(DamageSource source, float amount) { return false; }
}
