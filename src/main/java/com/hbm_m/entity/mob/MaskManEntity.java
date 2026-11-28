package com.hbm_m.entity.mob;

import com.hbm_m.api.entity.IRadiationImmune;
import com.hbm_m.entity.projectile.BossShotEntity;
import com.hbm_m.entity.projectile.BossShotEntity.Kind;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.FilterCarrier;
import com.hbm_m.sound.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The original radiation-triggered fight, with a server-owned health bar and ranged phases. */
public final class MaskManEntity extends Monster implements IRadiationImmune {
    private static final int[] VOLLEY_SIZE = {5, 10, 3};
    private static final int[] INTERVAL = {60, 10, 40};
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private int approachTicks, closeDelay, rangedDelay, rangedAttack, volley;
    private boolean unmasked;

    public MaskManEntity(EntityType<? extends MaskManEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 100;
        rangedAttack = random.nextInt(VOLLEY_SIZE.length);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 1000)
                .add(Attributes.MOVEMENT_SPEED, .25).add(Attributes.FOLLOW_RANGE, 100)
                .add(Attributes.ATTACK_DAMAGE, 15).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, .85) {
            @Override public boolean canUse() { return getTarget() == null && super.canUse(); }
        });
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 0, true, false, null));
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.GENERIC_KILL)) return super.hurt(source, amount);
        if (source.getDirectEntity() instanceof ThrownEgg && random.nextInt(10) == 0) {
            xpReward = 0;
            return super.hurt(source, getHealth() + getAbsorptionAmount() + 1);
        }
        if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC)) return false;
        if (source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_EXPLOSION)) amount *= .5F;
        if (amount > 50) amount = 50 + (amount - 50) * .5F;
        return super.hurt(source, amount);
    }

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide) {
            bossBar.setProgress(getHealth() / getMaxHealth());
            bossBar.setName(getDisplayName());
        }
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel server)) return;
        if (!unmasked && getHealth() < getMaxHealth() / 2F) {
            unmasked = true;
            server.explode(this, getX(), getY() + 4, getZ(), 2.5F, Level.ExplosionInteraction.MOB);
        }
        var target = getTarget();
        if (target == null || !target.isAlive()) return;
        getLookControl().setLookAt(target, 30, 30);
        double distance = distanceTo(target);
        boolean visible = getSensing().hasLineOfSight(target);
        if (--approachTicks <= 0) {
            approachTicks = 12 + random.nextInt(9);
            // Keep the opponent near the legacy ten-block fighting distance.
            if (!visible || distance < 6 || distance > 12) {
                if (!visible) getNavigation().moveTo(target, 1);
                else {
                    Vec3 side = position().subtract(target.position()).multiply(1, 0, 1).normalize();
                    Vec3 goal = target.position().add(side.scale(8));
                    getNavigation().moveTo(goal.x, goal.y, goal.z, 1);
                }
            } else getNavigation().stop();
        }
        if (!visible) return;

        Vec3 from = position().add(0, 3.45, 0), aim = target.getEyePosition();
        if (distance > 5 && distance < 10) {
            if (--closeDelay <= 0) {
                closeDelay = 3;
                BossShotEntity.fire(server, this, Kind.BURST, from, aim, 8);
                playSound(ModSounds.MASK_MAN_BURST.get(), 1F, 1F);
            }
        } else if (distance >= 10 && distance <= 100 && --rangedDelay <= 0) {
            rangedDelay = INTERVAL[rangedAttack];
            switch (rangedAttack) {
                case 0 -> {
                    BossShotEntity.fire(server, this, Kind.ORB, from, aim.add(0, 2, 0), 0);
                    playSound(ModSounds.MASK_MAN_ORB.get(), 1F, 1F);
                }
                case 1 -> {
                    BossShotEntity.fire(server, this, Kind.ROCKET, from, aim.add(0, 5, 0), 2);
                    playSound(ModSounds.MASK_MAN_ROCKET.get(), 1F, 1F);
                }
                case 2 -> {
                    for (int i = 0; i < 5; i++) BossShotEntity.fire(server, this, Kind.TRACER, from, aim, 7);
                }
                default -> throw new IllegalStateException("Unknown Mask Man attack");
            }
            if (++volley == VOLLEY_SIZE[rangedAttack]) {
                volley = 0;
                rangedAttack = (rangedAttack + 1 + random.nextInt(2)) % VOLLEY_SIZE.length;
            }
        }
    }

    @Override protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        var mask = new ItemStack(ModItems.GAS_MASK_M65.get());
        FilterCarrier.setFilter(mask, new ItemStack(ModItems.GAS_MASK_FILTER_COMBO.get()));
        spawnAtLocation(mask);
        spawnAtLocation(ModItems.COIN_MASKMAN.get());
        spawnAtLocation(ModItems.BOTTLED_CLOUD.get());
        spawnAtLocation(Items.SKELETON_SKULL);
    }

    @Override public void startSeenByPlayer(ServerPlayer player) { super.startSeenByPlayer(player); bossBar.addPlayer(player); }
    @Override public void stopSeenByPlayer(ServerPlayer player) { super.stopSeenByPlayer(player); bossBar.removePlayer(player); }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) { return SoundEvents.BLAZE_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.BLAZE_DEATH; }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Unmasked", unmasked);
        tag.putInt("Attack", rangedAttack);
        tag.putInt("Volley", volley);
        tag.putInt("RangedDelay", rangedDelay);
        tag.putInt("CloseDelay", closeDelay);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        unmasked = tag.getBoolean("Unmasked");
        rangedAttack = Mth.clamp(tag.getInt("Attack"), 0, 2);
        volley = Mth.clamp(tag.getInt("Volley"), 0, VOLLEY_SIZE[rangedAttack] - 1);
        rangedDelay = Mth.clamp(tag.getInt("RangedDelay"), 0, 60);
        closeDelay = Mth.clamp(tag.getInt("CloseDelay"), 0, 3);
    }
}
