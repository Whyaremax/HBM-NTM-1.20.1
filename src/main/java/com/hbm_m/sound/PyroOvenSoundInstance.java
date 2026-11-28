package com.hbm_m.sound;
import com.hbm_m.blockentity.machines.MachinePyroOvenBlockEntity;import net.minecraft.client.Minecraft;import net.minecraft.client.resources.sounds.*;import net.minecraft.core.BlockPos;import net.minecraft.sounds.SoundSource;
/** Unchanged original processing loop, never an idle generator sound. */
public final class PyroOvenSoundInstance extends AbstractTickableSoundInstance{
 private final BlockPos pos;
 private static PyroOvenSoundInstance smokeLast;
 public PyroOvenSoundInstance(BlockPos pos){super(ModSounds.PYRO_OVEN_LOOP.get(),SoundSource.BLOCKS,SoundInstance.createUnseededRandom());this.pos=pos.immutable();looping=true;relative=false;delay=0;attenuation=Attenuation.LINEAR;x=pos.getX()+.5;y=pos.getY()+.5;z=pos.getZ()+.5;volume=1;pitch=1;if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeLast=this;}
 @Override public void tick(){var level=Minecraft.getInstance().level;if(level==null||!(level.getBlockEntity(pos) instanceof MachinePyroOvenBlockEntity be)||!be.isActive())stop();}
 /** Actual active engine voice and resolved unchanged source OGG, not merely a constructor/registry flag. */
 public static boolean smokeActiveAt(BlockPos pos){var sound=smokeLast;if(sound==null||!sound.pos.equals(pos)||sound.isStopped()||!Minecraft.getInstance().getSoundManager().isActive(sound))return false;if(!sound.getLocation().toString().equals("hbm_m:block.pyro_operate")||sound.getSound()==null||!sound.getSound().getLocation().toString().equals("hbm_m:block/pyro_operate")||sound.getSource()!=SoundSource.BLOCKS)throw new AssertionError("Pyro active voice resolved a different sound event/source");return true;}
}
