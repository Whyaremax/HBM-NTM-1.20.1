package com.hbm_m.entity.mob;

import com.hbm_m.api.entity.IRadiationImmune;
import com.hbm_m.damagesource.ModDamageTypes;
import com.hbm_m.entity.projectile.TurretBulletEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Ordinary Cyber Crab, the legacy source of the VT-40 armor upgrade. */
public final class CyberCrabEntity extends Monster implements RangedAttackMob, IRadiationImmune {
    public CyberCrabEntity(EntityType<? extends CyberCrabEntity> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 4).add(Attributes.MOVEMENT_SPEED, .75)
                .add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, .75));
        goalSelector.addGoal(3, new RangedAttackGoal(this, .5, 60, 80, 15F));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, .5));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, true,
                mob -> !(mob instanceof CyberCrabEntity || mob instanceof Creeper)));
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        return !(source.is(ModDamageTypes.TAU) || source.is(ModDamageTypes.TAU_BLAST)) && super.hurt(source, amount);
    }

    @Override public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && isAlive() && (isInWaterRainOrBubble() || isOnFire())) hurt(damageSources().generic(), 10F);
    }

    @Override public void performRangedAttack(LivingEntity target, float distanceFactor) {
        if (!(level() instanceof ServerLevel level)) return;
        var origin = new Vec3(getX(), getY(.72), getZ());
        var direction = new Vec3(target.getX(), target.getY(.5), target.getZ()).subtract(origin).normalize();
        if (direction.lengthSqr() == 0) return;
        var muzzle = origin.add(direction.scale(.48));
        var velocity = direction.scale(1.6);
        var shot = TurretBulletEntity.create(level, muzzle.x, muzzle.y, muzzle.z, velocity.x, velocity.y, velocity.z,
                3F, ModItems.TURRET_AMMO.get());
        shot.setOwner(this);
        if (level.addFreshEntity(shot)) playSound(ModSounds.CYBER_CRAB_SHOT.get(), 1F, 2F);
    }

    @Override protected SoundEvent getHurtSound(DamageSource source) { return ModSounds.CYBER_CRAB.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.CYBER_CRAB.get(); }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level)
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(.5), getZ(), 6, .28, .15, .28, .02);
    }
}
