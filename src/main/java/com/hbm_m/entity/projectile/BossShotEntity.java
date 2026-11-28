package com.hbm_m.entity.projectile;

import com.hbm_m.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Finite, non-griefing boss shots with vanilla block/entity sweeps and client-only trails. */
public final class BossShotEntity extends Projectile {
    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(BossShotEntity.class, EntityDataSerializers.BYTE);
    public enum Kind {
        BURST(3.5F, 8, 30, 0, 0, 0xffaf58), ORB(.55F, 100, 60, 0, 1.5F, 0xbb70fb),
        BOLT(1.5F, 18, 40, 0, .5F, 0xff4655), ROCKET(1.32F, 18, 65, .035, 5, 0xfc9864),
        TRACER(2F, 18, 55, 0, 0, 0xff3448), METEOR(1.2F, 25, 55, .04, 2.5F, 0xff7a42),
        WORM_LASER(3F, 45, 55, 0, 0, 0xff4030), WORM_BOLT(1.65F, 22, 45, 0, 0, 0xff8a36);
        final float speed, damage, blast;
        final int life, color;
        final double gravity;
        Kind(float speed, float damage, int life, double gravity, float blast, int color) {
            this.speed = speed; this.damage = damage; this.life = life; this.gravity = gravity; this.blast = blast; this.color = color;
        }
    }

    private int age;

    public BossShotEntity(EntityType<? extends BossShotEntity> type, Level level) { super(type, level); }
    @Override protected void defineSynchedData() { entityData.define(KIND, (byte) Kind.BURST.ordinal()); }
    public Kind kind() { return Kind.values()[Mth.clamp(entityData.get(KIND), 0, Kind.values().length - 1)]; }

    public static void fire(ServerLevel level, LivingEntity owner, Kind kind, Vec3 position, Vec3 target, float spread) {
        var at = BlockPos.containing(position);
        if (level.isOutsideBuildHeight(at) || !level.hasChunkAt(at)) return;
        var shot = ModEntities.BOSS_SHOT.get().create(level);
        if (shot == null) return;
        shot.entityData.set(KIND, (byte) kind.ordinal());
        shot.setOwner(owner);
        shot.setPos(position);
        var direction = target.subtract(position);
        shot.shoot(direction.x, direction.y, direction.z, kind.speed, spread);
        level.addFreshEntity(shot);
    }

    @Override public void tick() {
        super.tick();
        var kind = kind();
        var motion = getDeltaMovement().add(0, -kind.gravity, 0);
        var destination = position().add(motion);
        if (level().isClientSide) {
            setDeltaMovement(motion);
            setPos(destination);
            var tint = new Vector3f(((kind.color >> 16) & 255) / 255F, ((kind.color >> 8) & 255) / 255F, (kind.color & 255) / 255F);
            for (int i = 0; i < 4; i++) {
                Vec3 at = destination.subtract(motion.scale(i * .25));
                level().addParticle(new DustParticleOptions(tint, kind == Kind.ORB ? 2F : .65F), at.x, at.y, at.z, 0, 0, 0);
            }
            if (kind == Kind.METEOR || kind == Kind.ROCKET)
                level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0, 0, 0);
            return;
        }
        if (++age > kind.life || level().isOutsideBuildHeight(BlockPos.containing(destination))
                || !level().hasChunkAt(BlockPos.containing(destination))) { discard(); return; }
        setDeltaMovement(motion);
        var result = trace(destination);
        if (result.getType() != HitResult.Type.MISS && !net.minecraftforge.event.ForgeEventFactory.onProjectileImpact(this, result)) {
            onHit(result);
            return;
        }
        setPos(destination);
        if (kind == Kind.ORB && age % 10 == 5 && level() instanceof ServerLevel server && getOwner() instanceof LivingEntity owner) {
            int fired = 0;
            for (var target : server.getEntitiesOfClass(Player.class, getBoundingBox().inflate(50), player -> player.isAlive()
                    && !player.isCreative() && !player.isSpectator())) {
                fire(server, owner, Kind.BOLT, position(), target.getEyePosition(), 2);
                if (++fired == 8) break;
            }
        }
    }

    @Override public boolean canHitEntity(Entity entity) {
        var owner = getOwner();
        return (owner == null || !entity.is(owner)) && !(entity instanceof BossShotEntity) && super.canHitEntity(entity);
    }

    private HitResult trace(Vec3 destination) {
        Vec3 from = position();
        var block = level().clip(new ClipContext(from, destination, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = block.getType() == HitResult.Type.MISS ? destination : block.getLocation();
        double nearest = from.distanceToSqr(end);
        EntityHitResult hit = null;
        for (var candidate : level().getEntities(this, new AABB(from, end).inflate(1), this::canHitEntity)) {
            var box = candidate.getBoundingBox().inflate(.3F);
            // Minecraft's segment clip omits t=0 and t=1. A hitbox face
            // exactly on a tick boundary must count at the next tick's
            // origin; otherwise both adjacent steps can miss that victim.
            Vec3 contact = box.inflate(1e-7).contains(from) ? from : box.clip(from, end).orElse(null);
            if (contact == null) continue;
            double distance = from.distanceToSqr(contact);
            if (distance < nearest || hit == null && block.getType() == HitResult.Type.MISS && distance == nearest) {
                nearest = distance;
                hit = new EntityHitResult(candidate, contact);
            }
        }
        return hit == null ? block : hit;
    }

    @Override protected void onHit(HitResult result) {
        if (!(level() instanceof ServerLevel server)) return;
        var kind = kind();
        var at = result.getLocation();
        if (result instanceof EntityHitResult target && target.getEntity().hurt(damageSources().mobProjectile(this,
                getOwner() instanceof LivingEntity owner ? owner : null), kind.damage)
                && kind == Kind.METEOR && target.getEntity() instanceof LivingEntity living) living.setSecondsOnFire(3);
        if (kind.blast > 0) server.explode(this, at.x, at.y, at.z, kind.blast, Level.ExplosionInteraction.NONE);
        if (kind == Kind.TRACER && getOwner() instanceof LivingEntity owner) {
            fire(server, owner, Kind.METEOR, at.add(0, 30 + random.nextInt(10), 0), at, 0);
        }
        discard();
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("ShotKind", entityData.get(KIND));
        tag.putInt("Lifetime", age);
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(KIND, (byte) Mth.clamp(tag.getByte("ShotKind"), 0, Kind.values().length - 1));
        age = Mth.clamp(tag.getInt("Lifetime"), 0, kind().life);
    }
}
