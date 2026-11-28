package com.hbm_m.sound;

import com.hbm_m.blockentity.machines.HeaterElectricBlockEntity;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;

/** Original AudioDynamic linear7.5-block range, .25maximum volume, pitch1 and20-tick keepalive. */
public final class HeaterElectricSoundInstance extends AbstractTickableSoundInstance {
    public static final float MAX_VOLUME = .25F, RANGE = 7.5F;
    public static final int GRACE = 20;
    private final WeakReference<ClientLevel> world;
    private final BlockPos core;
    private int age;
    public HeaterElectricSoundInstance(ClientLevel level, BlockPos pos) {
        super(ModSounds.ELECTRIC_HUM_LOOP.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        world = new WeakReference<>(level); core = pos.immutable();
        looping = true; delay = 0; relative = false; attenuation = Attenuation.NONE;
        volume = MAX_VOLUME; pitch = 1;
        // Source wrapper uses controller coordinates, not the block center.
        x = pos.getX(); y = pos.getY(); z = pos.getZ(); updateVolume();
    }
    public void keepAlive() { age = 0; }
    public void halt() { stop(); }
    @Override public boolean canStartSilent() { return true; }
    @Override public void tick() {
        var level = world.get();
        if (level == null || Minecraft.getInstance().level != level || !level.hasChunkAt(core)
                || !(level.getBlockEntity(core) instanceof HeaterElectricBlockEntity be)
                || !be.isActive() || !be.isFacilityReady() || age++ > GRACE) { stop(); return; }
        updateVolume();
    }
    private void updateVolume() {
        var player = Minecraft.getInstance().player;
        volume = player == null ? 0 : MAX_VOLUME * Math.max(0, 1 - (float) Math.sqrt(player.distanceToSqr(x, y, z)) / RANGE);
    }
}
