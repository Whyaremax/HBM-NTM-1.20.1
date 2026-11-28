package com.hbm_m.sound;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
/** The original electric motor loop at quarter volume; no common/server client-class reference. */
@OnlyIn(Dist.CLIENT)
public final class IntakeSoundInstance extends AbstractTickableSoundInstance {
    public IntakeSoundInstance(BlockPos pos) {
        super(ModSounds.MOTOR.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        looping = true; relative = false; delay = 0; attenuation = Attenuation.LINEAR; volume = .25F; pitch = 1;
        x = pos.getX() + .5; y = pos.getY() + .5; z = pos.getZ() + .5;
    }
    @Override public void tick() {}
}
