package com.hbm_m.client.effect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.core.BlockPos;
/** Sourceactive-only smoke; one emitter/2realclientticks,96blockrange,256emitterepochcache and256particlegroup. */
public final class CokerClientEffects{
    private static java.lang.ref.WeakReference<net.minecraft.client.multiplayer.ClientLevel> lastLevel=new java.lang.ref.WeakReference<>(null);
    private static final java.util.Map<BlockPos,Long> EPOCHS=new java.util.LinkedHashMap<>();
    private CokerClientEffects(){}
    public static void tick(BlockPos core,boolean active){var c=Minecraft.getInstance();var level=c.level;if(level==null)return;if(lastLevel.get()!=level){EPOCHS.clear();lastLevel=new java.lang.ref.WeakReference<>(level);}if(!active||!level.hasChunkAt(core)||c.player==null||c.options.particles().get()==ParticleStatus.MINIMAL)return;long now=level.getGameTime();if(now%2!=0||c.player.distanceToSqr(core.getX()+.5,core.getY()+22,core.getZ()+.5)>96*96||EPOCHS.getOrDefault(core,Long.MIN_VALUE)==now)return;EPOCHS.put(core.immutable(),now);if(EPOCHS.size()>256)EPOCHS.remove(EPOCHS.keySet().iterator().next());level.addParticle(com.hbm_m.particle.ModExplosionParticles.COKER_SMOKE.get(),true,core.getX()+.5,core.getY()+22,core.getZ()+.5,0,0,0);}
}
