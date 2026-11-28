package com.hbm_m.sound;

import com.hbm_m.blockentity.machines.pwr.PWRControllerBlockEntity;
//? if forge {
import com.hbm_m.mixin.client.GuiSubtitleAccessor;
import net.minecraft.Util;
//?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;

/** Legacy geiger loop. Referenced by name, never as a common-server class literal. */
public final class PWRLoopSoundInstance extends AbstractTickableSoundInstance {
    private final BlockPos controller;
    //? if forge {
    private long nextSubtitleRefresh;
    //?}
    public PWRLoopSoundInstance(BlockPos pos) {
        super(ModSounds.PWR_REACTOR_LOOP.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        controller = pos.immutable(); x = pos.getX() + .5; y = pos.getY() + .5; z = pos.getZ() + .5;
        looping = true; delay = 0; attenuation = Attenuation.LINEAR; volume = .1F;
    }
    @Override public void tick() {
        var client = Minecraft.getInstance();
        if (client.level == null || client.player == null || !client.level.hasChunkAt(controller)
                || !(client.level.getBlockEntity(controller) instanceof PWRControllerBlockEntity be)
                || be.isRemoved() || !be.assembled || be.amountLoaded <= 0 || be.melted
                || client.player.distanceToSqr(controller.getCenter()) > 1600) { stop(); return; }
        volume = (float) Math.max(.1, Math.min(1, Math.log1p(Math.max(0, be.flux)) / 12));
        //? if forge {
        refreshSubtitle(client);
        //?}
    }

    //? if forge {
    private void refreshSubtitle(Minecraft client) {
        if (!client.options.showSubtitles().get() || client.options.getSoundSourceVolume(getSource()) <= 0) return;
        long now = Util.getMillis();
        if (now < nextSubtitleRefresh) return;
        nextSubtitleRefresh = now + 750;

        var manager = client.getSoundManager();
        if (!manager.isActive(this) || getSound() == null) return;
        float range = Math.max(1.0F, getVolume()) * getSound().getAttenuationDistance();
        if (client.gameRenderer.getMainCamera().getPosition().distanceToSqr(x, y, z) >= range * range) return;

        // Vanilla only notifies the subtitle overlay when a sound starts.
        var event = manager.getSoundEvent(getLocation());
        if (event != null) ((GuiSubtitleAccessor) client.gui).hbm$getSubtitleOverlay().onPlaySound(this, event);
    }
    //?}
}
