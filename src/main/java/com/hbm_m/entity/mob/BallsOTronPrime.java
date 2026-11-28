package com.hbm_m.entity.mob;

import com.hbm_m.api.entity.IRadiationImmune;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.projectile.BossShotEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.sound.ModSounds;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;

/** One boss, one health pool and one save record; Forge supplies the 74 independent hitboxes. */
public final class BallsOTronPrime extends Monster implements IRadiationImmune {
    public static final int SEGMENTS = 74;
    private static final double SPACING = 3.5;
    private static final int PACK_SCALE = 32;
    private static final float HEALTH_SCALE = 15F; // An attribute cannot store the legacy 15,000 HP.
    private static final EntityDataAccessor<CompoundTag> CHAIN = SynchedEntityData.defineId(
            BallsOTronPrime.class, EntityDataSerializers.COMPOUND_TAG);
    private static final Predicate<LivingEntity> OPPONENT = entity -> entity.isAlive()
            && (!(entity instanceof Player player) || !player.isCreative() && !player.isSpectator());
    private final Segment[] segments = new Segment[SEGMENTS];
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.PROGRESS);
    private BlockPos home;
    private Vec3[] clientGoal;
    private boolean positioned, rewarded;
    private int laserTicks;
    private Vec3 heading = new Vec3(0, 0, 1);

    public BallsOTronPrime(EntityType<? extends BallsOTronPrime> type, Level level) {
        super(type, level);
        for (int i = 0; i < segments.length; i++) segments[i] = new Segment(this);
        // The client gets the base ID in the head's ordinary entity spawn packet (as for the dragon).
        setId(ENTITY_COUNTER.getAndAdd(segments.length + 1) + 1);
        setPersistenceRequired();
        setNoGravity(true);
        noPhysics = true;
        xpReward = 1000;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 1000).add(Attributes.FOLLOW_RANGE, 128)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.MOVEMENT_SPEED, .15);
    }

    public static boolean summon(ServerLevel server, BlockPos home, Vec3 at, ItemStack source, Vec3 motion) {
        if (server.getDifficulty() == Difficulty.PEACEFUL) return false;
        var worm = ModEntities.BALLS_O_TRON_PRIME.get().create(server);
        if (worm == null) return false;
        worm.moveTo(at.x, at.y, at.z, 0F, 0F);
        if (!worm.canMoveTo(server, at) || !server.noCollision(worm)) return false;
        worm.home = home.immutable();
        worm.setDeltaMovement(motion);
        if (source.hasCustomHoverName()) worm.setCustomName(source.getHoverName());
        worm.initializeChain();
        worm.syncChain();
        return server.addFreshEntity(worm);
    }

    @Override public boolean isMultipartEntity() { return true; }
    @Override public Segment[] getParts() { return segments; }
    @Override public void setId(int id) {
        super.setId(id);
        if (segments != null) for (int i = 0; i < segments.length; i++) segments[i].setId(id + 1 + i);
    }
    @Override public AABB getBoundingBoxForCulling() {
        AABB bounds = super.getBoundingBoxForCulling();
        if (positioned) for (var segment : segments) bounds = bounds.minmax(segment.getBoundingBox());
        return bounds;
    }
    @Override public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 320.0 * 320.0;
    }
    @Override public boolean isPushable() { return false; }
    @Override public void travel(Vec3 input) { /* No vanilla land pathfinding or collision movement. */ }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.BLAZE_HURT; }
    @Override protected SoundEvent getDeathSound() { return ModSounds.BOMBDET2.get(); }

    @Override public boolean hurt(DamageSource source, float damage) {
        if (source.is(DamageTypes.GENERIC_KILL)) return super.hurt(source, damage);
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.FALL)
                || source.is(DamageTypeTags.IS_FIRE) || source.getEntity() == this) return false;
        return super.hurt(source, damage / HEALTH_SCALE);
    }
    public float hull() { return getHealth() * HEALTH_SCALE; }
    public boolean hasChain() { return positioned; }
    public Vec3 heading() { return heading; }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) {
            tickClientChain();
            if (getDeltaMovement().lengthSqr() > 1e-4) heading = getDeltaMovement().normalize();
            return;
        }
        if (isRemoved() || !isAlive() || !(level() instanceof ServerLevel server)) return;
        if (home == null) home = blockPosition();
        if (!positioned) initializeChain();

        var target = getTarget();
        if (target == null || !OPPONENT.test(target) || distanceToSqr(target) > 150 * 150 || tickCount % 15 == 0) {
            target = server.getNearestPlayer(getX(), getY(), getZ(), 128, entity ->
                    entity instanceof LivingEntity living && OPPONENT.test(living));
            setTarget(target);
        }
        Vec3 aim = target == null ? idleWaypoint(server) : chaseWaypoint(target);
        Vec3 motion = getDeltaMovement().scale(.96).add(aim.subtract(position()).normalize().scale(.15));
        if (motion.lengthSqr() > 1) motion = motion.normalize();
        Vec3 next = position().add(motion);
        if (canMoveTo(server, next)) {
            setPos(next);
            setDeltaMovement(motion);
            if (motion.lengthSqr() > 1e-4) {
                heading = motion.normalize();
                setYRot((float) Math.toDegrees(Math.atan2(-motion.x, motion.z)));
                setXRot((float) -Math.toDegrees(Math.atan2(motion.y, motion.horizontalDistance())));
            }
        } else setDeltaMovement(Vec3.ZERO);
        followChain();
        if (tickCount % 4 == 0) syncChain();

        if (tickCount % 6 == 0 && (target != null || hurtTime == 0)) heal((target == null ? 4F : 1F) / HEALTH_SCALE);
        bossBar.setProgress(getHealth() / getMaxHealth());
        bossBar.setName(getDisplayName());
        attackContacts(server);
        if (target != null) fireLasers(server, target);
        else laserTicks = 0;
    }

    private Vec3 idleWaypoint(ServerLevel server) {
        double orbit = (tickCount + (getId() & 63)) * .017;
        double y = Math.max(server.getMinBuildHeight() + 8, home.getY() + Math.sin(orbit * 3) * 9 - 4);
        return new Vec3(home.getX() + Math.cos(orbit) * 20, y, home.getZ() + Math.sin(orbit) * 20);
    }

    private Vec3 chaseWaypoint(LivingEntity target) {
        // The worm dives below its quarry, then surfaces rather than staying at head height.
        double wave = Math.sin((tickCount % 156) * (Math.PI * 2 / 156));
        Vec3 predicted = target.position().add(target.getDeltaMovement().scale(8));
        return predicted.add(0, wave * (wave > 0 ? 5 : 10), 0);
    }

    private boolean canMoveTo(ServerLevel server, Vec3 position) {
        var bounds = getBoundingBox().move(position.subtract(position()));
        return bounds.minY >= server.getMinBuildHeight() && bounds.maxY < server.getMaxBuildHeight()
                && server.getWorldBorder().isWithinBounds(bounds)
                && hasLoadedChunks(server, bounds.minX, bounds.maxX, bounds.minZ, bounds.maxZ);
    }

    private static boolean hasLoadedChunks(ServerLevel level, double x1, double x2, double z1, double z2) {
        int minX = ((int) Math.floor(Math.min(x1, x2))) >> 4, maxX = ((int) Math.floor(Math.max(x1, x2))) >> 4;
        int minZ = ((int) Math.floor(Math.min(z1, z2))) >> 4, maxZ = ((int) Math.floor(Math.max(z1, z2))) >> 4;
        for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++)
            if (level.getChunkSource().getChunkNow(x, z) == null) return false;
        return true;
    }

    private void attackContacts(ServerLevel server) {
        for (var target : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox(), e -> e != this && OPPONENT.test(e)))
            target.hurt(damageSources().mobAttack(this), 1000F);
        // Distribute the body queries rather than querying a 259-block rectangle every tick.
        for (int i = tickCount % 4; i < segments.length; i += 4) {
            var part = segments[i];
            if (!server.hasChunkAt(part.blockPosition())) continue;
            for (var target : server.getEntitiesOfClass(LivingEntity.class, part.getBoundingBox(), e -> e != this && OPPONENT.test(e)))
                target.hurt(damageSources().mobAttack(this), target.getHealth() * .75F);
        }
    }

    private void fireLasers(ServerLevel server, LivingEntity target) {
        Vec3 aim = target.getEyePosition();
        Vec3 eye = getEyePosition();
        if (hasSight(server, eye, aim)) {
            if (++laserTicks >= 30) {
                for (int i = 0; i < 5; i++) BossShotEntity.fire(server, this, BossShotEntity.Kind.WORM_LASER, eye, aim, i * .7F);
                playSound(ModSounds.WORM_LASER.get(), 5, .75F);
                laserTicks = 0;
            }
        } else laserTicks = 0;
        // Stagger the segments and cap secondary volleys; a long tail should not multiply server work by 74.
        if (tickCount % 5 != 0) return;
        int start = tickCount / 5 % segments.length;
        for (int i = 0; i < 13; i++) {
            var segment = segments[(start + i * 6) % segments.length];
            Vec3 from = segment.center();
            if (from.distanceToSqr(aim) > 64 * 64 || !hasSight(server, from, aim)) continue;
            BossShotEntity.fire(server, this, BossShotEntity.Kind.WORM_BOLT, from, aim, 1.5F);
            server.playSound(null, segment.getX(), segment.getY(), segment.getZ(), ModSounds.WORM_LASER.get(), getSoundSource(), 3F, 1F);
            break;
        }
    }

    private boolean hasSight(ServerLevel server, Vec3 from, Vec3 to) {
        return hasLoadedChunks(server, from.x, to.x, from.z, to.z)
                && server.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                        .getType() == HitResult.Type.MISS;
    }

    private void initializeChain() {
        // Begin coiled, so a summon doesn't create a tail across empty or unrelated chunks.
        Vec3 center = headCenter();
        for (int i = 0; i < segments.length; i++) {
            double angle = (i + 1) * .42;
            segments[i].moveCenter(center.add((Math.cos(angle) - 1) * 8.4, -(i + 1) * .15, Math.sin(angle) * 8.4));
            segments[i].setOldPosAndRot();
        }
        positioned = true;
    }

    public Vec3 headCenter() { return position().add(0, 1.5, 0); }

    private void followChain() {
        Vec3 front = headCenter();
        for (var part : segments) {
            Vec3 back = part.center().subtract(front).normalize();
            if (back.lengthSqr() == 0) back = heading.scale(-1);
            part.setOldPosAndRot();
            part.moveCenter(front.add(back.scale(SPACING)));
            front = part.center();
        }
    }

    private int[] packChain() {
        int[] packed = new int[segments.length * 3];
        int i = 0;
        for (var part : segments) {
            Vec3 at = part.center();
            packed[i++] = (int) Math.round(at.x * PACK_SCALE);
            packed[i++] = (int) Math.round(at.y * PACK_SCALE);
            packed[i++] = (int) Math.round(at.z * PACK_SCALE);
        }
        return packed;
    }

    private Vec3[] unpackChain(int[] packed) {
        if (packed.length != segments.length * 3) return null;
        var result = new Vec3[segments.length];
        for (int i = 0; i < segments.length; i++) {
            var at = new Vec3(packed[i * 3] / (double) PACK_SCALE, packed[i * 3 + 1] / (double) PACK_SCALE,
                    packed[i * 3 + 2] / (double) PACK_SCALE);
            if (Math.abs(at.x) > 30_001_000 || Math.abs(at.z) > 30_001_000
                    || Math.abs(at.y - getY()) > 320 || (i > 0 && at.distanceToSqr(result[i - 1]) > 25)) return null;
            result[i] = at;
        }
        return result;
    }

    private void syncChain() {
        var tag = new CompoundTag();
        tag.putIntArray("Points", packChain());
        entityData.set(CHAIN, tag);
    }
    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CHAIN, new CompoundTag());
    }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level().isClientSide && CHAIN.equals(key)) clientGoal = unpackChain(entityData.get(CHAIN).getIntArray("Points"));
    }
    private void tickClientChain() {
        if (clientGoal == null) return;
        for (int i = 0; i < segments.length; i++) {
            var segment = segments[i];
            segment.setOldPosAndRot();
            segment.moveCenter(positioned ? segment.center().lerp(clientGoal[i], .45) : clientGoal[i]);
            if (!positioned) segment.setOldPosAndRot();
        }
        positioned = true;
    }

    @Override public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (isAlive()) bossBar.addPlayer(player);
    }
    @Override public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }
    @Override public void remove(RemovalReason reason) {
        if (bossBar != null) bossBar.removeAllPlayers();
        super.remove(reason);
    }
    @Override public void die(DamageSource source) {
        super.die(source);
        if (isDeadOrDying()) bossBar.removeAllPlayers();
    }
    @Override protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (rewarded || !(level() instanceof ServerLevel server) || !server.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) return;
        rewarded = true;
        boolean delivered = false;
        for (var player : server.players()) {
            if (!OPPONENT.test(player) || !getBoundingBox().inflate(200).intersects(player.getBoundingBox())) continue;
            var coin = new ItemStack(ModItems.COIN_WORM.get());
            player.getInventory().add(coin);
            if (!coin.isEmpty()) player.drop(coin, false);
            delivered = true;
        }
        if (!delivered) spawnAtLocation(ModItems.COIN_WORM.get());
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("PrimeVersion", 1);
        if (home != null) tag.putLong("Home", home.asLong());
        if (positioned) tag.putIntArray("Chain", packChain());
        tag.putBoolean("Rewarded", rewarded);
        tag.putInt("LaserTicks", laserTicks);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getInt("PrimeVersion") != 1) return;
        if (tag.contains("Home")) home = BlockPos.of(tag.getLong("Home"));
        rewarded = tag.getBoolean("Rewarded");
        laserTicks = Math.max(0, Math.min(29, tag.getInt("LaserTicks")));
        var chain = unpackChain(tag.getIntArray("Chain"));
        if (chain != null && chain[0].distanceToSqr(headCenter()) < 36) {
            for (int i = 0; i < segments.length; i++) {
                segments[i].moveCenter(chain[i]);
                segments[i].setOldPosAndRot();
            }
            positioned = true;
            if (!level().isClientSide) syncChain();
        }
    }

    public static final class Segment extends PartEntity<BallsOTronPrime> {
        private static final EntityDimensions SIZE = EntityDimensions.fixed(2F, 2F);
        private Segment(BallsOTronPrime parent) { super(parent); refreshDimensions(); noPhysics = true; }
        @Override protected void defineSynchedData() { }
        @Override protected void addAdditionalSaveData(CompoundTag tag) { }
        @Override protected void readAdditionalSaveData(CompoundTag tag) { }
        @Override public EntityDimensions getDimensions(Pose pose) { return SIZE; }
        @Override public boolean isPickable() { return getParent().isAlive() && getParent().positioned; }
        @Override public boolean is(Entity other) { return other == this || other == getParent(); }
        @Override public boolean hurt(DamageSource source, float amount) { return isPickable() && getParent().hurt(source, amount); }
        public Vec3 center() { return position().add(0, 1, 0); }
        private void moveCenter(Vec3 at) { setPos(at.x, at.y - 1, at.z); }
    }
}
