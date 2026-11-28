package com.hbm_m.sound;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
/** Original FEL loop with its rising startup pitch; only instantiated by the client sound bridge. */
@OnlyIn(Dist.CLIENT)
public final class FelSoundInstance extends AbstractTickableSoundInstance {
    private int duration;
    public FelSoundInstance(BlockPos pos) {
        super(ModSounds.FEL_LOOP.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        looping = true; delay = 0; relative = false; attenuation = Attenuation.LINEAR; volume = 2; pitch = .5F;
        x = pos.getX() + .5; y = pos.getY() + .5; z = pos.getZ() + .5;
    }
    @Override public void tick() { duration = Math.min(60, duration + 2); pitch = .5F + Math.max(0, duration - 10) / 100F; }
}
