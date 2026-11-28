package com.hbm_m.sound;
import com.hbm_m.blockentity.machines.fusion.MachineFusionKlystronBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
/** Original Klystron reuses FEL audio, not a newly invented reactor alarm. */
public final class FusionKlystronSoundInstance extends AbstractTickableSoundInstance {
    private final BlockPos pos;
    public FusionKlystronSoundInstance(BlockPos pos){super(ModSounds.FEL_LOOP.get(),SoundSource.BLOCKS,SoundInstance.createUnseededRandom());this.pos=pos;looping=true;relative=false;delay=0;attenuation=Attenuation.LINEAR;x=pos.getX()+.5;y=pos.getY()+2.5;z=pos.getZ()+.5;volume=.01F;pitch=.01F;}
    @Override public void tick(){var level=Minecraft.getInstance().level;if(level==null||!level.hasChunkAt(pos)||!(level.getBlockEntity(pos) instanceof MachineFusionKlystronBlockEntity be)||be.isRemoved()||be.getFanSpeed()<=0){stop();return;}float speed=Math.max(0,Math.min(1,be.getFanSpeed()/5F));volume=speed;pitch=Math.max(.01F,speed);}
}
