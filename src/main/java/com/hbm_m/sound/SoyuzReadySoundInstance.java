package com.hbm_m.sound;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Legacy Soyuz launcher ready announcement, looped for the active countdown. */
@OnlyIn(Dist.CLIENT)
public final class SoyuzReadySoundInstance extends AbstractTickableSoundInstance {
    public SoyuzReadySoundInstance(BlockPos pos) {
        super(ModSounds.SOYUZ_READY.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        looping = true;
        delay = 0;
        relative = false;
        attenuation = Attenuation.LINEAR;
        x = pos.getX() + 0.5D;
        y = pos.getY() + 0.5D;
        z = pos.getZ() + 0.5D;
        volume = 6.25F;
        pitch = 1.0F;
    }

    @Override
    public void tick() { }
}
