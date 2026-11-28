package com.hbm_m.sound;
import com.hbm_m.blockentity.machines.fusion.MachineFusionMhdtBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
/** Source MHD reuses large-turbine audio with rotorSpeed/15 pitch and volume. */
public final class FusionMhdtSoundInstance extends AbstractTickableSoundInstance{
    private final BlockPos pos;
    public static boolean listenerInRange(BlockPos pos){var client=Minecraft.getInstance();return client.player!=null&&client.player.distanceToSqr(pos.getX()+.5,pos.getY()+2.5,pos.getZ()+.5)<900;}
    public FusionMhdtSoundInstance(BlockPos pos){super(ModSounds.LARGE_TURBINE.get(),SoundSource.BLOCKS,SoundInstance.createUnseededRandom());this.pos=pos;looping=true;relative=false;delay=0;attenuation=Attenuation.LINEAR;x=pos.getX()+.5;y=pos.getY()+1.5;z=pos.getZ()+.5;volume=.01F;pitch=.01F;}
    @Override public void tick(){var client=Minecraft.getInstance();var level=client.level;if(level==null||client.player==null||!level.hasChunkAt(pos)||!(level.getBlockEntity(pos) instanceof MachineFusionMhdtBlockEntity be)||be.isRemoved()||be.getRotorSpeed()<=0||client.player.distanceToSqr(pos.getX()+.5,pos.getY()+2.5,pos.getZ()+.5)>=900){stop();return;}float speed=Math.max(0,Math.min(1,be.getRotorSpeed()/15F));volume=speed;pitch=Math.max(.01F,speed);}
}
