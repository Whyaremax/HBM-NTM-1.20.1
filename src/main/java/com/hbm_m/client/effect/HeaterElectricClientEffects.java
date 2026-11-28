package com.hbm_m.client.effect;

import com.hbm_m.lib.RefStrings;
import com.hbm_m.sound.HeaterElectricSoundInstance;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Backend client bridge. No sounds survive idle/unload/world changes. */
@Mod.EventBusSubscriber(modid = RefStrings.MODID, value = Dist.CLIENT)
public final class HeaterElectricClientEffects {
    private static final Map<BlockPos, HeaterElectricSoundInstance> SOUNDS = new HashMap<>();
    private static WeakReference<ClientLevel> previous = new WeakReference<>(null);
    private HeaterElectricClientEffects() {}
    public static void tick(BlockPos core, boolean active) {
        var client = Minecraft.getInstance(); updateWorld(client);
        if (client.level == null || !active || !client.level.hasChunkAt(core)) { stop(core); return; }
        var sound = SOUNDS.get(core);
        if (sound == null || sound.isStopped()) {
            sound = new HeaterElectricSoundInstance(client.level, core);
            SOUNDS.put(core.immutable(), sound); client.getSoundManager().play(sound);
        }
        sound.keepAlive();
    }
    public static void stop(BlockPos core) {
        var sound = SOUNDS.remove(core);
        if (sound != null) { sound.halt(); Minecraft.getInstance().getSoundManager().stop(sound); }
    }
    public static boolean isSoundActive(BlockPos core) {
        var sound = SOUNDS.get(core);
        return sound != null && !sound.isStopped() && Minecraft.getInstance().getSoundManager().isActive(sound);
    }
    public static HeaterElectricSoundInstance soundAt(BlockPos core) { return SOUNDS.get(core); }
    private static void updateWorld(Minecraft client) {
        if (previous.get() != client.level) {
            for (var at : java.util.List.copyOf(SOUNDS.keySet())) stop(at);
            previous = new WeakReference<>(client.level);
        }
    }
    @SubscribeEvent public static void endTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var client = Minecraft.getInstance(); updateWorld(client);
        for (var at : java.util.List.copyOf(SOUNDS.keySet())) {
            var sound = SOUNDS.get(at);
            if (sound.isStopped() || client.level == null || !client.level.hasChunkAt(at)
                    || !client.getSoundManager().isActive(sound)) stop(at);
        }
    }
}
