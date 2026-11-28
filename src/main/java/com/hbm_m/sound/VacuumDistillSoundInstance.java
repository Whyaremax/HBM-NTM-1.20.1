package com.hbm_m.sound;
import com.hbm_m.client.effect.VacuumDistillClientEffects;import net.minecraft.client.Minecraft;import net.minecraft.client.resources.sounds.*;import net.minecraft.core.BlockPos;import net.minecraft.sounds.SoundSource;
public final class VacuumDistillSoundInstance extends AbstractTickableSoundInstance{
 private final BlockPos pos;private static VacuumDistillSoundInstance smokeLast;
 public VacuumDistillSoundInstance(BlockPos pos){super(ModSounds.VACUUM_BOILER_LOOP.get(),SoundSource.BLOCKS,SoundInstance.createUnseededRandom());this.pos=pos.immutable();looping=true;relative=false;delay=0;attenuation=Attenuation.NONE;x=pos.getX()+.5;y=pos.getY()+.5;z=pos.getZ()+.5;volume=.25F;pitch=1;if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeLast=this;}
 @Override public void tick(){if(!VacuumDistillClientEffects.shouldPlay(pos)){stop();return;}var c=Minecraft.getInstance();volume=.25F*(float)Math.max(0,1-Math.sqrt(c.player.distanceToSqr(x,y,z))/15);}
 public static boolean smokeActiveAt(BlockPos pos){var sound=smokeLast;if(sound==null||!sound.pos.equals(pos)||sound.isStopped()||!Minecraft.getInstance().getSoundManager().isActive(sound))return false;if(!sound.getLocation().toString().equals("hbm_m:block.boiler")||sound.getSound()==null||!sound.getSound().getLocation().toString().equals("hbm_m:block/boiler")||sound.getSource()!=SoundSource.BLOCKS)throw new AssertionError("Vacuum processing voice resolved the wrong source");return true;}
}
