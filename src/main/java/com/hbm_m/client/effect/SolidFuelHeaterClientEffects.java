package com.hbm_m.client.effect;
import com.hbm_m.block.machines.SolidFuelHeaterBlock;
import java.lang.ref.WeakReference;
import java.util.LinkedHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
/** Original front-flame cadence only. Actual soot/ash/fire crackle remain backend-owned. */
public final class SolidFuelHeaterClientEffects {
    private static WeakReference<ClientLevel> previous=new WeakReference<>(null);
    private static final LinkedHashMap<BlockPos,Long> EPOCHS=new LinkedHashMap<>();
    private SolidFuelHeaterClientEffects(){}
    public static void stop(BlockPos core){EPOCHS.remove(core);}
    public static void tick(BlockPos core,boolean active){
        var client=Minecraft.getInstance();var level=client.level;
        if(previous.get()!=level){EPOCHS.clear();previous=new WeakReference<>(level);}
        if(level==null||!active||!level.hasChunkAt(core)){stop(core);return;}
        if(client.player==null||client.options.particles().get()==ParticleStatus.MINIMAL||client.player.distanceToSqr(core.getX()+.5,core.getY()+.25,core.getZ()+.5)>48*48)return;
        long epoch=level.getGameTime();if(epoch%5!=0||EPOCHS.getOrDefault(core,Long.MIN_VALUE)==epoch)return;
        EPOCHS.put(core.immutable(),epoch);if(EPOCHS.size()>256)EPOCHS.remove(EPOCHS.keySet().iterator().next());
        var state=level.getBlockState(core);if(!state.hasProperty(SolidFuelHeaterBlock.FACING))return;var face=state.getValue(SolidFuelHeaterBlock.FACING);
        level.addParticle(ParticleTypes.FLAME,core.getX()+.5+face.getStepX()+level.random.nextDouble()*.5-.25,core.getY()+.25+level.random.nextDouble()*.25,core.getZ()+.5+face.getStepZ()+level.random.nextDouble()*.5-.25,0,0,0);
    }
}
