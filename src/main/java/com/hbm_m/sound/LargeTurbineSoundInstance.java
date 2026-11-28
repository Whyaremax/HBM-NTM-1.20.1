package com.hbm_m.sound;
import com.hbm_m.blockentity.machines.MachineLargeTurbineBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
/** Original large-turbine loop follows the real rotor acceleration rather than inventing solar audio. */
public final class LargeTurbineSoundInstance extends AbstractTickableSoundInstance {
    private final BlockPos pos;
    public LargeTurbineSoundInstance(BlockPos pos) { super(ModSounds.LARGE_TURBINE.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom()); this.pos = pos;
        looping = true; relative = false; delay = 0; attenuation = Attenuation.LINEAR; x = pos.getX() + .5; y = pos.getY() + .5; z = pos.getZ() + .5; volume = .25F; pitch = .5F; }
    @Override public void tick() {
        var level = Minecraft.getInstance().level; if (level == null || !(level.getBlockEntity(pos) instanceof MachineLargeTurbineBlockEntity be)) { stop(); return; }
        float speed = Math.min(1, Math.max(0, be.getFanAcceleration() / 15F)); volume = .25F + speed * .75F; pitch = .5F + speed * .5F;
    }
}
