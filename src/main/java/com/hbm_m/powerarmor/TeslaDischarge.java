package com.hbm_m.powerarmor;

import com.hbm_m.damagesource.ModDamageSources;
import com.hbm_m.entity.mob.CyberCrabEntity;
import com.hbm_m.mixin.CreeperAccessor;
import com.hbm_m.network.ModPacketHandler;
import com.hbm_m.network.TeslaArcPacket;
import com.hbm_m.sound.ModSounds;
import com.hbm_m.util.ArmorUtil;
import java.util.ArrayList;
import java.util.Comparator;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class TeslaDischarge {
    public static final int PERIOD = 5;
    public static final int ARC_LIMIT = 12;
    private static final int CANDIDATE_LIMIT = 24;
    private static final EntityTypeTest<net.minecraft.world.entity.Entity, LivingEntity> LIVING = EntityTypeTest.forClass(LivingEntity.class);

    private TeslaDischarge() {}

    public static int pulse(ServerLevel level, Vec3 source, double radius, @Nullable Player wearer) {
        var candidates = new ArrayList<LivingEntity>(CANDIDATE_LIMIT);
        level.getEntities(LIVING, new AABB(source, source).inflate(radius), mob -> mob != wearer && mob.isAlive()
                && !(mob instanceof Cat) && !(mob instanceof Ocelot)
                && mob.getBoundingBox().getCenter().distanceToSqr(source) <= radius * radius
                && (!(mob instanceof Player player) || (!player.isCreative() && !player.isSpectator()
                    && (wearer == null || level.getServer().isPvpAllowed() && wearer.canHarmPlayer(player)))),
                candidates, CANDIDATE_LIMIT);
        if (candidates.isEmpty()) return 0;
        candidates.sort(Comparator.comparingDouble(mob -> mob.getBoundingBox().getCenter().distanceToSqr(source)));
        var struck = new ArrayList<LivingEntity>(ARC_LIMIT);
        for (var mob : candidates) {
            if (struck.size() == ARC_LIMIT) break;
            var end = mob.getBoundingBox().getCenter();
            if (!loadedAlong(level, source, end)) continue;
            if (level.clip(new ClipContext(source, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob))
                    .getType() != HitResult.Type.MISS) continue;
            struck.add(mob);
        }
        if (struck.isEmpty()) return 0;
        var damage = wearer == null ? ModDamageSources.electricity(level) : ModDamageSources.electricity(wearer);
        var arcs = new ArrayList<Vec3>(struck.size());
        for (var target : struck) {
            arcs.add(target.getBoundingBox().getCenter());
            if (target instanceof Creeper creeper) {
                creeper.getEntityData().set(CreeperAccessor.hbm_m$getDataIsPowered(), true);
            } else if (!(target instanceof CyberCrabEntity)
                    && !(target instanceof Player player && ArmorUtil.checkForFaraday(player))) {
                target.hurt(damage, Mth.clamp(target.getMaxHealth() * .5f, 3f, 20f) / struck.size());
            }
        }
        level.playSound(null, source.x, source.y, source.z, ModSounds.TESLA_DISCHARGE.get(), SoundSource.BLOCKS, .7f, 1f);
        ModPacketHandler.sendToPlayersNear(level, source, 48, TeslaArcPacket.ID, new TeslaArcPacket(source, arcs));
        return struck.size();
    }

    // The collision query below may touch the other side of a chunk corner.
    // Don't let a coil cause a synchronous chunk load to inspect one of those blocks.
    private static boolean loadedAlong(ServerLevel level, Vec3 from, Vec3 to) {
        int x0 = SectionPos.posToSectionCoord(Math.min(from.x, to.x));
        int x1 = SectionPos.posToSectionCoord(Math.max(from.x, to.x));
        int z0 = SectionPos.posToSectionCoord(Math.min(from.z, to.z));
        int z1 = SectionPos.posToSectionCoord(Math.max(from.z, to.z));
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++)
            if (level.getChunkSource().getChunkNow(x, z) == null) return false;
        return true;
    }
}
