package com.hbm_m.client.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;

/** Source lava sparks, bounded per real client epoch, range and emitter count. */
public final class CombinationOvenClientEffects {
    private static java.lang.ref.WeakReference<net.minecraft.client.multiplayer.ClientLevel> previous=new java.lang.ref.WeakReference<>(null);
    private static final java.util.Map<BlockPos,Long> EPOCHS=new java.util.LinkedHashMap<>();
    private CombinationOvenClientEffects(){}
    public static void tick(BlockPos core,boolean active){
        var client=Minecraft.getInstance();var level=client.level;if(level==null)return;
        if(previous.get()!=level){EPOCHS.clear();previous=new java.lang.ref.WeakReference<>(level);}
        if(!active||!level.hasChunkAt(core)||client.player==null||client.options.particles().get()==ParticleStatus.MINIMAL||client.player.distanceToSqr(core.getX()+.5,core.getY()+2,core.getZ()+.5)>96*96)return;
        long epoch=level.getGameTime();if(EPOCHS.getOrDefault(core,Long.MIN_VALUE)==epoch)return;EPOCHS.put(core.immutable(),epoch);
        if(EPOCHS.size()>256)EPOCHS.remove(EPOCHS.keySet().iterator().next());
        if(level.random.nextInt(15)==0)level.addParticle(ParticleTypes.LAVA,core.getX()+.5+level.random.nextGaussian()*.5,core.getY()+2,core.getZ()+.5+level.random.nextGaussian()*.5,0,0,0);
    }
}
