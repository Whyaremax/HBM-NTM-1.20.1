package com.hbm_m.client.effect;
import com.hbm_m.blockentity.machines.MachineVacuumDistillBlockEntity;import com.hbm_m.sound.*;import net.minecraft.client.Minecraft;import net.minecraft.core.BlockPos;
/** Source boiler loop:20client-tick grace,.25volume,15block range; no ambient idle loop. */
public final class VacuumDistillClientEffects{
 private static java.lang.ref.WeakReference<net.minecraft.client.multiplayer.ClientLevel> lastLevel=new java.lang.ref.WeakReference<>(null);
 private static final java.util.Map<BlockPos,Long> LAST_ACTIVE=new java.util.LinkedHashMap<>();
 private VacuumDistillClientEffects(){}
 public static void tick(BlockPos pos,boolean active){var c=Minecraft.getInstance();if(c.level==null)return;if(lastLevel.get()!=c.level){LAST_ACTIVE.clear();lastLevel=new java.lang.ref.WeakReference<>(c.level);}if(active){LAST_ACTIVE.put(pos.immutable(),c.level.getGameTime());if(LAST_ACTIVE.size()>256)LAST_ACTIVE.remove(LAST_ACTIVE.keySet().iterator().next());}if(c.level.getBlockEntity(pos) instanceof MachineVacuumDistillBlockEntity be)ClientSoundManager.updateSound(be,shouldPlay(pos),()->new VacuumDistillSoundInstance(pos));}
 public static boolean shouldPlay(BlockPos pos){var c=Minecraft.getInstance();if(c.level==null||lastLevel.get()!=c.level||c.player==null||!c.level.hasChunkAt(pos)||!(c.level.getBlockEntity(pos) instanceof MachineVacuumDistillBlockEntity))return false;long last=LAST_ACTIVE.getOrDefault(pos,Long.MIN_VALUE),now=c.level.getGameTime();return last!=Long.MIN_VALUE&&now>=last&&now-last<20&&c.player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<225;}
}
