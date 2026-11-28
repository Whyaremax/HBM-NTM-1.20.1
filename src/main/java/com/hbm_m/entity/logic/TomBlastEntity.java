package com.hbm_m.entity.logic;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.bomb.BombEffectProfile;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.explosion.ExplosionTom;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.lib.RefStrings;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Save-compatible migration shell for old Gerald/Horizons blast entities.
 * New impacts submit directly to {@link ExplosionService}; an entity restored
 * from an older save submits the same UUID once and removes the old unbounded
 * tick-speed implementation.
 */
public class TomBlastEntity extends EntityExplosionChunkloading {

    public int destructionRange;
    public ExplosionTom expl;
    public int speed = 1;
    public boolean did;

    public TomBlastEntity(EntityType<? extends TomBlastEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        updateChunkTicket();
        ExplosionService.get(server.getServer()).enqueueScenarioWithId(
                getUUID(), server,
                ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "orbital_horizons"),
                blockPosition(), Math.max(1, destructionRange),
                true, false, false, false, -1,
                true, false, true, BombEffectProfile.HORIZONS);
        clearChunkTicket();
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        clearChunkTicket();
        super.remove(reason);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.tickCount = tag.getInt("age");
        destructionRange = tag.getInt("destructionRange");
        speed = tag.getInt("speed");
        did = tag.getBoolean("did");

        long time = tag.getLong("milliTime");
        if (ModClothConfig.get().limitExplosionLifespan > 0
                && System.currentTimeMillis() - time > ModClothConfig.get().limitExplosionLifespan * 1000L) {
            discard();
            return;
        }

        if (did) {
            expl = new ExplosionTom((int) getX(), (int) getY(), (int) getZ(), level(), destructionRange);
            expl.readFromNbt(tag, "expl_");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("age", this.tickCount);
        tag.putInt("destructionRange", destructionRange);
        tag.putInt("speed", speed);
        tag.putBoolean("did", did);
        tag.putLong("milliTime", System.currentTimeMillis());
        if (expl != null) {
            expl.saveToNbt(tag, "expl_");
        }
    }

    public static TomBlastEntity create(Level level, double x, double y, double z, int range) {
        TomBlastEntity entity = new TomBlastEntity(ModEntities.TOM_BLAST.get(), level);
        entity.setPos(x, y, z);
        entity.destructionRange = range;
        entity.speed = ModClothConfig.get().blastSpeed;
        return entity;
    }
}
