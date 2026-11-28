package com.hbm_m.sound;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class SirenSoundInstance extends AbstractTickableSoundInstance {
    public SirenSoundInstance(BlockPos pos) {
        super(ModSounds.SIREN.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        looping = true;
        delay = 0;
        relative = false;
        attenuation = Attenuation.LINEAR;
        x = pos.getX() + 0.5D;
        y = pos.getY() + 0.5D;
        z = pos.getZ() + 0.5D;
        volume = 4.0F;
        pitch = 1.0F;
    }

    @Override
    public void tick() { }
}
