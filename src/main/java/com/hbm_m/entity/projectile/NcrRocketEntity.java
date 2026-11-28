package com.hbm_m.entity.projectile;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.powerarmor.NcrRocketAmmo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** A short range projectile; only the server steers it, spends it, and applies impact effects. */
@Mod.EventBusSubscriber(modid = RefStrings.MODID)
public final class NcrRocketEntity extends Projectile {
    private static final EntityDataAccessor<Boolean> BURNING =
            SynchedEntityData.defineId(NcrRocketEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GUIDED =
            SynchedEntityData.defineId(NcrRocketEntity.class, EntityDataSerializers.BOOLEAN);
    private NcrRocketAmmo ammo;
    private boolean impacted, acceptedBlast;
    private int flightTicks, fireRemaining;

    public NcrRocketEntity(EntityType<? extends NcrRocketEntity> type, Level level) { super(type, level); }

    public static NcrRocketEntity create(ServerPlayer owner, NcrRocketAmmo ammo, boolean guided) {
        var rocket = new NcrRocketEntity(ModEntities.NCR_ROCKET.get(), owner.serverLevel());
        rocket.setOwner(owner);
        rocket.ammo = ammo;
        rocket.entityData.set(GUIDED, guided);
        Vec3 aim = owner.getLookAngle();
        double yaw = Math.toRadians(owner.getYRot());
        double side = owner.getRandom().nextBoolean() ? .25 : -.25;
        rocket.setPos(owner.getEyePosition().add(Math.cos(yaw) * side, -.08, Math.sin(yaw) * side));
        rocket.setDeltaMovement(aim.scale(.4));
        rocket.align();
        return rocket;
    }

    @Override protected void defineSynchedData() {
        entityData.define(BURNING, false);
        entityData.define(GUIDED, false);
    }
    public boolean isLingering() { return entityData.get(BURNING); }
    public NcrRocketAmmo ammo() { return ammo; }
    public boolean guided() { return entityData.get(GUIDED); }
    public int fireRemaining() { return fireRemaining; }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (!isLingering() && getDeltaMovement().lengthSqr() > .01) {
                // Server position/velocity updates arrive every tick. This trail has no collision logic.
                Vec3 tail = position().subtract(getDeltaMovement().normalize().scale(.35));
                level().addParticle(ParticleTypes.SMOKE, tail.x, tail.y, tail.z, 0, .016, 0);
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || ammo == null) { discard(); return; }
        if (isLingering()) { tickFire(level); return; }
        boolean guided = guided();
        if (impacted || ++flightTicks > (guided ? 400 : 300)) { discard(); return; }
        var view = new LoadedTerrain(level);
        Vec3 start = position();
        Vec3 motion = getDeltaMovement();
        Vec3 direction = motion.normalize();
        if (guided && getOwner() instanceof Player owner && owner.isAlive() && !owner.isSpectator()
                && owner.level() == level && owner.distanceToSqr(this) <= 100 * 100) {
            Vec3 eyes = owner.getEyePosition();
            Vec3 target = view.clip(new ClipContext(eyes, eyes.add(owner.getLookAngle().scale(200)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
            if (target.distanceToSqr(start) >= 9) direction = target.subtract(start).normalize();
        }
        motion = direction.scale(Math.min(guided ? 4 : 7, motion.length() + .4));
        Vec3 next = start.add(motion);
        setDeltaMovement(motion);
        align();
        var wall = view.clip(new ClipContext(start, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        HitResult hit = wall;
        if (flightTicks >= 3) {
            Vec3 end = wall.getLocation();
            var target = ProjectileUtil.getEntityHitResult(this, start, end, new AABB(start, end).inflate(.6),
                    this::canHitEntity, start.distanceToSqr(end));
            if (target != null) hit = target;
        }
        if (hit == wall && hit.getType() == HitResult.Type.BLOCK && !view.isLoaded(wall.getBlockPos())) {
            discard();
        } else if (hit.getType() != HitResult.Type.MISS && !ForgeEventFactory.onProjectileImpact(this, hit)) {
            impact(level, hit);
        } else if (!level.getWorldBorder().isWithinBounds(BlockPos.containing(next))
                || !view.isLoaded(BlockPos.containing(next))) {
            discard();
        } else {
            setPos(next);
            hasImpulse = true;
        }
    }

    private void align() {
        Vec3 motion = getDeltaMovement();
        setYRot((float) Math.toDegrees(Mth.atan2(motion.x, motion.z)));
        setXRot((float) Math.toDegrees(Mth.atan2(motion.y, motion.horizontalDistance())));
    }

    @Override protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && (flightTicks >= 10 || !ownedBy(target)) && allowedTarget(target);
    }

    private boolean allowedTarget(Entity target) {
        if (!(target instanceof Player player)) return true;
        var owner = getOwner();
        return owner == player || owner instanceof Player shooter && shooter.canHarmPlayer(player);
    }

    private void impact(ServerLevel level, HitResult hit) {
        if (impacted) return;
        impacted = true;
        Vec3 center = hit.getLocation();
        setPos(center);
        setDeltaMovement(Vec3.ZERO);
        boolean hot = ammo.burnTicks > 0 && ModClothConfig.get().enableHotHazard;
        ExplosionService.detonateCompactConventional(level, this, center, ammo.radius,
                hot && level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK));
        if (!acceptedBlast) { discard(); return; }
        if (ammo == NcrRocketAmmo.HEAT && hit instanceof EntityHitResult direct && allowedTarget(direct.getEntity())) {
            direct.getEntity().hurt(level.damageSources().explosion(this, getOwner()), 66);
        }
        if (hot) {
            fireRemaining = ammo.burnTicks;
            entityData.set(BURNING, true);
            hasImpulse = true;
        } else discard();
    }

    private void tickFire(ServerLevel level) {
        if (fireRemaining <= 0 || !ModClothConfig.get().enableHotHazard) { discard(); return; }
        if (fireRemaining-- % 5 != 0) return;
        var area = new AABB(position().add(-3, -1, -3), position().add(3, 1, 3));
        for (var entity : level.getEntitiesOfClass(LivingEntity.class, area, this::allowedTarget)) {
            if (!entity.isSpectator() && !entity.fireImmune()) entity.setSecondsOnFire(ammo.contactSeconds);
        }
        level.sendParticles(ammo == NcrRocketAmmo.PHOSPHORUS ? ParticleTypes.CAMPFIRE_SIGNAL_SMOKE : ParticleTypes.FLAME,
                getX(), getY(), getZ(), 8, 1.65, .43, 1.65, .01);
    }

    @SubscribeEvent public static void filterBurst(ExplosionEvent.Detonate event) {
        if (!(event.getExplosion().getDirectSourceEntity() instanceof NcrRocketEntity rocket)) return;
        rocket.acceptedBlast = true;
        // Demolition retains terrain power; only entities right at the impact take blast damage.
        Vec3 center = event.getExplosion().getPosition();
        event.getAffectedEntities().removeIf(entity -> !rocket.allowedTarget(entity)
                || rocket.ammo == NcrRocketAmmo.DEMO && entity.distanceToSqr(center) > 4);
    }

    @Override public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        setOldPosAndRot();
    }

    @Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        setPos(x, y, z);
        setYRot(yaw);
        setXRot(pitch);
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ammo != null) tag.putString("Ammo", ammo.id);
        tag.putBoolean("Guided", guided());
        tag.putBoolean("Impacted", impacted);
        tag.putInt("FlightTicks", flightTicks);
        tag.putInt("FireRemaining", fireRemaining);
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ammo = NcrRocketAmmo.byId(tag.getString("Ammo"));
        entityData.set(GUIDED, tag.getBoolean("Guided"));
        flightTicks = Mth.clamp(tag.getInt("FlightTicks"), 0, 401);
        impacted = tag.getBoolean("Impacted");
        fireRemaining = ammo == null || !impacted ? 0 : Mth.clamp(tag.getInt("FireRemaining"), 0, ammo.burnTicks);
        entityData.set(BURNING, fireRemaining > 0);
    }

    /** Ray queries never generate or ticket chunks. Unloaded terrain terminates the ray. */
    private record LoadedTerrain(ServerLevel level) implements BlockGetter {
        private net.minecraft.world.level.chunk.LevelChunk chunk(BlockPos pos) {
            return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        }
        boolean isLoaded(BlockPos pos) { return chunk(pos) != null; }
        @Override public BlockState getBlockState(BlockPos pos) {
            var chunk = chunk(pos);
            return chunk == null ? Blocks.BEDROCK.defaultBlockState() : chunk.getBlockState(pos);
        }
        @Override public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }
        @Override public BlockEntity getBlockEntity(BlockPos pos) {
            var chunk = chunk(pos);
            return chunk == null ? null : chunk.getBlockEntity(pos, net.minecraft.world.level.chunk.LevelChunk.EntityCreationType.CHECK);
        }
        @Override public int getHeight() { return level.getHeight(); }
        @Override public int getMinBuildHeight() { return level.getMinBuildHeight(); }
    }
}
