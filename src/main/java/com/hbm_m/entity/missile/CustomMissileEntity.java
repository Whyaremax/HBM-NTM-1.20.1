package com.hbm_m.entity.missile;

import api.hbm_m.entity.IRadarDetectable;
import com.hbm_m.advancement.Milestones;
import com.hbm_m.bomb.BombEffectProfile;
import com.hbm_m.explosion.ExplosionChaos;
import com.hbm_m.explosion.MissileWarheadEffects;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.item.ModItems;
import com.hbm_m.missile.CustomMissileData;
import com.hbm_m.missile.part.MissilePartDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Ballistic entity carrying one validated {@link CustomMissileData} component set. */
public final class CustomMissileEntity extends MissileBaseEntity {
    private static final EntityDataAccessor<String> DATA_CHIP =
            SynchedEntityData.defineId(CustomMissileEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_WARHEAD =
            SynchedEntityData.defineId(CustomMissileEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_FUSELAGE =
            SynchedEntityData.defineId(CustomMissileEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_FINS =
            SynchedEntityData.defineId(CustomMissileEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_THRUSTER =
            SynchedEntityData.defineId(CustomMissileEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> DATA_FUEL =
            SynchedEntityData.defineId(CustomMissileEntity.class, EntityDataSerializers.FLOAT);

    private CustomMissileData missileData;
    private double fuel;
    private double consumption;

    public CustomMissileEntity(EntityType<? extends CustomMissileEntity> type, Level level) {
        super(type, level);
    }

    public boolean configure(CustomMissileData data) {
        CustomMissileData.ValidationResult validation = data.resolve();
        if (!validation.valid()) return false;
        CustomMissileData.Resolved resolved = validation.resolved();
        this.missileData = data;
        this.fuel = resolved.fuelCapacity();
        this.consumption = resolved.fuelConsumption();
        this.health = Math.max(1, (int) Math.ceil(resolved.health()));
        this.isCluster = resolved.payload() == MissilePartDefinition.PayloadType.CLUSTER;
        syncDataIds(data);
        this.entityData.set(DATA_FUEL, (float) this.fuel);
        return true;
    }

    public Optional<CustomMissileData> getMissileData() {
        if (missileData != null) return Optional.of(missileData);
        ResourceLocation chip = ResourceLocation.tryParse(entityData.get(DATA_CHIP));
        ResourceLocation warhead = ResourceLocation.tryParse(entityData.get(DATA_WARHEAD));
        ResourceLocation fuselage = ResourceLocation.tryParse(entityData.get(DATA_FUSELAGE));
        ResourceLocation thruster = ResourceLocation.tryParse(entityData.get(DATA_THRUSTER));
        if (chip == null || warhead == null || fuselage == null || thruster == null) return Optional.empty();
        String finsRaw = entityData.get(DATA_FINS);
        ResourceLocation fins = finsRaw.isBlank() ? null : ResourceLocation.tryParse(finsRaw);
        if (!finsRaw.isBlank() && fins == null) return Optional.empty();
        missileData = new CustomMissileData(chip, warhead, fuselage, fins, thruster);
        return Optional.of(missileData);
    }

    public ItemStack getMissileStack() {
        ItemStack stack = new ItemStack(ModItems.MISSILE_CUSTOM.get());
        getMissileData().ifPresent(data -> data.writeToStack(stack));
        return stack;
    }

    @Override
    protected void serverTickLogic() {
        if (fuel > 0D) {
            fuel = Math.max(0D, fuel - consumption);
            if ((tickCount % 10) == 0 || fuel <= 0D) entityData.set(DATA_FUEL, (float) fuel);
        }
        super.serverTickLogic();
    }

    @Override
    protected boolean hasPropulsion() {
        return level().isClientSide ? entityData.get(DATA_FUEL) > 0F : fuel > 0D;
    }

    @Override
    protected float getContrailScale() {
        CustomMissileData.ValidationResult validation = getMissileData().map(CustomMissileData::resolve).orElse(null);
        if (validation == null || !validation.valid()) return 1F;
        return switch (validation.resolved().fuselage().bottom()) {
            case SIZE_10 -> 0.5F;
            case SIZE_15 -> 1.0F;
            case SIZE_20 -> 1.5F;
            default -> 1.0F;
        };
    }

    @Override
    public IRadarDetectable.RadarTargetType getTargetType() {
        CustomMissileData.ValidationResult validation = getMissileData().map(CustomMissileData::resolve).orElse(null);
        if (validation == null || !validation.valid()) return RadarTargetType.MISSILE_TIER1;
        MissilePartDefinition fuselage = validation.resolved().fuselage();
        if (fuselage.top() == MissilePartDefinition.PartSize.SIZE_10
                && fuselage.bottom() == MissilePartDefinition.PartSize.SIZE_10) return RadarTargetType.MISSILE_10;
        if (fuselage.top() == MissilePartDefinition.PartSize.SIZE_10
                && fuselage.bottom() == MissilePartDefinition.PartSize.SIZE_15) return RadarTargetType.MISSILE_10_15;
        if (fuselage.top() == MissilePartDefinition.PartSize.SIZE_15
                && fuselage.bottom() == MissilePartDefinition.PartSize.SIZE_15) return RadarTargetType.MISSILE_15;
        if (fuselage.top() == MissilePartDefinition.PartSize.SIZE_15
                && fuselage.bottom() == MissilePartDefinition.PartSize.SIZE_20) return RadarTargetType.MISSILE_15_20;
        if (fuselage.top() == MissilePartDefinition.PartSize.SIZE_20
                && fuselage.bottom() == MissilePartDefinition.PartSize.SIZE_20) return RadarTargetType.MISSILE_20;
        return RadarTargetType.MISSILE_TIER1;
    }

    @Override
    protected void onMissileImpact(BlockPos pos) {
        if (!(level() instanceof ServerLevel server)) return;
        CustomMissileData.ValidationResult validation = getMissileData().map(CustomMissileData::resolve).orElse(null);
        if (validation == null || !validation.valid()) {
            server.explode(this, getX(), getY(), getZ(), 5F, Level.ExplosionInteraction.BLOCK);
            return;
        }
        CustomMissileData.Resolved resolved = validation.resolved();
        int strength = Math.max(1, (int) Math.round(resolved.strength()));
        ResourceLocation payloadId = ResourceLocation.fromNamespaceAndPath("hbm_m",
                "custom_missile/" + resolved.payload().name().toLowerCase(java.util.Locale.ROOT));
        ExplosionService service = ExplosionService.get(server.getServer());

        switch (resolved.payload()) {
            case HE -> {
                composeConventional(server, pos, strength);
                service.enqueueScenario(server, payloadId, pos, strength, true,
                        false, false, false, -1, false, false, true, BombEffectProfile.CONVENTIONAL);
            }
            case INC -> {
                composeConventional(server, pos, strength);
                service.enqueueScenario(server, payloadId, pos, strength, true,
                        false, false, false, -1, false, false, true, BombEffectProfile.CONVENTIONAL);
                service.enqueueScenario(server, ResourceLocation.fromNamespaceAndPath("hbm_m", "custom_missile/incendiary_fire"),
                        pos, Math.max(4, strength), true, false, false, false, -1,
                        false, false, false, BombEffectProfile.INCENDIARY);
            }
            case BUSTER -> {
                MissileWarheadEffects.composeEffectStandard(server, pos);
                int depthStep = Math.max(3, strength);
                for (int index = 0; index < 4; index++) {
                    service.enqueueScenario(server, payloadId, pos.below(index * depthStep), Math.max(3, strength), true,
                            false, false, false, -1, false, false, index == 0, BombEffectProfile.CONVENTIONAL);
                }
            }
            case CLUSTER -> {
                MissileWarheadEffects.clusterBurst(this, server, pos, 5, Math.min(100, strength),
                        getYRot(), getXRot(), (float) Math.PI * 0.25F,
                        (float) Math.PI * 0.25F, 1F);
            }
            case NUCLEAR, TX -> service.enqueueScenario(server, payloadId, pos, strength, true,
                    true, true, false, 0, true, true, true, BombEffectProfile.STANDARD);
            case N2 -> service.enqueueScenario(server, payloadId, pos, strength, true,
                    false, false, true, 0, true, true, true, BombEffectProfile.STANDARD);
            case BALEFIRE -> service.enqueueScenario(server, payloadId, pos, strength, true,
                    true, true, false, 1, true, true, true, BombEffectProfile.BALEFIRE);
            case SCHRAB -> {
                service.enqueueScenario(server, payloadId, pos, strength, true,
                        false, false, false, -1, true, true, true, BombEffectProfile.FLEIJA);
                Milestones.missileCreatedFolkvangrField(server, this);
            }
            case TAINT -> service.enqueueScenario(server, payloadId, pos, strength, true,
                    false, false, false, -1, true, true, false, BombEffectProfile.TAINT);
            case CLOUD -> spawnPoisonCloud(server, pos, strength);
            case TURBINE -> spawnTurbineBurst(server, pos, strength);
            case NONE -> MissileWarheadEffects.queueConventional(
                    server, pos, 5, "custom_none", true);
        }
    }

    private static void composeConventional(ServerLevel level, BlockPos pos, int strength) {
        if (strength <= 20) MissileWarheadEffects.composeEffectSmall(level, pos);
        else if (strength <= 40) MissileWarheadEffects.composeEffectStandard(level, pos);
        else MissileWarheadEffects.composeEffectLarge(level, pos);
    }

    private void spawnPoisonCloud(ServerLevel level, BlockPos pos, int strength) {
        MissileWarheadEffects.queueConventional(level, pos, 4, "custom_cloud", true);
        AreaEffectCloud cloud = new AreaEffectCloud(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        cloud.setRadius(Math.max(2.5F, Math.min(12F, strength / 4F)));
        cloud.setDuration(750);
        cloud.setRadiusPerTick(-cloud.getRadius() / cloud.getDuration());
        cloud.setFixedColor(0x9D42C9);
        cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
        level.addFreshEntity(cloud);
    }

    private void spawnTurbineBurst(ServerLevel level, BlockPos pos, int strength) {
        MissileWarheadEffects.queueConventional(level, pos, 10, "custom_turbine", true);
        int count = Math.max(8, Math.min(96, strength));
        for (int index = 0; index < count; index++) {
            double angle = Math.PI * 2D * index / count;
            Arrow blade = new Arrow(level, pos.getX() + 0.5D, pos.getY() + 0.75D, pos.getZ() + 0.5D);
            blade.setBaseDamage(8D);
            blade.pickup = AbstractArrow.Pickup.DISALLOWED;
            blade.setDeltaMovement(new Vec3(Math.cos(angle) * 1.5D,
                    level.random.nextGaussian() * 0.15D, Math.sin(angle) * 1.5D));
            level.addFreshEntity(blade);
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_CHIP, "");
        entityData.define(DATA_WARHEAD, "");
        entityData.define(DATA_FUSELAGE, "");
        entityData.define(DATA_FINS, "");
        entityData.define(DATA_THRUSTER, "");
        entityData.define(DATA_FUEL, 0F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        getMissileData().ifPresent(data -> tag.put("CustomMissile", data.toTag()));
        tag.putDouble("CustomFuel", fuel);
        tag.putDouble("CustomConsumption", consumption);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        CustomMissileData.fromTag(tag.getCompound("CustomMissile")).ifPresent(data -> {
            this.missileData = data;
            syncDataIds(data);
            CustomMissileData.ValidationResult validation = data.resolve();
            if (validation.valid()) {
                this.health = Math.max(1, (int) Math.ceil(validation.resolved().health()));
                this.isCluster = validation.resolved().payload() == MissilePartDefinition.PayloadType.CLUSTER;
            }
        });
        fuel = Math.max(0D, tag.getDouble("CustomFuel"));
        consumption = Math.max(0D, tag.getDouble("CustomConsumption"));
        entityData.set(DATA_FUEL, (float) fuel);
    }

    private void syncDataIds(CustomMissileData data) {
        entityData.set(DATA_CHIP, data.chip().toString());
        entityData.set(DATA_WARHEAD, data.warhead().toString());
        entityData.set(DATA_FUSELAGE, data.fuselage().toString());
        entityData.set(DATA_FINS, data.fins() == null ? "" : data.fins().toString());
        entityData.set(DATA_THRUSTER, data.thruster().toString());
    }
}
